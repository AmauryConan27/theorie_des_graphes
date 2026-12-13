package snowride.vue;

import snowride.controleur.ControleurUsager;
import snowride.controleur.ImpactFermeture;
import snowride.controleur.Reponse;
import snowride.modele.AnalyseAccessibilite;
import snowride.modele.AnalyseCapacite;
import snowride.modele.ChangementEtat;
import snowride.modele.Chemin;
import snowride.modele.ElementExploitable;
import snowride.modele.Infrastructure;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.NiveauUsager;
import snowride.modele.Parcours;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.RemonteeMecanique;
import snowride.modele.ResultatPoint;
import snowride.modele.ResultatSecteur;
import snowride.modele.Secteur;
import snowride.modele.SensTrajet;
import snowride.modele.SimulationFermeture;
import snowride.modele.StatutAcces;
import snowride.modele.TrajetRemontee;
import snowride.modele.TronconDePiste;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Mise en forme des résultats pour la console (EF-14) : un Chemin (itinéraire ou parcours), une analyse
 * d'accessibilité, une simulation, une analyse de capacité, une fiche. Chaque méthode rend une chaîne, sans
 * rien lire ni calculer : les tests peuvent vérifier l'affichage directement.
 */
public final class AffichageResultat {
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String NL = System.lineSeparator();

    private AffichageResultat() {
    }

    // ------------------------------------------------------------------ nombres

    /** @return des minutes avec une décimale et une virgule : « 16,3 min » */
    public static String minutes(double m) {
        return String.format(Locale.FRANCE, "%.1f min", m);
    }

    /** @return une longueur en km avec une décimale : « 4,0 km » */
    public static String km(int metres) {
        return String.format(Locale.FRANCE, "%.1f km", metres / 1000.0);
    }

    /** @return un débit en personnes/heure, « illimité » au-delà de la capacité des remontées */
    public static String debit(long d) {
        return d >= AnalyseCapacite.ILLIMITE ? "illimité" : String.format(Locale.FRANCE, "%,d p/h", d)
                .replace(' ', ' ').replace(' ', ' ');
    }

    public static String heure(LocalDateTime h) {
        return h == null ? "-" : h.format(HEURE);
    }

    private static String etat(ElementExploitable e) {
        return e.isOuvert() ? "ouvert" : "FERMÉ" + (e.getMotif() == null ? "" : " (" + e.getMotif().libelle() + ")");
    }

    private static String coupe(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }

    // ------------------------------------------------------------------ chemins (EF-14)

    /** Une ligne par étape (élément, type, niveau, longueur, durée), puis les totaux et l'heure de l'état. */
    public static String chemin(String titre, Chemin c) {
        StringBuilder sb = new StringBuilder(titre).append(NL);
        if (c.getLiaisons().isEmpty()) {
            return sb.append("  (aucun déplacement)").append(NL).toString();
        }
        sb.append(String.format("  %-3s %-24s %-21s %-7s %9s %10s%n", "#", "Élément", "Type", "Niveau", "Longueur",
                "Durée"));
        List<Liaison> l = c.getLiaisons();
        List<Double> d = c.getDurees();
        int num = 0;
        int i = 0;
        while (i < l.size()) {
            ElementExploitable e = l.get(i).getElement();
            Liaison premiere = l.get(i);
            int longueur = 0;
            double duree = 0;
            while (i < l.size() && l.get(i).getElement() == e) {
                longueur += l.get(i).getLongueur();
                duree += d.get(i);
                i++;
                if (premiere instanceof TrajetRemontee) {
                    break;
                }
            }
            num++;
            String type;
            String niveau;
            String nom = e.getNom();
            String detail = "";
            if (premiere instanceof TronconDePiste t) {
                type = "piste";
                niveau = t.getPiste().getNiveau().libelle();
            } else {
                TrajetRemontee tr = (TrajetRemontee) premiere;
                RemonteeMecanique r = tr.getRemontee();
                type = r.getType().libelle();
                niveau = "-";
                if (tr.getSens() == SensTrajet.DESCENTE) {
                    nom += " (descente)";
                }
                if (r.getAttenteEstimee() > 0) {
                    detail = " (dont " + r.getAttenteEstimee() + " d'attente)";
                }
            }
            sb.append(String.format("  %-3d %-24s %-21s %-7s %9s %10s%s%n", num, coupe(nom, 24), coupe(type, 21),
                    niveau, km(longueur), minutes(duree), detail));
        }
        Niveau nm = c.niveauMax();
        sb.append("  Total : ").append(minutes(c.dureeTotale())).append(" | ").append(km(c.distance()))
                .append(" dont ").append(km(c.distanceSkiee())).append(" de glisse | ")
                .append(c.nbRemontees()).append(" remontée(s) | ").append(c.nbDescentes()).append(" descente(s) | ")
                .append(c.deniveleDescendu()).append(" m de dénivelé | niveau max : ")
                .append(nm == null ? "aucune piste" : nm.libelle()).append(NL);
        if (c instanceof Itineraire it && it.getNbHorsProfil() > 0) {
            sb.append("  Hors profil : ").append(it.getNbHorsProfil()).append(" élément(s)").append(NL);
        }
        if (c instanceof Parcours p) {
            sb.append("  Objectif : ").append(p.getObjectif().libelle()).append(" = ")
                    .append(String.format(Locale.FRANCE, "%,.0f", p.getGain()).replace(' ', ' ').replace(' ', ' '))
                    .append(p.getObjectif() == snowride.modele.ObjectifParcours.NB_DESCENTES ? "" : " m")
                    .append(" | durée planifiée (minutes entières) : ").append(p.getDureeArrondie()).append(" min")
                    .append(NL);
        }
        sb.append("  État du domaine utilisé : ").append(c.getHeureEtat() == null ? "-"
                : c.getHeureEtat().format(DATE_HEURE)).append(NL);
        return sb.toString();
    }

