package snowride.persistance;

import java.util.List;

/** Exception levée quand un fichier contient au moins une erreur bloquante (ENF-04) ; porte toutes les erreurs. */
public class ChargementRefuse extends Exception {
    private final List<ErreurChargement> erreurs;

    public ChargementRefuse(List<ErreurChargement> erreurs) {
        super(erreurs.isEmpty() ? "Chargement refusé" : erreurs.get(0).toString());
        this.erreurs = List.copyOf(erreurs);
    }

    /** @return toutes les erreurs et avertissements relevés */
    public List<ErreurChargement> getErreurs() {
        return erreurs;
    }
}
