package snowride.modele;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Suite ordonnée de liaisons (livrable 2, vue 2), avec la durée de chaque étape pour le profil utilisé
 * et l'heure de l'état du domaine sur lequel le calcul a été fait (H19).
 */
public abstract class Chemin {
    private final List<Liaison> liaisons;
    private final List<Double> durees;
    private final LocalDateTime heureEtat;

    /**
     * @param liaisons  liaisons dans l'ordre du trajet
     * @param durees    durée de chaque liaison en minutes (même taille)
     * @param heureEtat heure de l'état utilisé
     */
    protected Chemin(List<Liaison> liaisons, List<Double> durees, LocalDateTime heureEtat) {
        if (liaisons.size() != durees.size()) {
            throw new IllegalArgumentException("Une durée par liaison est attendue");
        }
        this.liaisons = List.copyOf(liaisons);
        this.durees = List.copyOf(durees);
        this.heureEtat = heureEtat;
    }

    public List<Liaison> getLiaisons() {
        return liaisons;
    }

    /** @return la durée de chaque étape, en minutes */
    public List<Double> getDurees() {
        return durees;
    }

    public LocalDateTime getHeureEtat() {
        return heureEtat;
    }

    /** @return la durée totale en minutes */
    public double dureeTotale() {
        return durees.stream().mapToDouble(Double::doubleValue).sum();
    }

    /** @return la distance totale en mètres (pistes et remontées) */
    public int distance() {
        return liaisons.stream().mapToInt(Liaison::getLongueur).sum();
    }

    /** @return la distance skiée en mètres (tronçons de piste seulement) */
    public int distanceSkiee() {
        return liaisons.stream().filter(l -> !l.estRemontee()).mapToInt(Liaison::getLongueur).sum();
    }

    /** @return le nombre de trajets de remontée empruntés */
    public int nbRemontees() {
        return (int) liaisons.stream().filter(Liaison::estRemontee).count();
    }

    /** @return le nombre de descentes : suites de tronçons séparées par une remontée (livrable 2, section 6) */
    public int nbDescentes() {
        int n = 0;
        boolean enDescente = false;
        for (Liaison l : liaisons) {
            if (l.estRemontee()) {
                enDescente = false;
            } else if (!enDescente) {
                enDescente = true;
                n++;
            }
        }
        return n;
    }

    /** @return le dénivelé descendu en mètres */
    public int deniveleDescendu() {
        return liaisons.stream().mapToInt(Liaison::denivele).sum();
    }

    /** Attribut dérivé /niveauMax : la piste la plus difficile empruntée, ou null s'il n'y en a pas. */
    public Niveau niveauMax() {
        Niveau max = null;
        for (Liaison l : liaisons) {
            if (l instanceof TronconDePiste t && (max == null || t.getPiste().getNiveau().compareTo(max) > 0)) {
                max = t.getPiste().getNiveau();
            }
        }
        return max;
    }

    /** @return le point de départ, ou null si le chemin est vide */
    public Point depart() {
        return liaisons.isEmpty() ? null : liaisons.get(0).getOrigine();
    }

    /** @return le point d'arrivée, ou null si le chemin est vide */
    public Point arrivee() {
        return liaisons.isEmpty() ? null : liaisons.get(liaisons.size() - 1).getExtremite();
    }

    /**
     * Regroupe les tronçons consécutifs d'une même piste en une étape, pour l'affichage (EF-14).
     *
     * @return les étapes : liste de liaisons consécutives du même élément
     */
    public List<List<Liaison>> etapes() {
        List<List<Liaison>> res = new ArrayList<>();
        List<Liaison> cur = null;
        for (Liaison l : liaisons) {
            if (cur != null && !l.estRemontee() && !cur.get(0).estRemontee()
                    && cur.get(0).getElement() == l.getElement()) {
                cur.add(l);
            } else {
                cur = new ArrayList<>();
                cur.add(l);
                res.add(cur);
            }
        }
        return Collections.unmodifiableList(res);
    }
}
