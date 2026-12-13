package snowride.vue;

import snowride.controleur.Authentification;
import snowride.controleur.Contexte;
import snowride.controleur.ControleurUsager;
import snowride.controleur.Designation;
import snowride.modele.Borne;
import snowride.modele.Gestionnaire;
import snowride.persistance.ChargementRefuse;
import snowride.persistance.ErreurChargement;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Console de SnowRide : saisies contrôlées (E10 à E13) et menu principal, qui sert de « hall » à la simulation
 * multi-postes (EF-30, livrable 1, 6.1). Les bornes et le poste de gestion partagent le même {@link Contexte}.
 */
public class VueConsole {
    /** Fin des saisies (fin du fichier d'entrée, par exemple pour un scénario rejoué). */
    static final class FinSaisie extends RuntimeException {
        FinSaisie() {
            super("fin des saisies");
        }
    }

    private final BufferedReader entree;
    private final PrintStream sortie;
    private final boolean echo;
    private Contexte contexte;

    /**
     * @param echo vrai pour réafficher chaque saisie (entrée redirigée depuis un fichier : la capture montre alors
     *             ce qui a été tapé)
     */
    public VueConsole(Contexte contexte, InputStream entree, PrintStream sortie, boolean echo) {
        this.contexte = contexte;
        this.entree = new BufferedReader(new InputStreamReader(entree, StandardCharsets.UTF_8));
        this.sortie = sortie;
        this.echo = echo;
    }

    /** Console sans domaine chargé : {@link #demarrer} le charge. */
    public VueConsole(InputStream entree, PrintStream sortie, boolean echo) {
        this(null, entree, sortie, echo);
    }

    /**
     * CU13 au lancement : charge le fichier donné, ou, s'il est null, fait choisir un domaine dans la liste du
     * dossier donnees/ (EF-01). Si le chargement est refusé (E01 à E06), les erreurs sont affichées et le choix
     * est redemandé (retour à l'étape 1 de CU13, R-01). Puis le menu principal est lancé.
     */
    public void demarrer(Path fichier) {
        try {
            Path f = fichier;
            Path dossier = fichier == null || fichier.toAbsolutePath().getParent() == null ? Path.of("donnees")
                    : fichier.toAbsolutePath().getParent();
            while (contexte == null) {
                if (f == null) {
                    f = choisirDomaine(dossier, "Quitter le programme");
                    if (f == null) {
                        afficher("Au revoir.");
                        return;
                    }
                }
                contexte = chargerDomaine(f);
                f = null;
            }
        } catch (FinSaisie e) {
            afficher("Fin des saisies : arrêt du programme.");
            return;
        }
        lancer();
    }

