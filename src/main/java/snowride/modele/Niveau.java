package snowride.modele;

/** Niveau (couleur) d'une piste, du plus facile au plus difficile (livrable 2, 4.4). */
public enum Niveau {
    VERTE("verte"), BLEUE("bleue"), ROUGE("rouge"), NOIRE("noire");

    private final String libelle;

    Niveau(String libelle) {
        this.libelle = libelle;
    }

    /** @return le niveau écrit en toutes lettres (ENF-07) */
    public String libelle() {
        return libelle;
    }
}
