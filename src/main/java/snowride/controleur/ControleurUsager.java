package snowride.controleur;

import snowride.algo.AnalyseurAccessibilite;
import snowride.algo.CalculateurItineraire;
import snowride.algo.CalculateurMulticritere;
import snowride.algo.GenerateurParcours;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.ElementExploitable;
import snowride.modele.FinParcours;
import snowride.modele.Infrastructure;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.Parcours;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Profil;
import snowride.modele.Recherche;
import snowride.modele.RechercheItineraire;
import snowride.modele.RechercheParcours;
import snowride.modele.RechercheService;
import snowride.modele.RemonteeMecanique;
import snowride.modele.Secteur;
import snowride.modele.SensTrajet;
import snowride.modele.TableVitesses;
import snowride.modele.TrajetRemontee;
import snowride.modele.TronconDePiste;
import snowride.modele.TypeInfrastructure;
import snowride.modele.TypePiste;
import snowride.modele.TypeRemontee;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Contrôleur de la borne (CU01 à CU06) : reçoit une Recherche, construit le filtre du profil et appelle le bon
 * calculateur. Il ne garde aucun résultat : chaque demande est calculée sur l'état du moment, qui est partagé
 * avec le poste de gestion (EF-31, H19, E26).
 */
public class ControleurUsager {
    private final GrapheDomaine graphe;
    private final DomaineSkiable domaine;
    private final TableVitesses vitesses;
    private final AnalyseurAccessibilite accessibilite;
    private final Supplier<LocalDateTime> horloge;

