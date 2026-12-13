package snowride.modele;

/** Recherche d'un parcours de glisse (CU04, H18). */
public class RechercheParcours extends Recherche {
    private final int dureeMax;
    private ObjectifParcours objectif = ObjectifParcours.NB_DESCENTES;
    private FinParcours fin = FinParcours.RETOUR_DEPART;
    private Point arrivee;
    private boolean pistesVariees;

    /** @param dureeMax durée disponible en minutes */
    public RechercheParcours(Point depart, int dureeMax, Profil profil) {
        super(depart, profil);
        this.dureeMax = dureeMax;
    }

    public int getDureeMax() {
        return dureeMax;
    }

    public ObjectifParcours getObjectif() {
        return objectif;
    }

    public void setObjectif(ObjectifParcours objectif) {
        this.objectif = objectif;
    }

    public FinParcours getFin() {
        return fin;
    }

    public void setFin(FinParcours fin) {
        this.fin = fin;
    }

    /** @return le point d'arrivée imposé (fin POINT_IMPOSE), sinon null */
    public Point getArrivee() {
        return arrivee;
    }

    public void setArrivee(Point arrivee) {
        this.arrivee = arrivee;
    }

    public boolean isPistesVariees() {
        return pistesVariees;
    }

    public void setPistesVariees(boolean pistesVariees) {
        this.pistesVariees = pistesVariees;
    }
}
