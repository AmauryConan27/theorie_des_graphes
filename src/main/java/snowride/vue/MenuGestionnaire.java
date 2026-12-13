package snowride.vue;

import snowride.controleur.Contexte;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Designation;
import snowride.controleur.ImpactFermeture;
import snowride.modele.AnalyseCapacite;
import snowride.modele.ElementExploitable;
import snowride.modele.Gestionnaire;
import snowride.modele.Infrastructure;
import snowride.modele.MotifFermeture;
import snowride.modele.Piste;
import snowride.modele.RemonteeMecanique;
import snowride.modele.ScenarioAmelioration;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Menu du poste de gestion (livrable 1, 6.1 et 6.4), après authentification : consultation, ouverture et
 * fermeture avec analyse préalable (EF-28), accessibilité, simulation, changement de domaine, et, pour le
 * nouveau besoin du 25/11, capacité et goulots (CU14, CU15). Le journal (EF-29) est consultable.
 */
public class MenuGestionnaire {
    private final VueConsole vue;
    private final Contexte contexte;
    private final ControleurGestionnaire ctrl;
    private final ControleurUsager recherche;

    public MenuGestionnaire(VueConsole vue, Contexte contexte, Gestionnaire g) {
        this.vue = vue;
        this.contexte = contexte;
        this.ctrl = new ControleurGestionnaire(contexte, g);
        this.recherche = new ControleurUsager(contexte.getGraphe(), contexte.getVitesses());
    }

    /** @return le nouveau contexte si un autre domaine a été chargé (E27), sinon null */
    public Contexte lancer() {
        while (true) {
            vue.ligne();
            vue.afficher("=== SnowRide | Poste de gestion | connecté : " + ctrl.getGestionnaire().getIdentifiant()
                    + " | domaine : " + contexte.getDomaine().getNom() + " ===");
            if (ctrl.isEcritureEnAttente()) {
                vue.afficher("(!) Des modifications ne sont pas encore enregistrées dans le fichier d'état.");
            }
            int c = vue.menu(null, List.of("Consulter le domaine (éléments ouverts et fermés)",
                    "Ouvrir ou fermer une piste", "Ouvrir ou fermer une remontée (ou saisir l'attente)",
                    "Mettre à jour une infrastructure", "Analyser l'accessibilité", "Simuler une fermeture",
                    "Charger un autre domaine", "Capacité et goulots (CU14, CU15)", "Journal des changements d'état"),
                    "Se déconnecter");
            switch (c) {
                case 0 -> {
                    return null;
                }
                case 1 -> consulter();
                case 2 -> changerEtat(x -> x.element() instanceof Piste, "Piste à ouvrir ou fermer : ");
                case 3 -> changerEtat(x -> x.element() instanceof RemonteeMecanique, "Remontée à ouvrir ou fermer : ");
                case 4 -> changerEtat(x -> x.element() instanceof Infrastructure, "Infrastructure à mettre à jour : ");
                case 5 -> accessibilite();
                case 6 -> simuler();
                case 7 -> {
                    Path f = vue.choisirDomaine(contexte.getFichierDomaine().toAbsolutePath().getParent(), "Retour");
                    if (f != null) {
                        Contexte n = vue.chargerDomaine(f);
                        if (n != null) {
                            vue.afficher("Le menu principal ne propose plus que les bornes du nouveau domaine ; "
                                    + "l'état de l'ancien reste dans son fichier.");
                            return n;
                        }
                    }
                }
                case 8 -> capacite();
                default -> vue.afficher(AffichageResultat.journal(ctrl.journal()));
            }
        }
    }

    private void consulter() {
        vue.afficher("Pistes :");
        vue.afficher(AffichageResultat.listePistes(recherche.pistes(null, null, null, false)));
        vue.afficher("Remontées :");
        vue.afficher(AffichageResultat.listeRemontees(recherche.remontees(null, null, false)));
        vue.afficher("Infrastructures :");
        vue.afficher(AffichageResultat.listeInfrastructures(recherche.infrastructures(null, null)));
        vue.afficher(AffichageResultat.synthese(recherche.synthese()));
    }

    // ------------------------------------------------------------------ CU08 à CU10

