package snowride.modele;

/** Statut d'un secteur dans une analyse d'accessibilité (H11). */
public enum StatutAcces {
    ACCESSIBLE("accessible"), PARTIELLEMENT_ACCESSIBLE("partiellement accessible"), INACCESSIBLE("inaccessible");

    private final String libelle;

    StatutAcces(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
