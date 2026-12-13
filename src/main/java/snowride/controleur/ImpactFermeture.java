package snowride.controleur;

import snowride.modele.AnalyseCapacite;
import snowride.modele.Point;
import snowride.modele.SimulationFermeture;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Analyse affichée avant de confirmer une fermeture (EF-28, E23, E24), ou résultat d'une simulation (EF-27) :
 * accessibilité avant/après et, en plus, débit maximal avant/après (nouveau besoin du 25/11).
 *
 * @param simulation    accessibilité avant et après, tous niveaux
 * @param capaciteAvant capacité dans l'état actuel
 * @param capaciteApres capacité après les fermetures
 */
public record ImpactFermeture(SimulationFermeture simulation, AnalyseCapacite capaciteAvant,
                              AnalyseCapacite capaciteApres) {

    /** @return vrai si des points perdent leur retour vers le front de neige : confirmation explicite (E23) */
    public boolean alerte() {
        return !simulation.perdentRetour().isEmpty();
    }

    /** @return pour chaque point dont le débit baisse : {avant, après} en personnes/heure */
    public Map<Point, long[]> pertesDeDebit() {
        Map<Point, long[]> res = new LinkedHashMap<>();
        capaciteAvant.getFlotParPoint().forEach((p, avant) -> {
            long apres = capaciteApres.getFlotParPoint().get(p);
            if (apres < avant) {
                res.put(p, new long[]{avant, apres});
            }
        });
        return res;
    }
}
