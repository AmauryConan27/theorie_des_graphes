package snowride.modele;

import java.time.LocalDateTime;
import java.util.List;

/** Parcours de glisse (P4) : chemin pas forcément élémentaire, avec son gain selon l'objectif. */
public class Parcours extends Chemin {
    private final double gain;
    private final ObjectifParcours objectif;
    private final int dureeArrondie;

    /**
     * @param gain          valeur de l'objectif atteinte
     * @param objectif      objectif maximisé
     * @param dureeArrondie durée du parcours en minutes, chaque liaison arrondie à la minute supérieure
     */
    public Parcours(List<Liaison> liaisons, List<Double> durees, LocalDateTime heureEtat,
                    double gain, ObjectifParcours objectif, int dureeArrondie) {
        super(liaisons, durees, heureEtat);
        this.gain = gain;
        this.objectif = objectif;
        this.dureeArrondie = dureeArrondie;
    }

    public double getGain() {
        return gain;
    }

    public ObjectifParcours getObjectif() {
        return objectif;
    }

    /** @return la durée prévue en minutes entières (livrable 3, 2.3 : durées arrondies à la minute supérieure) */
    public int getDureeArrondie() {
        return dureeArrondie;
    }
}
