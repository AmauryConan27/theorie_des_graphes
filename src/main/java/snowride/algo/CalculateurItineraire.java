package snowride.algo;

import snowride.graphe.Cout;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.Critere;
import snowride.modele.Infrastructure;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.NiveauUsager;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.TableVitesses;
import snowride.modele.TypeInfrastructure;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Plus courts chemins par l'algorithme de Dijkstra (livrable 3, 2.1) : itinéraire (P1), service le plus proche
 * (P2), assouplissement (P3). Tas binaire {@link PriorityQueue} avec suppression paresseuse des entrées périmées ;
 * coût lexicographique {@link Cout}. Complexité O((n + m) log n) en temps, O(n + m) en mémoire.
 * <p>Sources : E. W. Dijkstra (1959) ; Cormen et al., chapitre 24.3 ; cours de Théorie des graphes.</p>
 * <p>Départage (H21) : le coût (critère, nombre de remontées, distance) règle les deux premiers niveaux ; à égalité
 * parfaite, la liaison d'identifiant le plus petit est gardée lors du relâchement, ce qui rend le résultat
 * reproductible (ENF-08).</p>
 */
public class CalculateurItineraire {
    private final GrapheDomaine graphe;
    private final TableVitesses vitesses;
    private final NiveauUsager niveau;
    private final LocalDateTime heureEtat;

    /** Distances de la dernière exécution de Dijkstra (null = non atteint). */
    private Cout[] dist;

    /**
     * @param graphe    graphe du domaine
     * @param vitesses  table des vitesses (durée des tronçons, H03)
     * @param niveau    niveau de l'usager, qui fixe les vitesses
     * @param heureEtat heure de l'état utilisé, affichée avec le résultat (H19)
     */
    public CalculateurItineraire(GrapheDomaine graphe, TableVitesses vitesses, NiveauUsager niveau,
                                 LocalDateTime heureEtat) {
        this.graphe = graphe;
        this.vitesses = vitesses;
        this.niveau = niveau;
        this.heureEtat = heureEtat;
    }

    /** @return la durée d'une liaison en minutes pour le niveau de l'usager */
    public double duree(Liaison l) {
        return vitesses.duree(l, niveau);
    }

    /** Coût P1 : (critère choisi, nombre de remontées, distance). */
    private Function<Liaison, Cout> coutP1(Critere critere) {
        return l -> {
            double r = l.estRemontee() ? 1 : 0;
            double c = switch (critere) {
                case DUREE -> duree(l);
                case DISTANCE -> l.getLongueur();
                case NB_REMONTEES -> r;
            };
            return Cout.de(c, r, l.getLongueur());
        };
    }

    /**
     * P1 : meilleur itinéraire de s à t dans le graphe de travail.
     *
     * @param s       départ
     * @param t       arrivée
     * @param critere critère optimisé (EF-12)
     * @param filtre  liaisons utilisables (ouvertes, autorisées, non évitées)
     * @return l'itinéraire, ou null si t n'est pas atteignable ; un itinéraire vide si s = t
     */
    public Itineraire itineraire(Point s, Point t, Critere critere, Predicate<Liaison> filtre) {
        int cible = t.getIndice();
        Liaison[] pred = dijkstra(s.getIndice(), 3, coutP1(critere), filtre, u -> u == cible);
        return construire(s.getIndice(), cible, pred, 0);
    }

    /**
     * P2 : service ouvert du type demandé atteint le plus vite (critère durée). Dijkstra s'arrête au premier point
     * extrait qui porte un tel service.
     *
     * @return l'itinéraire vers le point du service, ou null si aucun service ouvert n'est atteignable
     */
    public Itineraire servicePlusProche(Point s, TypeInfrastructure type, Predicate<Liaison> filtre) {
        boolean[] cible = new boolean[graphe.nbPoints()];
        for (Infrastructure i : graphe.getDomaine().getInfrastructures()) {
            if (i.getType() == type && i.isOuvert()) {
                cible[i.getPoint().getIndice()] = true;
            }
        }
        int[] trouve = {-1};
        Liaison[] pred = dijkstra(s.getIndice(), 3, coutP1(Critere.DUREE), filtre, u -> {
            if (cible[u]) {
                trouve[0] = u;
                return true;
            }
            return false;
        });
        return trouve[0] < 0 ? null : construire(s.getIndice(), trouve[0], pred, 0);
    }

