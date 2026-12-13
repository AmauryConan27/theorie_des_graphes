package snowride.modele;

/** Recherche du service ouvert le plus proche d'un type donné (CU05). */
public class RechercheService extends Recherche {
    private final TypeInfrastructure type;

    public RechercheService(Point depart, TypeInfrastructure type, Profil profil) {
        super(depart, profil);
        this.type = type;
    }

    public TypeInfrastructure getType() {
        return type;
    }
}
