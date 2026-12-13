package snowride;

import snowride.vue.VueConsole;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Point d'entrée de SnowRide : charge le domaine, l'état et les comptes (CU13), puis lance la vue console.
 * <p>Usage : {@code java snowride.Main [fichier_domaine] [--echo]}. Sans fichier, la liste des domaines de
 * donnees/ est proposée (EF-01).
 * {@code --echo} réaffiche chaque saisie : utile quand l'entrée est un fichier de commandes, pour que la sortie
 * montre ce qui a été tapé (captures du rapport, démonstration).</p>
 */
public class Main {

    public static void main(String[] args) {
        String fichier = null;
        boolean echo = false;
        for (String a : args) {
            if (a.equals("--echo")) {
                echo = true;
            } else {
                fichier = a;
            }
        }
        PrintStream sortie = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        sortie.println("SnowRide" + (fichier == null ? "" : " - chargement du domaine : " + fichier));
        new VueConsole(System.in, sortie, echo).demarrer(fichier == null ? null : Path.of(fichier));
    }
}
//Michka est le goat
