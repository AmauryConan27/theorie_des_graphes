package snowride.modele;

/** Critère optimisé par une recherche d'itinéraire (EF-12). */
public enum Critere {
    DUREE("durée"), DISTANCE("distance"), NB_REMONTEES("nombre de remontées");

    private final String libelle;

    Critere(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
