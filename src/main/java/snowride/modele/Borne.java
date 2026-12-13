package snowride.modele;

/** Borne interactive installée en un point, qui sert de départ par défaut (H25). */
public class Borne {
    private final String identifiant;
    private final Point point;

    public Borne(String identifiant, Point point) {
        this.identifiant = identifiant;
        this.point = point;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public Point getPoint() {
        return point;
    }

    @Override
    public String toString() {
        return identifiant + " " + point.getNom();
    }
}
