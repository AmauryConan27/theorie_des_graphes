package snowride.controleur;

import snowride.algo.AnalyseurAccessibilite;
import snowride.algo.AnalyseurCapacite;
import snowride.graphe.FiltreLiaison;
import snowride.graphe.GrapheDomaine;
import snowride.modele.AnalyseAccessibilite;
import snowride.modele.AnalyseCapacite;
import snowride.modele.ChangementEtat;
import snowride.modele.DomaineSkiable;
import snowride.modele.ElementExploitable;
import snowride.modele.Gestionnaire;
import snowride.modele.Infrastructure;
import snowride.modele.MotifFermeture;
import snowride.modele.NiveauUsager;
import snowride.modele.Piste;
import snowride.modele.RemonteeMecanique;
import snowride.modele.ScenarioAmelioration;
import snowride.persistance.DepotEtat;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Contrôleur du poste de gestion (CU07 à CU15) : ouvre ou ferme un élément, écrit l'état, lance analyses et
 * simulations. Toute modification est appliquée en mémoire (donc vue aussitôt par les bornes, EF-31), puis le
 * fichier d'état est réécrit (H26) ; si l'écriture échoue, la modification reste en mémoire et l'écriture est
 * retentée à la modification suivante (E25).
 */
public class ControleurGestionnaire {

    /**
     * Résultat d'une action du gestionnaire.
     *
     * @param effectuee  vrai si l'état a changé
     * @param enregistre vrai si le fichier d'état a été écrit
     * @param message    message à afficher
     */
    public record Action(boolean effectuee, boolean enregistre, String message) {
    }

    private final Contexte contexte;
    private final DomaineSkiable domaine;
    private final GrapheDomaine graphe;
    private final DepotEtat depot;
    private final Gestionnaire gestionnaire;
    private final Supplier<LocalDateTime> horloge;
    /** Vrai si une écriture a échoué et doit être retentée (E25). */
    private boolean ecritureEnAttente;

