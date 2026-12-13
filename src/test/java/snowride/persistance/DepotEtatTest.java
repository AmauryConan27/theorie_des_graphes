package snowride.persistance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.modele.ChangementEtat;
import snowride.modele.DomaineSkiable;
import snowride.modele.MotifFermeture;
import snowride.modele.Gestionnaire;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests de l'état, des comptes et des vitesses : R-08, état par défaut (H07), réécriture (H26), lecture des fichiers associés. */
class DepotEtatTest {

    static final Path DONNEES = Path.of("donnees");

    private static DomaineSkiable arolles() throws ChargementRefuse {
        return new ChargeurDomaine().charger(DONNEES.resolve("les_arolles.txt"));
    }

    @Test
    @DisplayName("R-08 E09 : ligne R_FANTOME ignorée avec avertissement, autres lignes appliquées")
    void r08() throws Exception {
        DomaineSkiable d = arolles();
        List<ErreurChargement> av = new DepotEtat(DONNEES.resolve("erreurs/err_E09_etat_element_inconnu.txt")).lire(d);
        av.forEach(System.out::println);
        assertEquals(1, av.size());
        assertEquals("E09", av.get(0).getCode());
        assertTrue(av.get(0).getMessage().contains("R_FANTOME"));
        assertFalse(d.remontee("R_LAC").isOuvert());
        assertFalse(d.piste("P_MELEZES").isOuvert());
        assertEquals(4, d.remontee("R_AIGUILLE").getAttenteEstimee());
    }

    @Test
    @DisplayName("H07 : sans fichier d'état, tout est ouvert et les attentes sont nulles")
    void etatParDefaut(@TempDir Path tmp) throws Exception {
        DomaineSkiable d = arolles();
        assertTrue(new DepotEtat(tmp.resolve("etat_absent.txt")).lire(d).isEmpty());
        assertTrue(d.elements().stream().allMatch(e -> e.isOuvert()));
        assertTrue(d.getRemontees().stream().allMatch(r -> r.getAttenteEstimee() == 0));
    }

    @Test
    @DisplayName("Fichier d'état associé : etat_les_arolles.txt dans le même dossier")
    void nomFichierEtat() {
        assertEquals(DONNEES.resolve("etat_les_arolles.txt"), DepotEtat.fichierEtat(DONNEES.resolve("les_arolles.txt")));
    }

    @Test
    @DisplayName("H26 : réécriture puis relecture de l'état (journal et attentes)")
    void reecriture(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("etat_les_arolles.txt");
        Files.copy(DONNEES.resolve("etat_les_arolles.txt"), f);
        DomaineSkiable d = arolles();
        DepotEtat depot = new DepotEtat(f);
        depot.lire(d);
        ChangementEtat ch = new ChangementEtat(d.piste("P_CHAMOIS"), LocalDateTime.of(2026, 12, 13, 9, 15),
                false, MotifFermeture.DAMAGE, "gest.pistes");
        d.piste("P_CHAMOIS").appliquer(ch);
        depot.enregistrer(ch, d);
        DomaineSkiable d2 = arolles();
        DepotEtat depot2 = new DepotEtat(f);
        assertTrue(depot2.lire(d2).isEmpty());
        assertEquals(3, depot2.journal().size());
        assertFalse(d2.piste("P_CHAMOIS").isOuvert());
        assertEquals(MotifFermeture.DAMAGE, d2.piste("P_CHAMOIS").getMotif());
        assertEquals(4, d2.remontee("R_AIGUILLE").getAttenteEstimee());
    }

    @Test
    @DisplayName("comptes.txt et vitesses.txt : compte gest.pistes et 16 vitesses")
    void comptesEtVitesses() throws Exception {
        Map<String, Gestionnaire> c = new DepotComptes().lire(DONNEES.resolve("comptes.txt"));
        assertEquals("a2b998ad63cef40a3a03e703f9174ff37dd2453b4aa18793bf55c0746ac7a205",
                c.get("gest.pistes").getMotDePasseHache());
        assertTrue(new ChargeurVitesses().charger(DONNEES.resolve("vitesses.txt")).complete());
    }
}
