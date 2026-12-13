package snowride.modele;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Profil de l'usager, conservé pendant la session sur la borne (H16) : niveau, type de glisse et préférences.
 */
public class Profil {
    private NiveauUsager niveau;
    private TypeGlisse typeGlisse;
    private Niveau niveauMaxPiste;
    private boolean eviteTeleski;
    private boolean accepteDescenteRemontee;
    private final Set<Enum<?>> typesExclus = new LinkedHashSet<>();

    /**
     * Profil par défaut d'un niveau et d'un type de glisse : plafond de couleur du niveau (H13),
     * téléskis évités en snowboard (H14), descente en remontée refusée (H15).
     */
    public Profil(NiveauUsager niveau, TypeGlisse typeGlisse) {
        this.niveau = niveau;
        this.typeGlisse = typeGlisse;
        this.niveauMaxPiste = niveau.plafondParDefaut();
        this.eviteTeleski = typeGlisse == TypeGlisse.SNOWBOARD;
        this.accepteDescenteRemontee = false;
    }

    /** @return le profil par défaut d'une borne : intermédiaire, ski */
    public static Profil parDefaut() {
        return new Profil(NiveauUsager.INTERMEDIAIRE, TypeGlisse.SKI);
    }

    /** @return une copie indépendante */
    public Profil copie() {
        Profil p = new Profil(niveau, typeGlisse);
        p.niveauMaxPiste = niveauMaxPiste;
        p.eviteTeleski = eviteTeleski;
        p.accepteDescenteRemontee = accepteDescenteRemontee;
        p.typesExclus.addAll(typesExclus);
        return p;
    }

    public NiveauUsager getNiveau() {
        return niveau;
    }

    /** Change le niveau et remet le plafond de couleur par défaut de ce niveau. */
    public void setNiveau(NiveauUsager niveau) {
        this.niveau = niveau;
        this.niveauMaxPiste = niveau.plafondParDefaut();
    }

    public TypeGlisse getTypeGlisse() {
        return typeGlisse;
    }

    /** Change le type de glisse et l'option « éviter les téléskis » par défaut (H14). */
    public void setTypeGlisse(TypeGlisse typeGlisse) {
        this.typeGlisse = typeGlisse;
        this.eviteTeleski = typeGlisse == TypeGlisse.SNOWBOARD;
    }

    public Niveau getNiveauMaxPiste() {
        return niveauMaxPiste;
    }

    public void setNiveauMaxPiste(Niveau niveauMaxPiste) {
        this.niveauMaxPiste = niveauMaxPiste;
    }

    public boolean isEviteTeleski() {
        return eviteTeleski;
    }

    public void setEviteTeleski(boolean eviteTeleski) {
        this.eviteTeleski = eviteTeleski;
    }

    public boolean isAccepteDescenteRemontee() {
        return accepteDescenteRemontee;
    }

    public void setAccepteDescenteRemontee(boolean accepte) {
        this.accepteDescenteRemontee = accepte;
    }

    /** @return les types exclus (valeurs de TypePiste ou de TypeRemontee) */
    public Set<Enum<?>> getTypesExclus() {
        return Collections.unmodifiableSet(typesExclus);
    }

    /** Exclut un type de piste ou de remontée (EF-13). */
    public void exclure(Enum<?> type) {
        if (!(type instanceof TypePiste) && !(type instanceof TypeRemontee)) {
            throw new IllegalArgumentException("Type non excluable : " + type);
        }
        typesExclus.add(type);
    }

    /** Retire un type des exclusions. */
    public void inclure(Enum<?> type) {
        typesExclus.remove(type);
    }

    /** @return une description courte, affichée sur la borne */
    public String description() {
        StringBuilder sb = new StringBuilder();
        sb.append(niveau.libelle()).append(", ").append(typeGlisse.libelle())
                .append(", pistes jusqu'aux ").append(niveauMaxPiste.libelle()).append('s')
                .append(eviteTeleski ? ", téléskis évités" : ", téléskis acceptés");
        if (accepteDescenteRemontee) {
            sb.append(", descente en remontée acceptée");
        }
        for (Enum<?> t : typesExclus) {
            sb.append(", sans ").append(t instanceof TypePiste tp ? tp.libelle() : ((TypeRemontee) t).libelle());
        }
        return sb.toString();
    }
}
