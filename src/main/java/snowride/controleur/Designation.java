package snowride.controleur;

import snowride.modele.ElementExploitable;
import snowride.modele.Infrastructure;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.RemonteeMecanique;

/**
 * Ce que l'usager a désigné par son nom (EF-11) : un point, une piste, une remontée ou un service, et le point
 * correspondant. Une piste désigne son point de départ, une remontée sa gare aval, un service le point où il se
 * trouve.
 *
 * @param point   point du graphe utilisé par les calculs
 * @param element élément désigné, ou null si l'usager a désigné un point
 */
public record Designation(Point point, ElementExploitable element) {

    public static Designation de(Point p) {
        return new Designation(p, null);
    }

    public static Designation de(ElementExploitable e) {
        if (e instanceof Piste p) {
            return new Designation(p.depart(), p);
        }
        if (e instanceof RemonteeMecanique r) {
            return new Designation(r.getGareAval(), r);
        }
        return new Designation(((Infrastructure) e).getPoint(), e);
    }

    /** @return par exemple « Piste Mélèzes (bleue) » ou « Point La Bergerie » */
    public String libelle() {
        if (element == null) {
            return "Point " + point.getNom();
        }
        if (element instanceof Piste p) {
            return "Piste " + p.getNom() + " (" + p.getNiveau().libelle() + ")";
        }
        if (element instanceof RemonteeMecanique r) {
            return "Remontée " + r.getNom() + " (" + r.getType().libelle() + ")";
        }
        Infrastructure i = (Infrastructure) element;
        String t = i.getType().libelle();
        return Character.toUpperCase(t.charAt(0)) + t.substring(1) + " : " + i.getNom() + " (" + i.getPoint().getNom() + ")";
    }

    @Override
    public String toString() {
        return libelle();
    }
}
