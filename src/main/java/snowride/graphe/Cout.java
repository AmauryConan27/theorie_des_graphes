package snowride.graphe;

import java.util.Arrays;

/**
 * Coût lexicographique comparable, utilisé par Dijkstra (livrable 3, 2.1) :
 * (critère choisi, nombre de remontées, distance) pour P1, ce qui règle le départage H21 ;
 * (liaisons hors profil, durée) pour P3. Toutes les composantes sont positives ou nulles,
 * la somme reste croissante et Dijkstra reste exact.
 */
public final class Cout implements Comparable<Cout> {
    /** Tolérance de comparaison des durées en minutes (sommes de nombres décimaux). */
    public static final double EPSILON = 1e-9;

    private final double[] c;

    private Cout(double[] c) {
        this.c = c;
    }

    /** @return le coût de composantes données, comparées dans cet ordre */
    public static Cout de(double... composantes) {
        for (double x : composantes) {
            if (x < 0 || Double.isNaN(x)) {
                throw new IllegalArgumentException("Composante négative : " + Arrays.toString(composantes));
            }
        }
        return new Cout(composantes.clone());
    }

    /** @return le coût nul à k composantes */
    public static Cout zero(int k) {
        return new Cout(new double[k]);
    }

    /** @return la somme composante par composante */
    public Cout plus(Cout autre) {
        double[] r = new double[c.length];
        for (int i = 0; i < c.length; i++) {
            r[i] = c[i] + autre.c[i];
        }
        return new Cout(r);
    }

    /** @return la composante i */
    public double get(int i) {
        return c[i];
    }

    @Override
    public int compareTo(Cout o) {
        for (int i = 0; i < Math.min(c.length, o.c.length); i++) {
            if (Math.abs(c[i] - o.c[i]) > EPSILON) {
                return c[i] < o.c[i] ? -1 : 1;
            }
        }
        return Integer.compare(c.length, o.c.length);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Cout x && compareTo(x) == 0;
    }

    @Override
    public int hashCode() {
        return c.length;
    }

    @Override
    public String toString() {
        return Arrays.toString(c);
    }
}
