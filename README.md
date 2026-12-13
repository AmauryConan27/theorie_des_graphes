# SnowRide

Application Java d'aide à la navigation sur un domaine skiable, modélisé par un graphe orienté valué.
Projet de Théorie des graphes, ING2 semestre 1 2026-2027, ECE Paris.

Équipe Ing2-TD5 : Hadrien Billonneau, Amaury Conan, Ion Stavila.

## Lancer le programme

Prérequis : un **JDK** 17 ou plus (pas seulement un JRE), Maven (ou IntelliJ, qui importe le `pom.xml`).
Avec un simple JRE (par exemple le paquet Ubuntu `openjdk-25-jre-headless`), la compilation échoue avec
« release version 17 not supported » : installer le JDK (`sudo apt install openjdk-25-jdk-headless`),
ou faire pointer `JAVA_HOME` vers un JDK.

```bash
mvn compile
mvn exec:java -Dexec.mainClass=snowride.Main                                    # liste des domaines de donnees/ (EF-01)
mvn exec:java -Dexec.mainClass=snowride.Main -Dexec.args="donnees/les_arolles.txt"
mvn test                                                                         # 128 tests JUnit 5 (les 95 du livrable 4 et des contrôles ajoutés)
```

Options de `snowride.Main` : `[fichier_domaine] [--echo]`. `--echo` réaffiche chaque saisie, utile quand l'entrée est un fichier :
`java -cp target/classes snowride.Main donnees/les_arolles.txt --echo < rapport/captures/scenarios/03_borne_B1_itineraires.txt`.

Autres commandes :

```bash
java -cp target/classes snowride.persistance.GenerateurDomaine   # régénère donnees/grand_domaine.txt (graine fixe)
rapport/captures/rejouer.sh                                      # régénère les captures console (après mvn compile)
```

Sans Maven : ouvrir le dossier dans IntelliJ (File > Open > `pom.xml`), puis lancer `snowride.Main`.

Prototype de capacité (nouveau besoin du 25/11), sans compilation :

```bash
cd prototype
java PrototypeCapacite.java ../donnees/les_arolles.txt R_PLAN=1800 R_LAC=3000
```

## Organisation du dépôt

| Dossier | Contenu |
| --- | --- |
| `src/main/java/snowride/vue` | Menus console, affichage des résultats |
| `src/main/java/snowride/controleur` | Contrôleurs usager et gestionnaire, authentification |
| `src/main/java/snowride/algo` | Dijkstra, parcours en largeur, programmation dynamique, Edmonds-Karp |
| `src/main/java/snowride/graphe` | `GrapheDomaine` (listes d'adjacence), `Cout`, `FiltreLiaison` |
| `src/main/java/snowride/modele` | Classes du modèle conceptuel (livrable 2) |
| `src/main/java/snowride/persistance` | Lecture et écriture des fichiers texte |
| `src/test/java/snowride` | Tests JUnit 5 |
| `donnees/` | Domaines de test, état, comptes, vitesses (format : livrable 3, section 3) |
| `prototype/` | Prototype de flot maximal et ses résultats |
| `docs/` | Livrables déposés |
| `rapport/` | Rapport final, résultats des tests du livrable 4, captures console |
| `ERRATA.md` | Corrections et points ouverts depuis les livrables |

L'architecture suit le diagramme de classes orienté implémentation du livrable 3 (section 5) : chaque couche n'appelle que celle du dessous.

## Compte de test

Gestionnaire : `gest.pistes`, mot de passe `neige2026` (empreinte SHA-256 dans `donnees/comptes.txt`).

## Utilisation d'outils d'IA

Les livrables 1 à 3, les jeux de données initiaux, le prototype de capacité et la structure de ce dépôt ont été préparés avec l'aide de Claude (Anthropic). Le code du rendu final (application, tests, générateur, captures) a été écrit avec Claude Code à partir des livrables 1 à 4. Détail : `rapport/RAPPORT_FINAL.md`, section 10.
