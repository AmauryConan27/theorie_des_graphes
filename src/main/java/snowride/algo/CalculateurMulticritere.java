package snowride.algo;

import snowride.graphe.GrapheDomaine;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.NiveauUsager;
import snowride.modele.Point;
import snowride.modele.TableVitesses;
import snowride.modele.TronconDePiste;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Extension EXT-1 : recherche multicritère (livrable 1, 4.7 ; livrable 2, 2.7 et section 3). Donne les itinéraires
 * qu'aucun autre ne bat sur tous les critères à la fois (front de Pareto), par l'étiquetage de Martins, puis permet
 * de choisir un compromis par une pondération réglable.
 * <p>Critères, tous à minimiser : durée totale (min), difficulté = niveau de la piste la plus difficile empruntée
 * (0 sans piste, 1 verte à 4 noire ; critère « goulot », monotone le long d'un chemin), nombre de remontées.</p>
 * <p>Algorithme : file de priorité d'étiquettes (durée, difficulté, remontées) dans l'ordre lexicographique ; une
 * étiquette extraite devient définitive si aucune étiquette définitive du même point ne la domine. Les durées étant
 * strictement positives, un circuit ne produit jamais d'étiquette non dominée : l'algorithme termine.
 * Complexité exponentielle dans le pire cas (nombre de chemins non dominés), très faible en pratique sur un
 * domaine skiable car la difficulté ne prend que 5 valeurs.</p>
 * <p>Source : E. Q. V. Martins, « On a multicriteria shortest path problem », EJOR 16(2), 1984.</p>
 */
public class CalculateurMulticritere {
    private final GrapheDomaine graphe;
    private final TableVitesses vitesses;
    private final NiveauUsager niveau;
    private final LocalDateTime heureEtat;

    /** Étiquette : valeur des critères d'un chemin de s jusqu'au point, et étiquette précédente. */
    private record Etiquette(int point, double duree, int difficulte, int remontees, Liaison liaison,
                             Etiquette prec, long ordre) {
        boolean domineOuEgale(Etiquette o) {
            return duree <= o.duree + 1e-9 && difficulte <= o.difficulte && remontees <= o.remontees;
        }
    }

    public CalculateurMulticritere(GrapheDomaine graphe, TableVitesses vitesses, NiveauUsager niveau,
                                   LocalDateTime heureEtat) {
        this.graphe = graphe;
        this.vitesses = vitesses;
        this.niveau = niveau;
        this.heureEtat = heureEtat;
    }

    /** @return 0 pour une remontée, 1 (verte) à 4 (noire) pour un tronçon */
    public static int difficulte(Liaison l) {
        return l instanceof TronconDePiste t ? t.getPiste().getNiveau().ordinal() + 1 : 0;
    }

    /**
     * Front de Pareto des itinéraires de s à t.
     *
     * @param filtre liaisons utilisables (on peut y laisser des pistes au-dessus du profil : la difficulté devient
     *               alors un critère au lieu d'une contrainte)
     * @return les itinéraires non dominés, par durée croissante (liste vide si t est inaccessible)
     */
    public List<Itineraire> paretoOptimaux(Point s, Point t, Predicate<Liaison> filtre) {
        int n = graphe.nbPoints();
        List<List<Etiquette>> definitives = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            definitives.add(new ArrayList<>());
        }
        PriorityQueue<Etiquette> file = new PriorityQueue<>(Comparator.comparingDouble(Etiquette::duree)
                .thenComparingInt(Etiquette::difficulte).thenComparingInt(Etiquette::remontees)
                .thenComparingLong(Etiquette::ordre));
        long ordre = 0;
        file.add(new Etiquette(s.getIndice(), 0, 0, 0, null, null, ordre++));
        while (!file.isEmpty()) {
            Etiquette e = file.poll();
            if (domine(definitives.get(e.point()), e)) {
                continue;
            }
            definitives.get(e.point()).add(e);
            if (e.point() == t.getIndice()) {
                continue;
            }
            for (Liaison a : graphe.sortantes(e.point())) {
                if (!filtre.test(a)) {
                    continue;
                }
                Etiquette f = new Etiquette(a.getExtremite().getIndice(), e.duree() + vitesses.duree(a, niveau),
                        Math.max(e.difficulte(), difficulte(a)), e.remontees() + (a.estRemontee() ? 1 : 0),
                        a, e, ordre++);
                if (!domine(definitives.get(f.point()), f)) {
                    file.add(f);
                }
            }
        }
        List<Itineraire> res = new ArrayList<>();
        if (s == t) {
            return res;
        }
        for (Etiquette e : definitives.get(t.getIndice())) {
            List<Liaison> l = new ArrayList<>();
            for (Etiquette x = e; x.liaison() != null; x = x.prec()) {
                l.add(x.liaison());
            }
            Collections.reverse(l);
            res.add(new Itineraire(l, l.stream().map(x -> vitesses.duree(x, niveau)).toList(), heureEtat));
        }
        return res;
    }

    private static boolean domine(List<Etiquette> definitives, Etiquette e) {
        for (Etiquette d : definitives) {
            if (d.domineOuEgale(e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pondération réglable : l'usager dit combien de minutes il accepte de perdre pour éviter un niveau de
     * difficulté. Le meilleur compromis minimise durée + minutesParNiveau × difficulté (puis la durée).
     *
     * @return l'itinéraire choisi dans le front, ou null si le front est vide
     */
    public static Itineraire meilleurCompromis(List<Itineraire> front, double minutesParNiveau) {
        Itineraire best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Itineraire it : front) {
            Niveau nm = it.niveauMax();
            double score = it.dureeTotale() + minutesParNiveau * (nm == null ? 0 : nm.ordinal() + 1);
            if (score < bestScore - 1e-9) {
                bestScore = score;
                best = it;
            }
        }
        return best;
    }
}
