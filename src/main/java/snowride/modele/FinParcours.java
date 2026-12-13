package snowride.modele;

/** Fin d'un parcours de glisse (EF-19). */
public enum FinParcours {
    RETOUR_DEPART("retour au départ"), POINT_IMPOSE("point imposé"), LIBRE("libre");

    private final String libelle;

    FinParcours(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
