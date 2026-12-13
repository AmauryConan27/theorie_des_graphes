package snowride.modele;

/** Résultat d'une analyse d'accessibilité pour un point (livrable 2, vue 3). */
public class ResultatPoint {
    private final Point point;
    private final boolean accessible;
    private final boolean retourPossible;

    public ResultatPoint(Point point, boolean accessible, boolean retourPossible) {
        this.point = point;
        this.accessible = accessible;
        this.retourPossible = retourPossible;
    }

    public Point getPoint() {
        return point;
    }

    /** @return vrai si le point est atteint depuis la référence */
    public boolean isAccessible() {
        return accessible;
    }

    /** @return vrai si l'on peut revenir du point vers la référence */
    public boolean isRetourPossible() {
        return retourPossible;
    }
}
