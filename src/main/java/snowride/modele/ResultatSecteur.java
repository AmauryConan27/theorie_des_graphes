package snowride.modele;

/** Statut d'un secteur dans une analyse d'accessibilité (H11). */
public class ResultatSecteur {
    private final Secteur secteur;
    private final StatutAcces statut;

    public ResultatSecteur(Secteur secteur, StatutAcces statut) {
        this.secteur = secteur;
        this.statut = statut;
    }

    public Secteur getSecteur() {
        return secteur;
    }

    public StatutAcces getStatut() {
        return statut;
    }
}
