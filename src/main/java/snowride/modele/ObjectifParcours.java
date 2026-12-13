package snowride.modele;

/** Objectif maximisé par un parcours de glisse (EF-18, H18). */
public enum ObjectifParcours {
    NB_DESCENTES("nombre de descentes"), DISTANCE("distance skiée"), DENIVELE("dénivelé descendu");

    private final String libelle;

    ObjectifParcours(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
