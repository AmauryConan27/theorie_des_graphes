package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseAccessibilite;
import snowride.modele.DomaineSkiable;
import snowride.modele.NiveauUsager;
import snowride.modele.Point;
import snowride.modele.SimulationFermeture;
import snowride.modele.StatutAcces;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Accessibilité (P5) et simulation (P6) : U-11, U-12, F-50 à F-53. */
class AccessibiliteTest {
    private final DomaineSkiable d = Donnees.arolles();
    private final GrapheDomaine g = new GrapheDomaine(d);
    private final AnalyseurAccessibilite a = new AnalyseurAccessibilite(g);

    private static List<String> ids(List<Point> l) {
        return l.stream().map(Point::getIdentifiant).toList();
    }

    @Test
    @DisplayName("U-11 Parcours en largeur direct depuis FN, tout ouvert : les 5 points")
    void u11() {
        boolean[] vu = a.atteints(List.of(d.point("FN")), FiltreLiaison.ouvertes(), AnalyseurAccessibilite.Sens.DIRECT);
        for (boolean b : vu) {
            assertTrue(b);
        }
        assertEquals(5, vu.length);
    }

    @Test
    @DisplayName("U-12 Parcours en largeur transposé : les 5 points ont un retour vers FN")
    void u12() {
        boolean[] vu = a.atteints(List.of(d.point("FN")), FiltreLiaison.ouvertes(), AnalyseurAccessibilite.Sens.TRANSPOSE);
        for (boolean b : vu) {
            assertTrue(b);
        }
    }

    @Test
    @DisplayName("F-50 Tout ouvert : tous les points accessibles et avec retour ; 4 secteurs accessibles")
    void f50() {
        AnalyseAccessibilite r = a.analyser(List.of(), null);
        assertTrue(r.pointsInaccessibles().isEmpty());
        assertTrue(r.pointsSansRetour().isEmpty());
        assertEquals(4, r.getSecteurs().size());
        assertTrue(r.getSecteurs().stream().allMatch(s -> s.getStatut() == StatutAcces.ACCESSIBLE));
    }

    @Test
    @DisplayName("F-51 / R-26 Simuler la fermeture du TSD du Lac : CL et BG inaccessibles, secteur Crête du Lac nommé, aucun point sans retour, état réel inchangé")
    void f51() {
        SimulationFermeture s = a.simuler(List.of(d.remontee("R_LAC")));
        assertEquals(List.of("CL", "BG"), ids(s.devenusInaccessibles()));
        assertEquals(List.of("Crête du Lac"), s.secteursCoupes().stream().map(x -> x.getNom()).toList());
        assertTrue(s.perdentRetour().isEmpty());
        assertTrue(d.remontee("R_LAC").isOuvert());
    }

    @Test
    @DisplayName("F-52 / R-25 Fermer Mélèzes : PL, CL et BG perdent leur retour vers le front de neige")
    void f52() {
        SimulationFermeture s = a.simuler(List.of(d.piste("P_MELEZES")));
        assertEquals(List.of("PL", "CL", "BG"), ids(s.perdentRetour()));
    }

    @Test
    @DisplayName("F-53 Débutant, tout ouvert : tous les points accessibles, seul le front de neige a un retour")
    void f53() {
        AnalyseAccessibilite r = a.analyser(List.of(), AnalyseurAccessibilite.profilDuNiveau(NiveauUsager.DEBUTANT));
        assertTrue(r.pointsInaccessibles().isEmpty());
        assertEquals(List.of("CC", "PL", "CL", "BG"), ids(r.pointsSansRetour()));
    }
}
