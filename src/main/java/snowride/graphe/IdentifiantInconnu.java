package snowride.graphe;

/** Exception dédiée : identifiant de point absent du graphe (U-03). */
public class IdentifiantInconnu extends RuntimeException {
    public IdentifiantInconnu(String id) {
        super("Point inconnu : " + id);
    }
}
