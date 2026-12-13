package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.NiveauUsager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Extension EXT-1 : front de Pareto (durée, difficulté, remontées) et compromis pondéré. */
class MulticritereTest {

    @Test
    @DisplayName("EXT-1 CC -> FN, expert, toutes pistes : front = Chamois (rouge, 6,24 min) et Marmottes + Mélèzes (bleue, 8,14 min)")
    void frontCcFn() {
        DomaineSkiable d = Donnees.arolles();
        CalculateurMulticritere m = new CalculateurMulticritere(new GrapheDomaine(d), Donnees.vitesses(),
                NiveauUsager.EXPERT, LocalDateTime.now());
        List<Itineraire> front = m.paretoOptimaux(d.point("CC"), d.point("FN"), FiltreLiaison.ouvertes()
                .and(l -> !l.getIdentifiant().endsWith("~D")));
        front.forEach(i -> ItineraireTest.afficher("EXT-1 front", i));
        assertEquals(2, front.size());
        assertEquals(List.of("Chamois (CC -> FN)"), ItineraireTest.noms(front.get(0)));
        assertEquals(6.24, front.get(0).dureeTotale(), 0.01);
        assertEquals(List.of("Les Marmottes (CC -> PL)", "Mélèzes (PL -> FN)"), ItineraireTest.noms(front.get(1)));
        assertEquals(8.14, front.get(1).dureeTotale(), 0.01);
        assertSame(front.get(0), CalculateurMulticritere.meilleurCompromis(front, 0));
        assertSame(front.get(1), CalculateurMulticritere.meilleurCompromis(front, 2));
    }

    @Test
    @DisplayName("EXT-1 Aucun élément du front n'est dominé, et le plus rapide égale le Dijkstra durée")
    void nonDomines() {
        DomaineSkiable d = Donnees.domaine("meribel_chaudanne.txt");
        GrapheDomaine g = new GrapheDomaine(d);
        CalculateurMulticritere m = new CalculateurMulticritere(g, Donnees.vitesses(), NiveauUsager.EXPERT, LocalDateTime.now());
        List<Itineraire> front = m.paretoOptimaux(d.point("SAULIRE"), d.point("CHAUDANNE"), FiltreLiaison.ouvertes());
        front.forEach(i -> ItineraireTest.afficher("EXT-1 Méribel Saulire -> Chaudanne", i));
        assertFalse(front.isEmpty());
        for (Itineraire a : front) {
            for (Itineraire b : front) {
                if (a != b) {
                    boolean domine = b.dureeTotale() <= a.dureeTotale() + 1e-9
                            && rang(b) <= rang(a) && b.nbRemontees() <= a.nbRemontees();
                    assertFalse(domine);
                }
            }
        }
        Itineraire dij = new CalculateurItineraire(g, Donnees.vitesses(), NiveauUsager.EXPERT, LocalDateTime.now())
                .itineraire(d.point("SAULIRE"), d.point("CHAUDANNE"), snowride.modele.Critere.DUREE, FiltreLiaison.ouvertes());
        assertEquals(dij.dureeTotale(), front.get(0).dureeTotale(), 1e-9);
    }

    private static int rang(Itineraire i) {
        return i.niveauMax() == null ? 0 : i.niveauMax().ordinal() + 1;
    }
}
