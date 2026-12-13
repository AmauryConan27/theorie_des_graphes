package snowride.controleur;

import snowride.graphe.GrapheDomaine;
import snowride.modele.DomaineSkiable;
import snowride.modele.Gestionnaire;
import snowride.modele.TableVitesses;
import snowride.persistance.ChargementRefuse;
import snowride.persistance.ChargeurDomaine;
import snowride.persistance.ChargeurVitesses;
import snowride.persistance.DepotComptes;
import snowride.persistance.DepotEtat;
import snowride.persistance.ErreurChargement;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tout ce qui est chargé pour un domaine : le domaine et son graphe, les vitesses, les comptes et le fichier
 * d'état (EF-01 à EF-04). Bornes et poste de gestion partagent le même contexte, donc le même état (EF-31).
 * Changer de domaine (EF-03, E27) revient à charger un nouveau contexte ; l'état de l'ancien reste dans son
 * fichier.
 */
public final class Contexte {
    private final Path fichierDomaine;
    private final DomaineSkiable domaine;
    private final GrapheDomaine graphe;
    private final TableVitesses vitesses;
    private final Map<String, Gestionnaire> comptes;
    private final DepotEtat depot;
    private final List<ErreurChargement> avertissements;

    private Contexte(Path fichierDomaine, DomaineSkiable domaine, TableVitesses vitesses,
                     Map<String, Gestionnaire> comptes, DepotEtat depot, List<ErreurChargement> avertissements) {
        this.fichierDomaine = fichierDomaine;
        this.domaine = domaine;
        this.graphe = new GrapheDomaine(domaine);
        this.vitesses = vitesses;
        this.comptes = comptes;
        this.depot = depot;
        this.avertissements = avertissements;
    }

    /**
     * Charge un domaine, puis vitesses.txt et comptes.txt du même dossier, puis le fichier d'état
     * etat_&lt;nom&gt; s'il existe (H07).
     *
     * @throws ChargementRefuse si l'un des fichiers contient une erreur bloquante (E01 à E06)
     */
    public static Contexte charger(Path fichierDomaine) throws ChargementRefuse {
        Path dossier = fichierDomaine.toAbsolutePath().getParent();
        ChargeurDomaine ch = new ChargeurDomaine();
        DomaineSkiable d = ch.charger(fichierDomaine);
        List<ErreurChargement> av = new ArrayList<>(ch.avertissements());
        TableVitesses v = new ChargeurVitesses().charger(dossier.resolve("vitesses.txt"));
        Map<String, Gestionnaire> comptes = new DepotComptes().lire(dossier.resolve("comptes.txt"));
        DepotEtat depot = new DepotEtat(DepotEtat.fichierEtat(fichierDomaine));
        av.addAll(depot.lire(d));
        return new Contexte(fichierDomaine, d, v, comptes, depot, av);
    }

    public Path getFichierDomaine() {
        return fichierDomaine;
    }

    public DomaineSkiable getDomaine() {
        return domaine;
    }

    public GrapheDomaine getGraphe() {
        return graphe;
    }

    public TableVitesses getVitesses() {
        return vitesses;
    }

    public Map<String, Gestionnaire> getComptes() {
        return comptes;
    }

    public DepotEtat getDepot() {
        return depot;
    }

    /** @return les avertissements du chargement (E07, E08, E09) */
    public List<ErreurChargement> getAvertissements() {
        return avertissements;
    }
}
