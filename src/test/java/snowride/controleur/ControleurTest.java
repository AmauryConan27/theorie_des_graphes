package snowride.controleur;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.Donnees;
import snowride.modele.ChangementEtat;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.ElementExploitable;
import snowride.modele.FinParcours;
import snowride.modele.Gestionnaire;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.MotifFermeture;
import snowride.modele.Niveau;
import snowride.modele.NiveauUsager;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.RechercheItineraire;
import snowride.modele.RechercheParcours;
import snowride.modele.RechercheService;
import snowride.modele.RemonteeMecanique;
import snowride.modele.TypeGlisse;
import snowride.modele.TypeInfrastructure;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contrôleurs (étape 5) : U-14, F-03 à F-08, F-17, F-18, F-40 à F-46, R-11 à R-29 hors menus. Chaque test
 * travaille sur une copie des données dans un dossier temporaire : le fichier donnees/etat_les_arolles.txt n'est
 * jamais modifié.
 */
class ControleurTest {
    @TempDir
    Path dossier;

    private Contexte ctx;
    private DomaineSkiable d;
    private ControleurUsager usager;
    private ControleurGestionnaire gestion;
    private int minute;

    /** Copie le domaine, vitesses.txt et comptes.txt ; avecEtat : copie aussi etat_les_arolles.txt. */
    private Path copier(String domaine, boolean avecEtat) throws IOException {
        for (String f : List.of(domaine, "vitesses.txt", "comptes.txt")) {
            Files.copy(Donnees.DOSSIER.resolve(f), dossier.resolve(f), StandardCopyOption.REPLACE_EXISTING);
        }
        if (avecEtat) {
            Files.copy(Donnees.DOSSIER.resolve("etat_" + domaine), dossier.resolve("etat_" + domaine));
        }
        return dossier.resolve(domaine);
    }

    private void charger(String domaine, boolean avecEtat) throws Exception {
        ctx = Contexte.charger(copier(domaine, avecEtat));
        d = ctx.getDomaine();
        usager = new ControleurUsager(ctx.getGraphe(), ctx.getVitesses(), () -> LocalDateTime.of(2026, 12, 1, 10, 0));
        Gestionnaire g = new Authentification(ctx.getComptes()).connecter("gest.pistes", "neige2026");
        gestion = new ControleurGestionnaire(ctx, g, () -> LocalDateTime.of(2026, 12, 1, 9, minute++));
    }

    @BeforeEach
    void arolles() throws Exception {
        charger("les_arolles.txt", false);
    }

    private RechercheItineraire rech(String s, String t, Profil p) {
        return new RechercheItineraire(d.point(s), d.point(t), p);
    }

    private static List<String> noms(Itineraire it) {
        return it.etapes().stream().map(e -> e.get(0).toString()).toList();
    }

    // ------------------------------------------------------------------ authentification

    @Test
    @DisplayName("U-14 SHA-256 de « neige2026 » = empreinte de comptes.txt (a2b998ad…a205)")
    void u14() {
        String h = Authentification.empreinte("neige2026");
        assertEquals("a2b998ad63cef40a3a03e703f9174ff37dd2453b4aa18793bf55c0746ac7a205", h);
        assertEquals(ctx.getComptes().get("gest.pistes").getMotDePasseHache(), h);
    }

    @Test
    @DisplayName("F-40 gest.pistes / neige2026 : accès au menu de gestion")
    void f40() {
        assertNotNull(new Authentification(ctx.getComptes()).connecter("gest.pistes", "neige2026"));
    }

    @Test
    @DisplayName("R-23 E21 Trois mots de passe faux : trois refus, puis retour au menu principal")
    void r23() {
        Authentification a = new Authentification(ctx.getComptes());
        for (int i = 0; i < 3; i++) {
            assertNull(a.connecter("gest.pistes", "faux" + i));
        }
        assertTrue(a.estBloque());
        assertThrows(IllegalStateException.class, () -> a.connecter("gest.pistes", "neige2026"));
        a.reinitialiser();
        assertNotNull(a.connecter("gest.pistes", "neige2026"));
    }

