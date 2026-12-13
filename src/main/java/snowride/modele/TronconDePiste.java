package snowride.modele;

/** Portion de piste entre deux points consécutifs (H02) ; arc du point haut vers le point bas. */
public class TronconDePiste extends Liaison {
    private final Piste piste;
    private final int rang;

    /**
     * @param piste     piste à laquelle appartient le tronçon
     * @param rang      rang du tronçon dans la piste (1, 2, ...)
     * @param origine   point de départ (haut)
     * @param extremite point d'arrivée (bas)
     * @param longueur  longueur en mètres
     */
    public TronconDePiste(Piste piste, int rang, Point origine, Point extremite, int longueur) {
        super(piste.getIdentifiant() + "#" + rang, origine, extremite, longueur);
        this.piste = piste;
        this.rang = rang;
    }

    public Piste getPiste() {
        return piste;
    }

    public int getRang() {
        return rang;
    }

    @Override
    public ElementExploitable getElement() {
        return piste;
    }

    @Override
    public boolean estRemontee() {
        return false;
    }
}
