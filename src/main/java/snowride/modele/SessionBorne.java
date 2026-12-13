package snowride.modele;

import java.time.LocalDateTime;

/** Session d'un usager sur une borne : porte le profil, perdu à la fin de la session (H16). */
public class SessionBorne {
    private final Borne borne;
    private final LocalDateTime debut;
    private final Profil profil;

    public SessionBorne(Borne borne, LocalDateTime debut) {
        this.borne = borne;
        this.debut = debut;
        this.profil = Profil.parDefaut();
    }

    public Borne getBorne() {
        return borne;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public Profil getProfil() {
        return profil;
    }
}
