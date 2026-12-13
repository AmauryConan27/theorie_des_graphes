package snowride.persistance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.modele.DomaineSkiable;
import snowride.modele.Liaison;
import snowride.modele.RemonteeMecanique;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests du chargement (livrable 4) : U-01 (partie lecture), U-13, F-01, F-02, R-01 à R-07. */
class ChargeurDomaineTest {

    static final Path DONNEES = Path.of("donnees");

    private static ChargementRefuse refus(String fichier) {
        return assertThrows(ChargementRefuse.class, () -> new ChargeurDomaine().charger(DONNEES.resolve(fichier)));
    }

    private static String messages(ChargementRefuse e) {
        StringBuilder sb = new StringBuilder();
        e.getErreurs().forEach(x -> sb.append(x).append('\n'));
        return sb.toString();
    }

    @Test
    @DisplayName("U-01 Les Arolles : 5 points, 11 liaisons (7 tronçons, 3 montées, 1 descente)")
    void u01() throws Exception {
        DomaineSkiable d = new ChargeurDomaine().charger(DONNEES.resolve("les_arolles.txt"));
        List<Liaison> l = d.liaisons();
        assertEquals(5, d.getPoints().size());
        assertEquals(11, l.size());
        assertEquals(7, l.stream().filter(x -> !x.estRemontee()).count());
        assertEquals(4, l.stream().filter(Liaison::estRemontee).count());
    }

    @Test
    @DisplayName("U-13 Ligne REMONTEE : 10 champs lus, « O » donne descente autorisée")
    void u13() throws Exception {
        DomaineSkiable d = new ChargeurDomaine().charger(DONNEES.resolve("les_arolles.txt"));
        RemonteeMecanique r = d.remontee("R_AIGUILLE");
        assertEquals("TC de l'Aiguille", r.getNom());
        assertEquals("TELECABINE", r.getType().name());
        assertEquals("FN", r.getGareAval().getIdentifiant());
        assertEquals("CC", r.getGareAmont().getIdentifiant());
        assertEquals(2400, r.getLongueur());
        assertEquals(9, r.getDureeMontee());
        assertEquals(1800, r.getDebitMontee());
        assertTrue(r.isDescenteAutorisee());
        assertFalse(d.remontee("R_PLAN").isDescenteAutorisee());
    }

    @Test
    @DisplayName("F-01 Charger les_arolles.txt sans erreur ni avertissement ; bornes B1 et B2")
    void f01() throws Exception {
        ChargeurDomaine c = new ChargeurDomaine();
        DomaineSkiable d = c.charger(DONNEES.resolve("les_arolles.txt"));
        assertTrue(c.erreurs().isEmpty(), c.erreurs().toString());
        assertEquals("Les Arolles", d.getNom());
        assertEquals(List.of("B1 Front de neige", "B2 Col des Crêtes"),
                d.getBornes().stream().map(Object::toString).toList());
    }

    @Test
    @DisplayName("F-02 / R-07 cas_limites.txt : deux avertissements E07 et E08, chargement réussi")
    void f02() throws Exception {
        ChargeurDomaine c = new ChargeurDomaine();
        DomaineSkiable d = c.charger(DONNEES.resolve("cas_limites.txt"));
        assertNotNull(d);
        List<ErreurChargement> av = c.avertissements();
        av.forEach(System.out::println);
        assertEquals(2, av.size());
        assertEquals("E07", av.get(0).getCode());
        assertTrue(av.get(0).getMessage().contains("Liaison des fronts monte de 1 480 à 1 500 m"));
        assertEquals("E08", av.get(1).getCode());
        assertTrue(av.get(1).getMessage().contains("Refuge isolé inaccessible depuis le front de neige et sans sortie"));
    }

    @Test
    @DisplayName("R-01 E01 : fichier inexistant, message citant le chemin")
    void r01() {
        ChargementRefuse e = refus("inexistant.txt");
        System.out.print(messages(e));
        assertEquals("E01", e.getErreurs().get(0).getCode());
        assertTrue(e.getErreurs().get(0).getMessage().contains("inexistant.txt"));
    }

    @Test
    @DisplayName("R-02 E02 : ligne 14 citée, altitude non numérique")
    void r02() {
        ChargementRefuse e = refus("erreurs/err_E02_ligne_mal_formee.txt");
        System.out.print(messages(e));
        ErreurChargement x = e.getErreurs().get(0);
        assertEquals(1, e.getErreurs().size());
        assertEquals("E02", x.getCode());
        assertEquals(14, x.getLigne());
        assertTrue(x.getMessage().startsWith("altitude non numérique"));
    }

    @Test
    @DisplayName("R-03 E03 : les deux lignes du point CC citées")
    void r03() {
        ChargementRefuse e = refus("erreurs/err_E03_identifiant_double.txt");
        System.out.print(messages(e));
        assertEquals(1, e.getErreurs().size());
        assertEquals("E03", e.getErreurs().get(0).getCode());
        assertTrue(e.getErreurs().get(0).getMessage().contains("point CC (lignes 13 et 50)"));
    }

    @Test
    @DisplayName("R-04 E04 : point XX inconnu, ligne 39")
    void r04() {
        ChargementRefuse e = refus("erreurs/err_E04_reference_inconnue.txt");
        System.out.print(messages(e));
        assertEquals(1, e.getErreurs().size());
        assertEquals("E04", e.getErreurs().get(0).getCode());
        assertEquals(39, e.getErreurs().get(0).getLigne());
        assertTrue(e.getErreurs().get(0).getMessage().contains("point XX inconnu"));
    }

    @Test
    @DisplayName("R-05 E05 : longueur -1 400 m, ligne 37")
    void r05() {
        ChargementRefuse e = refus("erreurs/err_E05_longueur_negative.txt");
        System.out.print(messages(e));
        assertEquals(1, e.getErreurs().size());
        assertEquals("E05", e.getErreurs().get(0).getCode());
        assertEquals(37, e.getErreurs().get(0).getLigne());
        assertTrue(e.getErreurs().get(0).getMessage().contains("-1 400 m"));
    }

    @Test
    @DisplayName("R-06 E06 : TK du Plan, gare amont 1 650 m plus basse que la gare aval 1 900 m")
    void r06() {
        ChargementRefuse e = refus("erreurs/err_E06_gare_amont_basse.txt");
        System.out.print(messages(e));
        assertEquals("E06", e.getErreurs().get(0).getCode());
        String m = e.getErreurs().get(0).getMessage();
        assertTrue(m.contains("TK du Plan") && m.contains("1 650 m") && m.contains("1 900 m"), m);
    }

    @Test
    @DisplayName("Méribel (meribel_chaudanne.txt) : 41 points, 8 remontées, 26 pistes, 58 tronçons, seul avertissement E07")
    void meribel() throws Exception {
        ChargeurDomaine c = new ChargeurDomaine();
        DomaineSkiable d = c.charger(DONNEES.resolve("meribel_chaudanne.txt"));
        c.erreurs().forEach(System.out::println);
        assertEquals("Méribel – secteur Chaudanne, Saulire, Tougnète", d.getNom());
        assertEquals(41, d.getPoints().size());
        assertEquals(8, d.getRemontees().size());
        assertEquals(26, d.getPistes().size());
        assertEquals(58, d.liaisons().stream().filter(x -> !x.estRemontee()).count());
        assertEquals(4.9, d.remontee("R_SE1").getDureeMontee(), 1e-9);
        assertEquals(1, c.avertissements().size());
        assertEquals("E07", c.avertissements().get(0).getCode());
    }
}
