package snowride.persistance;

import snowride.modele.Niveau;
import snowride.modele.NiveauUsager;
import snowride.modele.TableVitesses;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Lit vitesses.txt : lignes VITESSE;niveau_usager;niveau_piste;km/h, les 16 combinaisons (H03). */
public class ChargeurVitesses {

    /**
     * @param f chemin du fichier
     * @return la table des vitesses
     * @throws ChargementRefuse si le fichier est illisible, mal formé ou incomplet
     */
    public TableVitesses charger(Path f) throws ChargementRefuse {
        String nom = String.valueOf(f.getFileName());
        List<ErreurChargement> erreurs = new ArrayList<>();
        TableVitesses t = new TableVitesses();
        List<String> lignes;
        try {
            lignes = Files.readAllLines(f, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            throw new ChargementRefuse(List.of(new ErreurChargement(nom, 0, "E01",
                    "fichier absent ou illisible : " + f.toAbsolutePath(), true)));
        }
        int n = 0;
        for (String brut : lignes) {
            n++;
            String l = brut.strip();
            if (l.isEmpty() || l.startsWith("#")) {
                continue;
            }
            String[] c = l.split(";", -1);
            try {
                if (c.length != 4 || !c[0].equals("VITESSE")) {
                    throw new IllegalArgumentException("format attendu : VITESSE;niveau_usager;niveau_piste;km/h");
                }
                double v = Double.parseDouble(c[3].strip().replace(',', '.'));
                if (v <= 0) {
                    erreurs.add(new ErreurChargement(nom, n, "E05", "vitesse nulle ou négative", true));
                    continue;
                }
                t.definir(NiveauUsager.valueOf(c[1].strip()), Niveau.valueOf(c[2].strip()), v);
            } catch (IllegalArgumentException e) {
                erreurs.add(new ErreurChargement(nom, n, "E02", e instanceof NumberFormatException
                        ? "vitesse non numérique" : e.getMessage(), true));
            }
        }
        if (erreurs.isEmpty() && !t.complete()) {
            erreurs.add(new ErreurChargement(nom, 0, "E02", "les 16 combinaisons de vitesses sont attendues", true));
        }
        if (!erreurs.isEmpty()) {
            throw new ChargementRefuse(erreurs);
        }
        return t;
    }
}
