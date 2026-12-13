package snowride.modele;

/** Recherche d'un itinéraire vers un point, avec une étape éventuelle (CU03). */
public class RechercheItineraire extends Recherche {
    private final Point arrivee;
    private Critere critere = Critere.DUREE;
    private Point etape;
    private ElementExploitable elementArrivee;
    private ElementExploitable elementEtape;

    public RechercheItineraire(Point depart, Point arrivee, Profil profil) {
        super(depart, profil);
        this.arrivee = arrivee;
    }

    public Point getArrivee() {
        return arrivee;
    }

    public Critere getCritere() {
        return critere;
    }

    public void setCritere(Critere critere) {
        this.critere = critere;
    }

    /** @return le point de passage obligatoire, ou null */
    public Point getEtape() {
        return etape;
    }

    public void setEtape(Point etape) {
        this.etape = etape;
    }

    /** @return l'élément par lequel l'usager a désigné l'arrivée (piste, remontée, service), ou null (EF-11) */
    public ElementExploitable getElementArrivee() {
        return elementArrivee;
    }

    public void setElementArrivee(ElementExploitable e) {
        this.elementArrivee = e;
    }

    /**
     * @return l'élément désigné comme étape, ou null. Une piste en étape doit être descendue de son départ à
     * son arrivée ; ce choix permet aussi de détecter les conflits de E14.
     */
    public ElementExploitable getElementEtape() {
        return elementEtape;
    }

    public void setElementEtape(ElementExploitable e) {
        this.elementEtape = e;
    }
}
