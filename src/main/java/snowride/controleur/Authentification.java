package snowride.controleur;

import snowride.modele.Gestionnaire;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

/**
 * Authentification des gestionnaires (EF-21, H22, H23, E21) : compare l'empreinte SHA-256 du mot de passe saisi
 * à celle de comptes.txt ; aucun mot de passe n'est conservé en clair. Trois essais, puis retour au menu
 * principal.
 */
public class Authentification {
    /** Nombre d'essais autorisés (E21). */
    public static final int ESSAIS = 3;

    private final Map<String, Gestionnaire> comptes;
    private int essaisRestants = ESSAIS;

    public Authentification(Map<String, Gestionnaire> comptes) {
        this.comptes = comptes;
    }

    /** @return l'empreinte SHA-256 du mot de passe, en hexadécimal minuscule (64 caractères) */
    public static String empreinte(String motDePasse) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(motDePasse.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    /**
     * Un essai de connexion. En cas d'échec, le nombre d'essais restants diminue ; on ne dit pas si c'est
     * l'identifiant ou le mot de passe qui est faux.
     *
     * @return le gestionnaire connecté, ou null
     * @throws IllegalStateException s'il ne reste plus d'essai
     */
    public Gestionnaire connecter(String identifiant, String motDePasse) {
        if (essaisRestants <= 0) {
            throw new IllegalStateException("Plus d'essai disponible");
        }
        Gestionnaire g = comptes.get(identifiant);
        if (g != null && MessageDigest.isEqual(g.getMotDePasseHache().getBytes(StandardCharsets.US_ASCII),
                empreinte(motDePasse).getBytes(StandardCharsets.US_ASCII))) {
            essaisRestants = ESSAIS;
            return g;
        }
        essaisRestants--;
        return null;
    }

    public int getEssaisRestants() {
        return essaisRestants;
    }

    /** @return vrai après trois échecs : retour au menu principal (E21) */
    public boolean estBloque() {
        return essaisRestants <= 0;
    }

    /** Nouvelle tentative depuis le menu principal : trois nouveaux essais. */
    public void reinitialiser() {
        essaisRestants = ESSAIS;
    }
}
