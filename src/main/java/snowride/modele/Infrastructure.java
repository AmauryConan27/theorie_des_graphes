package snowride.modele;

/** Service rattaché à un point : il ne crée aucun chemin (livrable 2, 1.1). */
public class Infrastructure extends ElementExploitable {
    private final TypeInfrastructure type;
    private final Point point;

    /**
     * @param identifiant identifiant unique
     * @param nom         nom affiché
     * @param type        type de service
     * @param point       point où se trouve le service
     */
    public Infrastructure(String identifiant, String nom, TypeInfrastructure type, Point point) {
        super(identifiant, nom);
        this.type = type;
        this.point = point;
    }

    public TypeInfrastructure getType() {
        return type;
    }

    public Point getPoint() {
        return point;
    }

    @Override
    public String categorie() {
        return "infrastructure";
    }
}
