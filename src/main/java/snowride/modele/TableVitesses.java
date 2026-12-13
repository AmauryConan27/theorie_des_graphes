package snowride.modele;

import java.util.EnumMap;
import java.util.Map;

/**
 * Vitesses moyennes de descente en km/h, par niveau d'usager et niveau de piste (H03, fichier vitesses.txt).
 * Calcule aussi la durée d'une liaison pour un usager (U-09, U-10).
 */
public class TableVitesses {
    private final Map<NiveauUsager, Map<Niveau, Double>> vitesses = new EnumMap<>(NiveauUsager.class);

    /** Enregistre une vitesse (strictement positive). */
    public void definir(NiveauUsager usager, Niveau piste, double kmh) {
        vitesses.computeIfAbsent(usager, u -> new EnumMap<>(Niveau.class)).put(piste, kmh);
    }

    /** @return la vitesse en km/h, ou 0 si la combinaison est absente */
    public double vitesse(NiveauUsager usager, Niveau piste) {
        Map<Niveau, Double> m = vitesses.get(usager);
        return m == null ? 0 : m.getOrDefault(piste, 0.0);
    }

    /** @return vrai si les 16 combinaisons sont présentes */
    public boolean complete() {
        for (NiveauUsager u : NiveauUsager.values()) {
            for (Niveau n : Niveau.values()) {
                if (vitesse(u, n) <= 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Durée d'une liaison en minutes pour un usager.
     * Tronçon : longueur ÷ vitesse (H03). Trajet de remontée, dans les deux sens : durée de montée + attente (H04).
     *
     * @param l      liaison
     * @param usager niveau de l'usager
     * @return la durée en minutes
     */
    public double duree(Liaison l, NiveauUsager usager) {
        if (l instanceof TronconDePiste t) {
            double v = vitesse(usager, t.getPiste().getNiveau());
            if (v <= 0) {
                throw new IllegalStateException("Vitesse manquante : " + usager + " / " + t.getPiste().getNiveau());
            }
            return l.getLongueur() / 1000.0 / v * 60.0;
        }
        RemonteeMecanique r = ((TrajetRemontee) l).getRemontee();
        return r.getDureeMontee() + r.getAttenteEstimee();
    }
}
