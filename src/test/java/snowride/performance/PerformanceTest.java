package snowride.performance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.algo.AnalyseurAccessibilite;
import snowride.algo.AnalyseurCapacite;
import snowride.algo.CalculateurItineraire;
import snowride.algo.GenerateurParcours;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseAccessibilite;
import snowride.modele.AnalyseCapacite;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.FinParcours;
import snowride.modele.Itineraire;
import snowride.modele.NiveauUsager;
import snowride.modele.ObjectifParcours;
import snowride.modele.Parcours;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.TypeGlisse;
import snowride.persistance.GenerateurDomaine;

import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de performance P-01 à P-04 (livrable 4, section 8 ; ENF-06). Les temps dépendent de la machine : ils sont
 * affichés pour le rapport ; les assertions ne vérifient que les seuils du livrable 4.
 */
class PerformanceTest {

    private static String ms(long nanos) {
        return String.format(Locale.FRANCE, "%.2f ms", nanos / 1e6);
    }

    @Test
    @DisplayName("B4 Générateur : graine fixe, même fichier ; 200 points, 400 tronçons ; tous les points accessibles et avec retour")
    void generateur() throws Exception {
        String a = GenerateurDomaine.generer(200, 400, GenerateurDomaine.GRAINE);
        assertEquals(a, GenerateurDomaine.generer(200, 400, GenerateurDomaine.GRAINE));
        assertEquals(a, Files.readString(Donnees.DOSSIER.resolve("grand_domaine.txt")), "donnees/grand_domaine.txt à jour");
        DomaineSkiable d = Donnees.domaine("grand_domaine.txt");
        GrapheDomaine g = new GrapheDomaine(d);
        assertEquals(200, g.nbPoints());
        assertEquals(400, d.getPistes().stream().mapToInt(p -> p.getTroncons().size()).sum());
        AnalyseAccessibilite r = new AnalyseurAccessibilite(g).analyser(List.of(), null);
        assertTrue(r.pointsInaccessibles().isEmpty());
        assertTrue(r.pointsSansRetour().isEmpty());
        System.out.println("B4 : " + g.nbPoints() + " points, " + g.nbLiaisons() + " arcs (" + d.getRemontees().size()
                + " remontées, " + d.getPistes().size() + " pistes) ; fortement connexe");
    }

    /** 100 itinéraires entre points tirés au hasard (graine fixe). */
    private static void itineraires(String id, DomaineSkiable d) {
        GrapheDomaine g = new GrapheDomaine(d);
        CalculateurItineraire c = new CalculateurItineraire(g, Donnees.vitesses(), NiveauUsager.EXPERT, LocalDateTime.now());
        var f = FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(new Profil(NiveauUsager.EXPERT, TypeGlisse.SKI)));
        Random rnd = new Random(42);
        long max = 0;
        long total = 0;
        int trouves = 0;
        for (int k = 0; k < 100; k++) {
            Point s = g.point(rnd.nextInt(g.nbPoints()));
            Point t = g.point(rnd.nextInt(g.nbPoints()));
            long t0 = System.nanoTime();
            Itineraire it = c.itineraire(s, t, Critere.DUREE, f);
            long dt = System.nanoTime() - t0;
            max = Math.max(max, dt);
            total += dt;
            if (it != null) {
                trouves++;
            }
        }
        System.out.println(id + " : " + g.nbPoints() + " points, " + g.nbLiaisons() + " arcs ; 100 itinéraires ("
                + trouves + " trouvés) ; moyenne " + ms(total / 100) + ", maximum " + ms(max) + " (premier appel compris)");
        assertTrue(max < 1_000_000_000L, "moins d'une seconde par itinéraire");
    }

    /** Parcours de 240 min, trois objectifs, programmation dynamique et heuristique. */
    private static void parcours(String id, DomaineSkiable d, Point s) {
        GrapheDomaine g = new GrapheDomaine(d);
        GenerateurParcours gen = new GenerateurParcours(g, Donnees.vitesses(), NiveauUsager.EXPERT,
                FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(new Profil(NiveauUsager.EXPERT, TypeGlisse.SKI))),
                LocalDateTime.now());
        for (ObjectifParcours o : ObjectifParcours.values()) {
            long t0 = System.nanoTime();
            Parcours p = gen.optimal(s, 240, o, FinParcours.RETOUR_DEPART, null);
            long dt = System.nanoTime() - t0;
            System.out.println(id + " : programmation dynamique, " + o.libelle() + ", 240 min : " + ms(dt) + " ; gain "
                    + String.format(Locale.FRANCE, "%.0f", p.getGain()) + ", " + p.getLiaisons().size() + " liaisons, "
                    + p.getDureeArrondie() + " min");
            assertTrue(dt < 5_000_000_000L, "quelques secondes au plus");
        }
        long t0 = System.nanoTime();
        Parcours h = gen.varie(s, 240);
        long dt = System.nanoTime() - t0;
        System.out.println(id + " : heuristique « pistes variées », 240 min : " + ms(dt) + " ; "
                + (h == null ? "aucun parcours" : h.nbDescentes() + " descentes, " + h.getDureeArrondie() + " min"));
        assertTrue(dt < 5_000_000_000L, "quelques secondes au plus");
    }

    @Test
    @DisplayName("P-01 Domaine généré (200 points, 400 tronçons) : 100 itinéraires, moins d'une seconde chacun")
    void p01() {
        itineraires("P-01", Donnees.domaine("grand_domaine.txt"));
    }

    @Test
    @DisplayName("P-02 Domaine généré : parcours de 240 min, quelques secondes au plus")
    void p02() {
        DomaineSkiable d = Donnees.domaine("grand_domaine.txt");
        parcours("P-02", d, d.point("G0"));
    }

    @Test
    @DisplayName("P-03 Domaine généré : flot maximal pour tous les points, temps mesuré, comparé à O(n × m²)")
    void p03() {
        DomaineSkiable d = Donnees.domaine("grand_domaine.txt");
        GrapheDomaine g = new GrapheDomaine(d);
        long t0 = System.nanoTime();
        AnalyseCapacite a = new AnalyseurCapacite(g).analyser();
        long dt = System.nanoTime() - t0;
        int n = g.nbPoints() + 2;
        int m = g.nbLiaisons() + d.frontsDeNeige().size();
        double borne = (double) n * m * m;
        System.out.println("P-03 : analyse complète (" + a.getFlotParPoint().size() + " points + "
                + a.getFlotParSecteur().size() + " secteurs, soit " + (a.getFlotParPoint().size() + a.getFlotParSecteur().size())
                + " flots maximaux) : " + ms(dt) + " ; réseau n = " + n + ", m = " + m + ", n × m² = "
                + String.format(Locale.FRANCE, "%.2e", borne) + " par flot");
        assertEquals(198, a.getFlotParPoint().size());
    }

    @Test
    @DisplayName("P-04 Méribel (meribel_chaudanne.txt) : mêmes seuils que P-01 et P-02")
    void p04() {
        DomaineSkiable d = Donnees.domaine("meribel_chaudanne.txt");
        itineraires("P-04", d);
        parcours("P-04", d, d.point("CHAUDANNE"));
    }
}
