package snowride.modele;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Domaine skiable chargé depuis un fichier (H06) : secteurs, points, éléments exploités et bornes.
 * Les collections gardent l'ordre du fichier, ce qui rend les résultats reproductibles (ENF-08).
 */
public class DomaineSkiable {
    private final String nom;
    private final Map<String, Secteur> secteurs = new LinkedHashMap<>();
    private final Map<String, Point> points = new LinkedHashMap<>();
    private final Map<String, Piste> pistes = new LinkedHashMap<>();
    private final Map<String, RemonteeMecanique> remontees = new LinkedHashMap<>();
    private final Map<String, Infrastructure> infrastructures = new LinkedHashMap<>();
    private final Map<String, Borne> bornes = new LinkedHashMap<>();

    public DomaineSkiable(String nom) {
        this.nom = nom;
    }

    public String getNom() {
        return nom;
    }

    public void ajouter(Secteur s) {
        secteurs.put(s.getIdentifiant(), s);
    }

    public void ajouter(Point p) {
        points.put(p.getIdentifiant(), p);
    }

    public void ajouter(Piste p) {
        pistes.put(p.getIdentifiant(), p);
    }

    public void ajouter(RemonteeMecanique r) {
        remontees.put(r.getIdentifiant(), r);
    }

    public void ajouter(Infrastructure i) {
        infrastructures.put(i.getIdentifiant(), i);
    }

    public void ajouter(Borne b) {
        bornes.put(b.getIdentifiant(), b);
    }

    public Collection<Secteur> getSecteurs() {
        return Collections.unmodifiableCollection(secteurs.values());
    }

    /** @return les points, dans l'ordre de leurs indices */
    public List<Point> getPoints() {
        return List.copyOf(points.values());
    }

    public Collection<Piste> getPistes() {
        return Collections.unmodifiableCollection(pistes.values());
    }

    public Collection<RemonteeMecanique> getRemontees() {
        return Collections.unmodifiableCollection(remontees.values());
    }

    public Collection<Infrastructure> getInfrastructures() {
        return Collections.unmodifiableCollection(infrastructures.values());
    }

    public Collection<Borne> getBornes() {
        return Collections.unmodifiableCollection(bornes.values());
    }

    public Secteur secteur(String id) {
        return secteurs.get(id);
    }

    public Point point(String id) {
        return points.get(id);
    }

    public Piste piste(String id) {
        return pistes.get(id);
    }

    public RemonteeMecanique remontee(String id) {
        return remontees.get(id);
    }

    public Infrastructure infrastructure(String id) {
        return infrastructures.get(id);
    }

    public Borne borne(String id) {
        return bornes.get(id);
    }

    /** @return l'élément exploitable (piste, remontée ou infrastructure) de cet identifiant, ou null */
    public ElementExploitable element(String id) {
        if (pistes.containsKey(id)) {
            return pistes.get(id);
        }
        if (remontees.containsKey(id)) {
            return remontees.get(id);
        }
        return infrastructures.get(id);
    }

    /** @return tous les éléments exploitables : pistes, puis remontées, puis infrastructures */
    public List<ElementExploitable> elements() {
        List<ElementExploitable> l = new ArrayList<>(pistes.values());
        l.addAll(remontees.values());
        l.addAll(infrastructures.values());
        return l;
    }

    /** @return toutes les liaisons : tronçons des pistes puis trajets des remontées, dans l'ordre du fichier */
    public List<Liaison> liaisons() {
        List<Liaison> l = new ArrayList<>();
        for (Piste p : pistes.values()) {
            l.addAll(p.getTroncons());
        }
        for (RemonteeMecanique r : remontees.values()) {
            l.addAll(r.getTrajets());
        }
        return l;
    }

    /** @return les fronts de neige */
    public List<Point> frontsDeNeige() {
        return points.values().stream().filter(Point::estFrontDeNeige).toList();
    }

    /** @return les points d'un secteur */
    public List<Point> pointsDuSecteur(Secteur s) {
        return points.values().stream().filter(p -> p.getSecteur() == s).toList();
    }
}
