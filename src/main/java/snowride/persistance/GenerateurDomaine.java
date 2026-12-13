package snowride.persistance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Générateur de grand domaine fictif pour les tests de performance P-01 à P-03 (ERRATA B4) : n points,
 * environ m tronçons, au format du livrable 3 (section 3). Graine fixe : le même appel produit toujours le même
 * fichier (ENF-08).
 * <p>Construction qui garantit que tout point est accessible depuis les fronts de neige et a un retour vers eux
 * (graphe fortement connexe, livrable 2, H11 et H12) :</p>
 * <ol>
 *   <li>les deux points les plus bas sont les fronts de neige ; les altitudes des autres sont tirées au hasard ;</li>
 *   <li>retour : chaque point qui n'est pas un front reçoit un tronçon vers un point strictement plus bas, donc
 *   toute descente finit à un front ;</li>
 *   <li>accès : on parcourt les points du plus haut au plus bas ; le plus haut est la gare amont d'une remontée
 *   partant d'un front ; chaque autre point est soit la gare amont d'une remontée, soit l'extrémité d'un tronçon
 *   venant d'un point plus haut, déjà accessible ;</li>
 *   <li>des tronçons descendants sont ajoutés au hasard jusqu'à m, puis regroupés en pistes (suites de tronçons
 *   qui s'enchaînent) ; le niveau dépend de la pente moyenne.</li>
 * </ol>
 * Les noms, altitudes, longueurs et débits sont fictifs.
 */
public final class GenerateurDomaine {
    /** Graine par défaut, utilisée pour donnees/grand_domaine.txt. */
    public static final long GRAINE = 20261207L;

    private GenerateurDomaine() {
    }

    private record Troncon(int origine, int extremite, int longueur) {
    }

    /**
     * @param nbPoints   nombre de points (au moins 10)
     * @param nbTroncons nombre de tronçons visé (au moins nbPoints)
     * @param graine     graine du générateur pseudo-aléatoire
     * @return le contenu du fichier de domaine
     */
    public static String generer(int nbPoints, int nbTroncons, long graine) {
        if (nbPoints < 10 || nbTroncons < nbPoints) {
            throw new IllegalArgumentException("au moins 10 points et autant de tronçons que de points");
        }
        Random rnd = new Random(graine);
        int n = nbPoints;
        int nbSecteurs = 5;
        int[] alt = new int[n];
        alt[0] = 1300;
        alt[1] = 1320;
        for (int i = 2; i < n; i++) {
            alt[i] = 1400 + rnd.nextInt(1500);
        }
        // indices triés par altitude décroissante
        List<Integer> parAlt = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            parAlt.add(i);
        }
        parAlt.sort((a, b) -> alt[b] != alt[a] ? Integer.compare(alt[b], alt[a]) : Integer.compare(a, b));
        int[] rang = new int[n];
        for (int k = 0; k < n; k++) {
            rang[parAlt.get(k)] = k;
        }

