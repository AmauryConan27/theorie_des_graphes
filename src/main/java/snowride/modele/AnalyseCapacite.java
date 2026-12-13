package snowride.modele;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Résultat d'une analyse de capacité (CU14) : flot maximal depuis les fronts de neige vers chaque point et chaque
 * secteur, goulots (coupe minimale) et criticité des remontées. Le scénario est null pour la situation actuelle.
 */
public class AnalyseCapacite {
    /** Valeur affichée « illimité » : point atteint sans remontée (front de neige). */
    public static final long ILLIMITE = Long.MAX_VALUE / 4;

    private final LocalDateTime heure;
    private final ScenarioAmelioration scenario;
    private final Map<Point, Long> flotParPoint;
    private final Map<Point, List<TrajetRemontee>> goulotsParPoint;
    private final Map<Secteur, Long> flotParSecteur;
    private final Map<RemonteeMecanique, Integer> criticite;

    public AnalyseCapacite(LocalDateTime heure, ScenarioAmelioration scenario, Map<Point, Long> flotParPoint,
                           Map<Point, List<TrajetRemontee>> goulotsParPoint, Map<Secteur, Long> flotParSecteur,
                           Map<RemonteeMecanique, Integer> criticite) {
        this.heure = heure;
        this.scenario = scenario;
        this.flotParPoint = Collections.unmodifiableMap(flotParPoint);
        this.goulotsParPoint = Collections.unmodifiableMap(goulotsParPoint);
        this.flotParSecteur = Collections.unmodifiableMap(flotParSecteur);
        this.criticite = Collections.unmodifiableMap(criticite);
    }

    public LocalDateTime getHeure() {
        return heure;
    }

    /** @return le scénario simulé, ou null pour la situation actuelle */
    public ScenarioAmelioration getScenario() {
        return scenario;
    }

    /** @return le flot maximal (personnes/heure) vers chaque point hors fronts de neige */
    public Map<Point, Long> getFlotParPoint() {
        return flotParPoint;
    }

    /** @return les trajets de remontée de la coupe minimale, pour chaque point */
    public Map<Point, List<TrajetRemontee>> getGoulotsParPoint() {
        return goulotsParPoint;
    }

    public Map<Secteur, Long> getFlotParSecteur() {
        return flotParSecteur;
    }

    /** @return pour chaque remontée, le nombre de points dont elle fait partie de la coupe minimale */
    public Map<RemonteeMecanique, Integer> getCriticite() {
        return criticite;
    }
}
