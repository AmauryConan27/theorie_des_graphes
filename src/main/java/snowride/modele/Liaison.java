package snowride.modele;

/**
 * Arc du multigraphe : tronçon de piste ou trajet de remontée. Une liaison s'identifie par son identifiant,
 * pas par son couple (origine, extrémité) (livrable 2, 1.3).
 */
public abstract class Liaison {
    private final String identifiant;
    private final Point origine;
    private final Point extremite;
    private final int longueur;

    protected Liaison(String identifiant, Point origine, Point extremite, int longueur) {
        this.identifiant = identifiant;
        this.origine = origine;
        this.extremite = extremite;
        this.longueur = longueur;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public Point getOrigine() {
        return origine;
    }

    public Point getExtremite() {
        return extremite;
    }

    /** @return la longueur en mètres */
    public int getLongueur() {
        return longueur;
    }

    /** @return l'élément exploité auquel appartient la liaison */
    public abstract ElementExploitable getElement();

    /** Attribut dérivé /ouverte : une liaison est ouverte si son élément l'est (livrable 2). */
    public boolean isOuverte() {
        return getElement().isOuvert();
    }

    /** @return vrai pour un trajet de remontée (montée ou descente) */
    public abstract boolean estRemontee();

    /** @return le dénivelé descendu en mètres (0 pour une remontée, jamais négatif) */
    public int denivele() {
        return estRemontee() ? 0 : Math.max(0, origine.getAltitude() - extremite.getAltitude());
    }

    @Override
    public String toString() {
        return getElement().getNom() + " (" + origine.getIdentifiant() + " -> " + extremite.getIdentifiant() + ")";
    }
}
