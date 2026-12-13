package snowride.vue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.Donnees;
import snowride.controleur.Contexte;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Vues console, rejouées avec des saisies simulées (R-10, R-12, R-14, R-23, F-03, E23, livrable 1 §6.2 à 6.4). */
class VueTest {
    @TempDir
    Path dossier;
    private Contexte ctx;

    @BeforeEach
    void copier() throws Exception {
        for (String f : List.of("les_arolles.txt", "cas_limites.txt", "vitesses.txt", "comptes.txt")) {
            Files.copy(Donnees.DOSSIER.resolve(f), dossier.resolve(f));
        }
        ctx = Contexte.charger(dossier.resolve("les_arolles.txt"));
    }

    /** Lance le menu principal avec ces saisies (une par ligne) et rend tout ce qui a été affiché. */
    private String jouer(String... saisies) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String in = String.join("\n", saisies) + "\n";
        new VueConsole(ctx, new ByteArrayInputStream(in.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8), true).lancer();
        return out.toString(StandardCharsets.UTF_8);
    }

    private static int compter(String texte, String motif) {
        return texte.split(java.util.regex.Pattern.quote(motif), -1).length - 1;
    }

    @Test
    @DisplayName("R-10 E10 « abc » puis « 99 » dans le menu principal : message et nouvelle saisie, deux fois")
    void r10() {
        String s = jouer("abc", "99", "0");
        assertEquals(1, compter(s, "Saisie non numérique"));
        assertEquals(1, compter(s, "Choix hors limites"));
        assertTrue(s.contains("Au revoir."));
    }

    @Test
    @DisplayName("R-12 / R-11 Arrivée « xyz » : aucune correspondance, nouvelle saisie ; « mele » : piste Mélèzes")
    void r12() {
        String s = jouer("1", "2", "2", "xyz", "mele", "1", "n", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Aucune correspondance pour « xyz ». Nouvelle saisie."));
        assertTrue(s.contains("-> Piste Mélèzes (bleue)"));
        assertTrue(s.contains("Itinéraire Col des Crêtes -> Piste Mélèzes (bleue)"));
    }

    @Test
    @DisplayName("Livrable 1 §6.2 : borne B2, « bergerie », restaurant : Les Marmottes, TSD du Lac, Edelweiss (F-25)")
    void scenario62() {
        String s = jouer("1", "2", "2", "bergerie", "3", "1", "n", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Itinéraire Col des Crêtes -> Restaurant : Restaurant La Bergerie (La Bergerie)"));
        assertTrue(s.contains("Les Marmottes"));
        assertTrue(s.contains("Edelweiss"));
        assertTrue(s.contains("Total : 18,7 min"));
    }

    @Test
    @DisplayName("R-14 E13 Parcours de 0, -5 et 500 min : trois refus avec les bornes, puis 60 min accepté (F-30)")
    void r14() {
        String s = jouer("1", "1", "3", "0", "-5", "500", "60", "1", "1", "n", "0", "0");
        System.out.println(s);
        assertEquals(3, compter(s, "Durées acceptées : de 1 à 480 min"));
        assertTrue(s.contains("4 descente(s)"));
    }

    @Test
    @DisplayName("R-23 E21 Trois mots de passe faux : trois messages, puis retour au menu principal")
    void r23() {
        String s = jouer("2", "gest.pistes", "a", "gest.pistes", "b", "gest.pistes", "c", "0");
        System.out.println(s);
        assertEquals(3, compter(s, "Identifiant ou mot de passe incorrect"));
        assertTrue(s.contains("retour au menu principal"));
        assertFalse(s.contains("Poste de gestion | connecté"));
    }

    @Test
    @DisplayName("Livrable 1 §6.4 / F-42 Fermer TSD du Lac (panne) : conséquences affichées, confirmation, état écrit")
    void scenario64() throws IOException {
        String s = jouer("2", "gest.pistes", "neige2026", "3", "tsd", "1", "2", "o", "9", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Secteur Crête du Lac : inaccessible depuis le front de neige"));
        assertTrue(s.contains("2 400 p/h -> 0 p/h"));
        assertTrue(s.contains("TSD du Lac : fermé (panne). État enregistré."));
        assertTrue(Files.readString(dossier.resolve("etat_les_arolles.txt")).contains("ETAT;R_LAC;FERME;PANNE;"));
    }

    @Test
    @DisplayName("R-25 E23 Fermer Mélèzes : alerte mise en évidence ; refus de confirmer : rien n'est fermé")
    void r25() {
        String s = jouer("2", "gest.pistes", "neige2026", "2", "mele", "o", "3", "n", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("!!! ALERTE : 3 point(s)"));
        assertTrue(s.contains("Confirmer EXPLICITEMENT"));
        assertTrue(s.contains("Fermeture annulée"));
        assertTrue(ctx.getDomaine().piste("P_MELEZES").isOuvert());
    }

    @Test
    @DisplayName("F-03 / R-29 E27 Charger cas_limites depuis le poste de gestion : seules B1 (Front de neige est) et B2 (Cuvette)")
    void f03() {
        String s = jouer("2", "gest.pistes", "neige2026", "7", "1",
                "1", "0", "0");
        System.out.println(s);
        String apres = s.substring(s.lastIndexOf("Choix de la borne"));
        assertTrue(apres.contains("1. B1 Front de neige est"));
        assertTrue(apres.contains("2. B2 Cuvette"));
        assertFalse(apres.contains("Col des Crêtes"));
    }

    @Test
    @DisplayName("CU14 / CU15 Menu capacité : analyse, puis TSD du Lac à 3 000 p/h : Crête du Lac 2 400 -> 2 700 p/h (C-04)")
    void capacite() {
        String s = jouer("2", "gest.pistes", "neige2026", "8", "1", "2", "tsd", "1", "3000", "", "0", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Capacité actuelle"));
        assertTrue(s.matches("(?s).*Crête du Lac +2 400 p/h -> 2 700 p/h.*"));
    }

    @Test
    @DisplayName("F-18 / livrable 1 §6.3 : Les Marmottes fermée, B2 -> front de neige : cause profil, proposition, itinéraire assoupli")
    void scenario63() {
        String s = jouer("2", "gest.pistes", "neige2026", "2", "marmottes", "o", "4", "o", "0",
                "1", "2", "2", "front", "1", "1", "n", "1", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Aucun itinéraire vers Front de neige avec votre profil"));
        assertTrue(s.contains("descendre en remontée (TC de l'Aiguille)"));
        assertTrue(s.contains("Itinéraire assoupli"));
    }

    @Test
    @DisplayName("EXT-1 depuis la borne : B2 -> front de neige, expert ; front de Pareto puis compromis")
    void ext1() {
        String s = jouer("1", "2", "5", "1", "4", "0", "2", "front", "1", "4", "n", "3", "0", "0");
        System.out.println(s);
        assertTrue(s.contains("Itinéraires non dominés"));
        assertTrue(s.contains("Meilleur compromis (3 min par niveau)"));
    }

    @Test
    @DisplayName("R-01 E01 Fichier inexistant au lancement : message citant le chemin, nouveau choix du domaine, puis menu")
    void r01Console() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String in = dossier.resolve("les_arolles.txt") + "\n0\n";  // chemin saisi au lieu d'un numéro
        new VueConsole(new ByteArrayInputStream(in.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8), true).demarrer(dossier.resolve("absent.txt"));
        String s = out.toString(StandardCharsets.UTF_8);
        System.out.println(s);
        assertTrue(s.contains("ERREUR E01"));
        assertTrue(s.contains("absent.txt"));
        assertTrue(s.contains("Domaines disponibles dans"));
        assertTrue(s.contains("domaine chargé : Les Arolles"));
    }

    @Test
    @DisplayName("F-01 / EF-01 Sans fichier : liste des domaines de donnees/, choix par numéro, résumé du chargement (CU13)")
    void ef01() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int k = VueConsole.domainesDisponibles(Donnees.DOSSIER).indexOf(Donnees.DOSSIER.resolve("les_arolles.txt")) + 1;
        String in = k + "\n0\n";
        new VueConsole(new ByteArrayInputStream(in.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8), true).demarrer(null);
        String s = out.toString(StandardCharsets.UTF_8);
        System.out.println(s);
        assertTrue(s.contains("les_arolles.txt  (Les Arolles)"));
        assertTrue(s.contains("cas_limites.txt  (Cas limites)"));
        assertFalse(s.contains("comptes.txt"), "seuls les fichiers de domaine sont listés");
        assertTrue(s.contains("Domaine « Les Arolles » chargé : 4 secteurs, 5 points, 7 pistes, 3 remontées, 4 service(s), 2 borne(s)"));
    }

    @Test
    @DisplayName("Fin des saisies : arrêt propre, sans exception")
    void finSaisies() {
        assertTrue(jouer("1").contains("Fin des saisies"));
    }
}
