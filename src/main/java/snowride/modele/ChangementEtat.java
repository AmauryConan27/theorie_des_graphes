package snowride.modele;

import java.time.LocalDateTime;

/** Trace d'un changement d'état : qui a changé quoi, quand et pourquoi (EF-29, livrable 2, vue 3). */
public class ChangementEtat {
    private final ElementExploitable element;
    private final LocalDateTime heure;
    private final boolean ouvert;
    private final MotifFermeture motif;
    private final String gestionnaire;

    /**
     * @param element      élément concerné
     * @param heure        horodatage
     * @param ouvert       nouvel état
     * @param motif        motif de fermeture (null pour une ouverture)
     * @param gestionnaire identifiant du gestionnaire
     */
    public ChangementEtat(ElementExploitable element, LocalDateTime heure, boolean ouvert,
                          MotifFermeture motif, String gestionnaire) {
        this.element = element;
        this.heure = heure;
        this.ouvert = ouvert;
        this.motif = motif;
        this.gestionnaire = gestionnaire;
    }

    public ElementExploitable getElement() {
        return element;
    }

    public LocalDateTime getHeure() {
        return heure;
    }

    public boolean isOuvert() {
        return ouvert;
    }

    public MotifFermeture getMotif() {
        return motif;
    }

    public String getGestionnaire() {
        return gestionnaire;
    }
}
