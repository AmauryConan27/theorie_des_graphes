package snowride.vue;

import snowride.algo.CalculateurMulticritere;
import snowride.controleur.Contexte;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Designation;
import snowride.controleur.Reponse;
import snowride.modele.Borne;
import snowride.modele.Critere;
import snowride.modele.FinParcours;
import snowride.modele.Infrastructure;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.NiveauUsager;
import snowride.modele.ObjectifParcours;
import snowride.modele.Parcours;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.RechercheItineraire;
import snowride.modele.RechercheParcours;
import snowride.modele.RechercheService;
import snowride.modele.RemonteeMecanique;
import snowride.modele.Secteur;
import snowride.modele.SessionBorne;
import snowride.modele.TypeGlisse;
import snowride.modele.TypeInfrastructure;
import snowride.modele.TypePiste;
import snowride.modele.TypeRemontee;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Menu d'une borne (livrable 1, 6.1 et 6.2) : consultation, itinéraire, parcours, service, profil. Le profil
 * appartient à la session et disparaît quand on quitte la borne (H16).
 */
public class MenuUsager {
    private final VueConsole vue;
    private final ControleurUsager ctrl;
    private final SessionBorne session;

    public MenuUsager(VueConsole vue, Contexte contexte, Borne borne) {
        this.vue = vue;
        this.ctrl = new ControleurUsager(contexte.getGraphe(), contexte.getVitesses());
        this.session = new SessionBorne(borne, LocalDateTime.now());
    }

    private Profil profil() {
        return session.getProfil();
    }

    private Point position() {
        return session.getBorne().getPoint();
    }

    public void lancer() {
        while (true) {
            vue.ligne();
            vue.afficher("=== SnowRide | Borne " + session.getBorne().getIdentifiant() + " | " + position().getNom()
                    + " ===== état du domaine : " + AffichageResultat.heure(LocalDateTime.now()) + " ===");
            vue.afficher("Profil : " + profil().description());
            int c = vue.menu(null, List.of("Pistes et remontées ouvertes", "Rechercher un itinéraire",
                    "Rechercher un parcours de glisse", "Trouver un service à proximité",
                    "Mon profil (niveau, type de glisse, préférences)"), "Quitter la borne");
            switch (c) {
                case 0 -> {
                    return;
                }
                case 1 -> consulter();
                case 2 -> itineraire();
                case 3 -> parcours();
                case 4 -> service();
                default -> profilMenu();
            }
        }
    }

    // ------------------------------------------------------------------ 1. consultation (CU01)

    private void consulter() {
        while (true) {
            vue.ligne();
            int c = vue.menu("Consultation du domaine :", List.of("Pistes ouvertes", "Pistes (avec filtres)",
                    "Remontées", "Fiche d'un élément", "Services (infrastructures)", "Synthèse"), "Retour");
            switch (c) {
                case 0 -> {
                    return;
                }
                case 1 -> vue.afficher(AffichageResultat.listePistes(ctrl.pistes(null, null, null, true)));
                case 2 -> pistesFiltrees();
                case 3 -> {
                    boolean toutes = vue.ouiNon("Afficher aussi les remontées fermées ?", false);
                    vue.afficher(AffichageResultat.listeRemontees(ctrl.remontees(null, null, !toutes)));
                }
                case 4 -> {
                    Designation d = vue.designer("Nom de la piste, de la remontée ou du service : ", ctrl,
                            x -> x.element() != null, true);
                    if (d != null) {
                        vue.afficher(AffichageResultat.fiche(d.element()));
                    }
                }
                case 5 -> vue.afficher(AffichageResultat.listeInfrastructures(ctrl.infrastructures(choisirTypeService(true),
                        null)));
                default -> vue.afficher(AffichageResultat.synthese(ctrl.synthese()));
            }
        }
    }

    private void pistesFiltrees() {
        List<Secteur> secteurs = new ArrayList<>(ctrl.getDomaine().getSecteurs());
        int s = vue.menu("Secteur :", secteurs.stream().map(Secteur::getNom).toList(), "tous");
        int n = vue.menu("Niveau :", Arrays.stream(Niveau.values()).map(Niveau::libelle).toList(), "tous");
        int t = vue.menu("Type :", Arrays.stream(TypePiste.values()).map(TypePiste::libelle).toList(), "tous");
        int e = vue.menu("État :", List.of("ouvertes seulement", "toutes"), null);
        vue.afficher(AffichageResultat.listePistes(ctrl.pistes(s == 0 ? null : secteurs.get(s - 1),
                n == 0 ? null : Niveau.values()[n - 1], t == 0 ? null : TypePiste.values()[t - 1], e == 1)));
    }

    // ------------------------------------------------------------------ 2. itinéraire (CU02, CU03, CU06)

