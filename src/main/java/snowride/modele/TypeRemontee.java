package snowride.modele;

/** Type d'une remontée mécanique ; le nom de la constante est le mot du fichier de domaine. */
public enum TypeRemontee {
    TAPIS("tapis"), TELESKI("téléski"), TSF("télésiège fixe"), TSD("télésiège débrayable"),
    TELECABINE("télécabine"), TELEPHERIQUE("téléphérique"), FUNICULAIRE("funiculaire");

    private final String libelle;

    TypeRemontee(String libelle) {
        this.libelle = libelle;
    }

    /** @return le libellé en français */
    public String libelle() {
        return libelle;
    }
}
