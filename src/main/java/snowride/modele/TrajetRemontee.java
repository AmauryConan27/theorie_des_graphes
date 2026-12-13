package snowride.modele;

/** Trajet d'une remontée : montée (gare aval vers gare amont) ou descente autorisée (H15). */
public class TrajetRemontee extends Liaison {
    private final RemonteeMecanique remontee;
    private final SensTrajet sens;

    /**
     * @param remontee remontée à laquelle appartient le trajet
     * @param sens     montée ou descente
     */
    public TrajetRemontee(RemonteeMecanique remontee, SensTrajet sens) {
        super(sens == SensTrajet.MONTEE ? remontee.getIdentifiant() : remontee.getIdentifiant() + "~D",
                sens == SensTrajet.MONTEE ? remontee.getGareAval() : remontee.getGareAmont(),
                sens == SensTrajet.MONTEE ? remontee.getGareAmont() : remontee.getGareAval(),
                remontee.getLongueur());
        this.remontee = remontee;
        this.sens = sens;
    }

    public RemonteeMecanique getRemontee() {
        return remontee;
    }

    public SensTrajet getSens() {
        return sens;
    }

    /** Capacité du trajet en personnes par heure (livrable 3, 6.2). */
    public int capacite() {
        return sens == SensTrajet.MONTEE ? remontee.getDebitMontee() : remontee.getDebitDescente();
    }

    @Override
    public ElementExploitable getElement() {
        return remontee;
    }

    @Override
    public boolean estRemontee() {
        return true;
    }

    @Override
    public String toString() {
        return remontee.getNom() + (sens == SensTrajet.DESCENTE ? " (descente)" : "");
    }
}
