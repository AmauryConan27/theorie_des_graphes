package snowride.modele;

/** Partie nommée du domaine ; les secteurs forment une partition des points (H11). */
public class Secteur {
    private final String identifiant;
    private final String nom;

    /**
     * @param identifiant identifiant unique dans le fichier
     * @param nom         nom affiché
     */
    public Secteur(String identifiant, String nom) {
        this.identifiant = identifiant;
        this.nom = nom;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getNom() {
        return nom;
    }

    @Override
    public String toString() {
        return nom;
    }
}