    private void itineraire() {
        vue.ligne();
        Designation arr = vue.designer("Destination (point, piste, remontée ou service) : ", ctrl, x -> true, true);
        if (arr == null) {
            return;
        }
        int crit = vue.lireEntier("Optimiser  1. la durée  2. la distance  3. le nombre de remontées  "
                + "4. compromis durée / difficulté (EXT-1)  [1] : ", 1, 4, 1);
        RechercheItineraire r = nouvelleRecherche(arr);
        if (crit <= 3) {
            r.setCritere(Critere.values()[crit - 1]);
        }
        boolean options = vue.ouiNon("Ajouter une étape ou un élément à éviter ?", false);
        while (true) {
            if (options) {
                r = nouvelleRecherche(arr);
                if (crit <= 3) {
                    r.setCritere(Critere.values()[crit - 1]);
                }
                saisirOptions(r);
            }
            if (crit == 4) {
                multicritere(r, arr);
                return;
            }
            Reponse<Itineraire> rep = ctrl.itineraire(r);
            String titre = "Itinéraire " + position().getNom() + " -> " + arr.libelle() + " ("
                    + r.getCritere().libelle() + ")";
            if (rep.estOk()) {
                avertissements(rep);
                vue.afficher(AffichageResultat.chemin(titre, rep.getResultat()));
                return;
            }
            vue.afficher(titre);
            if (rep.getStatut() == Reponse.Statut.CONFLIT) {
                vue.afficher(AffichageResultat.echec(rep));
                vue.afficher("Retour aux critères.");
                options = true;
                continue;
            }
            if (!proposerAssouplissement(rep)) {
                return;
            }
            options = true;
        }
    }

    private RechercheItineraire nouvelleRecherche(Designation arr) {
        RechercheItineraire r = new RechercheItineraire(position(), arr.point(), profil());
        r.setElementArrivee(arr.element());
        return r;
    }

    private void saisirOptions(RechercheItineraire r) {
        Designation et = vue.designer("Étape obligatoire (vide si aucune) : ", ctrl, x -> true, true);
        if (et != null) {
            if (et.element() instanceof Piste || et.element() instanceof RemonteeMecanique) {
                r.setElementEtape(et.element());
            } else {
                r.setEtape(et.point());
            }
        }
        while (true) {
            Designation ev = vue.designer("Piste ou remontée à éviter (vide pour terminer) : ", ctrl,
                    x -> x.element() instanceof Piste || x.element() instanceof RemonteeMecanique, true);
            if (ev == null) {
                return;
            }
            r.eviter(ev.element());
        }
    }

    private void avertissements(Reponse<?> rep) {
        for (String m : rep.getMessages()) {
            vue.afficher(m);
        }
    }

    /**
     * Livrable 1, 6.3 : cause, puis choix entre l'assouplissement et une nouvelle recherche.
     *
     * @return vrai si l'usager veut modifier la recherche
     */
    private boolean proposerAssouplissement(Reponse<Itineraire> rep) {
        vue.afficher(AffichageResultat.echec(rep));
        if (rep.getAssouplissement() == null) {
            return false;
        }
        Itineraire a = rep.getAssouplissement();
        int c = vue.menu("Que voulez-vous faire ?", List.of("Voir l'itinéraire assoupli : "
                + String.join(", ", rep.getPropositions()) + " (" + AffichageResultat.minutes(a.dureeTotale()) + ")",
                "Modifier la recherche"), "Retour");
        if (c == 1) {
            vue.afficher(AffichageResultat.chemin("Itinéraire assoupli (hors de votre profil, à vos risques) :", a));
        }
        return c == 2;
    }

    /** EXT-1 : front de Pareto puis compromis réglable. */
    private void multicritere(RechercheItineraire r, Designation arr) {
        Reponse<List<Itineraire>> rep = ctrl.paretoItineraires(r);
        if (!rep.estOk()) {
            vue.afficher(AffichageResultat.echec(rep));
            return;
        }
        List<Itineraire> front = rep.getResultat();
        vue.afficher("Itinéraires non dominés vers " + arr.libelle() + " (durée, difficulté, remontées) :");
        vue.afficher(AffichageResultat.front(front));
        int m = vue.lireEntier("Minutes que vous acceptez de perdre pour éviter un niveau de difficulté [3] : ",
                0, 120, 3);
        Itineraire choisi = CalculateurMulticritere.meilleurCompromis(front, m);
        vue.afficher(AffichageResultat.chemin("Meilleur compromis (" + m + " min par niveau) :", choisi));
    }

    // ------------------------------------------------------------------ 3. parcours (CU04)

