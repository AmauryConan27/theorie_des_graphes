# SnowRide

Application Java d'aide à la navigation sur un domaine skiable, modélisé par un graphe orienté valué.
Projet de Théorie des graphes, ING2 semestre 1 2026-2027, ECE Paris.

Équipe Ing2-TD5 : Hadrien Billonneau, Amaury Conan, Ion Stavila.

## Lancer le programme

Prérequis : Java 17 ou plus, Maven (ou IntelliJ, qui importe le `pom.xml`).

```bash
mvn compile
mvn exec:java -Dexec.mainClass=snowride.Main -Dexec.args="donnees/les_arolles.txt"
mvn test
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

L'architecture suit le diagramme de classes orienté implémentation du livrable 3 (section 5) : chaque couche n'appelle que celle du dessous.

## Compte de test

Gestionnaire : `gest.pistes`, mot de passe `neige2026` (empreinte SHA-256 dans `donnees/comptes.txt`).

## Utilisation d'outils d'IA

Les livrables 1 à 3, les jeux de données initiaux, le prototype de capacité et la structure de ce dépôt ont été préparés avec l'aide de Claude (Anthropic). Les principaux prompts sont conservés pour le rapport final, comme le demande le sujet.
