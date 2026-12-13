package snowride.modele;

/** Niveau déclaré par l'usager et plafond de pistes associé par défaut (livrable 1, 3.2, H13). */
public enum NiveauUsager {
    DEBUTANT("débutant", Niveau.VERTE), INTERMEDIAIRE("intermédiaire", Niveau.BLEUE),
    CONFIRME("confirmé", Niveau.ROUGE), EXPERT("expert", Niveau.NOIRE);

    private final String libelle;
    private final Niveau plafondParDefaut;

    NiveauUsager(String libelle, Niveau plafondParDefaut) {
        this.libelle = libelle;
        this.plafondParDefaut = plafondParDefaut;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }

    /** @return la piste la plus difficile autorisée par défaut */
    public Niveau plafondParDefaut() {
        return plafondParDefaut;
    }
}
