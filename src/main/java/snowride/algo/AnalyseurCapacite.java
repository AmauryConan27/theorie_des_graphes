package snowride.algo;

import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseCapacite;
import snowride.modele.Liaison;
import snowride.modele.Point;
import snowride.modele.RemonteeMecanique;
import snowride.modele.ScenarioAmelioration;
import snowride.modele.Secteur;
import snowride.modele.TrajetRemontee;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Capacité des remontées et goulots d'étranglement (nouveau besoin du 25/11, CU14 et CU15, livrable 3, section 6).
 * Flot maximal par Edmonds-Karp depuis les fronts de neige, coupe minimale (théorème flot maximal / coupe
 * minimale), criticité des remontées, simulation de stratégies. Reprend le prototype PrototypeCapacite.
 * <p>Sources : Ford et Fulkerson (1956) ; Edmonds et Karp (1972) ; Cormen et al., chapitre 26.</p>
 */
public class AnalyseurCapacite {
    private final GrapheDomaine graphe;
    private final Predicate<Liaison> filtre;

    /** Analyse sur l'état courant (liaisons ouvertes). */
    public AnalyseurCapacite(GrapheDomaine graphe) {
        this(graphe, FiltreLiaison.ouvertes());
    }

    /** @param filtre liaisons utilisables (état courant ou état de travail d'une simulation) */
    public AnalyseurCapacite(GrapheDomaine graphe, Predicate<Liaison> filtre) {
        this.graphe = graphe;
        this.filtre = filtre;
    }

    /** @return le débit maximal (personnes/heure) qui peut atteindre le point cible depuis les fronts de neige */
    public long flotMaximal(int cible) {
        return new ReseauCapacite(graphe, filtre, null).flotMaximal(List.of(cible));
    }

    /** @return les remontées goulots du point cible : coupe minimale côté source */
    public List<TrajetRemontee> goulots(int cible) {
        ReseauCapacite r = new ReseauCapacite(graphe, filtre, null);
        r.flotMaximal(List.of(cible));
        return r.coupeMinimale();
    }

    /** CU14 : analyse de la situation actuelle. */
    public AnalyseCapacite analyser() {
        return simuler(null);
    }

    /**
     * CU15 : analyse complète pour un scénario (null = situation actuelle), sans modifier l'état réel.
     * Pour chaque point hors fronts de neige : flot maximal et coupe minimale ; pour chaque secteur : flot vers
     * l'ensemble de ses points ; criticité : nombre de points dont la remontée fait partie de la coupe.
     */
    public AnalyseCapacite simuler(ScenarioAmelioration scenario) {
        Map<Point, Long> flots = new LinkedHashMap<>();
        Map<Point, List<TrajetRemontee>> goulots = new LinkedHashMap<>();
        Map<RemonteeMecanique, Integer> criticite = new LinkedHashMap<>();
        for (RemonteeMecanique r : graphe.getDomaine().getRemontees()) {
            criticite.put(r, 0);
        }
        for (int i = 0; i < graphe.nbPoints(); i++) {
            Point p = graphe.point(i);
            if (p.estFrontDeNeige()) {
                continue;
            }
            ReseauCapacite reseau = new ReseauCapacite(graphe, filtre, scenario);
            long f = reseau.flotMaximal(List.of(i));
            List<TrajetRemontee> coupe = f >= ReseauCapacite.INFINI ? List.of() : reseau.coupeMinimale();
            flots.put(p, f >= ReseauCapacite.INFINI ? AnalyseCapacite.ILLIMITE : f);
            goulots.put(p, coupe);
            for (TrajetRemontee t : coupe) {
                criticite.merge(t.getRemontee(), 1, Integer::sum);
            }
        }
        Map<Secteur, Long> parSecteur = new LinkedHashMap<>();
        for (Secteur s : graphe.getDomaine().getSecteurs()) {
            List<Integer> pts = graphe.getDomaine().pointsDuSecteur(s).stream().map(Point::getIndice).toList();
            long f = new ReseauCapacite(graphe, filtre, scenario).flotMaximal(pts);
            parSecteur.put(s, f >= ReseauCapacite.INFINI ? AnalyseCapacite.ILLIMITE : f);
        }
        return new AnalyseCapacite(LocalDateTime.now(), scenario, flots, goulots, parSecteur, criticite);
    }
}