    /**
     * P3 : itinéraire qui s'écarte le moins du profil, parmi les liaisons ouvertes : coût lexicographique
     * (liaisons hors profil, durée, remontées, distance) (livrable 2, 2.3).
     *
     * @return l'itinéraire assoupli, ou null si t est inaccessible même sans contrainte de profil (cause : fermeture)
     */
    public Itineraire assoupli(Point s, Point t, Profil profil) {
        return assoupli(s, t, profil, FiltreLiaison.ouvertes());
    }

    /**
     * P3 avec un graphe de base donné (liaisons ouvertes et non évitées, par exemple).
     *
     * @param base liaisons utilisables quel que soit le profil
     */
    public Itineraire assoupli(Point s, Point t, Profil profil, Predicate<Liaison> base) {
        Predicate<Liaison> dansProfil = FiltreLiaison.autorisees(profil);
        int cible = t.getIndice();
        Liaison[] pred = dijkstra(s.getIndice(), 4,
                l -> Cout.de(dansProfil.test(l) ? 0 : 1, duree(l), l.estRemontee() ? 1 : 0, l.getLongueur()),
                base, u -> u == cible);
        if (dist[cible] == null) {
            return null;
        }
        return construire(s.getIndice(), cible, pred, (int) Math.round(dist[cible].get(0)));
    }

    /**
     * @return vrai si t est atteignable depuis s avec ce filtre (après un appel, utile pour E16/E17)
     */
    public boolean atteignable(Point s, Point t, Predicate<Liaison> filtre) {
        int cible = t.getIndice();
        dijkstra(s.getIndice(), 3, coutP1(Critere.NB_REMONTEES), filtre, u -> u == cible);
        return dist[cible] != null;
    }

    /**
     * Dijkstra(s, cout, arret) du livrable 3, 2.1.
     *
     * @param s      indice du départ
     * @param k      nombre de composantes du coût
     * @param cout   coût positif ou nul de chaque liaison
     * @param filtre liaisons utilisables (graphe de travail)
     * @param arret  condition d'arrêt testée sur chaque point extrait du tas (la cible est fixée)
     * @return pred : liaison par laquelle chaque point est atteint (null pour s et les points non atteints)
     */
    private Liaison[] dijkstra(int s, int k, Function<Liaison, Cout> cout, Predicate<Liaison> filtre, IntPredicate arret) {
        int n = graphe.nbPoints();
        dist = new Cout[n];
        Liaison[] pred = new Liaison[n];
        boolean[] fixe = new boolean[n];
        record Entree(Cout d, int u) {
        }
        PriorityQueue<Entree> tas = new PriorityQueue<>((a, b) -> {
            int c = a.d().compareTo(b.d());
            return c != 0 ? c : Integer.compare(a.u(), b.u());
        });
        dist[s] = Cout.zero(k);
        tas.add(new Entree(dist[s], s));
        while (!tas.isEmpty()) {
            Entree e = tas.poll();
            int u = e.u();
            if (fixe[u]) {
                continue;                         // entrée périmée
            }
            fixe[u] = true;
            if (arret.test(u)) {
                break;                            // la cible est fixée
            }
            for (Liaison a : graphe.sortantes(u)) {
                int v = a.getExtremite().getIndice();
                if (fixe[v] || !filtre.test(a)) {
                    continue;
                }
                Cout nd = dist[u].plus(cout.apply(a));
                int c = dist[v] == null ? -1 : nd.compareTo(dist[v]);
                if (c < 0 || (c == 0 && a.getIdentifiant().compareTo(pred[v].getIdentifiant()) < 0)) {
                    dist[v] = nd;
                    pred[v] = a;
                    tas.add(new Entree(nd, v));
                }
            }
        }
        return pred;
    }

    /** Reconstruit le chemin en remontant pred depuis t. */
    private Itineraire construire(int s, int t, Liaison[] pred, int nbHorsProfil) {
        if (t != s && pred[t] == null) {
            return null;
        }
        List<Liaison> l = new ArrayList<>();
        for (int v = t; v != s; v = pred[v].getOrigine().getIndice()) {
            l.add(pred[v]);
        }
        Collections.reverse(l);
        List<Double> d = new ArrayList<>(l.stream().map(this::duree).toList());
        return new Itineraire(l, d, heureEtat, nbHorsProfil);
    }

    /** @return une copie des distances de la dernière exécution (pour les tests) */
    Cout[] distances() {
        return Arrays.copyOf(dist, dist.length);
    }
}