    private void changerEtat(Predicate<Designation> garde, String invite) {
        Designation d = vue.designer(invite, recherche, garde, true);
        if (d == null) {
            return;
        }
        ElementExploitable e = d.element();
        vue.afficher(AffichageResultat.fiche(e));
        if (e instanceof RemonteeMecanique r && e.isOuvert()) {
            int c = vue.menu(null, List.of("Fermer cette remontée", "Saisir le temps d'attente estimé (actuel : "
                    + r.getAttenteEstimee() + " min)"), "Retour");
            if (c == 0) {
                return;
            }
            if (c == 2) {
                int m = vue.lireEntier("Attente en minutes (0 à 120) : ", 0, 120, null);
                vue.afficher(ctrl.saisirAttente(r, m).message());
                return;
            }
        } else if (e.isOuvert()) {
            if (!vue.ouiNon("Fermer « " + e.getNom() + " » ?", false)) {
                return;
            }
        } else {
            if (vue.ouiNon("« " + e.getNom() + " » est fermé. L'ouvrir ?", false)) {
                vue.afficher(ctrl.ouvrir(e).message());
            }
            return;
        }
        MotifFermeture motif = null;
        List<MotifFermeture> motifs = ControleurGestionnaire.motifsPossibles(e);
        if (!motifs.isEmpty()) {
            int m = vue.menu("Motif :", motifs.stream().map(MotifFermeture::libelle).toList(), null);
            motif = motifs.get(m - 1);
        }
        if (!(e instanceof Infrastructure)) {
            ImpactFermeture imp = ctrl.analyserFermeture(List.of(e));
            vue.afficher(AffichageResultat.impact(imp));
            String q = imp.alerte() ? "Confirmer EXPLICITEMENT la fermeture malgré l'alerte ?" : "Confirmer la fermeture ?";
            if (!vue.ouiNon(q, false)) {
                vue.afficher("Fermeture annulée ; aucune modification.");
                return;
            }
        }
        ControleurGestionnaire.Action a = ctrl.fermer(e, motif);
        vue.afficher(a.message() + (a.effectuee() ? " Toutes les bornes utilisent ce nouvel état." : ""));
    }

    // ------------------------------------------------------------------ CU11, CU12

    private void accessibilite() {
        vue.afficher(AffichageResultat.accessibilite(ctrl.analyserAccessibilite()));
        vue.afficher(AffichageResultat.accessibiliteParNiveau(ctrl.analyserParNiveau()));
    }

    private void simuler() {
        List<ElementExploitable> l = new ArrayList<>();
        while (true) {
            Designation d = vue.designer("Élément à fermer dans la simulation (vide pour lancer) : ", recherche,
                    x -> x.element() instanceof Piste || x.element() instanceof RemonteeMecanique, true);
            if (d == null) {
                break;
            }
            if (!d.element().isOuvert()) {
                vue.afficher(d.element().getNom() + " est déjà fermé.");
            } else if (!l.contains(d.element())) {
                l.add(d.element());
            }
        }
        if (l.isEmpty()) {
            return;
        }
        vue.afficher("Simulation (l'état réel n'est pas modifié) :");
        vue.afficher(AffichageResultat.impact(ctrl.simuler(l)));
    }

    // ------------------------------------------------------------------ CU14, CU15

    private void capacite() {
        while (true) {
            vue.ligne();
            int c = vue.menu("Capacité et goulots :", List.of("Analyser la situation actuelle (CU14)",
                    "Simuler une stratégie d'amélioration (CU15)"), "Retour");
            if (c == 0) {
                return;
            }
            AnalyseCapacite actuelle = ctrl.analyserCapacite();
            if (c == 1) {
                vue.afficher(AffichageResultat.capacite(actuelle));
                continue;
            }
            ScenarioAmelioration sc = null;
            List<String> parts = new ArrayList<>();
            while (true) {
                Designation d = vue.designer("Remontée à améliorer (vide pour lancer) : ", recherche,
                        x -> x.element() instanceof RemonteeMecanique, true);
                if (d == null) {
                    break;
                }
                RemonteeMecanique r = (RemonteeMecanique) d.element();
                int k = vue.menu("Débit actuel : " + AffichageResultat.debit(r.getDebitMontee()), List.of(
                        "Augmenter le débit ou remplacer l'appareil", "Doubler (second appareil sur le même trajet)"),
                        "Annuler");
                if (k == 0) {
                    continue;
                }
                int deb = vue.lireEntier(k == 1 ? "Nouveau débit (p/h) : " : "Débit du second appareil (p/h) : ",
                        1, 100_000, null);
                if (sc == null) {
                    sc = new ScenarioAmelioration("");
                }
                if (k == 1) {
                    sc.nouveauDebit(r, deb);
                    parts.add(r.getNom() + " à " + deb + " p/h");
                } else {
                    sc.doubler(r, deb);
                    parts.add(r.getNom() + " doublé (+" + deb + " p/h)");
                }
            }
            if (sc == null) {
                continue;
            }
            ScenarioAmelioration nomme = new ScenarioAmelioration(String.join(" ; ", parts));
            sc.getNouveauxDebits().forEach(nomme::nouveauDebit);
            sc.getDoublements().forEach(nomme::doubler);
            AnalyseCapacite apres = ctrl.simulerCapacite(nomme);
            vue.afficher(AffichageResultat.capacite(apres));
            vue.afficher(AffichageResultat.comparaison(actuelle, apres));
        }
    }
}
