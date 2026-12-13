package snowride.algo;

import snowride.graphe.GrapheDomaine;
import snowride.modele.Liaison;
import snowride.modele.Point;
import snowride.modele.RemonteeMecanique;
import snowride.modele.ScenarioAmelioration;
import snowride.modele.SensTrajet;
import snowride.modele.TrajetRemontee;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

/**
 * Réseau de transport construit à partir du graphe de travail (livrable 3, 6.2) : un arc par trajet de montée
 * (capacité = débit), un arc de capacité infinie par tronçon de piste (H28), une source virtuelle reliée aux fronts
 * de neige (H30), en régime permanent (H29). Une fermeture retire l'arc, ce qui revient à une capacité nulle.
 * Un doublement de remontée ajoute un arc parallèle (le multigraphe l'accepte déjà).
 * Stocké en listes d'adjacence avec arcs inverses (graphe résiduel).
 */
public class ReseauCapacite {
    /** Capacité « infinie » des tronçons de piste. */
    public static final long INFINI = Long.MAX_VALUE / 4;

    /** Arc du réseau résiduel. */
    static final class Arc {
        final int vers;
        final long capacite;
        long flot;
        Arc inverse;
        /** Trajet de remontée représenté, ou null (piste, source, arc inverse). */
        final TrajetRemontee trajet;

        Arc(int vers, long capacite, TrajetRemontee trajet) {
            this.vers = vers;
            this.capacite = capacite;
            this.trajet = trajet;
        }

        long residuel() {
            return capacite - flot;
        }
    }

    private final int source;
    private final int nbSommets;
    private final List<List<Arc>> adj = new ArrayList<>();

    /**
     * @param graphe   graphe du domaine
     * @param filtre   liaisons utilisables (ouvertes, en général)
     * @param scenario stratégie d'amélioration simulée, ou null
     */
    public ReseauCapacite(GrapheDomaine graphe, Predicate<Liaison> filtre, ScenarioAmelioration scenario) {
        int n = graphe.nbPoints();
        nbSommets = n + 2;               // n points, la source virtuelle (n), un puits virtuel (n + 1)
        source = n;
        for (int i = 0; i < nbSommets; i++) {
            adj.add(new ArrayList<>());
        }
        for (Point f : graphe.getDomaine().frontsDeNeige()) {
            ajouter(source, f.getIndice(), INFINI, null);
        }
        for (Liaison l : graphe.liaisons()) {
            if (!filtre.test(l)) {
                continue;
            }
            int u = l.getOrigine().getIndice();
            int v = l.getExtremite().getIndice();
            if (l instanceof TrajetRemontee t) {
                if (t.getSens() != SensTrajet.MONTEE) {
                    continue;
                }
                RemonteeMecanique r = t.getRemontee();
                ajouter(u, v, scenario == null ? r.getDebitMontee() : scenario.debit(r), t);
                if (scenario != null && scenario.getDoublements().containsKey(r)) {
                    ajouter(u, v, scenario.getDoublements().get(r), t);
                }
            } else {
                ajouter(u, v, INFINI, null);
            }
        }
    }

    private void ajouter(int u, int v, long cap, TrajetRemontee t) {
        Arc a = new Arc(v, cap, t);
        Arc b = new Arc(u, 0, null);
        a.inverse = b;
        b.inverse = a;
        adj.get(u).add(a);
        adj.get(v).add(b);
    }

    /** Remet tous les flots à zéro. */
    private void reinitialiser() {
        for (List<Arc> l : adj) {
            for (Arc a : l) {
                a.flot = 0;
            }
        }
        adj.get(nbSommets - 1).clear();
        for (List<Arc> l : adj) {
            l.removeIf(a -> a.vers == nbSommets - 1);
        }
    }

    /**
     * Edmonds-Karp : flot maximal de la source virtuelle vers un ensemble de points (un point, ou tous les points
     * d'un secteur reliés à un puits virtuel). Chemins augmentants les plus courts en nombre d'arcs, trouvés par
     * parcours en largeur ; O(n × m²).
     *
     * @return la valeur du flot, ou {@link #INFINI} si un point est atteint sans remontée
     */
    public long flotMaximal(Collection<Integer> cibles) {
        reinitialiser();
        int puits = nbSommets - 1;
        for (int c : cibles) {
            ajouter(c, puits, INFINI, null);
        }
        long total = 0;
        while (true) {
            Arc[] arrivee = new Arc[nbSommets];
            boolean[] vu = new boolean[nbSommets];
            Deque<Integer> file = new ArrayDeque<>();
            file.add(source);
            vu[source] = true;
            while (!file.isEmpty() && !vu[puits]) {
                int u = file.poll();
                for (Arc a : adj.get(u)) {
                    if (!vu[a.vers] && a.residuel() > 0) {
                        vu[a.vers] = true;
                        arrivee[a.vers] = a;
                        file.add(a.vers);
                    }
                }
            }
            if (!vu[puits]) {
                return total;
            }
            long goulot = INFINI;
            for (int v = puits; v != source; v = arrivee[v].inverse.vers) {
                goulot = Math.min(goulot, arrivee[v].residuel());
            }
            for (int v = puits; v != source; v = arrivee[v].inverse.vers) {
                arrivee[v].flot += goulot;
                arrivee[v].inverse.flot -= goulot;
            }
            total += goulot;
            if (total >= INFINI) {
                return INFINI;
            }
        }
    }

    /**
     * Coupe minimale après {@link #flotMaximal} : trajets de remontée qui vont de la partie atteignable depuis la
     * source dans le graphe résiduel vers le reste (coupe « du côté de la source », livrable 3, 6.4).
     * Un trajet doublé n'apparaît qu'une fois.
     */
    public List<TrajetRemontee> coupeMinimale() {
        boolean[] vu = new boolean[nbSommets];
        Deque<Integer> file = new ArrayDeque<>();
        file.add(source);
        vu[source] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Arc a : adj.get(u)) {
                if (!vu[a.vers] && a.residuel() > 0) {
                    vu[a.vers] = true;
                    file.add(a.vers);
                }
            }
        }
        List<TrajetRemontee> coupe = new ArrayList<>();
        for (int u = 0; u < nbSommets; u++) {
            if (!vu[u]) {
                continue;
            }
            for (Arc a : adj.get(u)) {
                if (a.trajet != null && !vu[a.vers] && a.capacite > 0 && !coupe.contains(a.trajet)) {
                    coupe.add(a.trajet);
                }
            }
        }
        return coupe;
    }

    /** @return la somme des capacités des arcs de la coupe minimale (contrôle du théorème, C-09) */
    public long capaciteCoupe() {
        boolean[] vu = new boolean[nbSommets];
        Deque<Integer> file = new ArrayDeque<>();
        file.add(source);
        vu[source] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Arc a : adj.get(u)) {
                if (!vu[a.vers] && a.residuel() > 0) {
                    vu[a.vers] = true;
                    file.add(a.vers);
                }
            }
        }
        long somme = 0;
        for (int u = 0; u < nbSommets; u++) {
            if (vu[u]) {
                for (Arc a : adj.get(u)) {
                    if (!vu[a.vers] && a.capacite > 0) {
                        somme += a.capacite;
                    }
                }
            }
        }
        return somme;
    }
}
