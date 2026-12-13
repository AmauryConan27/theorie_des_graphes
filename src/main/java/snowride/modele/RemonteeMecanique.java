package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Remontée mécanique : un trajet de montée et, si la descente est autorisée, un trajet de descente (H15).
 * L'attente estimée fait partie de l'état (H04) ; les débits servent à la capacité (livrable 3, 6.2).
 */
public class RemonteeMecanique extends ElementExploitable {
    private final TypeRemontee type;
    private final Point gareAval;
    private final Point gareAmont;
    private final int longueur;
    private final double dureeMontee;
    private final int debitMontee;
    private final int debitDescente;
    private final boolean descenteAutorisee;
    private int attenteEstimee;
    private final List<TrajetRemontee> trajets = new ArrayList<>(2);

    /**
     * @param identifiant       identifiant unique
     * @param nom               nom affiché
     * @param type              type de remontée
     * @param gareAval          gare du bas
     * @param gareAmont         gare du haut
     * @param longueur          longueur en mètres
     * @param dureeMontee       durée de montée en minutes (décimale possible, ex. 4.9)
     * @param debitMontee       débit à la montée en personnes par heure
     * @param debitDescente     débit à la descente en personnes par heure (0 si inconnu)
     * @param descenteAutorisee vrai si l'on peut redescendre par cette remontée
     */
    public RemonteeMecanique(String identifiant, String nom, TypeRemontee type, Point gareAval, Point gareAmont,
                             int longueur, double dureeMontee, int debitMontee, int debitDescente,
                             boolean descenteAutorisee) {
        super(identifiant, nom);
        this.type = type;
        this.gareAval = gareAval;
        this.gareAmont = gareAmont;
        this.longueur = longueur;
        this.dureeMontee = dureeMontee;
        this.debitMontee = debitMontee;
        this.debitDescente = debitDescente;
        this.descenteAutorisee = descenteAutorisee;
        trajets.add(new TrajetRemontee(this, SensTrajet.MONTEE));
        if (descenteAutorisee) {
            trajets.add(new TrajetRemontee(this, SensTrajet.DESCENTE));
        }
    }

    public TypeRemontee getType() {
        return type;
    }

    public Point getGareAval() {
        return gareAval;
    }

    public Point getGareAmont() {
        return gareAmont;
    }

    public int getLongueur() {
        return longueur;
    }

    public double getDureeMontee() {
        return dureeMontee;
    }

    public int getDebitMontee() {
        return debitMontee;
    }

    public int getDebitDescente() {
        return debitDescente;
    }

    public boolean isDescenteAutorisee() {
        return descenteAutorisee;
    }

    /** @return l'attente estimée en minutes (0 par défaut, H07) */
    public int getAttenteEstimee() {
        return attenteEstimee;
    }

    /** @param minutes nouvelle attente estimée, positive ou nulle (EF-25) */
    public void setAttenteEstimee(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Attente négative : " + minutes);
        }
        this.attenteEstimee = minutes;
    }

    /** @return les trajets : la montée, puis la descente si elle est autorisée */
    public List<TrajetRemontee> getTrajets() {
        return Collections.unmodifiableList(trajets);
    }

    /** @return le trajet de montée */
    public TrajetRemontee montee() {
        return trajets.get(0);
    }

    @Override
    public String categorie() {
        return "remontée";
    }
}