    // ------------------------------------------------------------------ chargement et consultation

    @Test
    @DisplayName("F-03 / R-29 E27 Les Arolles puis cas_limites sans relancer : seules B1 (Front de neige est) et B2 (Cuvette)")
    void f03() throws Exception {
        gestion.fermer(d.piste("P_MELEZES"), MotifFermeture.DAMAGE);
        Path etatArolles = dossier.resolve("etat_les_arolles.txt");
        String avant = Files.readString(etatArolles);
        charger("cas_limites.txt", false);
        assertEquals(List.of("B1 Front de neige est", "B2 Cuvette"), d.getBornes().stream().map(Object::toString).toList());
        assertEquals(avant, Files.readString(etatArolles), "l'état de l'ancien domaine reste dans son fichier");
    }

    @Test
    @DisplayName("F-04 Pistes ouvertes, état etat_les_arolles.txt : 6 pistes, Mélèzes absente")
    void f04() throws Exception {
        charger("les_arolles.txt", true);
        List<Piste> l = usager.pistes(null, null, null, true);
        assertEquals(6, l.size());
        assertFalse(l.contains(d.piste("P_MELEZES")));
    }

    @Test
    @DisplayName("F-05 Pistes bleues, tout ouvert : Les Marmottes, Mélèzes, Bergerie")
    void f05() {
        assertEquals(List.of("Les Marmottes", "Mélèzes", "Bergerie"),
                usager.pistes(null, Niveau.BLEUE, null, true).stream().map(Piste::getNom).toList());
    }

    @Test
    @DisplayName("F-06 Remontées, filtre « toutes », état du fichier : 3 ; TSD du Lac fermé (panne) ; TC 9 min + 4 min d'attente")
    void f06() throws Exception {
        charger("les_arolles.txt", true);
        List<RemonteeMecanique> l = usager.remontees(null, null, false);
        assertEquals(3, l.size());
        assertFalse(d.remontee("R_LAC").isOuvert());
        assertEquals(MotifFermeture.PANNE, d.remontee("R_LAC").getMotif());
        assertEquals(9.0, d.remontee("R_AIGUILLE").getDureeMontee());
        assertEquals(4, d.remontee("R_AIGUILLE").getAttenteEstimee());
    }

    @Test
    @DisplayName("F-07 Fiche de Grand Couloir : noire, bosses, 1 500 m, dénivelé 380 m, de Crête du Lac à Plan du Lac, ouverte")
    void f07() {
        Piste p = usager.chercher("grand couloir").stream().map(x -> (Piste) x.element()).findFirst().orElseThrow();
        assertEquals(Niveau.NOIRE, p.getNiveau());
        assertEquals("bosses", p.getType().libelle().toLowerCase());
        assertEquals(1500, p.longueur());
        assertEquals(380, p.denivele());
        assertEquals("Crête du Lac", p.depart().getNom());
        assertEquals("Plan du Lac", p.arrivee().getNom());
        assertTrue(p.isOuvert());
    }

    @Test
    @DisplayName("F-08 Synthèse tout ouvert : 2 vertes, 3 bleues, 1 rouge, 1 noire ; 3 remontées ; 12,1 km")
    void f08() {
        ControleurUsager.Synthese s = usager.synthese();
        assertEquals(2, s.pistesOuvertesParNiveau().get(Niveau.VERTE));
        assertEquals(3, s.pistesOuvertesParNiveau().get(Niveau.BLEUE));
        assertEquals(1, s.pistesOuvertesParNiveau().get(Niveau.ROUGE));
        assertEquals(1, s.pistesOuvertesParNiveau().get(Niveau.NOIRE));
        assertEquals(3, s.remonteesOuvertes());
        assertEquals(12100, s.metresOuverts());
    }

