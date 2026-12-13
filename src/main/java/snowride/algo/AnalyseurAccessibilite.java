package snowride.algo;

import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseAccessibilite;
import snowride.modele.ElementExploitable;
import snowride.modele.Liaison;
import snowride.modele.NiveauUsager;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.ResultatPoint;
import snowride.modele.ResultatSecteur;
import snowride.modele.Secteur;
import snowride.modele.SimulationFermeture;
import snowride.modele.StatutAcces;
import snowride.modele.TypeGlisse;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

/**
 * Accessibilité et points sans retour (P5, CU11), simulation de fermeture (P6, CU12) : parcours en largeur sur le
 * graphe de travail et sur son transposé, que les listes entrantes donnent sans calcul (livrable 3, 2.2).
 * Complexité O(n + m) par sens. Plusieurs fronts de neige sont traités comme une seule source.
 * <p>Source : Cormen et al., chapitre 22.2 ; cours de Théorie des graphes.</p>
 */
public class AnalyseurAccessibilite {

    /** Sens du parcours : arcs sortants (direct) ou entrants (transposé). */
    public enum Sens {
        DIRECT, TRANSPOSE
    }

    private final GrapheDomaine graphe;

    public AnalyseurAccessibilite(GrapheDomaine graphe) {
        this.graphe = graphe;
    }

    /**
     * Atteints(F, utilisable, sens) du livrable 3, 2.2.
     *
     * @param sources points de départ du parcours
     * @param filtre  liaisons utilisables
     * @param sens    DIRECT : points accessibles depuis les sources ; TRANSPOSE : points depuis lesquels on atteint
     *                une source
     * @return vu[i] pour chaque point d'indice i
     */
    public boolean[] atteints(Collection<Point> sources, Predicate<Liaison> filtre, Sens sens) {
        boolean[] vu = new boolean[graphe.nbPoints()];
        Deque<Integer> file = new ArrayDeque<>();
        for (Point f : sources) {
            if (!vu[f.getIndice()]) {
                vu[f.getIndice()] = true;
                file.add(f.getIndice());
            }
        }
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Liaison a : sens == Sens.DIRECT ? graphe.sortantes(u) : graphe.entrantes(u)) {
                if (!filtre.test(a)) {
                    continue;
                }
                int v = (sens == Sens.DIRECT ? a.getExtremite() : a.getOrigine()).getIndice();
                if (!vu[v]) {
                    vu[v] = true;
                    file.add(v);
                }
            }
        }
        return vu;
    }

    /**
     * Analyse depuis les fronts de neige.
     *
     * @param etat   fermetures simulées en plus de l'état courant (vide pour l'état courant)
     * @param profil profil dont les pistes autorisées sont seules prises en compte, ou null pour « tous niveaux »
     *               (toutes les liaisons ouvertes, descentes en remontée comprises)
     */
    public AnalyseAccessibilite analyser(Collection<? extends ElementExploitable> etat, Profil profil) {
        return analyser(etat, profil, graphe.getDomaine().frontsDeNeige());
    }

    /**
     * Analyse depuis des points de référence choisis (CU11, 2a).
     *
     * @param references points de référence (les fronts de neige par défaut)
     */
    public AnalyseAccessibilite analyser(Collection<? extends ElementExploitable> etat, Profil profil,
                                         List<Point> references) {
        Predicate<Liaison> filtre = FiltreLiaison.ouvertes(etat);
        if (profil != null) {
            filtre = filtre.and(FiltreLiaison.autorisees(profil));
        }
        boolean[] acces = atteints(references, filtre, Sens.DIRECT);
        boolean[] retour = atteints(references, filtre, Sens.TRANSPOSE);
        List<ResultatPoint> points = new ArrayList<>();
        for (int i = 0; i < graphe.nbPoints(); i++) {
            points.add(new ResultatPoint(graphe.point(i), acces[i], retour[i]));
        }
        List<ResultatSecteur> secteurs = new ArrayList<>();
        for (Secteur s : graphe.getDomaine().getSecteurs()) {
            List<Point> ps = graphe.getDomaine().pointsDuSecteur(s);
            long nb = ps.stream().filter(p -> acces[p.getIndice()]).count();
            StatutAcces st = nb == ps.size() ? StatutAcces.ACCESSIBLE
                    : nb == 0 ? StatutAcces.INACCESSIBLE : StatutAcces.PARTIELLEMENT_ACCESSIBLE;
            secteurs.add(new ResultatSecteur(s, st));
        }
        return new AnalyseAccessibilite(LocalDateTime.now(), profil == null ? null : profil.getNiveau(),
                references, points, secteurs);
    }

    /** @return le profil par défaut d'un niveau, utilisé pour l'analyse par niveau (CU11, 3a) */
    public static Profil profilDuNiveau(NiveauUsager niveau) {
        return new Profil(niveau, TypeGlisse.SKI);
    }

    /**
     * P6, tous niveaux : compare l'état courant et l'état courant privé des éléments à fermer.
     * L'état réel n'est pas modifié.
     */
    public SimulationFermeture simuler(Collection<? extends ElementExploitable> fermetures) {
        return simuler(fermetures, null);
    }

    /** P6 pour un profil donné (comparaison par niveau d'usager), ou tous niveaux si profil = null. */
    public SimulationFermeture simuler(Collection<? extends ElementExploitable> fermetures, Profil profil) {
        AnalyseAccessibilite avant = analyser(List.of(), profil);
        AnalyseAccessibilite apres = analyser(fermetures, profil);
        return new SimulationFermeture(LocalDateTime.now(), new ArrayList<>(fermetures), avant, apres);
    }

    /**
     * E16 : éléments fermés dont la réouverture, à elle seule, rendrait t atteignable depuis s.
     *
     * @param autres liaisons utilisables hors état (profil, éléments évités)
     * @return les éléments en cause (liste vide si aucun ne suffit seul)
     */
    public List<ElementExploitable> fermeturesEnCause(Point s, Point t, Predicate<Liaison> autres) {
        List<ElementExploitable> res = new ArrayList<>();
        for (ElementExploitable e : graphe.getDomaine().elements()) {
            if (e.isOuvert()) {
                continue;
            }
            Predicate<Liaison> f = autres.and(l -> l.isOuverte() || l.getElement() == e);
            if (atteints(List.of(s), f, Sens.DIRECT)[t.getIndice()]) {
                res.add(e);
            }
        }
        return res;
    }
}
