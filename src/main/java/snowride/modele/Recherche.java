package snowride.modele;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Demande commune aux trois recherches (livrable 2, vue 2) : départ, contraintes, éléments évités
 * et heure de l'état utilisé (H19). Le niveau maximal et les types exclus sont pris du profil au départ,
 * puis modifiables pour cette seule recherche.
 */
public abstract class Recherche {
    private final Point depart;
    private final Profil profil;
    private final Set<ElementExploitable> evites = new LinkedHashSet<>();
    private LocalDateTime heureEtat;

    protected Recherche(Point depart, Profil profil) {
        this.depart = depart;
        this.profil = profil.copie();
    }

    public Point getDepart() {
        return depart;
    }

    /** @return le profil appliqué à cette recherche (copie de celui de la session) */
    public Profil getProfil() {
        return profil;
    }

    public Niveau getNiveauMax() {
        return profil.getNiveauMaxPiste();
    }

    public void setNiveauMax(Niveau n) {
        profil.setNiveauMaxPiste(n);
    }

    public Set<Enum<?>> getTypesExclus() {
        return profil.getTypesExclus();
    }

    public Set<ElementExploitable> getEvites() {
        return Collections.unmodifiableSet(evites);
    }

    /** Ajoute un élément à éviter (EF-13). */
    public void eviter(ElementExploitable e) {
        evites.add(e);
    }

    public LocalDateTime getHeureEtat() {
        return heureEtat;
    }

    public void setHeureEtat(LocalDateTime heureEtat) {
        this.heureEtat = heureEtat;
    }
}
