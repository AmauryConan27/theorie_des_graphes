package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.ChangementEtat;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.ElementExploitable;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.MotifFermeture;
import snowride.modele.NiveauUsager;
import snowride.modele.Profil;
import snowride.modele.TypeGlisse;
import snowride.modele.TypeInfrastructure;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Calculs d'itinéraires du livrable 4 (section 5.2 et 5.3) sur Les Arolles, état vide, sauf mention. */
class ItineraireTest {

    static List<String> noms(Itineraire it) {
        return it.etapes().stream().map(e -> e.get(0).toString()).toList();
    }

    static void afficher(String id, Itineraire it) {
        System.out.printf("%s : %s ; %.2f min ; %.1f km ; %d remontée(s)%n", id, noms(it), it.dureeTotale(),
                it.distance() / 1000.0, it.nbRemontees());
    }

    private final DomaineSkiable d = Donnees.arolles();
    private final GrapheDomaine g = new GrapheDomaine(d);

    private CalculateurItineraire calc(NiveauUsager n) {
        return new CalculateurItineraire(g, Donnees.vitesses(), n, LocalDateTime.now());
    }

    private Predicate<Liaison> filtre(Profil p) {
        return FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(p));
    }

    private Itineraire it(String s, String t, Critere c, Profil p) {
        return calc(p.getNiveau()).itineraire(d.point(s), d.point(t), c, filtre(p));
    }

    private void fermer(ElementExploitable e) {
        e.appliquer(new ChangementEtat(e, LocalDateTime.now(), false, MotifFermeture.AUTRE, "test"));
    }

    @Test
    @DisplayName("F-10 FN -> La Bergerie, durée : TK du Plan -> TSD du Lac -> Edelweiss ; 16,3 min, 4,0 km, 2 remontées")
    void f10() {
        Itineraire r = it("FN", "BG", Critere.DUREE, Profil.parDefaut());
        afficher("F-10", r);
        assertEquals(List.of("TK du Plan", "TSD du Lac", "Edelweiss (CL -> BG)"), noms(r));
        assertEquals(16.3, r.dureeTotale(), 0.1);
        assertEquals(4000, r.distance());
        assertEquals(2, r.nbRemontees());
    }

    @Test
    @DisplayName("F-11 Critère remontées : TK du Plan -> TSD du Lac -> Bergerie ; 2 remontées ; 3,8 km départage")
    void f11() {
        Itineraire r = it("FN", "BG", Critere.NB_REMONTEES, Profil.parDefaut());
        afficher("F-11", r);
        assertEquals(List.of("TK du Plan", "TSD du Lac", "Bergerie (CL -> BG)"), noms(r));
        assertEquals(2, r.nbRemontees());
        assertEquals(3800, r.distance());
    }

    @Test
    @DisplayName("F-12 Critère distance : TK du Plan -> TSD du Lac -> Bergerie ; 3,8 km ; 16,6 min")
    void f12() {
        Itineraire r = it("FN", "BG", Critere.DISTANCE, Profil.parDefaut());
        afficher("F-12", r);
        assertEquals(List.of("TK du Plan", "TSD du Lac", "Bergerie (CL -> BG)"), noms(r));
        assertEquals(3800, r.distance());
        assertEquals(16.6, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-13 CC -> FN : intermédiaire Les Marmottes -> Mélèzes 15,2 min ; expert Chamois 6,24 min")
    void f13() {
        Itineraire i = it("CC", "FN", Critere.DUREE, Profil.parDefaut());
        Itineraire e = it("CC", "FN", Critere.DUREE, new Profil(NiveauUsager.EXPERT, TypeGlisse.SKI));
        afficher("F-13 intermédiaire", i);
        afficher("F-13 expert", e);
        assertEquals(List.of("Les Marmottes (CC -> PL)", "Mélèzes (PL -> FN)"), noms(i));
        assertEquals(15.2, i.dureeTotale(), 0.1);
        assertEquals(List.of("Chamois (CC -> FN)"), noms(e));
        assertEquals(6.24, e.dureeTotale(), 0.01);
    }

    @Test
    @DisplayName("F-14 Snowboard FN -> BG : TC de l'Aiguille -> Les Marmottes -> TSD du Lac -> Edelweiss ; 27,7 min")
    void f14() {
        Itineraire r = it("FN", "BG", Critere.DUREE, new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SNOWBOARD));
        afficher("F-14", r);
        assertEquals(List.of("TC de l'Aiguille", "Les Marmottes (CC -> PL)", "TSD du Lac", "Edelweiss (CL -> BG)"), noms(r));
        assertEquals(27.7, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-15 FN -> BG en évitant TK du Plan : même résultat que F-14, 27,7 min")
    void f15() {
        Predicate<Liaison> f = filtre(Profil.parDefaut()).and(FiltreLiaison.sauf(List.of(d.remontee("R_PLAN"))));
        Itineraire r = calc(NiveauUsager.INTERMEDIAIRE).itineraire(d.point("FN"), d.point("BG"), Critere.DUREE, f);
        afficher("F-15", r);
        assertEquals(List.of("TC de l'Aiguille", "Les Marmottes (CC -> PL)", "TSD du Lac", "Edelweiss (CL -> BG)"), noms(r));
        assertEquals(27.7, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-16 CC -> FN, étape La Bergerie : Les Marmottes, TSD du Lac, Edelweiss, Clairière, Mélèzes ; 29,5 min, 1 remontée")
    void f16() {
        CalculateurItineraire c = calc(NiveauUsager.INTERMEDIAIRE);
        Predicate<Liaison> f = filtre(Profil.parDefaut());
        Itineraire r = c.itineraire(d.point("CC"), d.point("BG"), Critere.DUREE, f)
                .suivi(c.itineraire(d.point("BG"), d.point("FN"), Critere.DUREE, f));
        afficher("F-16", r);
        assertEquals(List.of("Les Marmottes (CC -> PL)", "TSD du Lac", "Edelweiss (CL -> BG)",
                "Clairière (BG -> PL)", "Mélèzes (PL -> FN)"), noms(r));
        assertEquals(29.5, r.dureeTotale(), 0.1);
        assertEquals(1, r.nbRemontees());
    }

    @Test
    @DisplayName("F-19 Débutant CC -> FN : aucun itinéraire dans le profil ; assouplissement : descente en TC de l'Aiguille (1 hors profil, 9 min)")
    void f19() {
        Profil deb = new Profil(NiveauUsager.DEBUTANT, TypeGlisse.SKI);
        CalculateurItineraire c = calc(NiveauUsager.DEBUTANT);
        assertNull(c.itineraire(d.point("CC"), d.point("FN"), Critere.DUREE, filtre(deb)));
        assertTrue(c.atteignable(d.point("CC"), d.point("FN"), FiltreLiaison.ouvertes()), "cause : profil");
        Itineraire r = c.assoupli(d.point("CC"), d.point("FN"), deb);
        afficher("F-19", r);
        assertEquals(List.of("TC de l'Aiguille (descente)"), noms(r));
        assertEquals(1, r.getNbHorsProfil());
        assertEquals(9.0, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-20 / R-22 egalite.txt, Haut -> Bas : Piste A, même après 10 exécutions")
    void f20() {
        DomaineSkiable e = Donnees.domaine("egalite.txt");
        GrapheDomaine ge = new GrapheDomaine(e);
        for (int k = 0; k < 10; k++) {
            Itineraire r = new CalculateurItineraire(ge, Donnees.vitesses(), NiveauUsager.INTERMEDIAIRE, LocalDateTime.now())
                    .itineraire(e.point("HAUT"), e.point("BAS"), Critere.DUREE, FiltreLiaison.ouvertes());
            assertEquals("Piste A", r.getLiaisons().get(0).getElement().getNom());
        }
    }

    @Test
    @DisplayName("F-25 Restaurant depuis CC : La Bergerie, Les Marmottes -> TSD du Lac -> Edelweiss, 18,7 min")
    void f25() {
        Itineraire r = calc(NiveauUsager.INTERMEDIAIRE).servicePlusProche(d.point("CC"), TypeInfrastructure.RESTAURANT,
                filtre(Profil.parDefaut()));
        afficher("F-25", r);
        assertEquals("BG", r.arrivee().getIdentifiant());
        assertEquals(List.of("Les Marmottes (CC -> PL)", "TSD du Lac", "Edelweiss (CL -> BG)"), noms(r));
        assertEquals(18.7, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-26 Poste de secours depuis BG : Col des Crêtes, Clairière -> Mélèzes -> TC de l'Aiguille, 19,8 min")
    void f26() {
        Itineraire r = calc(NiveauUsager.INTERMEDIAIRE).servicePlusProche(d.point("BG"), TypeInfrastructure.POSTE_SECOURS,
                filtre(Profil.parDefaut()));
        afficher("F-26", r);
        assertEquals("CC", r.arrivee().getIdentifiant());
        assertEquals(List.of("Clairière (BG -> PL)", "Mélèzes (PL -> FN)", "TC de l'Aiguille"), noms(r));
        assertEquals(19.8, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("F-27 Sanitaires depuis PL : Front de neige, Mélèzes, 6,8 min")
    void f27() {
        Itineraire r = calc(NiveauUsager.INTERMEDIAIRE).servicePlusProche(d.point("PL"), TypeInfrastructure.SANITAIRES,
                filtre(Profil.parDefaut()));
        afficher("F-27", r);
        assertEquals(List.of("Mélèzes (PL -> FN)"), noms(r));
        assertEquals(6.8, r.dureeTotale(), 0.1);
    }

    @Test
    @DisplayName("R-17 E16 : TSD du Lac fermé, FN -> BG inaccessible ; élément fermé cité : TSD du Lac")
    void r17() {
        fermer(d.remontee("R_LAC"));
        CalculateurItineraire c = calc(NiveauUsager.INTERMEDIAIRE);
        assertNull(c.itineraire(d.point("FN"), d.point("BG"), Critere.DUREE, filtre(Profil.parDefaut())));
        assertFalse(c.atteignable(d.point("FN"), d.point("BG"), FiltreLiaison.ouvertes()), "cause : fermeture");
        List<ElementExploitable> cause = new AnalyseurAccessibilite(g).fermeturesEnCause(d.point("FN"), d.point("BG"),
                FiltreLiaison.autorisees(Profil.parDefaut()));
        assertEquals(List.of(d.remontee("R_LAC")), cause);
    }

    @Test
    @DisplayName("R-18 E17 cas_limites, snowboarder F2 -> Sommet sud : seul accès par TK Sud, proposition accepter les téléskis")
    void r18() {
        DomaineSkiable c = Donnees.domaine("cas_limites.txt");
        GrapheDomaine gc = new GrapheDomaine(c);
        Profil snow = new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SNOWBOARD);
        CalculateurItineraire calc = new CalculateurItineraire(gc, Donnees.vitesses(), snow.getNiveau(), LocalDateTime.now());
        assertNull(calc.itineraire(c.point("F2"), c.point("H2"), Critere.DUREE, FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(snow))));
        Itineraire r = calc.assoupli(c.point("F2"), c.point("H2"), snow);
        afficher("R-18", r);
        assertEquals(List.of("TK Sud"), noms(r));
        assertEquals(1, r.getNbHorsProfil());
    }

    @Test
    @DisplayName("R-19 E17 cas_limites, intermédiaire Cuvette -> front ouest : seule sortie Le Mur (noire), proposition niveau supérieur")
    void r19() {
        DomaineSkiable c = Donnees.domaine("cas_limites.txt");
        GrapheDomaine gc = new GrapheDomaine(c);
        Profil p = Profil.parDefaut();
        CalculateurItineraire calc = new CalculateurItineraire(gc, Donnees.vitesses(), p.getNiveau(), LocalDateTime.now());
        assertNull(calc.itineraire(c.point("X1"), c.point("F2"), Critere.DUREE, FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(p))));
        Itineraire r = calc.assoupli(c.point("X1"), c.point("F2"), p);
        afficher("R-19", r);
        assertEquals(List.of("Le Mur (X1 -> F2)"), noms(r));
    }
}