    /**
     * EF-01 : fichiers de domaine du dossier (fichiers .txt dont la première ligne utile commence par
     * DOMAINE;), triés par nom.
     */
    public static List<Path> domainesDisponibles(Path dossier) {
        List<Path> res = new ArrayList<>();
        try (java.util.stream.Stream<Path> l = java.nio.file.Files.list(dossier)) {
            for (Path p : l.filter(x -> x.toString().endsWith(".txt")).sorted().toList()) {
                if (nomDomaine(p) != null) {
                    res.add(p);
                }
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            return res;
        }
        return res;
    }

    /** @return le nom déclaré par la ligne DOMAINE du fichier, ou null si ce n'est pas un fichier de domaine */
    static String nomDomaine(Path p) {
        try (BufferedReader r = java.nio.file.Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            String l;
            while ((l = r.readLine()) != null) {
                l = l.strip();
                if (l.isEmpty() || l.startsWith("#")) {
                    continue;
                }
                return l.startsWith("DOMAINE;") ? l.substring(8) : null;
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            return null;
        }
        return null;
    }

    /** Chemin relatif au dossier courant quand c'est possible, pour l'affichage. */
    private static Path relatif(Path p) {
        Path ici = Path.of("").toAbsolutePath();
        Path a = p.toAbsolutePath().normalize();
        return a.startsWith(ici) ? ici.relativize(a) : a;
    }

    /**
     * CU13, étapes 1 et 2 : liste les domaines du dossier et fait choisir par numéro ; on peut aussi saisir le
     * chemin d'un autre fichier (cas 1a : dossier vide ou absent).
     *
     * @param zero libellé du choix 0
     * @return le fichier choisi, ou null pour le choix 0
     */
    Path choisirDomaine(Path dossier, String zero) {
        while (true) {
            List<Path> l = domainesDisponibles(dossier);
            StringBuilder sb = new StringBuilder();
            if (l.isEmpty()) {
                sb.append("Aucun fichier de domaine dans ").append(relatif(dossier)).append(".\n");
            } else {
                sb.append("Domaines disponibles dans ").append(relatif(dossier)).append(" :\n");
                for (int i = 0; i < l.size(); i++) {
                    sb.append("  ").append(i + 1).append(". ").append(l.get(i).getFileName()).append("  (")
                            .append(nomDomaine(l.get(i))).append(")\n");
                }
            }
            sb.append("  0. ").append(zero).append('\n');
            sortie.print(sb);
            String s = lire("Votre choix (numéro, ou chemin d'un autre fichier) : ");
            if (s.isEmpty()) {
                continue;
            }
            try {
                int k = Integer.parseInt(s);
                if (k == 0) {
                    return null;
                }
                if (k >= 1 && k <= l.size()) {
                    return l.get(k - 1);
                }
                afficher("Choix hors limites : saisissez un nombre de 0 à " + l.size() + " ou un chemin.");
            } catch (NumberFormatException e) {
                return Path.of(s);
            }
        }
    }

    public Contexte getContexte() {
        return contexte;
    }

    // ================================================================== saisies

    public void afficher(String s) {
        sortie.print(s);
        if (!s.endsWith("\n")) {
            sortie.println();
        }
    }

    public void ligne() {
        sortie.println();
    }

    /** Lit une ligne (sans les espaces de bord). */
    public String lire(String invite) {
        sortie.print(invite);
        sortie.flush();
        try {
            String s = entree.readLine();
            if (s == null) {
                sortie.println();
                throw new FinSaisie();
            }
            if (echo) {
                sortie.println(s);
            }
            return s.trim();
        } catch (IOException e) {
            throw new FinSaisie();
        }
    }

    /** Mot de passe : masqué quand une vraie console est disponible. */
    String lireMotDePasse(String invite) {
        Console c = System.console();
        if (c != null && !echo) {
            char[] m = c.readPassword(invite);
            if (m == null) {
                throw new FinSaisie();
            }
            return new String(m);
        }
        sortie.print(invite);
        sortie.flush();
        try {
            String s = entree.readLine();
            if (s == null) {
                throw new FinSaisie();
            }
            if (echo) {
                sortie.println("*".repeat(s.length()));
            }
            return s;
        } catch (IOException e) {
            throw new FinSaisie();
        }
    }

    /**
     * E10 : entier entre min et max ; message et nouvelle saisie sinon.
     *
     * @param defaut valeur si la saisie est vide, ou null pour l'interdire
     */
    public int lireEntier(String invite, int min, int max, Integer defaut) {
        while (true) {
            String s = lire(invite);
            if (s.isEmpty() && defaut != null) {
                return defaut;
            }
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) {
                    return v;
                }
                afficher("Choix hors limites : saisissez un nombre de " + min + " à " + max + ".");
            } catch (NumberFormatException e) {
                afficher("Saisie non numérique : saisissez un nombre de " + min + " à " + max + ".");
            }
        }
    }

