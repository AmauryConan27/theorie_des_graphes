package snowride.modele;

/**
 * Sommet du graphe : gare, départ ou arrivée de piste, croisement, front de neige (H01).
 * L'indice (0 à n−1) est attribué au chargement, dans l'ordre du fichier (livrable 3, section 1).
 */
public class Point {
    private final String identifiant;
    private final String nom;
    private final int altitude;
    private final Secteur secteur;
    private final boolean estFrontDeNeige;
    private final int indice;

    /**
     * @param identifiant     identifiant unique
     * @param nom             nom affiché
     * @param altitude        altitude en mètres
     * @param secteur         secteur du point
     * @param estFrontDeNeige vrai pour un front de neige
     * @param indice          indice du sommet, de 0 à n−1
     */
    public Point(String identifiant, String nom, int altitude, Secteur secteur, boolean estFrontDeNeige, int indice) {
        this.identifiant = identifiant;
        this.nom = nom;
        this.altitude = altitude;
        this.secteur = secteur;
        this.estFrontDeNeige = estFrontDeNeige;
        this.indice = indice;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getNom() {
        return nom;
    }

    public int getAltitude() {
        return altitude;
    }

    public Secteur getSecteur() {
        return secteur;
    }

    public boolean estFrontDeNeige() {
        return estFrontDeNeige;
    }

    public int getIndice() {
        return indice;
    }

    @Override
    public String toString() {
        return nom;
    }
}
