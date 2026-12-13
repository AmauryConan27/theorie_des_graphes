package snowride;

import snowride.modele.DomaineSkiable;
import snowride.modele.TableVitesses;
import snowride.persistance.ChargeurDomaine;
import snowride.persistance.ChargeurVitesses;
import snowride.persistance.DepotEtat;

import java.nio.file.Path;

/** Accès aux jeux de données du livrable 4 (section 2) pour les tests. */
public final class Donnees {
    public static final Path DOSSIER = Path.of("donnees");

    private Donnees() {
    }

    /** @return le domaine chargé, état vide (tout ouvert, H07) */
    public static DomaineSkiable domaine(String fichier) {
        try {
            return new ChargeurDomaine().charger(DOSSIER.resolve(fichier));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return Les Arolles, état vide */
    public static DomaineSkiable arolles() {
        return domaine("les_arolles.txt");
    }

    /** @return Les Arolles avec etat_les_arolles.txt appliqué (lu, jamais réécrit) */
    public static DomaineSkiable arollesAvecEtat() {
        DomaineSkiable d = arolles();
        new DepotEtat(DOSSIER.resolve("etat_les_arolles.txt")).lire(d);
        return d;
    }

    /** @return la table de vitesses.txt */
    public static TableVitesses vitesses() {
        try {
            return new ChargeurVitesses().charger(DOSSIER.resolve("vitesses.txt"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
