import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Première expérimentation du nouveau besoin (mail du 25/11) : capacité des remontées et goulots d'étranglement.
 *
 * <p>Le domaine est lu dans le format texte du livrable 3. Il est vu comme un réseau de transport :
 * une remontée est un arc de capacité égale à son débit (personnes/heure) ; un tronçon de piste est un arc
 * de capacité infinie (hypothèse : les pistes ne limitent pas le débit) ; les fronts de neige forment la source.
 * Pour chaque point, le flot maximal donne le nombre maximal de skieurs par heure qui peuvent l'atteindre depuis
 * la station, et la coupe minimale désigne les remontées qui limitent ce flot (goulots d'étranglement).</p>
 *
 * <p>Algorithme : Edmonds-Karp (Ford-Fulkerson avec chemins augmentants les plus courts en nombre d'arcs,
 * trouvés par parcours en largeur), complexité O(n · m²) sur listes d'adjacence.
 * Sources : Ford et Fulkerson (1956) ; Edmonds et Karp (1972) ; Cormen et al., chapitre 26.</p>
 *
 * <p>Utilisation : {@code java PrototypeCapacite.java ../donnees/les_arolles.txt}</p>
 */
public class PrototypeCapacite {

    /** Capacité utilisée pour les tronçons de piste (« infinie »). */
    static final long INFINI = Long.MAX_VALUE / 4;

    /** Arc du réseau résiduel. */
    static final class Arc {
        final int vers; long capacite; long flot; final Arc inverse; final String remontee;
        Arc(int vers, long capacite, Arc inverse, String remontee) {
            this.vers = vers; this.capacite = capacite; this.inverse = inverse; this.remontee = remontee;
        }
        Arc(int vers, long capacite, String remontee, int depuis, List<List<Arc>> adj) {
            this.vers = vers; this.capacite = capacite; this.remontee = remontee;
            this.inverse = new Arc(depuis, 0, this, null);
        }
        long residuel() { return capacite - flot; }
    }

    /** Remontée lue dans le fichier. */
    record Remontee(String id, String nom, String aval, String amont, long debit) { }

    final List<String> points = new ArrayList<>();
    final Map<String, String> nomsPoints = new HashMap<>();
    final Set<String> frontsDeNeige = new LinkedHashSet<>();
    final List<Remontee> remontees = new ArrayList<>();
    final List<String[]> troncons = new ArrayList<>(); // {origine, extremite}

    /** Lit les lignes POINT, REMONTEE et TRONCON du fichier de domaine. */
    void charger(Path fichier) throws IOException {
        int numero = 0;
        for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
            numero++;
            ligne = ligne.strip();
            if (ligne.isEmpty() || ligne.startsWith("#")) continue;
            String[] c = ligne.split(";");
            try {
                switch (c[0]) {
                    case "POINT" -> {
                        points.add(c[1]);
                        nomsPoints.put(c[1], c[2]);
                        if (c[5].equals("O")) frontsDeNeige.add(c[1]);
                    }
                    case "REMONTEE" -> remontees.add(new Remontee(c[1], c[2], c[4], c[5], Long.parseLong(c[8])));
                    case "TRONCON" -> troncons.add(new String[]{c[3], c[4]});
                    default -> { }
                }
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Ligne " + numero + " invalide : " + ligne, e);
            }
        }
    }

    /** Construit le réseau : sommets = points + une source virtuelle reliée aux fronts de neige. */
    List<List<Arc>> reseau(Map<String, Long> debits) {
        int n = points.size() + 1; // dernier indice = source virtuelle
        List<List<Arc>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        int source = n - 1;
        for (String f : frontsDeNeige) ajouter(adj, source, indice(f), INFINI, null);
        for (Remontee r : remontees) {
            ajouter(adj, indice(r.aval()), indice(r.amont()), debits.getOrDefault(r.id(), r.debit()), r.id());
        }
        for (String[] t : troncons) ajouter(adj, indice(t[0]), indice(t[1]), INFINI, null);
        return adj;
    }

    void ajouter(List<List<Arc>> adj, int u, int v, long cap, String remontee) {
        Arc a = new Arc(v, cap, remontee, u, adj);
        adj.get(u).add(a);
        adj.get(v).add(a.inverse);
    }

    int indice(String point) {
        int i = points.indexOf(point);
        if (i < 0) throw new IllegalArgumentException("Point inconnu : " + point);
        return i;
    }

    /** Edmonds-Karp : renvoie la valeur du flot maximal de s à t (le réseau est modifié). */
    static long flotMaximal(List<List<Arc>> adj, int s, int t) {
        long total = 0;
        while (true) {
            Arc[] arrivee = new Arc[adj.size()];
            Deque<Integer> file = new ArrayDeque<>();
            file.add(s);
            boolean[] vu = new boolean[adj.size()];
            vu[s] = true;
            while (!file.isEmpty() && !vu[t]) {
                int u = file.poll();
                for (Arc a : adj.get(u)) {
                    if (!vu[a.vers] && a.residuel() > 0) {
                        vu[a.vers] = true;
                        arrivee[a.vers] = a;
                        file.add(a.vers);
                    }
                }
            }
            if (!vu[t]) return total;
            long goulot = INFINI;
            for (int v = t; v != s; v = arrivee[v].inverse.vers) goulot = Math.min(goulot, arrivee[v].residuel());
            for (int v = t; v != s; v = arrivee[v].inverse.vers) {
                arrivee[v].flot += goulot;
                arrivee[v].inverse.flot -= goulot;
            }
            total += goulot;
        }
    }

    /** Coupe minimale : remontées saturées allant de la partie atteignable (graphe résiduel) vers le reste. */
    static List<String> coupeMinimale(List<List<Arc>> adj, int s) {
        boolean[] vu = new boolean[adj.size()];
        Deque<Integer> file = new ArrayDeque<>(List.of(s));
        vu[s] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Arc a : adj.get(u)) if (!vu[a.vers] && a.residuel() > 0) { vu[a.vers] = true; file.add(a.vers); }
        }
        List<String> coupe = new ArrayList<>();
        for (int u = 0; u < adj.size(); u++) {
            if (!vu[u]) continue;
            for (Arc a : adj.get(u)) if (a.remontee != null && !vu[a.vers] && a.capacite > 0) coupe.add(a.remontee);
        }
        return coupe;
    }

    String nomRemontee(String id) {
        return remontees.stream().filter(r -> r.id().equals(id)).map(Remontee::nom).findFirst().orElse(id);
    }

    /** Analyse complète pour un scénario de débits ; renvoie la criticité de chaque remontée. */
    Map<String, Integer> analyser(String titre, Map<String, Long> debits) {
        System.out.println("=== " + titre + " ===");
        System.out.printf("%-16s %-16s %s%n", "Point", "Flot max (p/h)", "Goulots (coupe minimale)");
        Map<String, Integer> criticite = new LinkedHashMap<>();
        for (Remontee r : remontees) criticite.put(r.id(), 0);
        for (String p : points) {
            if (frontsDeNeige.contains(p)) continue;
            List<List<Arc>> adj = reseau(debits);
            int source = adj.size() - 1;
            long f = flotMaximal(adj, source, indice(p));
            List<String> coupe = coupeMinimale(adj, source);
            for (String r : coupe) criticite.merge(r, 1, Integer::sum);
            System.out.printf("%-16s %-16s %s%n", nomsPoints.get(p), f >= INFINI ? "illimité" : f,
                    String.join(", ", coupe.stream().map(this::nomRemontee).toList()));
        }
        System.out.println("Criticité (nombre de points dont la remontée limite l'accès) :");
        criticite.forEach((r, k) -> System.out.printf("  %-18s %d%n", nomRemontee(r), k));
        System.out.println();
        return criticite;
    }

    public static void main(String[] args) throws IOException {
        Path fichier = Path.of(args.length > 0 ? args[0] : "../donnees/les_arolles.txt");
        PrototypeCapacite p = new PrototypeCapacite();
        p.charger(fichier);
        p.analyser("Situation actuelle", Map.of());
        // Chaque argument suivant décrit une stratégie : REMONTEE=nouveau_debit (ex. R_PLAN=1800)
        for (int i = 1; i < args.length; i++) {
            String[] s = args[i].split("=");
            p.analyser("Stratégie : " + p.nomRemontee(s[0]) + " à " + s[1] + " p/h",
                    Map.of(s[0], Long.parseLong(s[1])));
        }
    }
}