    public ControleurUsager(GrapheDomaine graphe, TableVitesses vitesses) {
        this(graphe, vitesses, () -> LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
    }

    /** @param horloge heure de l'état utilisé (fixée dans les tests) */
    public ControleurUsager(GrapheDomaine graphe, TableVitesses vitesses, Supplier<LocalDateTime> horloge) {
        this.graphe = graphe;
        this.domaine = graphe.getDomaine();
        this.vitesses = vitesses;
        this.accessibilite = new AnalyseurAccessibilite(graphe);
        this.horloge = horloge;
    }

    // ================================================================== consultation (CU01)

    /** Secteur d'une piste : celui de son point de départ. */
    public static Secteur secteur(Piste p) {
        return p.depart().getSecteur();
    }

    /** Secteur d'une remontée : celui de sa gare aval. */
    public static Secteur secteur(RemonteeMecanique r) {
        return r.getGareAval().getSecteur();
    }

    /**
     * EF-06 : pistes filtrées ; un filtre null est ignoré.
     *
     * @param seulementOuvertes vrai par défaut pour l'usager
     */
    public List<Piste> pistes(Secteur secteur, Niveau niveau, TypePiste type, boolean seulementOuvertes) {
        return domaine.getPistes().stream()
                .filter(p -> secteur == null || secteur(p) == secteur)
                .filter(p -> niveau == null || p.getNiveau() == niveau)
                .filter(p -> type == null || p.getType() == type)
                .filter(p -> !seulementOuvertes || p.isOuvert())
                .toList();
    }

    /** EF-07 : remontées filtrées ; un filtre null est ignoré. */
    public List<RemonteeMecanique> remontees(Secteur secteur, TypeRemontee type, boolean seulementOuvertes) {
        return domaine.getRemontees().stream()
                .filter(r -> secteur == null || secteur(r) == secteur)
                .filter(r -> type == null || r.getType() == type)
                .filter(r -> !seulementOuvertes || r.isOuvert())
                .toList();
    }

    /** EF-09 : infrastructures par type et par secteur, avec leur état ; un filtre null est ignoré. */
    public List<Infrastructure> infrastructures(TypeInfrastructure type, Secteur secteur) {
        return domaine.getInfrastructures().stream()
                .filter(i -> type == null || i.getType() == type)
                .filter(i -> secteur == null || i.getPoint().getSecteur() == secteur)
                .toList();
    }

    /** Synthèse de l'état du domaine (EF-10). */
    public record Synthese(LocalDateTime heure, Map<Niveau, Integer> pistesOuvertesParNiveau, int pistesOuvertes,
                           int pistes, int remonteesOuvertes, int remontees, int metresOuverts) {
    }

    /** EF-10 : pistes ouvertes par niveau, remontées ouvertes, kilomètres de pistes ouverts. */
    public Synthese synthese() {
        Map<Niveau, Integer> parNiveau = new EnumMap<>(Niveau.class);
        for (Niveau n : Niveau.values()) {
            parNiveau.put(n, 0);
        }
        int ouvertes = 0;
        int metres = 0;
        for (Piste p : domaine.getPistes()) {
            if (p.isOuvert()) {
                parNiveau.merge(p.getNiveau(), 1, Integer::sum);
                ouvertes++;
                metres += p.longueur();
            }
        }
        int rOuvertes = (int) domaine.getRemontees().stream().filter(ElementExploitable::isOuvert).count();
        return new Synthese(horloge.get(), parNiveau, ouvertes, domaine.getPistes().size(), rOuvertes,
                domaine.getRemontees().size(), metres);
    }

    /** Sans accents ni majuscules (E11). */
    static String normaliser(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static boolean correspond(String q, String nom, String id) {
        if (id.equalsIgnoreCase(q)) {
            return true;
        }
        String n = normaliser(nom);
        if (n.startsWith(q)) {
            return true;
        }
        for (String mot : n.split("[\\s'’-]+")) {
            if (mot.startsWith(q)) {
                return true;
            }
        }
        return false;
    }

    /**
     * E11 : recherche approchée d'un point, d'une piste, d'une remontée ou d'un service par le début de son nom
     * (ou d'un mot de son nom), sans tenir compte des majuscules ni des accents ; l'identifiant exact convient
     * aussi.
     *
     * @return les correspondances (points, pistes, remontées, services), vide s'il n'y en a aucune
     */
    public List<Designation> chercher(String saisie) {
        String q = normaliser(saisie == null ? "" : saisie);
        List<Designation> res = new ArrayList<>();
        if (q.isEmpty()) {
            return res;
        }
        for (Point p : domaine.getPoints()) {
            if (correspond(q, p.getNom(), p.getIdentifiant())) {
                res.add(Designation.de(p));
            }
        }
        for (ElementExploitable e : domaine.elements()) {
            if (correspond(q, e.getNom(), e.getIdentifiant())) {
                res.add(Designation.de(e));
            }
        }
        return res;
    }

    // ================================================================== filtres

    private static Predicate<Liaison> filtre(Recherche r) {
        return FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(r.getProfil()))
                .and(FiltreLiaison.sauf(r.getEvites()));
    }

    /** E15 : départ dont aucune liaison sortante n'est ouverte. */
    private <T> Reponse<T> verifierDepart(Point s) {
        List<ElementExploitable> fermes = new ArrayList<>();
        boolean ouverte = false;
        for (Liaison l : graphe.sortantes(s.getIndice())) {
            if (l.isOuverte()) {
                ouverte = true;
            } else if (!fermes.contains(l.getElement())) {
                fermes.add(l.getElement());
            }
        }
        if (ouverte || graphe.sortantes(s.getIndice()).isEmpty()) {
            return null;
        }
        Reponse<T> r = Reponse.<T>echec(Reponse.Statut.AUCUN_ELEMENT_OUVERT_AU_DEPART,
                "Aucun élément n'est ouvert au départ de " + s.getNom() + ". Éléments fermés :").enCause(fermes);
        for (ElementExploitable e : fermes) {
            r.message("  - " + e.getNom() + " (" + e.categorie() + ") : "
                    + (e.getMotif() == null ? "fermé" : e.getMotif().libelle()));
        }
        return r;
    }

    // ================================================================== itinéraire (CU02, CU03, CU06)

    /**
     * CU03 : itinéraire de la recherche, avec étape éventuelle, et explication en cas d'échec (EF-15).
     */
    public Reponse<Itineraire> itineraire(RechercheItineraire r) {
        LocalDateTime h = horloge.get();
        r.setHeureEtat(h);
        Point s = r.getDepart();
        Point t = r.getArrivee();
        ElementExploitable et = r.getElementEtape();
        // E14 : contraintes contradictoires
        if (et != null && r.getEvites().contains(et)) {
            return Reponse.echec(Reponse.Statut.CONFLIT, "Conflit : « " + et.getNom()
                    + " » est à la fois une étape obligatoire et un élément à éviter. Modifiez vos critères.");
        }
        if (r.getElementArrivee() != null && r.getEvites().contains(r.getElementArrivee())) {
            return Reponse.echec(Reponse.Statut.CONFLIT, "Conflit : « " + r.getElementArrivee().getNom()
                    + " » est à la fois l'arrivée et un élément à éviter. Modifiez vos critères.");
        }
        if (et instanceof Piste p && r.getNiveauMax() != null && p.getNiveau().compareTo(r.getNiveauMax()) > 0) {
            return Reponse.echec(Reponse.Statut.CONFLIT, "Conflit : l'étape « " + p.getNom() + " » est une piste "
                    + p.getNiveau().libelle() + ", au-dessus de votre niveau maximal (" + r.getNiveauMax().libelle()
                    + "). Modifiez vos critères.");
        }
        if (et instanceof Piste p && r.getTypesExclus().contains(p.getType())) {
            return Reponse.echec(Reponse.Statut.CONFLIT, "Conflit : l'étape « " + p.getNom() + " » est de type "
                    + p.getType().libelle() + ", que vous avez exclu. Modifiez vos critères.");
        }
        // E19 : service désigné fermé
        if (r.getElementArrivee() instanceof Infrastructure i && !i.isOuvert()) {
            RechercheService rs = new RechercheService(s, i.getType(), r.getProfil());
            r.getEvites().forEach(rs::eviter);
            Reponse<Itineraire> rep = service(rs);
            rep.getMessages().add(0, "Attention : " + i.getType().libelle() + " " + i.getNom() + " est fermé.");
            return rep;
        }
        // E12
        if (s == t && r.getEtape() == null && et == null) {
            return Reponse.echec(Reponse.Statut.DEJA_A_DESTINATION, "Vous êtes déjà à destination.");
        }
        Reponse<Itineraire> e15 = verifierDepart(s);
        if (e15 != null) {
            return e15;
        }
        CalculateurItineraire c = new CalculateurItineraire(graphe, vitesses, r.getProfil().getNiveau(), h);
        Predicate<Liaison> f = filtre(r);
        // découpage en tronçons d'itinéraire : (de, vers, restriction)
        List<Point[]> legs = new ArrayList<>();
        List<Predicate<Liaison>> restr = new ArrayList<>();
        if (et instanceof Piste p) {
            legs.add(new Point[]{s, p.depart()});
            restr.add(l -> true);
            legs.add(new Point[]{p.depart(), p.arrivee()});
            restr.add(l -> l.getElement() == p);
            legs.add(new Point[]{p.arrivee(), t});
            restr.add(l -> true);
        } else if (et instanceof RemonteeMecanique rm) {
            legs.add(new Point[]{s, rm.getGareAval()});
            restr.add(l -> true);
            legs.add(new Point[]{rm.getGareAval(), rm.getGareAmont()});
            restr.add(l -> l == rm.montee());
            legs.add(new Point[]{rm.getGareAmont(), t});
            restr.add(l -> true);
        } else if (r.getEtape() != null) {
            legs.add(new Point[]{s, r.getEtape()});
            restr.add(l -> true);
            legs.add(new Point[]{r.getEtape(), t});
            restr.add(l -> true);
        } else {
            legs.add(new Point[]{s, t});
            restr.add(l -> true);
        }
        Itineraire total = null;
        for (int k = 0; k < legs.size(); k++) {
            Point a = legs.get(k)[0];
            Point b = legs.get(k)[1];
            Itineraire it = c.itineraire(a, b, r.getCritere(), f.and(restr.get(k)));
            if (it == null) {
                Reponse<Itineraire> ex = expliquer(c, a, b, r, restr.get(k));
                if (legs.size() > 1) {
                    ex.getMessages().add(0, "Tronçon d'itinéraire de " + a.getNom() + " à " + b.getNom() + " :");
                }
                return ex;
            }
            total = total == null ? it : total.suivi(it);
        }
        return Reponse.ok(total);
    }

    /** EF-15 : cause de l'absence d'itinéraire de a à b (fermeture E16 ou profil E17) et assouplissement. */
    private Reponse<Itineraire> expliquer(CalculateurItineraire c, Point a, Point b, Recherche r,
                                          Predicate<Liaison> restr) {
        Predicate<Liaison> sauf = FiltreLiaison.sauf(r.getEvites()).and(restr);
        Predicate<Liaison> base = FiltreLiaison.ouvertes().and(sauf);
        if (c.atteignable(a, b, base)) {
            Itineraire it = c.assoupli(a, b, r.getProfil(), base);
            Reponse<Itineraire> rep = Reponse.<Itineraire>echec(Reponse.Statut.PROFIL, "Aucun itinéraire vers "
                    + b.getNom() + " avec votre profil (" + r.getProfil().description() + ").")
                    .assouplissement(it);
            propositions(it, r.getProfil()).forEach(rep::proposer);
            return rep;
        }
        if (c.atteignable(a, b, sauf)) {
            AnalyseurAccessibilite an = accessibilite;
            Predicate<Liaison> autres = FiltreLiaison.autorisees(r.getProfil()).and(sauf);
            List<ElementExploitable> cause = an.fermeturesEnCause(a, b, autres);
            if (cause.isEmpty()) {
                cause = an.fermeturesEnCause(a, b, sauf);
            }
            if (cause.isEmpty()) {
                cause = fermesSurChemin(c, a, b, sauf);
            }
            Reponse<Itineraire> rep = Reponse.<Itineraire>echec(Reponse.Statut.FERMETURE, b.getNom()
                    + " est inaccessible à cause des fermetures.").enCause(cause);
            if (!cause.isEmpty()) {
                rep.message("Élément(s) fermé(s) qui coupent l'accès :");
                for (ElementExploitable e : cause) {
                    rep.message("  - " + e.getNom() + " (" + e.categorie() + ")"
                            + (e.getMotif() == null ? "" : " : " + e.getMotif().libelle()));
                }
            }
            return rep;
        }
        if (!r.getEvites().isEmpty() && c.atteignable(a, b, FiltreLiaison.toutes().and(restr))) {
            return Reponse.echec(Reponse.Statut.INACCESSIBLE, b.getNom()
                    + " est inaccessible si l'on évite les éléments choisis.");
        }
        return Reponse.echec(Reponse.Statut.INACCESSIBLE, b.getNom() + " n'est relié à " + a.getNom()
                + " par aucun chemin du domaine, même tout ouvert.");
    }

    /** Éléments fermés sur l'itinéraire le plus rapide « tout ouvert » (quand aucune réouverture seule ne suffit). */
    private static List<ElementExploitable> fermesSurChemin(CalculateurItineraire c, Point a, Point b,
                                                            Predicate<Liaison> sauf) {
        Itineraire it = c.itineraire(a, b, Critere.DUREE, sauf);
        Set<ElementExploitable> res = new LinkedHashSet<>();
        if (it != null) {
            for (Liaison l : it.getLiaisons()) {
                if (!l.isOuverte()) {
                    res.add(l.getElement());
                }
            }
        }
        return new ArrayList<>(res);
    }

    /** E17 : contraintes du profil que l'itinéraire assoupli enfreint, sous forme de propositions. */
    static List<String> propositions(Itineraire it, Profil profil) {
        List<String> res = new ArrayList<>();
        if (it == null) {
            return res;
        }
        Predicate<Liaison> ok = FiltreLiaison.autorisees(profil);
        for (Liaison l : it.getLiaisons()) {
            if (ok.test(l)) {
                continue;
            }
            String p;
            if (l instanceof TronconDePiste tp) {
                Piste pi = tp.getPiste();
                if (profil.getNiveauMaxPiste() != null && pi.getNiveau().compareTo(profil.getNiveauMaxPiste()) > 0) {
                    p = "accepter un niveau supérieur : pistes " + pi.getNiveau().libelle() + "s (" + pi.getNom() + ")";
                } else {
                    p = "accepter le type " + pi.getType().libelle() + " (" + pi.getNom() + ")";
                }
            } else {
                TrajetRemontee tr = (TrajetRemontee) l;
                RemonteeMecanique rm = tr.getRemontee();
                if (tr.getSens() == SensTrajet.DESCENTE) {
                    p = "descendre en remontée (" + rm.getNom() + ")";
                } else if (rm.getType() == TypeRemontee.TELESKI && profil.isEviteTeleski()) {
                    p = "accepter les téléskis (" + rm.getNom() + ")";
                } else {
                    p = "accepter le type " + rm.getType().libelle() + " (" + rm.getNom() + ")";
                }
            }
            if (!res.contains(p)) {
                res.add(p);
            }
        }
        return res;
    }

    // ================================================================== EXT-1 multicritère

    /**
     * EXT-1 : itinéraires non dominés sur (durée, difficulté, remontées). Le niveau maximal du profil n'est plus
     * une contrainte mais un critère : toutes les pistes ouvertes sont permises, les autres contraintes du profil
     * (téléskis, types exclus, descente en remontée) et les éléments évités restent appliqués.
     *
     * @return le front de Pareto par durée croissante, ou l'échec expliqué comme pour un itinéraire simple
     */
    public Reponse<List<Itineraire>> paretoItineraires(RechercheItineraire r) {
        LocalDateTime h = horloge.get();
        r.setHeureEtat(h);
        if (r.getDepart() == r.getArrivee()) {
            return Reponse.echec(Reponse.Statut.DEJA_A_DESTINATION, "Vous êtes déjà à destination.");
        }
        Reponse<List<Itineraire>> e15 = verifierDepart(r.getDepart());
        if (e15 != null) {
            return e15;
        }
        Profil sansPlafond = r.getProfil().copie();
        sansPlafond.setNiveauMaxPiste(Niveau.NOIRE);
        Predicate<Liaison> f = FiltreLiaison.ouvertes().and(FiltreLiaison.autorisees(sansPlafond))
                .and(FiltreLiaison.sauf(r.getEvites()));
        List<Itineraire> front = new CalculateurMulticritere(graphe, vitesses, r.getProfil().getNiveau(), h)
                .paretoOptimaux(r.getDepart(), r.getArrivee(), f);
        if (front.isEmpty()) {
            Reponse<Itineraire> ex = itineraire(r);
            Reponse<List<Itineraire>> rep = Reponse.echec(ex.getStatut(), "Aucun itinéraire, même en acceptant "
                    + "toutes les pistes.");
            ex.getMessages().forEach(rep::message);
            rep.enCause(ex.getElementsEnCause());
            return rep;
        }
        return Reponse.ok(front);
    }

    // ================================================================== service (CU05)

    /** CU05 : service ouvert du type demandé le plus vite atteint (EF-16, E19). */
    public Reponse<Itineraire> service(RechercheService r) {
        LocalDateTime h = horloge.get();
        r.setHeureEtat(h);
        Point s = r.getDepart();
        TypeInfrastructure type = r.getType();
        List<Infrastructure> fermes = domaine.getInfrastructures().stream()
                .filter(i -> i.getType() == type && !i.isOuvert()).toList();
        boolean unOuvert = domaine.getInfrastructures().stream().anyMatch(i -> i.getType() == type && i.isOuvert());
        if (!unOuvert) {
            Reponse<Itineraire> rep = Reponse.echec(Reponse.Statut.AUCUN_SERVICE,
                    "Aucun service « " + type.libelle() + " » n'est ouvert actuellement.");
            fermes.forEach(i -> rep.message("  - " + i.getNom() + " (" + i.getPoint().getNom() + ") : fermé"));
            return rep;
        }
        Reponse<Itineraire> e15 = verifierDepart(s);
        if (e15 != null) {
            return e15;
        }
        CalculateurItineraire c = new CalculateurItineraire(graphe, vitesses, r.getProfil().getNiveau(), h);
        Itineraire it = c.servicePlusProche(s, type, filtre(r));
        if (it != null) {
            Reponse<Itineraire> rep = Reponse.ok(it);
            fermes.forEach(i -> rep.message("Fermé : " + i.getNom() + " (" + i.getPoint().getNom() + ")"));
            return rep;
        }
        Predicate<Liaison> base = FiltreLiaison.ouvertes().and(FiltreLiaison.sauf(r.getEvites()));
        Itineraire sansProfil = c.servicePlusProche(s, type, base);
        if (sansProfil != null) {
            Itineraire ass = c.assoupli(s, sansProfil.arrivee(), r.getProfil(), base);
            Reponse<Itineraire> rep = Reponse.<Itineraire>echec(Reponse.Statut.PROFIL, "Aucun service « "
                    + type.libelle() + " » ouvert n'est atteignable avec votre profil.").assouplissement(ass);
            propositions(ass, r.getProfil()).forEach(rep::proposer);
            return rep;
        }
        return Reponse.echec(Reponse.Statut.AUCUN_SERVICE, "Aucun service « " + type.libelle()
                + " » ouvert n'est atteignable depuis " + s.getNom() + " dans l'état actuel.");
    }

    // ================================================================== parcours (CU04)

    /** CU04 : parcours de glisse (EF-17 à EF-19, E13, E18). */
    public Reponse<Parcours> parcours(RechercheParcours r) {
        LocalDateTime h = horloge.get();
        r.setHeureEtat(h);
        int D = r.getDureeMax();
        if (D < 1 || D > GenerateurParcours.DUREE_MAX) {
            return Reponse.echec(Reponse.Statut.DUREE_HORS_BORNES, "Durée refusée : " + D
                    + " min. Durées acceptées : de 1 à " + GenerateurParcours.DUREE_MAX + " min (8 h).");
        }
        if (r.getFin() == FinParcours.POINT_IMPOSE && r.getArrivee() == null) {
            return Reponse.echec(Reponse.Statut.CONFLIT, "Fin « point imposé » choisie sans point d'arrivée.");
        }
        Point s = r.getDepart();
        Reponse<Parcours> e15 = verifierDepart(s);
        if (e15 != null) {
            return e15;
        }
        GenerateurParcours g = new GenerateurParcours(graphe, vitesses, r.getProfil().getNiveau(), filtre(r), h);
        Parcours p = r.isPistesVariees()
                ? g.varie(s, D, r.getObjectif(), r.getFin(), r.getArrivee())
                : g.optimal(s, D, r.getObjectif(), r.getFin(), r.getArrivee());
        if (p != null) {
            return Reponse.ok(p);
        }
        int dmin = g.dureeMinimale(s, r.getObjectif(), r.getFin(), r.getArrivee());
        if (dmin > D) {
            return Reponse.<Parcours>echec(Reponse.Statut.DUREE_INSUFFISANTE, "Aucun parcours possible en " + D
                    + " min. Durée minimale nécessaire : " + dmin + " min.").dureeMinimale(dmin);
        }
        if (dmin > 0) {
            return Reponse.<Parcours>echec(Reponse.Statut.DUREE_INSUFFISANTE, "L'option « pistes variées » n'a "
                    + "trouvé aucun parcours en " + D + " min ; sans cette option, " + dmin + " min suffisent.")
                    .dureeMinimale(dmin);
        }
        GenerateurParcours libre = new GenerateurParcours(graphe, vitesses, r.getProfil().getNiveau(),
                FiltreLiaison.ouvertes().and(FiltreLiaison.sauf(r.getEvites())), h);
        int dLibre = libre.dureeMinimale(s, r.getObjectif(), r.getFin(), r.getArrivee());
        if (dLibre > 0) {
            Reponse<Parcours> rep = Reponse.<Parcours>echec(Reponse.Statut.PROFIL, "Aucun parcours possible avec "
                    + "votre profil (" + r.getProfil().description() + "), même en 8 h.").dureeMinimale(dLibre);
            Parcours px = libre.optimal(s, Math.max(dLibre, Math.min(D, GenerateurParcours.DUREE_MAX)),
                    r.getObjectif(), r.getFin(), r.getArrivee());
            if (px != null) {
                propositions(new Itineraire(px.getLiaisons(), px.getDurees(), h), r.getProfil())
                        .forEach(rep::proposer);
            }
            return rep;
        }
        return Reponse.echec(Reponse.Statut.INACCESSIBLE, "Aucun parcours possible depuis " + s.getNom()
                + " dans l'état actuel, même en 8 h.");
    }

    public DomaineSkiable getDomaine() {
        return domaine;
    }
}
