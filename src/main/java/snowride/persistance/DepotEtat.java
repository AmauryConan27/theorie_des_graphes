package snowride.persistance;

import snowride.modele.ChangementEtat;
import snowride.modele.DomaineSkiable;
import snowride.modele.ElementExploitable;
import snowride.modele.MotifFermeture;
import snowride.modele.RemonteeMecanique;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lecture et réécriture du fichier d'état etat_&lt;domaine&gt;.txt (livrable 3, 3.2).
 * <ul>
 *   <li>ETAT;element;OUVERT|FERME;motif;horodatage;gestionnaire : un changement d'état (motif vide pour une
 *   ouverture, ou pour une infrastructure, EF-24). Les lignes sont
 *   appliquées dans l'ordre : l'état courant d'un élément est celui de son dernier changement (livrable 2).
 *   Le fichier garde donc aussi l'historique horodaté demandé par EF-29 (journal).</li>
 *   <li>ATTENTE;remontee;minutes : attente estimée courante (EF-25).</li>
 * </ul>
 * Fichier absent : tout est ouvert, sans attente (H07). Ligne inconnue ou mal formée : ignorée avec
 * avertissement (E09). Le fichier est réécrit en entier après chaque modification (H26).
 */
public class DepotEtat {
    /** Format de l'horodatage : 2026-11-29T10:47. */
    public static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final Path fichier;
    private final List<ChangementEtat> journal = new ArrayList<>();

    /** @param fichier chemin du fichier d'état */
    public DepotEtat(Path fichier) {
        this.fichier = fichier;
    }

    /** @return le fichier d'état associé à un fichier de domaine : même dossier, préfixe etat_ */
    public static Path fichierEtat(Path fichierDomaine) {
        return fichierDomaine.resolveSibling("etat_" + fichierDomaine.getFileName());
    }

    public Path getFichier() {
        return fichier;
    }

    /** @return les changements d'état connus, du plus ancien au plus récent (journal EF-29) */
    public List<ChangementEtat> journal() {
        return Collections.unmodifiableList(journal);
    }

    /**
     * Lit le fichier d'état et l'applique au domaine.
     *
     * @param d domaine chargé
     * @return les avertissements (lignes ignorées, E09) ; liste vide si tout est appliqué ou si le fichier est absent
     */
    public List<ErreurChargement> lire(DomaineSkiable d) {
        journal.clear();
        List<ErreurChargement> avertissements = new ArrayList<>();
        String nom = String.valueOf(fichier.getFileName());
        if (!Files.exists(fichier)) {
            return avertissements;
        }
        List<String> lignes;
        try {
            lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        } catch (IOException e) {
            avertissements.add(new ErreurChargement(nom, 0, "E01",
                    "fichier d'état illisible, état par défaut utilisé : " + fichier.toAbsolutePath(), false));
            return avertissements;
        }
        int n = 0;
        for (String brut : lignes) {
            n++;
            String l = brut.strip();
            if (l.isEmpty() || l.startsWith("#")) {
                continue;
            }
            String[] c = l.split(";", -1);
            String probleme = appliquerLigne(d, c);
            if (probleme != null) {
                avertissements.add(new ErreurChargement(nom, n, "E09", "ligne ignorée : " + probleme, false));
            }
        }
        return avertissements;
    }

    /** Applique une ligne ; renvoie la cause si elle est ignorée, null sinon. */
    private String appliquerLigne(DomaineSkiable d, String[] c) {
        if (c[0].equals("ATTENTE")) {
            if (c.length != 3) {
                return "format attendu ATTENTE;remontee;minutes";
            }
            RemonteeMecanique r = d.remontee(c[1]);
            if (r == null) {
                return "remontée inconnue du domaine : " + c[1];
            }
            try {
                r.setAttenteEstimee(Integer.parseInt(c[2]));
            } catch (IllegalArgumentException e) {
                return "attente invalide : " + c[2];
            }
            return null;
        }
        if (!c[0].equals("ETAT") || c.length != 6) {
            return "format attendu ETAT;element;OUVERT|FERME;motif;horodatage;gestionnaire";
        }
        ElementExploitable e = d.element(c[1]);
        if (e == null) {
            return "élément inconnu du domaine : " + c[1];
        }
        boolean ouvert;
        if (c[2].equals("OUVERT")) {
            ouvert = true;
        } else if (c[2].equals("FERME")) {
            ouvert = false;
        } else {
            return "état inconnu « " + c[2] + " » (OUVERT ou FERME)";
        }
        MotifFermeture motif = null;
        if (!c[3].isEmpty()) {
            try {
                motif = MotifFermeture.valueOf(c[3]);
            } catch (IllegalArgumentException ex) {
                return "motif inconnu : « " + c[3] + " »";
            }
        }
        LocalDateTime h;
        try {
            h = LocalDateTime.parse(c[4], HORODATAGE);
        } catch (DateTimeParseException ex) {
            return "horodatage invalide : « " + c[4] + " »";
        }
        ChangementEtat ch = new ChangementEtat(e, h, ouvert, ouvert ? null : motif, c[5]);
        e.appliquer(ch);
        journal.add(ch);
        return null;
    }

    /**
     * Ajoute un changement au journal et réécrit le fichier. Le changement doit déjà être appliqué à l'élément.
     *
     * @throws IOException si l'écriture échoue (E25) : le changement reste en mémoire et sera écrit à la
     *                     prochaine réécriture
     */
    public void enregistrer(ChangementEtat changement, DomaineSkiable d) throws IOException {
        journal.add(changement);
        ecrire(d);
    }

    /**
     * Réécrit le fichier d'état en entier : journal des changements, puis attentes non nulles.
     *
     * @throws IOException si l'écriture échoue (E25)
     */
    public void ecrire(DomaineSkiable d) throws IOException {
        List<String> lignes = new ArrayList<>();
        lignes.add("# ETAT;element;OUVERT|FERME;motif;horodatage;gestionnaire");
        for (ChangementEtat ch : journal) {
            lignes.add(String.join(";", "ETAT", ch.getElement().getIdentifiant(),
                    ch.isOuvert() ? "OUVERT" : "FERME", ch.getMotif() == null ? "" : ch.getMotif().name(),
                    ch.getHeure().format(HORODATAGE), ch.getGestionnaire()));
        }
        lignes.add("# ATTENTE;remontee;minutes");
        for (RemonteeMecanique r : d.getRemontees()) {
            if (r.getAttenteEstimee() > 0) {
                lignes.add("ATTENTE;" + r.getIdentifiant() + ";" + r.getAttenteEstimee());
            }
        }
        Files.write(fichier, lignes, StandardCharsets.UTF_8);
    }
}
