package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.DomaineSkiable;
import snowride.modele.FinParcours;
import snowride.modele.Liaison;
import snowride.modele.ObjectifParcours;
import snowride.modele.Parcours;
import snowride.modele.Profil;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Parcours de glisse (P4) : F-30 à F-35, R-20 ; Les Arolles, intermédiaire, depuis FN. */
class ParcoursTest {
    private final DomaineSkiable d = Donnees.arolles();
    private final GrapheDomaine g = new GrapheDomaine(d);
    private final Profil p = Profil.parDefaut();
    private final GenerateurParcours gen = new GenerateurParcours(g, Donnees.vitesses(), p.getNiveau(),
            FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(p)), LocalDateTime.now());

    static String decrire(Parcours r) {
        return r.getLiaisons().stream().map(Liaison::toString).toList() + " ; gain " + r.getGain() + " ; "
                + r.nbDescentes() + " descente(s) ; " + r.distanceSkiee() + " m skiés ; " + r.deniveleDescendu()
                + " m de dénivelé ; " + r.getDureeArrondie() + " min (arrondi), " + String.format("%.2f", r.dureeTotale())
                + " min (réel)";
    }

    @Test
    @DisplayName("F-30 60 min, retour : 4 descentes (4 fois TK du Plan -> Mélèzes), 52 min")
    void f30() {
        Parcours r = gen.optimal(d.point("FN"), 60, ObjectifParcours.NB_DESCENTES);
        System.out.println("F-30 : " + decrire(r));
        assertEquals(4, r.nbDescentes());
        assertEquals(52, r.getDureeArrondie());
        assertEquals(8, r.getLiaisons().size());
        for (int i = 0; i < 8; i += 2) {
            assertEquals("R_PLAN", r.getLiaisons().get(i).getIdentifiant());
            assertEquals("P_MELEZES#1", r.getLiaisons().get(i + 1).getIdentifiant());
        }
        assertEquals("FN", r.arrivee().getIdentifiant());
    }

    @Test
    @DisplayName("F-31 30 min : 2 descentes, 26 min, jamais plus de 30 min")
    void f31() {
        Parcours r = gen.optimal(d.point("FN"), 30, ObjectifParcours.NB_DESCENTES);
        System.out.println("F-31 : " + decrire(r));
        assertEquals(2, r.nbDescentes());
        assertEquals(26, r.getDureeArrondie());
        assertTrue(r.getDureeArrondie() <= 30);
    }

    @Test
    @DisplayName("F-32 / R-20 10 min : aucun parcours ; durée minimale 13 min")
    void f32() {
        assertNull(gen.optimal(d.point("FN"), 10, ObjectifParcours.NB_DESCENTES));
        assertEquals(13, gen.dureeMinimale(d.point("FN"), ObjectifParcours.NB_DESCENTES, FinParcours.RETOUR_DEPART, null));
    }

    @Test
    @DisplayName("F-33 60 min, objectif distance : gain maximal, égal à celui de la recherche exhaustive")
    void f33() {
        Parcours dp = gen.optimal(d.point("FN"), 60, ObjectifParcours.DISTANCE);
        Parcours ex = gen.exhaustif(d.point("FN"), 60, ObjectifParcours.DISTANCE, FinParcours.RETOUR_DEPART, null, false);
        System.out.println("F-33 programmation dynamique : " + decrire(dp));
        System.out.println("F-33 recherche exhaustive (" + gen.getExamines() + " parcours examinés) : " + decrire(ex));
        assertEquals(ex.getGain(), dp.getGain(), 1e-9);
        assertTrue(dp.getDureeArrondie() <= 60);
    }

    @Test
    @DisplayName("F-34 60 min, pistes variées : aucune piste deux fois, retour à FN, gain comparé à l'optimum exhaustif")
    void f34() {
        Parcours h = gen.varie(d.point("FN"), 60);
        Parcours ex = gen.exhaustif(d.point("FN"), 60, ObjectifParcours.NB_DESCENTES, FinParcours.RETOUR_DEPART, null, true);
        System.out.println("F-34 heuristique : " + decrire(h));
        System.out.println("F-34 recherche exhaustive (" + gen.getExamines() + " parcours examinés) : " + decrire(ex));
        System.out.println("F-34 écart : " + (ex.getGain() - h.getGain()) + " descente(s)");
        assertTrue(GenerateurParcours.pistesVariees(h.getLiaisons()));
        assertEquals("FN", h.arrivee().getIdentifiant());
        assertTrue(h.getDureeArrondie() <= 60);
        assertTrue(h.getGain() <= ex.getGain() + 1e-9);
    }

    @Test
    @DisplayName("F-35 20 min, fin libre : parcours valide, durée au plus 20 min")
    void f35() {
        Parcours r = gen.optimal(d.point("FN"), 20, ObjectifParcours.NB_DESCENTES, FinParcours.LIBRE, null);
        System.out.println("F-35 : " + decrire(r));
        assertTrue(r.getDureeArrondie() <= 20);
        assertEquals("FN", r.depart().getIdentifiant());
        List<Liaison> l = r.getLiaisons();
        for (int i = 1; i < l.size(); i++) {
            assertSame(l.get(i - 1).getExtremite(), l.get(i).getOrigine());
        }
    }

    @Test
    @DisplayName("Comparaison : la programmation dynamique égale la recherche exhaustive (3 objectifs, 3 fins, 20 à 60 min)")
    void dpEgaleExhaustif() {
        for (ObjectifParcours o : ObjectifParcours.values()) {
            for (FinParcours f : FinParcours.values()) {
                for (int D = 20; D <= 60; D += 20) {
                    Parcours a = gen.optimal(d.point("FN"), D, o, f, d.point("PL"));
                    Parcours b = gen.exhaustif(d.point("FN"), D, o, f, d.point("PL"), false);
                    assertEquals(b == null ? 0 : b.getGain(), a == null ? 0 : a.getGain(), 1e-9, o + " " + f + " " + D);
                }
            }
        }
    }
}
