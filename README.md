# NuitDeLInfo2026

## Moteur 3D labyrinthique

Le dossier `moteur` contient un moteur de raycasting Java Swing. Le monde de demo genere un labyrinthe de 6 x 6 salles,
avec des couloirs, des variations de plafond et une ambiance pierre/bois aux
couleurs douces. Les sept personnages et accessoires de la demo sont regroupes
dans la deuxieme salle, juste apres la salle de depart.

### Lancer

Depuis la racine du projet :

```powershell
javac -encoding UTF-8 -d out moteur\*.java
java -cp out moteur.MainMoteur
```

Pour verifier le rendu des objets, leur echelle et le passage des portes :

```powershell
java -Djava.awt.headless=true -cp out moteur.VerifObjets
```

### Commandes

- `Z` / `S` : avancer / reculer
- `Q` / `D` : se deplacer lateralement
- Fleches gauche / droite : tourner
- `Maj` : courir
- `E` : ouvrir ou fermer la porte devant soi

Les passages du labyrinthe sont ouverts au depart. Le joueur traverse une
ouverture en continu : les salles sont des zones du meme plan, il n'y a pas de
teleportation.

### Creer un labyrinthe

`World.creerLabyrinthe(colonnes, rangees, graine)` genere autant de salles que
souhaite, en gardant un resultat reproductible avec la meme graine.
`World.creerMondeDemo()` regle la demo sur 6 x 6.

### Ajouter des salles a la main

Une salle est un plan de caracteres de largeur constante :

- `#` : mur
- `.` : sol
- `D` : emplacement d'une porte

Chaque salle peut definir sa hauteur de plafond en unites du monde :

```java
Room hall = new Room("Hall", 0.9,
        "#####",
        "#...#",
        "#...D",
        "#...#",
        "#####");
Room crypte = new Room("Crypte", 1.25,
        "#####",
        "#...#",
        "D...#",
        "#...#",
        "#####");
```

Pour un passage physique, placez les salles cote a cote avec les deux cases `D`
sur la meme coordonnee du monde, puis connectez-les :

```java
World monde = new World();
monde.ajouterSalle(hall, 0, 0);
monde.ajouterSalle(crypte, 4, 0);
monde.connecter(hall, 4, 2, crypte, 0, 2);
```

Les murs partages doivent se superposer, et les ouvertures doivent avoir la
meme orientation. Les couleurs de plafond et de sol peuvent aussi etre passees
au constructeur de `Room`. Le rendu, la generation du labyrinthe et le joueur
se reglent dans `CalculMoteur`, `World` et `Moteur3D`.

### Ajouter des objets et des personnages

Le raycasting utilise des sprites-billboards : des images transparentes placees
dans le monde, qui gardent leur profondeur et sont masquees par les murs. C'est
le principe 2.5D des jeux de labyrinthe de l'epoque. La demo ajoute deja des
sentinelles animees, des torches et des caisses.

```java
monde.ajouterObjet(new Personnage("Garde", 20.5, 12.5,
        new Color(112, 62, 54), 0.8)); // le dernier parametre active la patrouille
monde.ajouterObjet(Objet3D.torche(12.5, 20.5));
monde.ajouterObjet(Objet3D.caisse(28.5, 28.5));
```

Un personnage sans rayon de patrouille reste sur place avec une animation
d'attente. Pour un objet anime personnalise, passez des images `BufferedImage`
et une cadence en images par seconde au constructeur `Objet3D`. Les objets
doivent etre places sur une case accessible et peuvent etre deplaces avec
`placerA(x, y)`. Le monde met a jour leurs animations avec
`actualiserObjets(deltaSecondes)`.