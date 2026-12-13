package snowride.algo;

import snowride.graphe.GrapheDomaine;
import snowride.modele.FinParcours;
import snowride.modele.Liaison;
import snowride.modele.NiveauUsager;
import snowride.modele.ObjectifParcours;
import snowride.modele.Parcours;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.SensTrajet;
import snowride.modele.TableVitesses;
import snowride.modele.TrajetRemontee;
import snowride.modele.TronconDePiste;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Parcours de glisse (P4, CU04, H18).
 * <ul>
 *   <li>{@link #optimal} : programmation dynamique sur (temps, point), exacte quand une piste peut être refaite,
 *   durées arrondies à la minute supérieure (livrable 3, 2.3). O(D × m) en temps, O(D × n) en mémoire.
 *   Source : R. Bellman (1957).</li>
 *   <li>{@link #varie} : heuristique gloutonne avec garde-fou de retour, puis insertion de petites boucles
 *   (livrable 3, 2.4). Sources : Golden, Levy et Vohra (1987) ; Vansteenwegen et al. (2011).</li>
 *   <li>{@link #exhaustif} : recherche exhaustive, pour mesurer l'écart de l'heuristique sur un petit domaine
 *   (livrable 2, section 3 ; tests F-33 et F-34).</li>
 * </ul>
 * Gain : nombre de descentes au sens du livrable 2 (suites de tronçons séparées par une remontée), distance skiée
 * ou dénivelé descendu. L'état de la programmation dynamique porte donc aussi un indicateur « en cours de
 * descente » (2 valeurs), ce qui ne change pas la complexité. Les trajets de descente en remontée (H15) ne sont
 * pas utilisés dans un parcours : ce n'est pas du ski.
 */
public class GenerateurParcours {
    /** Durée maximale acceptée en minutes (E13). */
    public static final int DUREE_MAX = 480;

    private static final double MOINS_INFINI = Double.NEGATIVE_INFINITY;

    private final GrapheDomaine graphe;
    private final TableVitesses vitesses;
    private final NiveauUsager niveau;
    private final Predicate<Liaison> filtre;
    private final LocalDateTime heureEtat;

    /**
     * @param graphe    graphe du domaine
     * @param vitesses  vitesses (durées des tronçons)
     * @param niveau    niveau de l'usager
     * @param filtre    liaisons utilisables (ouvertes, autorisées par le profil)
     * @param heureEtat heure de l'état utilisé
     */
    public GenerateurParcours(GrapheDomaine graphe, TableVitesses vitesses, NiveauUsager niveau,
                              Predicate<Liaison> filtre, LocalDateTime heureEtat) {
        this.graphe = graphe;
        this.vitesses = vitesses;
        this.niveau = niveau;
        this.filtre = filtre.and(l -> !(l instanceof TrajetRemontee t) || t.getSens() == SensTrajet.MONTEE);
        this.heureEtat = heureEtat;
    }

    /** @return la durée d'une liaison arrondie à la minute supérieure, au moins 1 min */
    public int dureeArrondie(Liaison l) {
        return Math.max(1, (int) Math.ceil(vitesses.duree(l, niveau) - 1e-9));
    }

    /** Gain d'une liaison selon l'objectif ; enDescente : la liaison précédente est un tronçon. */
    private static double gain(Liaison l, boolean enDescente, ObjectifParcours objectif) {
        if (l.estRemontee()) {
            return 0;
        }
        return switch (objectif) {
            case NB_DESCENTES -> enDescente ? 0 : 1;
            case DISTANCE -> l.getLongueur();
            case DENIVELE -> l.denivele();
        };
    }

    /** @return le gain total d'une suite de liaisons */
    public static double gain(List<Liaison> liaisons, ObjectifParcours objectif) {
        double g = 0;
        boolean enDescente = false;
        for (Liaison l : liaisons) {
            g += gain(l, enDescente, objectif);
            enDescente = !l.estRemontee();
        }
        return g;
    }

    // ================================================================== programmation dynamique

    /** P4, fin par défaut : retour au point de départ (signature du livrable 3). */
    public Parcours optimal(Point s, int duree, ObjectifParcours objectif) {
        return optimal(s, duree, objectif, FinParcours.RETOUR_DEPART, null);
    }

    /**
     * P4 exact par programmation dynamique (répétitions permises).
     *
     * @param s        départ
     * @param duree    durée disponible D en minutes (1 à 480)
     * @param objectif gain à maximiser
     * @param fin      retour au départ, point imposé ou fin libre (EF-19)
     * @param arrivee  point imposé (fin POINT_IMPOSE), ignoré sinon
     * @return le meilleur parcours de gain strictement positif, ou null s'il n'en existe pas (E18)
     */
    public Parcours optimal(Point s, int duree, ObjectifParcours objectif, FinParcours fin, Point arrivee) {
        verifierDuree(duree);
        Table tab = programmationDynamique(s, duree, objectif);
        int[] fin3 = meilleureFin(tab, s, duree, fin, arrivee);
        if (fin3 == null) {
            return null;
        }
        List<Liaison> l = reconstruire(tab, fin3[0], fin3[1], fin3[2]);
        return parcours(l, objectif);
    }

    /**
     * E18 : durée minimale (en minutes, au plus 480) d'un parcours de gain positif avec cette fin, ou -1 s'il n'en
     * existe aucun même en 8 h.
     */
    public int dureeMinimale(Point s, ObjectifParcours objectif, FinParcours fin, Point arrivee) {
        Table tab = programmationDynamique(s, DUREE_MAX, objectif);
        for (int t = 1; t <= DUREE_MAX; t++) {
            int[] r = meilleureFin(tab, s, t, fin, arrivee);
            if (r != null) {
                return t;
            }
        }
        return -1;
    }

    private static void verifierDuree(int duree) {
        if (duree < 1 || duree > DUREE_MAX) {
            throw new IllegalArgumentException("Durée hors bornes : " + duree + " min (1 à " + DUREE_MAX + ")");
        }
    }

    /** Tables meilleur[t][v][f] et choix[t][v][f] ; f = 1 si la dernière liaison est un tronçon. */
    private record Table(double[][][] meilleur, Liaison[][][] choix, byte[][][] fPrec) {
    }

    private Table programmationDynamique(Point s, int D, ObjectifParcours objectif) {
        int n = graphe.nbPoints();
        double[][][] meilleur = new double[D + 1][n][2];
        Liaison[][][] choix = new Liaison[D + 1][n][2];
        byte[][][] fPrec = new byte[D + 1][n][2];
        for (double[][] parT : meilleur) {
            for (double[] parV : parT) {
                Arrays.fill(parV, MOINS_INFINI);
            }
        }
        meilleur[0][s.getIndice()][0] = 0;
        List<Liaison> utilisables = graphe.liaisons().stream().filter(filtre).toList();
        int[] d = utilisables.stream().mapToInt(this::dureeArrondie).toArray();
        for (int t = 1; t <= D; t++) {
            for (int k = 0; k < utilisables.size(); k++) {
                if (d[k] > t) {
                    continue;
                }
                Liaison a = utilisables.get(k);
                int u = a.getOrigine().getIndice();
                int v = a.getExtremite().getIndice();
                int nf = a.estRemontee() ? 0 : 1;
                for (int f = 0; f < 2; f++) {
                    double base = meilleur[t - d[k]][u][f];
                    if (base == MOINS_INFINI) {
                        continue;
                    }
                    double g = base + gain(a, f == 1, objectif);
                    if (g > meilleur[t][v][nf] + 1e-9) {
                        meilleur[t][v][nf] = g;
                        choix[t][v][nf] = a;
                        fPrec[t][v][nf] = (byte) f;
                    }
                }
            }
        }
        return new Table(meilleur, choix, fPrec);
    }

    /**
     * Choisit la fin : gain maximal, puis durée la plus courte, puis point d'indice le plus petit (départage fixe).
     *
     * @return {t, v, f}, ou null si aucun parcours de gain strictement positif
     */
    private int[] meilleureFin(Table tab, Point s, int D, FinParcours fin, Point arrivee) {
        int[] best = null;
        double bestG = 0;
        for (int t = 1; t <= D; t++) {
            for (int v = 0; v < graphe.nbPoints(); v++) {
                boolean cible = switch (fin) {
                    case RETOUR_DEPART -> v == s.getIndice();
                    case POINT_IMPOSE -> v == arrivee.getIndice();
                    case LIBRE -> true;
                };
                if (!cible) {
                    continue;
                }
                for (int f = 0; f < 2; f++) {
                    double g = tab.meilleur()[t][v][f];
                    if (g > bestG + 1e-9) {
                        bestG = g;
                        best = new int[]{t, v, f};
                    }
                }
            }
        }
        return best;
    }

    private List<Liaison> reconstruire(Table tab, int t, int v, int f) {
        List<Liaison> l = new ArrayList<>();
        while (t > 0) {
            Liaison a = tab.choix()[t][v][f];
            int pf = tab.fPrec()[t][v][f];
            l.add(a);
            t -= dureeArrondie(a);
            v = a.getOrigine().getIndice();
            f = pf;
        }
        Collections.reverse(l);
        return l;
    }

    private Parcours parcours(List<Liaison> l, ObjectifParcours objectif) {
        List<Double> d = l.stream().map(x -> vitesses.duree(x, niveau)).toList();
        int arrondie = l.stream().mapToInt(this::dureeArrondie).sum();
        return new Parcours(l, d, heureEtat, gain(l, objectif), objectif, arrondie);
    }

    // ================================================================== heuristique « pistes variées »

    /** P4 « pistes variées », retour au départ, objectif nombre de descentes (signature du livrable 3). */
    public Parcours varie(Point s, int duree) {
        return varie(s, duree, ObjectifParcours.NB_DESCENTES, FinParcours.RETOUR_DEPART, null);
    }

    /**
     * Heuristique gloutonne avec garde-fou de retour : chaque piste est empruntée au plus une fois (en une seule
     * descente continue). À chaque pas, on choisit la liaison de meilleur rapport (gain + gain du meilleur tronçon
     * suivant) ÷ durée parmi celles qui laissent un retour possible, sans piste déjà faite, dans le temps restant ;
     * puis on insère de petites boucles (au plus 4 liaisons) tant que la durée le permet.
     *
     * @return un parcours valide de gain positif, ou null si l'heuristique n'en trouve pas
     */
    public Parcours varie(Point s, int duree, ObjectifParcours objectif, FinParcours fin, Point arrivee) {
        verifierDuree(duree);
        Point cible = switch (fin) {
            case RETOUR_DEPART -> s;
            case POINT_IMPOSE -> arrivee;
            case LIBRE -> null;
        };
        List<Liaison> route = new ArrayList<>();
        Set<Piste> faites = new HashSet<>();
        Point cur = s;
        int t = 0;
        while (true) {
            Liaison meilleur = null;
            double meilleurScore = 0;
            int meilleurD = 0;
            Piste derniere = derniereTroncon(route);
            for (Liaison a : graphe.sortantes(cur.getIndice())) {
                if (!filtre.test(a) || !pisteLibre(a, faites, derniere)) {
                    continue;
                }
                int da = dureeArrondie(a);
                Set<Piste> apres = new HashSet<>(faites);
                if (a instanceof TronconDePiste tp) {
                    apres.add(tp.getPiste());
                }
                int ret = cible == null ? 0 : dureeRetour(a.getExtremite(), cible, apres);
                if (ret < 0 || t + da + ret > duree) {
                    continue;
                }
                boolean enDescente = derniere != null;
                double score = (gain(a, enDescente, objectif) + gainSuivant(a, apres, objectif)) / da;
                if (meilleur == null || score > meilleurScore + 1e-9
                        || (Math.abs(score - meilleurScore) <= 1e-9 && (da < meilleurD
                        || (da == meilleurD && a.getIdentifiant().compareTo(meilleur.getIdentifiant()) < 0)))) {
                    meilleur = a;
                    meilleurScore = score;
                    meilleurD = da;
                }
            }
            if (meilleur == null || meilleurScore <= 0) {
                // aucune liaison n'apporte de gain à un pas : rejoindre la piste libre la plus proche
                List<Liaison> saut = versPisteLibre(cur, cible, faites, route, duree - t);
                if (saut == null) {
                    break;
                }
                for (Liaison a : saut) {
                    route.add(a);
                    if (a instanceof TronconDePiste tp) {
                        faites.add(tp.getPiste());
                    }
                    t += dureeArrondie(a);
                    cur = a.getExtremite();
                }
                continue;
            }
            route.add(meilleur);
            if (meilleur instanceof TronconDePiste tp) {
                faites.add(tp.getPiste());
            }
            t += meilleurD;
            cur = meilleur.getExtremite();
        }
        if (cible != null && cur != cible) {
            List<Liaison> retour = cheminRetour(cur, cible, faites);
            if (retour == null) {
                return null;
            }
            route.addAll(retour);
        }
        route = ameliorer(route, duree, objectif, s);
        if (route.isEmpty() || gain(route, objectif) <= 0) {
            return null;
        }
        return parcours(route, objectif);
    }

    private static Piste derniereTroncon(List<Liaison> route) {
        if (route.isEmpty() || !(route.get(route.size() - 1) instanceof TronconDePiste tp)) {
            return null;
        }
        return tp.getPiste();
    }

    /** Une piste est libre si elle n'a pas été faite, ou si l'on est en train de la descendre. */
    private static boolean pisteLibre(Liaison a, Set<Piste> faites, Piste enCours) {
        return !(a instanceof TronconDePiste tp) || !faites.contains(tp.getPiste()) || tp.getPiste() == enCours;
    }

    /**
     * Complément de la règle gloutonne quand le meilleur rapport gain/durée est nul : plus court chemin (Dijkstra,
     * sans piste déjà faite) vers le point le plus proche d'où part un tronçon d'une piste libre, suivi de ce
     * tronçon, à condition qu'il reste le temps de revenir et que l'option « pistes variées » reste respectée.
     *
     * @return les liaisons à ajouter, ou null s'il n'y en a pas
     */
    private List<Liaison> versPisteLibre(Point x, Point cible, Set<Piste> faites, List<Liaison> route, int reste) {
        int n = graphe.nbPoints();
        int[] dist = new int[n];
        Arrays.fill(dist, Integer.MAX_VALUE);
        Liaison[] pred = new Liaison[n];
        boolean[] fini = new boolean[n];
        dist[x.getIndice()] = 0;
        PriorityQueue<int[]> tas = new PriorityQueue<>((p, q) -> p[0] != q[0] ? Integer.compare(p[0], q[0])
                : Integer.compare(p[1], q[1]));
        tas.add(new int[]{0, x.getIndice()});
        while (!tas.isEmpty()) {
            int[] e = tas.poll();
            int u = e[1];
            if (fini[u] || dist[u] > reste) {
                continue;
            }
            fini[u] = true;
            List<Liaison> chemin = new ArrayList<>();
            for (int v = u; v != x.getIndice(); v = pred[v].getOrigine().getIndice()) {
                chemin.add(pred[v]);
            }
            Collections.reverse(chemin);
            for (Liaison b : graphe.sortantes(u)) {
                if (!(b instanceof TronconDePiste tb) || !filtre.test(b) || faites.contains(tb.getPiste())) {
                    continue;
                }
                List<Liaison> essai = new ArrayList<>(chemin);
                essai.add(b);
                Set<Piste> apres = new HashSet<>(faites);
                for (Liaison a : essai) {
                    if (a instanceof TronconDePiste tp) {
                        apres.add(tp.getPiste());
                    }
                }
                int d = dist[u] + dureeArrondie(b);
                int ret = cible == null ? 0 : dureeRetour(b.getExtremite(), cible, apres);
                List<Liaison> complet = new ArrayList<>(route);
                complet.addAll(essai);
                if (ret >= 0 && d + ret <= reste && pistesVariees(complet)) {
                    return essai;
                }
            }
            for (Liaison a : graphe.sortantes(u)) {
                if (!filtre.test(a) || (a instanceof TronconDePiste tp && faites.contains(tp.getPiste()))) {
                    continue;
                }
                int v = a.getExtremite().getIndice();
                int nd = dist[u] + dureeArrondie(a);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    pred[v] = a;
                    tas.add(new int[]{nd, v});
                }
            }
        }
        return null;
    }

    /** Gain du meilleur tronçon libre qui part de l'extrémité de a (regard d'un pas en avant). */
    private double gainSuivant(Liaison a, Set<Piste> faites, ObjectifParcours objectif) {
        double best = 0;
        for (Liaison b : graphe.sortantes(a.getExtremite().getIndice())) {
            if (b instanceof TronconDePiste tp && filtre.test(b) && !faites.contains(tp.getPiste())) {
                best = Math.max(best, gain(b, !a.estRemontee(), objectif));
            }
        }
        return best;
    }

    /** Durée minimale (arrondie) de x à cible sans piste déjà faite, ou -1 (garde-fou de retour). */
    private int dureeRetour(Point x, Point cible, Set<Piste> faites) {
        List<Liaison> c = cheminRetour(x, cible, faites);
        return c == null ? -1 : c.stream().mapToInt(this::dureeArrondie).sum();
    }

    /** Plus court chemin (durées arrondies) de x à cible sans piste déjà faite (Dijkstra). */
    private List<Liaison> cheminRetour(Point x, Point cible, Set<Piste> faites) {
        int n = graphe.nbPoints();
        int[] dist = new int[n];
        Arrays.fill(dist, Integer.MAX_VALUE);
        Liaison[] pred = new Liaison[n];
        dist[x.getIndice()] = 0;
        PriorityQueue<int[]> tas = new PriorityQueue<>((p, q) -> p[0] != q[0] ? Integer.compare(p[0], q[0])
                : Integer.compare(p[1], q[1]));
        tas.add(new int[]{0, x.getIndice()});
        while (!tas.isEmpty()) {
            int[] e = tas.poll();
            int u = e[1];
            if (e[0] > dist[u]) {
                continue;
            }
            if (u == cible.getIndice()) {
                break;
            }
            for (Liaison a : graphe.sortantes(u)) {
                if (!filtre.test(a) || (a instanceof TronconDePiste tp && faites.contains(tp.getPiste()))) {
                    continue;
                }
                int v = a.getExtremite().getIndice();
                int nd = dist[u] + dureeArrondie(a);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    pred[v] = a;
                    tas.add(new int[]{nd, v});
                }
            }
        }
        if (dist[cible.getIndice()] == Integer.MAX_VALUE) {
            return null;
        }
        List<Liaison> l = new ArrayList<>();
        for (int v = cible.getIndice(); v != x.getIndice(); v = pred[v].getOrigine().getIndice()) {
            l.add(pred[v]);
        }
        Collections.reverse(l);
        return l;
    }

    /** Amélioration locale : insère la meilleure petite boucle tant que le gain augmente et que la durée le permet. */
    private List<Liaison> ameliorer(List<Liaison> route, int duree, ObjectifParcours objectif, Point depart) {
        List<Liaison> cur = new ArrayList<>(route);
        boolean progres = true;
        while (progres) {
            progres = false;
            int total = cur.stream().mapToInt(this::dureeArrondie).sum();
            double gainActuel = gain(cur, objectif);
            List<Liaison> meilleure = null;
            double meilleurGain = gainActuel;
            for (int i = 0; i <= cur.size(); i++) {
                Point p = i == 0 ? depart : cur.get(i - 1).getExtremite();
                for (List<Liaison> boucle : boucles(p, duree - total, 4)) {
                    List<Liaison> essai = new ArrayList<>(cur.subList(0, i));
                    essai.addAll(boucle);
                    essai.addAll(cur.subList(i, cur.size()));
                    double g = gain(essai, objectif);
                    if (g > meilleurGain + 1e-9 && pistesVariees(essai)) {
                        meilleurGain = g;
                        meilleure = essai;
                    }
                }
            }
            if (meilleure != null) {
                cur = meilleure;
                progres = true;
            }
        }
        return cur;
    }

    /** Boucles p → p d'au plus k liaisons et d'au plus « reste » minutes (recherche en profondeur bornée). */
    private List<List<Liaison>> boucles(Point p, int reste, int k) {
        List<List<Liaison>> res = new ArrayList<>();
        bouclesRec(p, p, reste, k, new ArrayList<>(), res);
        return res;
    }

    private void bouclesRec(Point p, Point u, int reste, int k, List<Liaison> acc, List<List<Liaison>> res) {
        if (k == 0) {
            return;
        }
        for (Liaison a : graphe.sortantes(u.getIndice())) {
            int da = dureeArrondie(a);
            if (!filtre.test(a) || da > reste) {
                continue;
            }
            acc.add(a);
            if (a.getExtremite() == p) {
                res.add(new ArrayList<>(acc));
            } else {
                bouclesRec(p, a.getExtremite(), reste - da, k - 1, acc, res);
            }
            acc.remove(acc.size() - 1);
        }
    }

    /** @return vrai si chaque piste apparaît dans une seule suite continue de tronçons (option « pistes variées ») */
    public static boolean pistesVariees(List<Liaison> l) {
        Set<Piste> fermees = new HashSet<>();
        Piste enCours = null;
        for (Liaison a : l) {
            Piste p = a instanceof TronconDePiste tp ? tp.getPiste() : null;
            if (p != enCours) {
                if (enCours != null) {
                    fermees.add(enCours);
                }
                if (p != null && fermees.contains(p)) {
                    return false;
                }
                enCours = p;
            }
        }
        return true;
    }

    // ================================================================== recherche exhaustive

    /**
     * Recherche exhaustive de tous les parcours de durée au plus D (durées arrondies), pour comparaison sur un petit
     * domaine (exponentielle). Départage : gain maximal, puis durée la plus courte.
     *
     * @param variees vrai pour l'option « pistes variées »
     * @return le meilleur parcours de gain positif, ou null
     */
    public Parcours exhaustif(Point s, int duree, ObjectifParcours objectif, FinParcours fin, Point arrivee,
                              boolean variees) {
        verifierDuree(duree);
        Point cible = switch (fin) {
            case RETOUR_DEPART -> s;
            case POINT_IMPOSE -> arrivee;
            case LIBRE -> null;
        };
        Exhaustif e = new Exhaustif(objectif, cible, variees);
        e.explorer(s, duree, 0, new ArrayList<>());
        return e.meilleur == null ? null : parcours(e.meilleur, objectif);
    }

    /** Nombre de parcours examinés par la dernière recherche exhaustive. */
    private long examines;

    /** @return le nombre de parcours examinés par la dernière recherche exhaustive */
    public long getExamines() {
        return examines;
    }

    private final class Exhaustif {
        final ObjectifParcours objectif;
        final Point cible;
        final boolean variees;
        List<Liaison> meilleur;
        double meilleurGain;
        int meilleureDuree;

        Exhaustif(ObjectifParcours objectif, Point cible, boolean variees) {
            this.objectif = objectif;
            this.cible = cible;
            this.variees = variees;
            examines = 0;
        }

        void explorer(Point u, int reste, int t, List<Liaison> acc) {
            examines++;
            if (!acc.isEmpty() && (cible == null || u == cible)) {
                double g = gain(acc, objectif);
                if (g > meilleurGain + 1e-9 || (meilleur != null && Math.abs(g - meilleurGain) <= 1e-9
                        && t < meilleureDuree)) {
                    meilleurGain = g;
                    meilleureDuree = t;
                    meilleur = new ArrayList<>(acc);
                }
            }
            for (Liaison a : graphe.sortantes(u.getIndice())) {
                int da = dureeArrondie(a);
                if (!filtre.test(a) || da > reste) {
                    continue;
                }
                acc.add(a);
                if (!variees || pistesVariees(acc)) {
                    explorer(a.getExtremite(), reste - da, t + da, acc);
                }
                acc.remove(acc.size() - 1);
            }
        }
    }
}
