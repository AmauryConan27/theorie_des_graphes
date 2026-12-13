package snowride.modele;

/** Motifs de fermeture (EF-22, EF-23). */
public enum MotifFermeture {
    METEO("météo"), RISQUE_AVALANCHE("risque d'avalanche"), ENNEIGEMENT_INSUFFISANT("enneigement insuffisant"),
    DAMAGE("damage"), SECOURS_EN_COURS("secours en cours"), VENT("vent"), PANNE("panne"),
    MAINTENANCE("maintenance"), AUTRE("autre");

    private final String libelle;

    MotifFermeture(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }

    /** Motifs proposés pour une piste (EF-22). */
    public static MotifFermeture[] pourPiste() {
        return new MotifFermeture[]{METEO, RISQUE_AVALANCHE, ENNEIGEMENT_INSUFFISANT, DAMAGE, SECOURS_EN_COURS, AUTRE};
    }

    /** Motifs proposés pour une remontée (EF-23). */
    public static MotifFermeture[] pourRemontee() {
        return new MotifFermeture[]{VENT, PANNE, MAINTENANCE, AUTRE};
    }
}
