package snowride.modele;

import java.time.LocalDateTime;
import java.util.List;

/** Itinéraire entre deux points (P1), ou vers un service (P2), ou assoupli (P3). */
public class Itineraire extends Chemin {
    private final int nbHorsProfil;

    /** Itinéraire qui respecte le profil. */
    public Itineraire(List<Liaison> liaisons, List<Double> durees, LocalDateTime heureEtat) {
        this(liaisons, durees, heureEtat, 0);
    }

    /**
     * @param nbHorsProfil nombre de liaisons hors profil (P3, assouplissement), 0 sinon
     */
    public Itineraire(List<Liaison> liaisons, List<Double> durees, LocalDateTime heureEtat, int nbHorsProfil) {
        super(liaisons, durees, heureEtat);
        this.nbHorsProfil = nbHorsProfil;
    }

    /** @return le nombre de liaisons hors profil (0 sauf pour un itinéraire assoupli) */
    public int getNbHorsProfil() {
        return nbHorsProfil;
    }

    /** Concatène deux itinéraires (étape imposée : s → e puis e → t). */
    public Itineraire suivi(Itineraire suite) {
        List<Liaison> l = new java.util.ArrayList<>(getLiaisons());
        l.addAll(suite.getLiaisons());
        List<Double> d = new java.util.ArrayList<>(getDurees());
        d.addAll(suite.getDurees());
        return new Itineraire(l, d, getHeureEtat(), nbHorsProfil + suite.nbHorsProfil);
    }
}
