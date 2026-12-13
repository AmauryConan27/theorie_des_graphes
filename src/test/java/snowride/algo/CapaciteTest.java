package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseCapacite;
import snowride.modele.ChangementEtat;
import snowride.modele.DomaineSkiable;
import snowride.modele.MotifFermeture;
import snowride.modele.Point;
import snowride.modele.ScenarioAmelioration;
import snowride.modele.TrajetRemontee;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Capacité et goulots (nouveau besoin du 25/11) : U-15, C-01 à C-09, rejoués sur AnalyseurCapacite. */
class CapaciteTest {
    private final DomaineSkiable d = Donnees.arolles();
    private final GrapheDomaine g = new GrapheDomaine(d);

    static Set<String> noms(List<TrajetRemontee> l) {
        return l.stream().map(t -> t.getRemontee().getNom()).collect(Collectors.toSet());
    }

    static void afficher(String titre, AnalyseCapacite a) {
        System.out.println("=== " + titre + " ===");
        a.getFlotParPoint().forEach((p, f) -> System.out.printf("  %-16s %6s p/h  goulots : %s%n", p.getNom(),
                f == AnalyseCapacite.ILLIMITE ? "illimité" : f, noms(a.getGoulotsParPoint().get(p))));
        a.getCriticite().forEach((r, k) -> System.out.printf("  criticité %-18s %d%n", r.getNom(), k));
    }

    private long flot(AnalyseCapacite a, String id) {
        return a.getFlotParPoint().get(d.point(id));
    }

    @Test
    @DisplayName("U-15 flotMaximal, Les Arolles, cible CL : 2 400 p/h")
    void u15() {
        assertEquals(2400, new AnalyseurCapacite(g).flotMaximal(g.indice("CL")));
    }

    @Test
    @DisplayName("C-01 Flot et goulots : CC 1 800 (TC) ; PL 2 700 (TC + TK) ; CL et BG 2 400 (TSD du Lac)")
    void c01() {
        AnalyseCapacite a = new AnalyseurCapacite(g).analyser();
        afficher("C-01 situation actuelle", a);
        assertEquals(1800, flot(a, "CC"));
        assertEquals(2700, flot(a, "PL"));
        assertEquals(2400, flot(a, "CL"));
        assertEquals(2400, flot(a, "BG"));
        assertEquals(Set.of("TC de l'Aiguille"), noms(a.getGoulotsParPoint().get(d.point("CC"))));
        assertEquals(Set.of("TC de l'Aiguille", "TK du Plan"), noms(a.getGoulotsParPoint().get(d.point("PL"))));
        assertEquals(Set.of("TSD du Lac"), noms(a.getGoulotsParPoint().get(d.point("CL"))));
        assertEquals(Set.of("TSD du Lac"), noms(a.getGoulotsParPoint().get(d.point("BG"))));
    }

    @Test
    @DisplayName("C-02 Criticité : TC de l'Aiguille et TSD du Lac limitent chacun 2 points sur 4")
    void c02() {
        AnalyseCapacite a = new AnalyseurCapacite(g).analyser();
        assertEquals(2, a.getCriticite().get(d.remontee("R_AIGUILLE")));
        assertEquals(2, a.getCriticite().get(d.remontee("R_LAC")));
        assertEquals(1, a.getCriticite().get(d.remontee("R_PLAN")));
    }

    @Test
    @DisplayName("C-03 Augmenter TK du Plan à 1 800 p/h : PL passe à 3 600 ; CL reste à 2 400")
    void c03() {
        AnalyseCapacite a = new AnalyseurCapacite(g).simuler(new ScenarioAmelioration("TK du Plan à 1 800 p/h")
                .nouveauDebit(d.remontee("R_PLAN"), 1800));
        afficher("C-03", a);
        assertEquals(3600, flot(a, "PL"));
        assertEquals(2400, flot(a, "CL"));
    }