    private void parcours() {
        vue.ligne();
        while (true) {
            int d = vue.lireEntierLibre("Durée disponible en minutes : ");
            RechercheParcours r = new RechercheParcours(position(), d, profil());
            if (d < 1 || d > 480) {
                vue.afficher(AffichageResultat.echec(ctrl.parcours(r)));
                continue;
            }
            int o = vue.lireEntier("Objectif  1. nombre de descentes  2. distance skiée  3. dénivelé descendu  [1] : ",
                    1, 3, 1);
            r.setObjectif(ObjectifParcours.values()[o - 1]);
            int f = vue.lireEntier("Fin  1. retour au départ  2. point imposé  3. fin libre  [1] : ", 1, 3, 1);
            r.setFin(FinParcours.values()[f - 1]);
            if (r.getFin() == FinParcours.POINT_IMPOSE) {
                r.setArrivee(vue.designer("Point d'arrivée : ", ctrl, x -> true, false).point());
            }
            r.setPistesVariees(vue.ouiNon("Pistes variées (ne pas refaire une piste) ?", false));
            Reponse<Parcours> rep = ctrl.parcours(r);
            if (rep.estOk()) {
                vue.afficher(AffichageResultat.chemin("Parcours de glisse depuis " + position().getNom() + " en "
                        + d + " min au plus :", rep.getResultat()));
            } else {
                vue.afficher(AffichageResultat.echec(rep));
            }
            return;
        }
    }

    // ------------------------------------------------------------------ 4. service (CU05)

    private TypeInfrastructure choisirTypeService(boolean tous) {
        int t = vue.menu("Type de service :", Arrays.stream(TypeInfrastructure.values())
                .map(TypeInfrastructure::libelle).toList(), tous ? "tous" : null);
        return t == 0 ? null : TypeInfrastructure.values()[t - 1];
    }

    private void service() {
        vue.ligne();
        TypeInfrastructure t = choisirTypeService(false);
        Reponse<Itineraire> rep = ctrl.service(new RechercheService(position(), t, profil()));
        if (rep.estOk()) {
            avertissements(rep);
            Itineraire it = rep.getResultat();
            Infrastructure i = ctrl.getDomaine().getInfrastructures().stream()
                    .filter(x -> x.getType() == t && x.isOuvert() && x.getPoint() == it.arrivee()).findFirst().orElse(null);
            vue.afficher(AffichageResultat.chemin(Character.toUpperCase(t.libelle().charAt(0)) + t.libelle().substring(1) + " le plus proche : "
                    + (i == null ? it.arrivee().getNom() : i.getNom() + " (" + it.arrivee().getNom() + ")"), it));
        } else {
            proposerAssouplissement(rep);
        }
    }

    // ------------------------------------------------------------------ 5. profil (CU02)

    private void profilMenu() {
        while (true) {
            vue.ligne();
            Profil p = profil();
            vue.afficher("Profil : " + p.description()
                    + (p.getTypesExclus().isEmpty() ? "" : " ; types exclus : " + p.getTypesExclus().stream()
                    .map(MenuUsager::libelle).toList()));
            int c = vue.menu(null, List.of("Niveau", "Type de glisse", "Niveau maximal des pistes",
                    (p.isEviteTeleski() ? "Accepter" : "Éviter") + " les téléskis",
                    (p.isAccepteDescenteRemontee() ? "Refuser" : "Accepter") + " de descendre en remontée",
                    "Exclure ou réintégrer un type de piste ou de remontée"), "Retour");
            switch (c) {
                case 0 -> {
                    return;
                }
                case 1 -> {
                    int n = vue.menu("Niveau :", Arrays.stream(NiveauUsager.values()).map(NiveauUsager::libelle).toList(), null);
                    p.setNiveau(NiveauUsager.values()[n - 1]);
                }
                case 2 -> {
                    int g = vue.menu("Type de glisse :", Arrays.stream(TypeGlisse.values()).map(TypeGlisse::libelle).toList(), null);
                    p.setTypeGlisse(TypeGlisse.values()[g - 1]);
                }
                case 3 -> {
                    int n = vue.menu("Niveau maximal :", Arrays.stream(Niveau.values()).map(Niveau::libelle).toList(), null);
                    p.setNiveauMaxPiste(Niveau.values()[n - 1]);
                }
                case 4 -> p.setEviteTeleski(!p.isEviteTeleski());
                case 5 -> p.setAccepteDescenteRemontee(!p.isAccepteDescenteRemontee());
                default -> exclure(p);
            }
        }
    }

    private static String libelle(Enum<?> e) {
        return e instanceof TypePiste t ? "piste " + t.libelle() : "remontée " + ((TypeRemontee) e).libelle();
    }

    private void exclure(Profil p) {
        List<Enum<?>> types = new ArrayList<>(Arrays.asList(TypePiste.values()));
        types.addAll(Arrays.asList(TypeRemontee.values()));
        int k = vue.menu("Type (exclu = [x]) :", types.stream().map(t -> (p.getTypesExclus().contains(t) ? "[x] "
                : "[ ] ") + libelle(t)).toList(), "Retour");
        if (k > 0) {
            Enum<?> t = types.get(k - 1);
            if (p.getTypesExclus().contains(t)) {
                p.inclure(t);
            } else {
                p.exclure(t);
            }
        }
    }

    /** Pour les tests. */
    SessionBorne getSession() {
        return session;
    }
}
