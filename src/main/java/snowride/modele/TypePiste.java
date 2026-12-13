package snowride.modele;

/** Type d'une piste : caractéristique fixe, utilisable comme contrainte (H10). */
public enum TypePiste {
    DAMEE("damée"), BOSSES("bosses"), SNOWPARK("snowpark"), LIAISON("liaison");

    private final String libelle;

    TypePiste(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