        List<int[]> remontees = new ArrayList<>();   // {aval, amont}
        Set<Long> arcs = new LinkedHashSet<>();
        List<Troncon> troncons = new ArrayList<>();
        int nbRemontees = Math.max(4, n / 8);
        // accès : du plus haut au plus bas
        Set<Integer> amonts = new LinkedHashSet<>();
        amonts.add(parAlt.get(0));
        while (amonts.size() < nbRemontees) {
            amonts.add(parAlt.get(rnd.nextInt(n / 2)));     // gares amont dans la moitié haute
        }
        for (int amont : amonts) {
            int aval = rnd.nextInt(3) == 0 ? rnd.nextInt(2) : parAlt.get(n / 2 + rnd.nextInt(n / 2));
            if (alt[aval] >= alt[amont] || aval == amont) {
                aval = rnd.nextInt(2);
            }
            remontees.add(new int[]{aval, amont});
        }
        for (int k = 1; k < n; k++) {
            int v = parAlt.get(k);
            if (amonts.contains(v)) {
                continue;
            }
            int u = parAlt.get(rnd.nextInt(k));            // point plus haut, déjà accessible
            if (alt[u] == alt[v]) {
                u = parAlt.get(0);
            }
            ajouter(u, v, alt, arcs, troncons, rnd);
        }
        // retour : chaque point hors fronts descend vers un point plus bas
        for (int v = 2; v < n; v++) {
            int k = rang[v];
            int w = parAlt.get(k + 1 + rnd.nextInt(n - k - 1));
            if (alt[w] >= alt[v]) {
                w = rnd.nextInt(2);
            }
            ajouter(v, w, alt, arcs, troncons, rnd);
        }
        // compléments au hasard
        int essais = 0;
        while (troncons.size() < nbTroncons && essais++ < 100 * nbTroncons) {
            int u = rnd.nextInt(n);
            int v = rnd.nextInt(n);
            if (alt[u] > alt[v] && u >= 2) {
                ajouter(u, v, alt, arcs, troncons, rnd);
            }
        }
        // regroupement en pistes : on enchaîne un tronçon avec un tronçon libre qui part de son extrémité
        List<List<Troncon>> pistes = new ArrayList<>();
        boolean[] pris = new boolean[troncons.size()];
        for (int i = 0; i < troncons.size(); i++) {
            if (pris[i]) {
                continue;
            }
            List<Troncon> p = new ArrayList<>();
            pris[i] = true;
            p.add(troncons.get(i));
            boolean suite = true;
            while (suite && p.size() < 4) {
                suite = false;
                int fin = p.get(p.size() - 1).extremite();
                for (int j = 0; j < troncons.size(); j++) {
                    if (!pris[j] && troncons.get(j).origine() == fin) {
                        pris[j] = true;
                        p.add(troncons.get(j));
                        suite = true;
                        break;
                    }
                }
            }
            pistes.add(p);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("# Grand domaine fictif généré par snowride.persistance.GenerateurDomaine\n")
                .append("# ").append(n).append(" points, ").append(troncons.size()).append(" tronçons, ")
                .append(remontees.size()).append(" remontées, graine ").append(graine)
                .append(". Données fictives, pour les tests de performance P-01 à P-03.\n")
                .append("DOMAINE;Grand domaine généré\n\n");
        for (int s = 0; s < nbSecteurs; s++) {
            sb.append("SECTEUR;S").append(s).append(";Secteur ").append(s).append('\n');
        }
        sb.append('\n');
        for (int i = 0; i < n; i++) {
            sb.append("POINT;").append(id(i)).append(";Point ").append(i).append(';').append(alt[i]).append(";S")
                    .append(i < 2 ? 0 : 1 + (alt[i] - 1400) * (nbSecteurs - 1) / 1500).append(';')
                    .append(i < 2 ? 'O' : 'N').append('\n');
        }
        sb.append('\n');
        String[] types = {"TELESKI", "TSF", "TSD", "TELECABINE"};
        int[] debits = {900, 1200, 2400, 1800};
        for (int r = 0; r < remontees.size(); r++) {
            int aval = remontees.get(r)[0];
            int amont = remontees.get(r)[1];
            int t = rnd.nextInt(types.length);
            int deniv = alt[amont] - alt[aval];
            int lg = (int) Math.round(deniv / 0.35);
            int duree = Math.max(3, lg / (t == 0 ? 180 : 300));
            sb.append("REMONTEE;R").append(r).append(";Remontée ").append(r).append(';').append(types[t]).append(';')
                    .append(id(aval)).append(';').append(id(amont)).append(';').append(lg).append(';').append(duree)
                    .append(';').append(debits[t] + 300 * rnd.nextInt(3)).append(';')
                    .append(t == 3 ? 'O' : 'N').append('\n');
        }
        sb.append('\n');
        for (int p = 0; p < pistes.size(); p++) {
            List<Troncon> l = pistes.get(p);
            int deniv = 0;
            int lg = 0;
            for (Troncon t : l) {
                deniv += alt[t.origine()] - alt[t.extremite()];
                lg += t.longueur();
            }
            double pente = (double) deniv / lg;
            String niveau = pente < 0.18 ? "VERTE" : pente < 0.26 ? "BLEUE" : pente < 0.33 ? "ROUGE" : "NOIRE";
            sb.append("PISTE;P").append(p).append(";Piste ").append(p).append(';').append(niveau).append(';')
                    .append(niveau.equals("NOIRE") && rnd.nextBoolean() ? "BOSSES" : "DAMEE").append('\n');
            for (int k = 0; k < l.size(); k++) {
                Troncon t = l.get(k);
                sb.append("TRONCON;P").append(p).append(';').append(k + 1).append(';').append(id(t.origine()))
                        .append(';').append(id(t.extremite())).append(';').append(t.longueur()).append('\n');
            }
        }
        sb.append('\n');
        String[] infra = {"RESTAURANT", "SANITAIRES", "SALLE_HORS_SAC", "POSTE_SECOURS", "POINT_INFORMATION"};
        for (int k = 0; k < 15; k++) {
            int pt = rnd.nextInt(n);
            sb.append("INFRA;I").append(k).append(";Service ").append(k).append(';').append(infra[k % infra.length])
                    .append(';').append(id(pt)).append('\n');
        }
        sb.append("\nBORNE;B1;").append(id(0)).append("\nBORNE;B2;").append(id(parAlt.get(0))).append('\n');
        return sb.toString();
    }

    private static String id(int i) {
        return "G" + i;
    }

    private static void ajouter(int u, int v, int[] alt, Set<Long> arcs, List<Troncon> troncons, Random rnd) {
        if (!arcs.add((long) u * 100_000 + v)) {
            return;
        }
        int deniv = alt[u] - alt[v];
        double pente = 0.12 + 0.28 * rnd.nextDouble();
        troncons.add(new Troncon(u, v, Math.max(100, (int) Math.round(deniv / pente))));
    }

    /**
     * Écrit le grand domaine : {@code java snowride.persistance.GenerateurDomaine [fichier [points [tronçons
     * [graine]]]]}, par défaut donnees/grand_domaine.txt, 200 points, 400 tronçons, graine {@link #GRAINE}.
     */
    public static void main(String[] args) throws IOException {
        Path f = Path.of(args.length > 0 ? args[0] : "donnees/grand_domaine.txt");
        int n = args.length > 1 ? Integer.parseInt(args[1]) : 200;
        int m = args.length > 2 ? Integer.parseInt(args[2]) : 400;
        long g = args.length > 3 ? Long.parseLong(args[3]) : GRAINE;
        Files.writeString(f, generer(n, m, g), StandardCharsets.UTF_8);
        System.out.println("Domaine écrit dans " + f);
    }
}
