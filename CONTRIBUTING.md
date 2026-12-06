# Règles de travail sur le dépôt

Le sujet demande que l'historique montre **la progression du projet et la participation de chaque membre**. Ces règles servent à ça.

## 1. Chacun commite avec son propre compte

Avant le premier commit, sur chaque ordinateur :

```bash
git config --global user.name "Prénom Nom"
git config --global user.email "adresse-du-compte-github@exemple.com"
```

L'adresse doit être celle du compte GitHub, sinon les commits n'apparaissent pas dans les statistiques du dépôt.

## 2. Une branche par fonctionnalité

```bash
git switch main
git pull
git switch -c chargement-domaine      # nom court de la fonctionnalité
# ... travail, commits ...
git push -u origin chargement-domaine
```

Puis ouvrir une Pull Request vers `main` sur GitHub. Un autre membre la relit et la fusionne. Cela laisse une trace de qui a fait quoi et de qui a relu.

Branches prévues (livrable 3, section 7) :

| Branche | Responsable |
| --- | --- |
| `modele-chargement` | Ion, Hadrien |
| `itineraires-dijkstra` | Hadrien |
| `etat-accessibilite` | Amaury |
| `vues-console` | Ion |
| `parcours-glisse` | Ion |
| `capacite` | Amaury |
| `tests` | tous |

## 3. Des commits petits et fréquents

Un commit = une étape qui compile. Message au présent, qui dit ce qui change :

- `Ajoute la lecture des lignes REMONTEE et le contrôle E06`
- `Corrige le départage des itinéraires de même durée (H21)`
- `Ajoute les tests de Dijkstra sur Les Arolles`

À éviter : un seul gros commit la veille du rendu, ou des messages comme « update » ou « fix ».

## 4. Avant de pousser

```bash
mvn test
```

Ne jamais pousser sur `main` un code qui ne compile pas.
