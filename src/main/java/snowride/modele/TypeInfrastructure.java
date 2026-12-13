package snowride.modele;

/** Type d'une infrastructure ou d'un service rattaché à un point. */
public enum TypeInfrastructure {
    SALLE_HORS_SAC("salle hors-sac"), SANITAIRES("sanitaires"), RESTAURANT("restaurant"),
    POSTE_SECOURS("poste de secours"), POINT_INFORMATION("point information");

    private final String libelle;

    TypeInfrastructure(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