    @Test
    @DisplayName("C-04 Remplacer TSD du Lac (3 000 p/h) : CL passe à 2 700, goulot TC + TK")
    void c04() {
        AnalyseCapacite a = new AnalyseurCapacite(g).simuler(new ScenarioAmelioration("TSD du Lac à 3 000 p/h")
                .nouveauDebit(d.remontee("R_LAC"), 3000));
        afficher("C-04", a);
        assertEquals(2700, flot(a, "CL"));
        assertEquals(Set.of("TC de l'Aiguille", "TK du Plan"), noms(a.getGoulotsParPoint().get(d.point("CL"))));
        assertEquals(0, a.getCriticite().get(d.remontee("R_LAC")));
    }

    @Test
    @DisplayName("C-05 Doubler TSD du Lac (second appareil de 2 400 p/h) : CL passe à 2 700, comme une augmentation à 4 800")
    void c05() {
        AnalyseurCapacite an = new AnalyseurCapacite(g);
        AnalyseCapacite dbl = an.simuler(new ScenarioAmelioration("TSD du Lac doublé").doubler(d.remontee("R_LAC"), 2400));
        AnalyseCapacite aug = an.simuler(new ScenarioAmelioration("TSD du Lac à 4 800").nouveauDebit(d.remontee("R_LAC"), 4800));
        afficher("C-05 doublement", dbl);
        assertEquals(2700, flot(dbl, "CL"));
        for (Point p : dbl.getFlotParPoint().keySet()) {
            assertEquals(aug.getFlotParPoint().get(p), dbl.getFlotParPoint().get(p), p.getNom());
        }
    }

    @Test
    @DisplayName("C-06 cas_limites : Sommet nord 3 600 p/h (2 400 + 1 200)")
    void c06() {
        DomaineSkiable c = Donnees.domaine("cas_limites.txt");
        AnalyseCapacite a = new AnalyseurCapacite(new GrapheDomaine(c)).analyser();
        afficher("C-06/C-07 cas limites", a);
        assertEquals(3600, a.getFlotParPoint().get(c.point("H1")));
    }

    @Test
    @DisplayName("C-07 cas_limites : Refuge isolé 0 p/h")
    void c07() {
        DomaineSkiable c = Donnees.domaine("cas_limites.txt");
        AnalyseCapacite a = new AnalyseurCapacite(new GrapheDomaine(c)).analyser();
        assertEquals(0, a.getFlotParPoint().get(c.point("Z1")));
    }

    @Test
    @DisplayName("C-08 TSD du Lac fermé : Crête du Lac et La Bergerie 0 p/h")
    void c08() {
        d.remontee("R_LAC").appliquer(new ChangementEtat(d.remontee("R_LAC"), LocalDateTime.now(), false,
                MotifFermeture.PANNE, "test"));
        AnalyseCapacite a = new AnalyseurCapacite(g).analyser();
        afficher("C-08 TSD du Lac fermé", a);
        assertEquals(0, flot(a, "CL"));
        assertEquals(0, flot(a, "BG"));
    }

    @Test
    @DisplayName("C-09 Somme des débits de la coupe minimale = flot maximal, pour toutes les analyses")
    void c09() {
        int nb = 0;
        for (String f : List.of("les_arolles.txt", "cas_limites.txt", "meribel_chaudanne.txt")) {
            DomaineSkiable dom = Donnees.domaine(f);
            GrapheDomaine gr = new GrapheDomaine(dom);
            for (int i = 0; i < gr.nbPoints(); i++) {
                ReseauCapacite r = new ReseauCapacite(gr, FiltreLiaison.ouvertes(), null);
                long flot = r.flotMaximal(List.of(i));
                if (flot < ReseauCapacite.INFINI) {
                    assertEquals(flot, r.capaciteCoupe(), f + " " + gr.point(i).getNom());
                    long somme = r.coupeMinimale().stream().mapToLong(TrajetRemontee::capacite).sum();
                    assertEquals(flot, somme, f + " " + gr.point(i).getNom());
                    nb++;
                }
            }
        }
        System.out.println("C-09 : théorème vérifié sur " + nb + " analyses");
    }
}