    /** Messages d'une réponse en échec, éléments en cause et propositions (EF-15). */
    public static String echec(Reponse<?> r) {
        StringBuilder sb = new StringBuilder();
        r.getMessages().forEach(m -> sb.append(m).append(NL));
        if (r.getAssouplissement() != null) {
            sb.append("Proposition la moins coûteuse : ").append(String.join(", ", r.getPropositions())).append(NL);
        }
        return sb.toString();
    }

    /** EXT-1 : tableau du front de Pareto. */
    public static String front(List<Itineraire> front) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("  %-3s %10s %-12s %10s  %s%n", "#", "Durée", "Niveau max", "Remontées", "Éléments"));
        int k = 0;
        for (Itineraire it : front) {
            k++;
            Niveau nm = it.niveauMax();
            String elts = it.etapes().stream().map(e -> e.get(0).getElement().getNom()).distinct()
                    .collect(Collectors.joining(" → "));
            sb.append(String.format("  %-3d %10s %-12s %10d  %s%n", k, minutes(it.dureeTotale()),
                    nm == null ? "-" : nm.libelle(), it.nbRemontees(), elts));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ consultation (EF-06 à EF-10)

    public static String listePistes(List<Piste> l) {
        StringBuilder sb = new StringBuilder();
        for (Piste p : l) {
            sb.append(String.format("  %-18s %-6s %-10s %8s  %-22s %s%n", coupe(p.getNom(), 18), p.getNiveau().libelle(),
                    p.getType().libelle(), km(p.longueur()), coupe(ControleurUsager.secteur(p).getNom(), 22), etat(p)));
        }
        return l.isEmpty() ? "  (aucune piste)" + NL : sb.toString();
    }

    public static String listeRemontees(List<RemonteeMecanique> l) {
        StringBuilder sb = new StringBuilder();
        for (RemonteeMecanique r : l) {
            sb.append(String.format("  %-18s %-21s %s + %d min d'attente  %s%n", coupe(r.getNom(), 18),
                    coupe(r.getType().libelle(), 21), minutes(r.getDureeMontee()), r.getAttenteEstimee(), etat(r)));
        }
        return l.isEmpty() ? "  (aucune remontée)" + NL : sb.toString();
    }

    public static String listeInfrastructures(List<Infrastructure> l) {
        StringBuilder sb = new StringBuilder();
        for (Infrastructure i : l) {
            sb.append(String.format("  %-30s %-20s %-20s %s%n", coupe(i.getNom(), 30), i.getType().libelle(),
                    coupe(i.getPoint().getNom(), 20), etat(i)));
        }
        return l.isEmpty() ? "  (aucune infrastructure)" + NL : sb.toString();
    }

    /** EF-08 : fiche d'un élément. */
    public static String fiche(ElementExploitable e) {
        StringBuilder sb = new StringBuilder();
        if (e instanceof Piste p) {
            sb.append("Piste ").append(p.getNom()).append(NL)
                    .append("  Niveau : ").append(p.getNiveau().libelle()).append(" | type : ").append(p.getType().libelle()).append(NL)
                    .append("  Longueur : ").append(p.longueur()).append(" m | dénivelé : ").append(p.denivele()).append(" m").append(NL)
                    .append("  De ").append(p.depart().getNom()).append(" à ").append(p.arrivee().getNom())
                    .append(" (").append(p.getTroncons().size()).append(" tronçon(s))").append(NL);
        } else if (e instanceof RemonteeMecanique r) {
            sb.append(r.getType().libelle().substring(0, 1).toUpperCase()).append(r.getType().libelle().substring(1))
                    .append(" ").append(r.getNom()).append(NL)
                    .append("  De ").append(r.getGareAval().getNom()).append(" à ").append(r.getGareAmont().getNom())
                    .append(" | ").append(r.getLongueur()).append(" m").append(NL)
                    .append("  Durée de montée : ").append(minutes(r.getDureeMontee())).append(" | attente : ")
                    .append(r.getAttenteEstimee()).append(" min | débit : ").append(debit(r.getDebitMontee())).append(NL)
                    .append("  Descente autorisée : ").append(r.isDescenteAutorisee() ? "oui" : "non").append(NL);
        } else if (e instanceof Infrastructure i) {
            String t = i.getType().libelle();
            sb.append(Character.toUpperCase(t.charAt(0))).append(t.substring(1)).append(" ").append(i.getNom()).append(" (").append(i.getPoint().getNom())
                    .append(")").append(NL);
        }
        sb.append("  État : ").append(etat(e));
        if (e.getDernierChangement() != null) {
            ChangementEtat c = e.getDernierChangement();
            sb.append(" | dernier changement : ").append(c.getHeure().format(DATE_HEURE)).append(" par ")
                    .append(c.getGestionnaire());
        }
        return sb.append(NL).toString();
    }

    /** EF-10. */
    public static String synthese(ControleurUsager.Synthese s) {
        StringBuilder sb = new StringBuilder("Synthèse à ").append(heure(s.heure())).append(NL);
        sb.append("  Pistes ouvertes : ").append(s.pistesOuvertes()).append(" / ").append(s.pistes()).append(" (");
        sb.append(s.pistesOuvertesParNiveau().entrySet().stream()
                .map(en -> en.getValue() + " " + en.getKey().libelle() + (en.getValue() > 1 ? "s" : ""))
                .collect(Collectors.joining(", "))).append(")").append(NL);
        sb.append("  Remontées ouvertes : ").append(s.remonteesOuvertes()).append(" / ").append(s.remontees()).append(NL);
        sb.append("  Longueur des pistes ouvertes : ").append(km(s.metresOuverts())).append(NL);
        return sb.toString();
    }

    // ------------------------------------------------------------------ gestion

    /** EF-26 : accessibilité, points et secteurs. */
    public static String accessibilite(AnalyseAccessibilite a) {
        StringBuilder sb = new StringBuilder("Accessibilité depuis ")
                .append(a.getReferences().stream().map(Point::getNom).collect(Collectors.joining(", ")))
                .append(" (").append(a.getNiveau() == null ? "tous niveaux" : a.getNiveau().libelle()).append(")")
                .append(NL);
        for (ResultatPoint p : a.getPoints()) {
            sb.append(String.format("  %-28s %-14s %s%n", coupe(p.getPoint().getNom(), 28),
                    p.isAccessible() ? "accessible" : "INACCESSIBLE", p.isRetourPossible() ? "retour possible" : "SANS RETOUR"));
        }
        for (ResultatSecteur s : a.getSecteurs()) {
            sb.append("  Secteur ").append(s.getSecteur().getNom()).append(" : ").append(s.getStatut().libelle()).append(NL);
        }
        return sb.toString();
    }

    /** CU11, 3a : un tableau par niveau d'usager. */
    public static String accessibiliteParNiveau(Map<NiveauUsager, AnalyseAccessibilite> m) {
        StringBuilder sb = new StringBuilder("Par niveau d'usager (profil par défaut, à ski) :").append(NL);
        for (Map.Entry<NiveauUsager, AnalyseAccessibilite> en : m.entrySet()) {
            AnalyseAccessibilite a = en.getValue();
            sb.append(String.format("  %-14s inaccessibles : %-30s sans retour : %s%n", en.getKey().libelle(),
                    noms(a.pointsInaccessibles()), noms(a.pointsSansRetour())));
        }
        return sb.toString();
    }

    private static String noms(List<Point> l) {
        return l.isEmpty() ? "aucun" : l.stream().map(Point::getNom).collect(Collectors.joining(", "));
    }

    /** EF-27, EF-28, E23, E24 : conséquences d'une fermeture (réelle ou simulée), accessibilité et débit. */
    public static String impact(ImpactFermeture imp) {
        SimulationFermeture s = imp.simulation();
        StringBuilder sb = new StringBuilder("Conséquences de la fermeture de ")
                .append(s.getFermetures().stream().map(ElementExploitable::getNom).collect(Collectors.joining(", ")))
                .append(" :").append(NL);
        if (s.sansEffet() && imp.pertesDeDebit().isEmpty()) {
            return sb.append("  Aucun effet sur l'accessibilité ni sur le débit.").append(NL).toString();
        }
        for (Secteur sec : s.secteursCoupes()) {
            sb.append("  Secteur ").append(sec.getNom()).append(" : inaccessible depuis le front de neige").append(NL);
        }
        sb.append("  Points devenus inaccessibles : ").append(noms(s.devenusInaccessibles())).append(NL);
        sb.append("  Points sans retour           : ").append(noms(s.perdentRetour())).append(NL);
        if (!imp.pertesDeDebit().isEmpty()) {
            sb.append("  Débit maximal depuis les fronts de neige :").append(NL);
            imp.pertesDeDebit().forEach((p, v) -> sb.append(String.format("    %-28s %10s -> %s%n",
                    coupe(p.getNom(), 28), debit(v[0]), debit(v[1]))));
        }
        if (imp.alerte()) {
            sb.append("  !!! ALERTE : ").append(s.perdentRetour().size())
                    .append(" point(s) n'auraient plus de retour vers le front de neige : ")
                    .append(noms(s.perdentRetour())).append(" !!!").append(NL);
        }
        return sb.toString();
    }

    /** CU14 : flot maximal et goulots par point, flot par secteur, criticité. */
    public static String capacite(AnalyseCapacite a) {
        StringBuilder sb = new StringBuilder(a.getScenario() == null ? "Capacité actuelle"
                : "Capacité avec le scénario « " + a.getScenario().getLibelle() + " »").append(NL);
        sb.append(String.format("  %-28s %12s  %s%n", "Point", "Débit max", "Goulots (coupe minimale)"));
        a.getFlotParPoint().forEach((p, f) -> sb.append(String.format("  %-28s %12s  %s%n", coupe(p.getNom(), 28),
                debit(f), a.getGoulotsParPoint().get(p).stream().map(t -> t.getRemontee().getNom()).distinct()
                        .collect(Collectors.joining(", ")))));
        sb.append("  Par secteur :").append(NL);
        a.getFlotParSecteur().forEach((s, f) -> sb.append(String.format("    %-26s %12s%n", coupe(s.getNom(), 26),
                debit(f))));
        sb.append("  Criticité (nombre de points limités par la remontée) :").append(NL);
        a.getCriticite().entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue())
                .forEach(en -> sb.append(String.format("    %-26s %d%n", coupe(en.getKey().getNom(), 26), en.getValue())));
        return sb.toString();
    }

    /** CU15 : comparaison avant / après un scénario, pour les points dont le débit change. */
    public static String comparaison(AnalyseCapacite avant, AnalyseCapacite apres) {
        StringBuilder sb = new StringBuilder("Comparaison avec la situation actuelle :").append(NL);
        boolean change = false;
        for (Map.Entry<Point, Long> en : avant.getFlotParPoint().entrySet()) {
            long b = apres.getFlotParPoint().get(en.getKey());
            if (b != en.getValue()) {
                change = true;
                sb.append(String.format("  %-28s %12s -> %s%n", coupe(en.getKey().getNom(), 28), debit(en.getValue()),
                        debit(b)));
            }
        }
        if (!change) {
            sb.append("  Aucun point ne gagne de débit : la remontée modifiée n'est pas un goulot.").append(NL);
        }
        return sb.toString();
    }

    /** EF-29. */
    public static String journal(List<ChangementEtat> j) {
        if (j.isEmpty()) {
            return "  (journal vide)" + NL;
        }
        StringBuilder sb = new StringBuilder();
        for (ChangementEtat c : j) {
            sb.append(String.format("  %s  %-14s %-22s %-8s %s%n", c.getHeure().format(DATE_HEURE), c.getGestionnaire(),
                    coupe(c.getElement().getNom(), 22), c.isOuvert() ? "OUVERT" : "FERMÉ",
                    c.getMotif() == null ? "" : c.getMotif().libelle()));
        }
        return sb.toString();
    }

    /** Statut lisible pour un secteur. */
    static String statut(StatutAcces s) {
        return s.libelle();
    }
}
