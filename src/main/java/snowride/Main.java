package snowride;

/**
 * Point d'entrée de SnowRide.
 * Usage : java snowride.Main donnees/les_arolles.txt
 */
public class Main {

    public static void main(String[] args) {
        String fichier = args.length > 0 ? args[0] : "donnees/les_arolles.txt";
        System.out.println("SnowRide - domaine : " + fichier);
        // À faire : charger le domaine (ChargeurDomaine), l'état (DepotEtat), puis lancer VueConsole.
    }
}
//michka c le goat