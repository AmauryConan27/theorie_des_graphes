package snowride.modele;

/** Compte d'un gestionnaire : le mot de passe n'est connu que par son empreinte SHA-256 (H22). */
public class Gestionnaire {
    private final String identifiant;
    private final String motDePasseHache;

    public Gestionnaire(String identifiant, String motDePasseHache) {
        this.identifiant = identifiant;
        this.motDePasseHache = motDePasseHache;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    /** @return l'empreinte SHA-256 en hexadécimal minuscule */
    public String getMotDePasseHache() {
        return motDePasseHache;
    }
}
