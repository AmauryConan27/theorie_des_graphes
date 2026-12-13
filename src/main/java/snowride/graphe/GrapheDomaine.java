package snowride.graphe;

import snowride.modele.DomaineSkiable;
import snowride.modele.Liaison;
import snowride.modele.Point;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Multigraphe orienté valué du domaine (livrable 2), stocké en listes d'adjacence sortantes et entrantes
 * (livrable 3, section 1). Construit une fois au chargement ; les fermetures et le profil ne le modifient
 * jamais : ils passent par un filtre {@link FiltreLiaison}. Les points sont indexés de 0 à n−1.
 */
public class GrapheDomaine {
    private final DomaineSkiable domaine;
    private final Point[] points;
    private final List<Liaison>[] sortantes;
    private final List<Liaison>[] entrantes;
    private final Map<String, Integer> indices = new HashMap<>();
    private final List<Liaison> liaisons;

    /**
     * Construit les listes d'adjacence en O(n + m).
     *
     * @param domaine domaine chargé
     */
    @SuppressWarnings("unchecked")
    public GrapheDomaine(DomaineSkiable domaine) {
        this.domaine = domaine;
        List<Point> pts = domaine.getPoints();
        int n = pts.size();
        points = new Point[n];
        sortantes = new List[n];
        entrantes = new List[n];
        for (Point p : pts) {
            points[p.getIndice()] = p;
            indices.put(p.getIdentifiant(), p.getIndice());
        }
        for (int i = 0; i < n; i++) {
            sortantes[i] = new ArrayList<>();
            entrantes[i] = new ArrayList<>();
        }
        liaisons = domaine.liaisons();
        for (Liaison l : liaisons) {
            sortantes[l.getOrigine().getIndice()].add(l);
            entrantes[l.getExtremite().getIndice()].add(l);
        }
    }

    public DomaineSkiable getDomaine() {
        return domaine;
    }

    /** @return le nombre de points n */
    public int nbPoints() {
        return points.length;
    }

    /** @return le nombre de liaisons m */
    public int nbLiaisons() {
        return liaisons.size();
    }

    /** @return toutes les liaisons */
    public List<Liaison> liaisons() {
        return Collections.unmodifiableList(liaisons);
    }

    /**
     * Traduit un identifiant en indice, une fois avant le calcul (livrable 3, 5.2).
     *
     * @throws IdentifiantInconnu si le point n'existe pas
     */
    public int indice(String id) {
        Integer i = indices.get(id);
        if (i == null) {
            throw new IdentifiantInconnu(id);
        }
        return i;
    }

    /** @return le point d'indice i */
    public Point point(int i) {
        return points[i];
    }

    /** @return les liaisons qui partent du point i */
    public List<Liaison> sortantes(int i) {
        return Collections.unmodifiableList(sortantes[i]);
    }

    /** @return les liaisons qui arrivent au point i (graphe transposé) */
    public List<Liaison> entrantes(int i) {
        return Collections.unmodifiableList(entrantes[i]);
    }
}