    /** E10 : entier quelconque (les bornes sont vérifiées par le contrôleur, E13). */
    public int lireEntierLibre(String invite) {
        while (true) {
            String s = lire(invite);
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                afficher("Saisie non numérique : saisissez un nombre entier.");
            }
        }
    }

    /** Menu numéroté : affiche les options (1..n) et « 0. » ; rend le numéro choisi. */
    public int menu(String titre, List<String> options, String zero) {
        StringBuilder sb = new StringBuilder();
        if (titre != null) {
            sb.append(titre).append('\n');
        }
        for (int i = 0; i < options.size(); i++) {
            sb.append("  ").append(i + 1).append(". ").append(options.get(i)).append('\n');
        }
        if (zero != null) {
            sb.append("  0. ").append(zero).append('\n');
        }
        sortie.print(sb);
        return lireEntier("Votre choix : ", zero == null ? 1 : 0, options.size(), null);
    }

    /** Question o/n ; une saisie vide donne la valeur par défaut. */
    public boolean ouiNon(String invite, boolean defaut) {
        while (true) {
            String s = lire(invite + (defaut ? " (O/n) : " : " (o/N) : ")).toLowerCase();
            if (s.isEmpty()) {
                return defaut;
            }
            if (s.equals("o") || s.equals("oui")) {
                return true;
            }
            if (s.equals("n") || s.equals("non")) {
                return false;
            }
            afficher("Répondez par o ou n.");
        }
    }

    /**
     * E11 : désignation par le nom, avec recherche approchée ; liste des correspondances, nouvelle saisie s'il
     * n'y en a aucune.
     *
     * @param garde  ne garde que les correspondances acceptées (pistes seulement, par exemple)
     * @param vide   vrai si une saisie vide est permise (rend alors null)
     */
    public Designation designer(String invite, ControleurUsager c, Predicate<Designation> garde, boolean vide) {
        while (true) {
            String s = lire(invite);
            if (s.isEmpty()) {
                if (vide) {
                    return null;
                }
                continue;
            }
            List<Designation> l = new ArrayList<>(c.chercher(s).stream().filter(garde).toList());
            if (l.isEmpty()) {
                afficher("Aucune correspondance pour « " + s + " ». Nouvelle saisie.");
                continue;
            }
            if (l.size() == 1) {
                afficher("  -> " + l.get(0).libelle());
                return l.get(0);
            }
            int k = menu(null, l.stream().map(Designation::libelle).toList(), "nouvelle saisie");
            if (k > 0) {
                return l.get(k - 1);
            }
        }
    }

    // ================================================================== menu principal

    /** Boucle du menu principal jusqu'à « Quitter le programme » ou la fin des saisies. */
    public void lancer() {
        try {
            while (true) {
                ligne();
                afficher("=== SnowRide | Menu principal | domaine chargé : " + contexte.getDomaine().getNom() + " ===");
                int c = menu(null, List.of("Utiliser une borne", "Poste de gestion (identifiant et mot de passe)"),
                        "Quitter le programme");
                if (c == 0) {
                    afficher("Au revoir.");
                    return;
                }
                if (c == 1) {
                    choisirBorne();
                } else {
                    posteDeGestion();
                }
            }
        } catch (FinSaisie e) {
            afficher("Fin des saisies : arrêt du programme.");
        }
    }

    private void choisirBorne() {
        List<Borne> bornes = new ArrayList<>(contexte.getDomaine().getBornes());
        if (bornes.isEmpty()) {
            afficher("Ce domaine ne déclare aucune borne.");
            return;
        }
        int k = menu("Choix de la borne :", bornes.stream().map(Borne::toString).toList(), "Retour");
        if (k > 0) {
            new MenuUsager(this, contexte, bornes.get(k - 1)).lancer();
        }
    }

    private void posteDeGestion() {
        Authentification auth = new Authentification(contexte.getComptes());
        Gestionnaire g = null;
        while (g == null && !auth.estBloque()) {
            String id = lire("Identifiant : ");
            String mdp = lireMotDePasse("Mot de passe : ");
            g = auth.connecter(id, mdp);
            if (g == null) {
                afficher("Identifiant ou mot de passe incorrect"
                        + (auth.estBloque() ? ". Trois essais manqués : retour au menu principal."
                        : " (" + auth.getEssaisRestants() + " essai(s) restant(s))."));
            }
        }
        if (g != null) {
            Contexte nouveau = new MenuGestionnaire(this, contexte, g).lancer();
            if (nouveau != null) {
                contexte = nouveau;
            }
        }
    }

    /**
     * EF-03, E27 : charge un autre domaine ; en cas d'échec, affiche les erreurs et garde le domaine actuel.
     *
     * @return le nouveau contexte, ou null
     */
    Contexte chargerDomaine(Path fichier) {
        try {
            Contexte c = Contexte.charger(fichier);
            snowride.modele.DomaineSkiable d = c.getDomaine();
            long fermes = d.elements().stream().filter(e -> !e.isOuvert()).count();
            afficher("Domaine « " + d.getNom() + " » chargé : " + d.getSecteurs().size() + " secteurs, "
                    + d.getPoints().size() + " points, " + d.getPistes().size() + " pistes, "
                    + d.getRemontees().size() + " remontées, " + d.getInfrastructures().size() + " service(s), "
                    + d.getBornes().size() + " borne(s) ; " + (fermes == 0 ? "aucun élément fermé"
                    : fermes + " élément(s) fermé(s)") + ".");
            for (ErreurChargement e : c.getAvertissements()) {
                afficher("  " + e);
            }
            return c;
        } catch (ChargementRefuse e) {
            afficher(contexte == null ? "Chargement refusé :" : "Chargement refusé, le domaine actuel est conservé :");
            for (ErreurChargement er : e.getErreurs()) {
                afficher("  " + er);
            }
            return null;
        }
    }
}
