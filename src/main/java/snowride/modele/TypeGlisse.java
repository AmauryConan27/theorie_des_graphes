package snowride.modele;

/** Type de glisse de l'usager (H14). */
public enum TypeGlisse {
    SKI("ski"), SNOWBOARD("snowboard");

    private final String libelle;

    TypeGlisse(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
