package snowride.persistance;

/**
 * Erreur ou avertissement relevé au chargement d'un fichier (EF-02) : fichier, numéro de ligne, cause.
 * Une erreur bloquante annule le chargement ; un avertissement est seulement signalé (E07, E08, E09).
 */
public class ErreurChargement {
    private final String fichier;
    private final int ligne;
    private final String code;
    private final String message;
    private final boolean bloquante;

    /**
     * @param fichier   nom du fichier
     * @param ligne     numéro de ligne (0 si l'erreur porte sur tout le fichier)
     * @param code      cas d'erreur du livrable 1 (E01 à E09)
     * @param message   cause, compréhensible par un gestionnaire
     * @param bloquante vrai si le chargement est refusé
     */
    public ErreurChargement(String fichier, int ligne, String code, String message, boolean bloquante) {
        this.fichier = fichier;
        this.ligne = ligne;
        this.code = code;
        this.message = message;
        this.bloquante = bloquante;
    }

    public String getFichier() {
        return fichier;
    }

    public int getLigne() {
        return ligne;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public boolean isBloquante() {
        return bloquante;
    }

    @Override
    public String toString() {
        return (bloquante ? "ERREUR " : "Avertissement ") + code + " - " + fichier
                + (ligne > 0 ? ", ligne " + ligne : "") + " : " + message;
    }
}
