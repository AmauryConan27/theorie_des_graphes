package snowride.modele;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Contrôles de cohérence du modèle (étape 1) : attributs dérivés du livrable 2, profils H13 à H15. */
class ModeleTest {

    private final Secteur s = new Secteur("S", "Secteur");
    private final Point haut = new Point("H", "Haut", 2000, s, false, 0);
    private final Point milieu = new Point("M", "Milieu", 1800, s, false, 1);
    private final Point bas = new Point("B", "Bas", 1500, s, true, 2);

    @Test
    void pisteLongueurEtDenivele() {
        Piste p = new Piste("P", "Piste", Niveau.BLEUE, TypePiste.DAMEE);
        p.ajouterTroncon(new TronconDePiste(p, 2, milieu, bas, 700));
        p.ajouterTroncon(new TronconDePiste(p, 1, haut, milieu, 500));
        assertEquals(1200, p.longueur());
        assertEquals(500, p.denivele());
        assertSame(haut, p.depart());
        assertSame(bas, p.arrivee());
    }

    @Test
    void remonteeAvecDescenteAutoriseeADeuxTrajets() {
        RemonteeMecanique tc = new RemonteeMecanique("R", "TC", TypeRemontee.TELECABINE, bas, haut,
                2000, 9, 1800, 0, true);
        assertEquals(2, tc.getTrajets().size());
        assertSame(haut, tc.getTrajets().get(1).getOrigine());
        assertEquals(SensTrajet.DESCENTE, tc.getTrajets().get(1).getSens());
    }

    @Test
    void cheminCompteLesDescentesEtLeNiveauMax() {
        Piste p = new Piste("P", "Piste", Niveau.ROUGE, TypePiste.DAMEE);
        TronconDePiste t1 = new TronconDePiste(p, 1, haut, milieu, 500);
        TronconDePiste t2 = new TronconDePiste(p, 2, milieu, bas, 700);
        p.ajouterTroncon(t1);
        p.ajouterTroncon(t2);
        RemonteeMecanique r = new RemonteeMecanique("R", "TK", TypeRemontee.TELESKI, bas, haut,
                1500, 6, 900, 0, false);
        Itineraire it = new Itineraire(List.of(r.montee(), t1, t2, r.montee(), t1, t2),
                List.of(6.0, 1.0, 1.0, 6.0, 1.0, 1.0), LocalDateTime.now());
        assertEquals(2, it.nbDescentes());
        assertEquals(2, it.nbRemontees());
        assertEquals(Niveau.ROUGE, it.niveauMax());
        assertEquals(1000, it.deniveleDescendu());
        assertEquals(4, it.etapes().size());
    }

    @Test
    void profilParDefautH13H14H15() {
        Profil snow = new Profil(NiveauUsager.DEBUTANT, TypeGlisse.SNOWBOARD);
        assertEquals(Niveau.VERTE, snow.getNiveauMaxPiste());
        assertTrue(snow.isEviteTeleski());
        assertFalse(snow.isAccepteDescenteRemontee());
        Profil copie = snow.copie();
        copie.setNiveauMaxPiste(Niveau.NOIRE);
        assertEquals(Niveau.VERTE, snow.getNiveauMaxPiste());
    }
}