    public ControleurGestionnaire(Contexte contexte, Gestionnaire gestionnaire) {
        this(contexte, gestionnaire, () -> LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
    }

    public ControleurGestionnaire(Contexte contexte, Gestionnaire gestionnaire, Supplier<LocalDateTime> horloge) {
        this.contexte = contexte;
        this.domaine = contexte.getDomaine();
        this.graphe = contexte.getGraphe();
        this.depot = contexte.getDepot();
        this.gestionnaire = gestionnaire;
        this.horloge = horloge;
    }

    public Gestionnaire getGestionnaire() {
        return gestionnaire;
    }

    /** @return vrai si des modifications n'ont pas pu être écrites (E25) */
    public boolean isEcritureEnAttente() {
        return ecritureEnAttente;
    }

    /** @return les motifs proposés pour cet élément (EF-22, EF-23 ; aucun pour une infrastructure, EF-24) */
    public static List<MotifFermeture> motifsPossibles(ElementExploitable e) {
        if (e instanceof Piste) {
            return List.of(MotifFermeture.pourPiste());
        }
        if (e instanceof RemonteeMecanique) {
            return List.of(MotifFermeture.pourRemontee());
        }
        return List.of();
    }

    // ================================================================== analyse avant fermeture

    /**
     * Analyse à afficher avant de confirmer la fermeture (EF-28) : accessibilité et capacité, avant et après.
     * L'état réel n'est pas modifié.
     */
    public ImpactFermeture analyserFermeture(Collection<? extends ElementExploitable> fermetures) {
        AnalyseurAccessibilite an = new AnalyseurAccessibilite(graphe);
        AnalyseCapacite avant = new AnalyseurCapacite(graphe).analyser();
        AnalyseCapacite apres = new AnalyseurCapacite(graphe, FiltreLiaison.ouvertes(fermetures)).analyser();
        return new ImpactFermeture(an.simuler(fermetures), avant, apres);
    }

    /** CU12, EF-27 : simulation d'une ou plusieurs fermetures, sans modifier l'état réel. */
    public ImpactFermeture simuler(Collection<? extends ElementExploitable> fermetures) {
        return analyserFermeture(fermetures);
    }

    // ================================================================== changements d'état (CU08 à CU10)

    /**
     * Ferme un élément (EF-22 à EF-24). L'analyse et la confirmation (E23) sont faites avant, par la vue.
     *
     * @param motif motif de fermeture (null pour une infrastructure)
     */
    public Action fermer(ElementExploitable e, MotifFermeture motif) {
        if (!e.isOuvert()) {
            return new Action(false, false, e.getNom() + " : déjà fermé ; aucune modification.");
        }
        if (e instanceof Infrastructure) {
            motif = null;
        } else if (motif == null || !motifsPossibles(e).contains(motif)) {
            throw new IllegalArgumentException("Motif non valable pour " + e.getNom() + " : " + motif);
        }
        return changer(e, false, motif);
    }

    /** Ouvre un élément (EF-22 à EF-24). */
    public Action ouvrir(ElementExploitable e) {
        if (e.isOuvert()) {
            return new Action(false, false, e.getNom() + " : déjà ouvert ; aucune modification.");
        }
        return changer(e, true, null);
    }

    private Action changer(ElementExploitable e, boolean ouvert, MotifFermeture motif) {
        ChangementEtat ch = new ChangementEtat(e, horloge.get(), ouvert, motif, gestionnaire.getIdentifiant());
        e.appliquer(ch);
        String quoi = e.getNom() + " : " + (ouvert ? "ouvert" : "fermé")
                + (motif == null ? "" : " (" + motif.libelle() + ")");
        try {
            depot.enregistrer(ch, domaine);
            ecritureEnAttente = false;
            return new Action(true, true, quoi + ". État enregistré.");
        } catch (IOException ex) {
            ecritureEnAttente = true;
            return new Action(true, false, quoi + ". ÉCHEC de l'écriture du fichier d'état (" + raison(ex)
                    + ") : la modification est gardée en mémoire et l'enregistrement sera retenté à la "
                    + "modification suivante.");
        }
    }

    /** EF-25 : temps d'attente estimé d'une remontée, en minutes (0 à 120). */
    public Action saisirAttente(RemonteeMecanique r, int minutes) {
        if (minutes < 0 || minutes > 120) {
            return new Action(false, false, "Attente refusée : " + minutes + " min (de 0 à 120 min).");
        }
        r.setAttenteEstimee(minutes);
        String quoi = "Attente de " + r.getNom() + " : " + minutes + " min";
        try {
            depot.ecrire(domaine);
            ecritureEnAttente = false;
            return new Action(true, true, quoi + ". État enregistré.");
        } catch (IOException ex) {
            ecritureEnAttente = true;
            return new Action(true, false, quoi + ". ÉCHEC de l'écriture du fichier d'état (" + raison(ex)
                    + ") : gardé en mémoire, nouvel essai à la modification suivante.");
        }
    }

    private static String raison(IOException ex) {
        if (ex instanceof java.nio.file.AccessDeniedException a) {
            return "accès refusé à " + a.getFile();
        }
        return ex.getClass().getSimpleName() + " : " + ex.getMessage();
    }

    /** @return le journal des changements d'état (EF-29), du plus ancien au plus récent */
    public List<ChangementEtat> journal() {
        return depot.journal();
    }

    // ================================================================== analyses (CU11, CU14, CU15)

    /** CU11 : accessibilité tous niveaux depuis les fronts de neige (EF-26). */
    public AnalyseAccessibilite analyserAccessibilite() {
        return new AnalyseurAccessibilite(graphe).analyser(List.of(), null);
    }

    /** CU11, 3a : accessibilité par niveau d'usager (profil par défaut de chaque niveau, à ski). */
    public Map<NiveauUsager, AnalyseAccessibilite> analyserParNiveau() {
        AnalyseurAccessibilite an = new AnalyseurAccessibilite(graphe);
        Map<NiveauUsager, AnalyseAccessibilite> res = new EnumMap<>(NiveauUsager.class);
        for (NiveauUsager n : NiveauUsager.values()) {
            res.put(n, an.analyser(List.of(), AnalyseurAccessibilite.profilDuNiveau(n)));
        }
        return res;
    }

    /** CU14 : capacité et goulots dans l'état actuel. */
    public AnalyseCapacite analyserCapacite() {
        return new AnalyseurCapacite(graphe).analyser();
    }

    /** CU15 : simulation d'une stratégie d'amélioration, sans modifier l'état réel. */
    public AnalyseCapacite simulerCapacite(ScenarioAmelioration scenario) {
        return new AnalyseurCapacite(graphe).simuler(scenario);
    }

    public Contexte getContexte() {
        return contexte;
    }
}
