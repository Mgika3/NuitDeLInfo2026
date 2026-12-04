# Labyrinthe 3D

## Lancer le jeu

Depuis la racine du projet, compiler puis lancer avec Maven (necessaire pour
decoder le son MP3 des collisions) :

```powershell
mvn compile exec:java
```

## Commandes

- `ZQSD` : se deplacer ; `Maj` : courir.
- Fleches gauche/droite : tourner la camera.
- `F` : activer ou eteindre la torche ; `E` : ouvrir ou fermer une porte.
- Clic gauche : tirer ; clic droit : lancer une roquette sur une porte blindee.
- Touches `1` a `4` : repondre a l'enigme de la prison.

## Salles speciales

Les coordonnees `(x, y)` sont des indices de salle, a partir de `(0, 0)`.

| Coordonnees | Theme |
| --- | --- |
| `(0, 0)` | Studio des annees 2010 |
| `(2, 0)` | Lignotants multicolores |
| `(3, 0)` | Porte fuyante |
| `(7, 0)` | Porte mouvante |
| `(2, 1)` | Deplacements restreints |
| `(6, 2)` | Patinage artistique |
| `(3, 2)` | Confusion des touches |
| `(4, 2)` | Dans le noir |
| `(1, 3)` | Cases musicales |
| `(4, 3)` | Chemin unique |
| `(7, 3)` | Tours et detours |
| `(5, 4)` | Vision unique |
| `(0, 5)` | Balles rebondissantes |
| `(1, 5)` | Deplacement inverse |
| `(4, 5)` | Ralentissement |
| `(7, 5)` | Teleportation |
| `(3, 6)` | Rendez-vous en prison |
| `(6, 6)` | Noel |
| `(4, 7)` | Bienvenue dans la matrice |
| `(6, 7)` | Seisme |

Dans la salle musicale, ecouter la melodie a l'entree puis rejouer les notes en
marchant sur les cases colorees. Dans la prison, la reponse a l'enigme est `4`.
Dans « Chemin unique », rester sur les axes centraux et utiliser le clic droit
pour detruire la porte blindee de sortie.

L'eclairage est renforce dans les salles equipees de lumieres; la salle « Dans
le noir » reste volontairement obscure. Dans le studio 2010 `(0, 0)`, les
appareils sont organises en coin jeu video et espace de travail. Une balle qui
touche un mur ou le joueur joue `moteur/sons/impact-balle.mp3` et se duplique,
jusqu'a cinq balles dans le monde.