    @Test
    @DisplayName("R-11 E11 « mele » : piste Mélèzes trouvée sans majuscules ni accents")
    void r11() {
        List<Designation> l = usager.chercher("mele");
        assertEquals(1, l.size());
        assertSame(d.piste("P_MELEZES"), l.get(0).element());
        assertEquals("Piste Mélèzes (bleue)", l.get(0).libelle());
    }

    @Test
    @DisplayName("R-12 E11 « xyz » : aucune correspondance")
    void r12() {
        assertTrue(usager.chercher("xyz").isEmpty());
    }

    // ------------------------------------------------------------------ itinéraires

    @Test
    @DisplayName("F-17 Résultat de F-10 : 3 étapes, niveau le plus difficile verte, heure de l'état utilisé")
    void f17() {
        Reponse<Itineraire> r = usager.itineraire(rech("FN", "BG", Profil.parDefaut()));
        assertTrue(r.estOk());
        Itineraire it = r.getResultat();
        assertEquals(3, it.etapes().size());
        assertEquals(Niveau.VERTE, it.niveauMax());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), it.getHeureEtat());
    }

    @Test
    @DisplayName("F-18 Fermer Les Marmottes au poste de gestion, puis B2 : CC -> FN, aucun itinéraire à ski pour un intermédiaire, assouplissement proposé")
    void f18() {
        assertTrue(gestion.fermer(d.piste("P_MARMOTTES"), MotifFermeture.DAMAGE).effectuee());
        Point b2 = d.borne("B2").getPoint();
        Reponse<Itineraire> r = usager.itineraire(new RechercheItineraire(b2, d.point("FN"), Profil.parDefaut()));
        System.out.println("F-18 : " + r.getStatut() + " " + r.getMessages() + " ; proposition " + r.getPropositions()
                + " : " + noms(r.getAssouplissement()) + String.format(" %.2f min", r.getAssouplissement().dureeTotale()));
        assertEquals(Reponse.Statut.PROFIL, r.getStatut());
        assertNotNull(r.getAssouplissement());
        assertEquals(1, r.getAssouplissement().getNbHorsProfil());
    }

    @Test
    @DisplayName("F-19 via le contrôleur : débutant CC -> FN, cause profil, proposition : descendre en TC de l'Aiguille")
    void f19() {
        Reponse<Itineraire> r = usager.itineraire(rech("CC", "FN", new Profil(NiveauUsager.DEBUTANT, TypeGlisse.SKI)));
        assertEquals(Reponse.Statut.PROFIL, r.getStatut());
        assertEquals(List.of("TC de l'Aiguille (descente)"), noms(r.getAssouplissement()));
        assertEquals(List.of("descendre en remontée (TC de l'Aiguille)"), r.getPropositions());
    }

    @Test
    @DisplayName("R-13 E12 FN -> FN : « Vous êtes déjà à destination »")
    void r13() {
        Reponse<Itineraire> r = usager.itineraire(rech("FN", "FN", Profil.parDefaut()));
        assertEquals(Reponse.Statut.DEJA_A_DESTINATION, r.getStatut());
        assertEquals("Vous êtes déjà à destination.", r.getMessages().get(0));
    }

    @Test
    @DisplayName("R-15 E14 Étape Edelweiss et Edelweiss à éviter : conflit expliqué")
    void r15() {
        RechercheItineraire q = rech("FN", "FN", Profil.parDefaut());
        q.setElementEtape(d.piste("P_EDELWEISS"));
        q.eviter(d.piste("P_EDELWEISS"));
        Reponse<Itineraire> r = usager.itineraire(q);
        System.out.println("R-15 : " + r.getMessages());
        assertEquals(Reponse.Statut.CONFLIT, r.getStatut());
        assertTrue(r.getMessages().get(0).contains("Edelweiss"));
    }

    @Test
    @DisplayName("Étape sur une piste : FN -> FN en passant par Edelweiss (la piste est descendue en entier)")
    void etapePiste() {
        RechercheItineraire q = rech("FN", "FN", Profil.parDefaut());
        q.setElementEtape(d.piste("P_EDELWEISS"));
        Reponse<Itineraire> r = usager.itineraire(q);
        assertTrue(r.estOk());
        assertTrue(r.getResultat().getLiaisons().stream().anyMatch(l -> l.getElement() == d.piste("P_EDELWEISS")));
        assertEquals("FN", r.getResultat().arrivee().getIdentifiant());
    }

    @Test
    @DisplayName("R-16 E15 Chamois, Les Marmottes et TC de l'Aiguille fermés ; borne B2 : aucun élément ouvert au départ, 3 éléments avec motif")
    void r16() {
        gestion.fermer(d.piste("P_CHAMOIS"), MotifFermeture.RISQUE_AVALANCHE);
        gestion.fermer(d.piste("P_MARMOTTES"), MotifFermeture.DAMAGE);
        gestion.fermer(d.remontee("R_AIGUILLE"), MotifFermeture.VENT);
        Reponse<Itineraire> r = usager.itineraire(new RechercheItineraire(d.borne("B2").getPoint(), d.point("FN"),
                Profil.parDefaut()));
        r.getMessages().forEach(m -> System.out.println("R-16 : " + m));
        assertEquals(Reponse.Statut.AUCUN_ELEMENT_OUVERT_AU_DEPART, r.getStatut());
        assertEquals(List.of(d.piste("P_CHAMOIS"), d.piste("P_MARMOTTES"), d.remontee("R_AIGUILLE")),
                r.getElementsEnCause());
        assertEquals(4, r.getMessages().size());
    }

    @Test
    @DisplayName("R-17 via le contrôleur : TSD du Lac fermé, FN -> BG, cause fermeture, TSD du Lac cité")
    void r17() {
        gestion.fermer(d.remontee("R_LAC"), MotifFermeture.PANNE);
        Reponse<Itineraire> r = usager.itineraire(rech("FN", "BG", Profil.parDefaut()));
        r.getMessages().forEach(m -> System.out.println("R-17 : " + m));
        assertEquals(Reponse.Statut.FERMETURE, r.getStatut());
        assertEquals(List.of(d.remontee("R_LAC")), r.getElementsEnCause());
    }

    @Test
    @DisplayName("R-18 / R-19 via le contrôleur : propositions « accepter les téléskis » et « niveau supérieur »")
    void r18r19() throws Exception {
        charger("cas_limites.txt", false);
        Reponse<Itineraire> a = usager.itineraire(rech("F2", "H2", new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SNOWBOARD)));
        Reponse<Itineraire> b = usager.itineraire(rech("X1", "F2", Profil.parDefaut()));
        System.out.println("R-18 : " + a.getPropositions() + " ; R-19 : " + b.getPropositions());
        assertEquals(List.of("accepter les téléskis (TK Sud)"), a.getPropositions());
        assertEquals(List.of("accepter un niveau supérieur : pistes noires (Le Mur)"), b.getPropositions());
    }

    // ------------------------------------------------------------------ parcours

    @Test
    @DisplayName("R-14 E13 Parcours de 0, -5 et 500 min : trois refus avec les bornes 1 à 480 min")
    void r14() {
        for (int dur : new int[]{0, -5, 500}) {
            Reponse<?> r = usager.parcours(new RechercheParcours(d.point("FN"), dur, Profil.parDefaut()));
            assertEquals(Reponse.Statut.DUREE_HORS_BORNES, r.getStatut());
            assertTrue(r.getMessages().get(0).contains("de 1 à 480 min"));
        }
    }

    @Test
    @DisplayName("R-20 E18 Parcours de 10 min depuis FN : durée minimale indiquée, 13 min")
    void r20() {
        Reponse<?> r = usager.parcours(new RechercheParcours(d.point("FN"), 10, Profil.parDefaut()));
        System.out.println("R-20 : " + r.getMessages());
        assertEquals(Reponse.Statut.DUREE_INSUFFISANTE, r.getStatut());
        assertEquals(13, r.getDureeMinimale());
    }

    @Test
    @DisplayName("F-35 via le contrôleur : 20 min, fin libre")
    void f35() {
        RechercheParcours q = new RechercheParcours(d.point("FN"), 20, Profil.parDefaut());
        q.setFin(FinParcours.LIBRE);
        assertTrue(usager.parcours(q).getResultat().getDureeArrondie() <= 20);
    }

    // ------------------------------------------------------------------ gestion

    @Test
    @DisplayName("F-41 Fermer Mélèzes, enneigement insuffisant : fermée, motif dans la fiche, ligne ajoutée à l'état")
    void f41() throws IOException {
        ControleurGestionnaire.Action a = gestion.fermer(d.piste("P_MELEZES"), MotifFermeture.ENNEIGEMENT_INSUFFISANT);
        System.out.println("F-41 : " + a.message());
        assertTrue(a.effectuee() && a.enregistre());
        assertFalse(d.piste("P_MELEZES").isOuvert());
        assertEquals(MotifFermeture.ENNEIGEMENT_INSUFFISANT, d.piste("P_MELEZES").getMotif());
        assertTrue(Files.readAllLines(dossier.resolve("etat_les_arolles.txt")).stream()
                .anyMatch(l -> l.startsWith("ETAT;P_MELEZES;FERME;ENNEIGEMENT_INSUFFISANT;")));
    }

    @Test
    @DisplayName("F-42 Fermer TSD du Lac, panne : analyse avant confirmation (CL, BG inaccessibles ; débit 2 400 -> 0), puis fermé")
    void f42() {
        ImpactFermeture imp = gestion.analyserFermeture(List.of(d.remontee("R_LAC")));
        assertTrue(d.remontee("R_LAC").isOuvert(), "l'analyse ne ferme rien");
        assertEquals(List.of("CL", "BG"), imp.simulation().devenusInaccessibles().stream().map(Point::getIdentifiant).toList());
        assertArrayEquals(new long[]{2400, 0}, imp.pertesDeDebit().get(d.point("CL")));
        assertFalse(imp.alerte());
        assertTrue(gestion.fermer(d.remontee("R_LAC"), MotifFermeture.PANNE).effectuee());
        assertFalse(d.remontee("R_LAC").isOuvert());
    }

    @Test
    @DisplayName("F-43 Attente de 4 min au TC de l'Aiguille : FN -> CC, 13 min au lieu de 9")
    void f43() {
        assertEquals(9.0, usager.itineraire(rech("FN", "CC", Profil.parDefaut())).getResultat().dureeTotale(), 1e-9);
        assertTrue(gestion.saisirAttente(d.remontee("R_AIGUILLE"), 4).enregistre());
        assertEquals(13.0, usager.itineraire(rech("FN", "CC", Profil.parDefaut())).getResultat().dureeTotale(), 1e-9);
    }

    @Test
    @DisplayName("F-44 Fermer Mélèzes, quitter, relancer : Mélèzes toujours fermée")
    void f44() throws Exception {
        gestion.fermer(d.piste("P_MELEZES"), MotifFermeture.DAMAGE);
        Contexte relance = Contexte.charger(dossier.resolve("les_arolles.txt"));
        assertFalse(relance.getDomaine().piste("P_MELEZES").isOuvert());
        assertEquals(MotifFermeture.DAMAGE, relance.getDomaine().piste("P_MELEZES").getMotif());
    }

    @Test
    @DisplayName("F-45 Journal : deux changements, deux lignes horodatées avec gest.pistes")
    void f45() throws IOException {
        gestion.fermer(d.piste("P_MELEZES"), MotifFermeture.DAMAGE);
        gestion.ouvrir(d.piste("P_MELEZES"));
        List<ChangementEtat> j = gestion.journal();
        assertEquals(2, j.size());
        assertTrue(j.stream().allMatch(c -> c.getGestionnaire().equals("gest.pistes")));
        List<String> lignes = Files.readAllLines(dossier.resolve("etat_les_arolles.txt")).stream()
                .filter(l -> l.startsWith("ETAT;")).toList();
        lignes.forEach(l -> System.out.println("F-45 : " + l));
        assertEquals(List.of("ETAT;P_MELEZES;FERME;DAMAGE;2026-12-01T09:00;gest.pistes",
                "ETAT;P_MELEZES;OUVERT;;2026-12-01T09:01;gest.pistes"), lignes);
    }

    @Test
    @DisplayName("F-46 / R-21 Fermer le restaurant La Bergerie : aucun restaurant ouvert (E19)")
    void f46() throws Exception {
        assertTrue(gestion.fermer(d.infrastructure("I_BERGERIE"), null).effectuee());
        Reponse<Itineraire> r = usager.service(new RechercheService(d.point("CC"), TypeInfrastructure.RESTAURANT, Profil.parDefaut()));
        r.getMessages().forEach(m -> System.out.println("F-46 : " + m));
        assertEquals(Reponse.Statut.AUCUN_SERVICE, r.getStatut());
        assertFalse(Contexte.charger(dossier.resolve("les_arolles.txt")).getDomaine().infrastructure("I_BERGERIE").isOuvert(),
                "infrastructure fermée relue sans motif");
    }

    @Test
    @DisplayName("E19 Arrivée désignée par un service fermé : avertissement et service ouvert le plus proche du même type")
    void e19Designe() {
        gestion.fermer(d.infrastructure("I_SECOURS_CC"), null);
        RechercheItineraire q = rech("FN", "CC", Profil.parDefaut());
        q.setElementArrivee(d.infrastructure("I_SECOURS_CC"));
        Reponse<Itineraire> r = usager.itineraire(q);
        assertTrue(r.getMessages().get(0).startsWith("Attention"));
        assertEquals(Reponse.Statut.AUCUN_SERVICE, r.getStatut());
    }

    @Test
    @DisplayName("R-24 E22 Fermer TSD du Lac deux fois : « déjà fermé », état inchangé, aucune ligne de journal ajoutée")
    void r24() throws IOException {
        gestion.fermer(d.remontee("R_LAC"), MotifFermeture.PANNE);
        List<String> avant = Files.readAllLines(dossier.resolve("etat_les_arolles.txt"));
        ControleurGestionnaire.Action a = gestion.fermer(d.remontee("R_LAC"), MotifFermeture.VENT);
        System.out.println("R-24 : " + a.message());
        assertFalse(a.effectuee());
        assertTrue(a.message().contains("déjà fermé"));
        assertEquals(MotifFermeture.PANNE, d.remontee("R_LAC").getMotif());
        assertEquals(1, gestion.journal().size());
        assertEquals(avant, Files.readAllLines(dossier.resolve("etat_les_arolles.txt")));
    }

    @Test
    @DisplayName("R-25 E23 Fermer Mélèzes : alerte, PL, CL et BG sans retour, confirmation demandée")
    void r25() {
        ImpactFermeture imp = gestion.analyserFermeture(List.of(d.piste("P_MELEZES")));
        assertTrue(imp.alerte());
        assertEquals(List.of("PL", "CL", "BG"), imp.simulation().perdentRetour().stream().map(Point::getIdentifiant).toList());
    }

    @Test
    @DisplayName("R-26 E24 Fermer TSD du Lac : secteur Crête du Lac nommé dans l'analyse")
    void r26() {
        ImpactFermeture imp = gestion.analyserFermeture(List.of(d.remontee("R_LAC")));
        assertEquals(List.of("Crête du Lac"), imp.simulation().secteursCoupes().stream().map(s -> s.getNom()).toList());
    }

    @Test
    @DisplayName("R-27 E25 Fichier d'état en lecture seule, fermer Mélèzes : échec signalé, gardé en mémoire ; enregistré à la modification suivante")
    void r27() throws IOException {
        Path etat = dossier.resolve("etat_les_arolles.txt");
        Files.writeString(etat, "");
        assertTrue(etat.toFile().setWritable(false));
        org.junit.jupiter.api.Assumptions.assumeFalse(Files.isWritable(etat), "exécuté en super-utilisateur");
        ControleurGestionnaire.Action a = gestion.fermer(d.piste("P_MELEZES"), MotifFermeture.DAMAGE);
        System.out.println("R-27 : " + a.message());
        assertTrue(a.effectuee());
        assertFalse(a.enregistre());
        assertTrue(gestion.isEcritureEnAttente());
        assertFalse(d.piste("P_MELEZES").isOuvert());
        assertTrue(etat.toFile().setWritable(true));
        assertTrue(gestion.fermer(d.remontee("R_LAC"), MotifFermeture.PANNE).enregistre());
        List<String> l = Files.readAllLines(etat);
        assertTrue(l.stream().anyMatch(x -> x.startsWith("ETAT;P_MELEZES;FERME")));
        assertTrue(l.stream().anyMatch(x -> x.startsWith("ETAT;R_LAC;FERME")));
    }

    @Test
    @DisplayName("R-28 E26 B1 : FN -> BG ; gestion : fermer TSD du Lac ; premier résultat inchangé et daté ; nouvelle recherche : E16")
    void r28() {
        Reponse<Itineraire> premier = usager.itineraire(new RechercheItineraire(d.borne("B1").getPoint(), d.point("BG"), Profil.parDefaut()));
        List<Liaison> avant = List.copyOf(premier.getResultat().getLiaisons());
        gestion.fermer(d.remontee("R_LAC"), MotifFermeture.PANNE);
        assertEquals(avant, premier.getResultat().getLiaisons());
        assertNotNull(premier.getResultat().getHeureEtat());
        Reponse<Itineraire> second = usager.itineraire(new RechercheItineraire(d.borne("B1").getPoint(), d.point("BG"), Profil.parDefaut()));
        assertEquals(Reponse.Statut.FERMETURE, second.getStatut());
    }

    @Test
    @DisplayName("CU14 / CU15 via le contrôleur : capacité actuelle et simulation sans modifier l'état")
    void capacite() {
        assertEquals(2400L, gestion.analyserCapacite().getFlotParPoint().get(d.point("CL")));
        assertEquals(2700L, gestion.simulerCapacite(new snowride.modele.ScenarioAmelioration("x")
                .nouveauDebit(d.remontee("R_LAC"), 3000)).getFlotParPoint().get(d.point("CL")));
        assertEquals(2400, d.remontee("R_LAC").getDebitMontee());
    }

    @Test
    @DisplayName("Analyse par niveau : débutant, seul FN a un retour (F-53)")
    void parNiveau() {
        assertEquals(4, gestion.analyserParNiveau().get(NiveauUsager.DEBUTANT).pointsSansRetour().size());
        assertTrue(gestion.analyserAccessibilite().pointsSansRetour().isEmpty());
    }

    @Test
    @DisplayName("Motifs proposés : piste (EF-22), remontée (EF-23), infrastructure sans motif (EF-24)")
    void motifs() {
        assertTrue(ControleurGestionnaire.motifsPossibles(d.piste("P_MELEZES")).contains(MotifFermeture.DAMAGE));
        assertFalse(ControleurGestionnaire.motifsPossibles(d.piste("P_MELEZES")).contains(MotifFermeture.PANNE));
        assertTrue(ControleurGestionnaire.motifsPossibles(d.remontee("R_LAC")).contains(MotifFermeture.PANNE));
        assertTrue(ControleurGestionnaire.motifsPossibles(d.infrastructure("I_BERGERIE")).isEmpty());
        ElementExploitable e = d.piste("P_MELEZES");
        assertThrows(IllegalArgumentException.class, () -> gestion.fermer(e, MotifFermeture.PANNE));
    }

    @Test
    @DisplayName("Critère distance via le contrôleur (F-12)")
    void critere() {
        RechercheItineraire q = rech("FN", "BG", Profil.parDefaut());
        q.setCritere(Critere.DISTANCE);
        assertEquals(3800, usager.itineraire(q).getResultat().distance());
    }
}
