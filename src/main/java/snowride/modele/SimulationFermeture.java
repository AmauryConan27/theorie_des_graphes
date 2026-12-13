package snowride.modele;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Simulation de fermeture (P6, CU12) : compare deux analyses d'accessibilité, avant et après les fermetures
 * envisagées, sans modifier l'état réel. Une fermeture ne peut que réduire l'accessibilité (monotonie) :
 * le résultat est une différence d'ensembles.
 */
public class SimulationFermeture {
    private final LocalDateTime heure;
    private final List<ElementExploitable> fermetures;
    private final AnalyseAccessibilite avant;
    private final AnalyseAccessibilite apres;

    public SimulationFermeture(LocalDateTime heure, List<ElementExploitable> fermetures,
                               AnalyseAccessibilite avant, AnalyseAccessibilite apres) {
        this.heure = heure;
        this.fermetures = List.copyOf(fermetures);
        this.avant = avant;
        this.apres = apres;
    }

    public LocalDateTime getHeure() {
        return heure;
    }

    public List<ElementExploitable> getFermetures() {
        return fermetures;
    }

    public AnalyseAccessibilite getAvant() {
        return avant;
    }

    public AnalyseAccessibilite getApres() {
        return apres;
    }

    /** @return les points accessibles avant et inaccessibles après */
    public List<Point> devenusInaccessibles() {
        List<Point> l = new ArrayList<>(apres.pointsInaccessibles());
        l.removeAll(avant.pointsInaccessibles());
        return l;
    }

    /** @return les points qui avaient un retour et le perdent (alerte EF-28, E23) */
    public List<Point> perdentRetour() {
        List<Point> l = new ArrayList<>(apres.pointsSansRetour());
        l.removeAll(avant.pointsSansRetour());
        return l;
    }

    /** @return les secteurs qui deviennent inaccessibles (E24) */
    public List<Secteur> secteursCoupes() {
        List<Secteur> l = new ArrayList<>();
        for (ResultatSecteur r : apres.getSecteurs()) {
            if (r.getStatut() == StatutAcces.INACCESSIBLE
                    && avant.statut(r.getSecteur()) != StatutAcces.INACCESSIBLE) {
                l.add(r.getSecteur());
            }
        }
        return l;
    }

    /** @return vrai si les fermetures ne changent rien à l'accessibilité (CU12, 5a) */
    public boolean sansEffet() {
        return devenusInaccessibles().isEmpty() && perdentRetour().isEmpty() && secteursCoupes().isEmpty();
    }
}
