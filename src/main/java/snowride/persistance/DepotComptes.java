package snowride.persistance;

import snowride.modele.Gestionnaire;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lit comptes.txt : lignes COMPTE;identifiant;empreinte SHA-256 (H22). Aucun mot de passe en clair. */
public class DepotComptes {

    /**
     * @param f chemin du fichier de comptes
     * @return les gestionnaires, par identifiant
     * @throws ChargementRefuse si le fichier est illisible ou mal formé
     */
    public Map<String, Gestionnaire> lire(Path f) throws ChargementRefuse {
        String nom = String.valueOf(f.getFileName());
        Map<String, Gestionnaire> comptes = new LinkedHashMap<>();
        List<ErreurChargement> erreurs = new ArrayList<>();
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
            if (c.length != 3 || !c[0].equals("COMPTE") || !c[2].strip().matches("[0-9a-fA-F]{64}")) {
                erreurs.add(new ErreurChargement(nom, n, "E02",
                        "format attendu : COMPTE;identifiant;empreinte SHA-256 (64 caractères hexadécimaux)", true));
                continue;
            }
            if (comptes.putIfAbsent(c[1].strip(), new Gestionnaire(c[1].strip(), c[2].strip().toLowerCase())) != null) {
                erreurs.add(new ErreurChargement(nom, n, "E03", "compte en double : " + c[1], true));
            }
        }
        if (!erreurs.isEmpty()) {
            throw new ChargementRefuse(erreurs);
        }
        return comptes;
    }
}
