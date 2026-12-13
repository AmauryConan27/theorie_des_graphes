package snowride.graphe;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Donnees;
import snowride.modele.ChangementEtat;
import snowride.modele.DomaineSkiable;
import snowride.modele.Liaison;
import snowride.modele.MotifFermeture;
import snowride.modele.NiveauUsager;
import snowride.modele.Profil;
import snowride.modele.TableVitesses;
import snowride.modele.TypeGlisse;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Tests unitaires du paquetage graphe et des durées (livrable 4, section 4) : U-01 à U-10. */
class GrapheTest {

    private final DomaineSkiable d = Donnees.arolles();
    private final GrapheDomaine g = new GrapheDomaine(d);

    private Set<String> noms(List<Liaison> l) {
        return l.stream().map(x -> x.getElement().getNom()).collect(Collectors.toSet());
    }

    private List<Liaison> acceptees(Predicate<Liaison> f) {
        return g.liaisons().stream().filter(f).toList();
    }

    @Test
    @DisplayName("U-01 GrapheDomaine : 5 sommets, 11 arcs")
    void u01() {
        assertEquals(5, g.nbPoints());
        assertEquals(11, g.nbLiaisons());
    }

    @Test
    @DisplayName("U-02 Sortantes de FN : R_AIGUILLE, R_PLAN ; entrantes de PL : R_PLAN, Les Marmottes, Grand Couloir, Clairière")
    void u02() {
        assertEquals(Set.of("TC de l'Aiguille", "TK du Plan"), noms(g.sortantes(g.indice("FN"))));
        assertEquals(2, g.sortantes(g.indice("FN")).size());
        assertEquals(Set.of("TK du Plan", "Les Marmottes", "Grand Couloir", "Clairière"), noms(g.entrantes(g.indice("PL"))));
        assertEquals(4, g.entrantes(g.indice("PL")).size());
    }

    @Test
    @DisplayName("U-03 Indices uniques de 0 à 4 ; identifiant inconnu : exception dédiée")
    void u03() {
        Set<Integer> vus = new HashSet<>();
        for (String id : List.of("FN", "CC", "PL", "CL", "BG")) {
            int i = g.indice(id);
            assertTrue(i >= 0 && i <= 4);
            assertTrue(vus.add(i));
            assertEquals(id, g.point(i).getIdentifiant());
        }
        assertThrows(IdentifiantInconnu.class, () -> g.indice("XX"));
    }

    @Test
    @DisplayName("U-04 Multigraphe : deux arcs distincts CL -> BG (Edelweiss et Bergerie)")
    void u04() {
        List<Liaison> versBG = g.sortantes(g.indice("CL")).stream()
                .filter(l -> l.getExtremite().getIdentifiant().equals("BG")).toList();
        assertEquals(2, versBG.size());
        assertNotSame(versBG.get(0), versBG.get(1));
        assertEquals(Set.of("Edelweiss", "Bergerie"), noms(versBG));
    }

    @Test
    @DisplayName("U-05 Cout.compareTo : (16,3;2;4000) < (16,3;2;4100) < (16,4;1;0)")
    void u05() {
        Cout a = Cout.de(16.3, 2, 4000);
        Cout b = Cout.de(16.3, 2, 4100);
        Cout c = Cout.de(16.4, 1, 0);
        assertTrue(a.compareTo(b) < 0);
        assertTrue(b.compareTo(c) < 0);
        assertTrue(a.compareTo(c) < 0);
        assertEquals(0, a.compareTo(Cout.de(16.3, 2, 4000)));
    }

    @Test
    @DisplayName("U-06 Filtre d'état : R_LAC fermé, PL -> CL refusé, 10 autres arcs acceptés")
    void u06() {
        d.remontee("R_LAC").appliquer(new ChangementEtat(d.remontee("R_LAC"), LocalDateTime.now(), false,
                MotifFermeture.PANNE, "test"));
        List<Liaison> ok = acceptees(FiltreLiaison.ouvertes());
        assertEquals(10, ok.size());
        assertTrue(ok.stream().noneMatch(l -> l.getElement() == d.remontee("R_LAC")));
    }

    @Test
    @DisplayName("U-07 Filtre de profil : Chamois et Grand Couloir refusés (intermédiaire) ; R_PLAN refusé (snowboard) ; descente du TC refusée sans accord")
    void u07() {
        Profil inter = new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SKI);
        Set<String> refuses = g.liaisons().stream().filter(FiltreLiaison.autorisees(inter).negate())
                .map(Liaison::getIdentifiant).collect(Collectors.toSet());
        assertEquals(Set.of("P_CHAMOIS#1", "P_COULOIR#1", "R_AIGUILLE~D"), refuses);
        Profil snow = new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SNOWBOARD);
        assertFalse(FiltreLiaison.autorisees(snow).test(d.remontee("R_PLAN").montee()));
        Profil accepte = inter.copie();
        accepte.setAccepteDescenteRemontee(true);
        assertTrue(FiltreLiaison.autorisees(accepte).test(d.remontee("R_AIGUILLE").getTrajets().get(1)));
    }

    @Test
    @DisplayName("U-08 ouvertes.and(autorisees).and(sauf) : un arc passe seulement si les trois filtres l'acceptent")
    void u08() {
        Profil inter = Profil.parDefaut();
        Predicate<Liaison> o = FiltreLiaison.ouvertes(List.of(d.piste("P_MELEZES")));
        Predicate<Liaison> a = FiltreLiaison.autorisees(inter);
        Predicate<Liaison> s = FiltreLiaison.sauf(List.of(d.remontee("R_PLAN")));
        Predicate<Liaison> f = o.and(a).and(s);
        for (Liaison l : g.liaisons()) {
            assertEquals(o.test(l) && a.test(l) && s.test(l), f.test(l), l.toString());
        }
        assertEquals(6, acceptees(f).size());
    }

    @Test
    @DisplayName("U-09 Durée de Les Marmottes : intermédiaire 8,4 min ; expert 4,5 min")
    void u09() {
        TableVitesses v = Donnees.vitesses();
        Liaison marmottes = d.piste("P_MARMOTTES").getTroncons().get(0);
        assertEquals(8.4, v.duree(marmottes, NiveauUsager.INTERMEDIAIRE), 1e-9);
        assertEquals(4.5, v.duree(marmottes, NiveauUsager.EXPERT), 1e-9);
    }

    @Test
    @DisplayName("U-10 Durée de remontée : TC de l'Aiguille avec etat_les_arolles.txt = 9 + 4 = 13 min")
    void u10() {
        DomaineSkiable de = Donnees.arollesAvecEtat();
        assertEquals(13.0, Donnees.vitesses().duree(de.remontee("R_AIGUILLE").montee(), NiveauUsager.INTERMEDIAIRE), 1e-9);
    }
}
