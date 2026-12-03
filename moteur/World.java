package moteur;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class World {
    private static final int TAILLE_SALLE = 9;
    private static final int PAS_SALLE = TAILLE_SALLE - 1;
    private final List<PlacementSalle> salles = new ArrayList<PlacementSalle>();
    private final List<Objet3D> objets = new ArrayList<Objet3D>();
    private final Map<Long, CaseMonde> cases = new HashMap<Long, CaseMonde>();
    private final Map<Long, Door> portes = new HashMap<Long, Door>();
    private double angleDepart;

    public void ajouterSalle(Room salle, int x, int y) {
        if (salle == null || contient(salle)) {
            throw new IllegalArgumentException("La salle est invalide ou deja presente dans le monde.");
        }
        for (int localY = 0; localY < salle.getHauteur(); localY++) {
            for (int localX = 0; localX < salle.getLargeur(); localX++) {
                CaseMonde celluleExistante = cases.get(cle(x + localX, y + localY));
                char nouvelle = salle.getTuile(localX, localY);
                if (celluleExistante != null && celluleExistante.tuile != nouvelle) {
                    throw new IllegalArgumentException("Les salles se chevauchent avec des plans incompatibles.");
                }
            }
        }
        PlacementSalle placement = new PlacementSalle(salle, x, y);
        salles.add(placement);
        for (int localY = 0; localY < salle.getHauteur(); localY++) {
            for (int localX = 0; localX < salle.getLargeur(); localX++) {
                long cle = cle(x + localX, y + localY);
                CaseMonde cellule = cases.get(cle);
                if (cellule == null) {
                    cellule = new CaseMonde(salle.getTuile(localX, localY));
                    cases.put(cle, cellule);
                }
                cellule.salles.add(placement);
            }
        }
    }

    public void ajouterSalle(Room salle) {
        int x = 0;
        for (PlacementSalle placement : salles) {
            x = Math.max(x, placement.x + placement.salle.getLargeur() + 1);
        }
        ajouterSalle(salle, x, 0);
    }

    public Room getPremiereSalle() {
        if (salles.isEmpty()) {
            throw new IllegalStateException("Le monde ne contient aucune salle.");
        }
        return salles.get(0).salle;
    }

    public int getNombreSalles() {
        return salles.size();
    }

    public void ajouterObjet(Objet3D objet) {
        if (objet == null || objets.contains(objet)) {
            throw new IllegalArgumentException("L'objet est invalide ou deja present.");
        }
        int x = (int) Math.floor(objet.getX());
        int y = (int) Math.floor(objet.getY());
        char tuile = getTuile(x, y);
        Door porte = getPorte(x, y);
        if (tuile == '#' || (tuile == 'D' && (porte == null || !porte.estOuverte()))) {
            throw new IllegalArgumentException("Un objet doit etre place sur une case accessible.");
        }
        objets.add(objet);
    }

    public void retirerObjet(Objet3D objet) {
        objets.remove(objet);
    }

    public List<Objet3D> getObjets() {
        return Collections.unmodifiableList(objets);
    }

    public void actualiserObjets(double deltaSecondes) {
        for (Objet3D objet : objets) {
            objet.actualiser(deltaSecondes);
        }
    }

    public double getXDepart() {
        PlacementSalle depart = getPremierPlacement();
        return depart.x + depart.salle.getLargeur() / 2.0;
    }

    public double getYDepart() {
        PlacementSalle depart = getPremierPlacement();
        return depart.y + depart.salle.getHauteur() / 2.0;
    }

    public double getAngleDepart() {
        return angleDepart;
    }

    public int getOrigineX() {
        int minimum = Integer.MAX_VALUE;
        for (PlacementSalle placement : salles) {
            minimum = Math.min(minimum, placement.x);
        }
        return minimum == Integer.MAX_VALUE ? 0 : minimum;
    }

    public int getOrigineY() {
        int minimum = Integer.MAX_VALUE;
        for (PlacementSalle placement : salles) {
            minimum = Math.min(minimum, placement.y);
        }
        return minimum == Integer.MAX_VALUE ? 0 : minimum;
    }

    public int getLargeurMonde() {
        int maximum = Integer.MIN_VALUE;
        for (PlacementSalle placement : salles) {
            maximum = Math.max(maximum, placement.x + placement.salle.getLargeur());
        }
        return maximum == Integer.MIN_VALUE ? 0 : maximum - getOrigineX();
    }

    public int getHauteurMonde() {
        int maximum = Integer.MIN_VALUE;
        for (PlacementSalle placement : salles) {
            maximum = Math.max(maximum, placement.y + placement.salle.getHauteur());
        }
        return maximum == Integer.MIN_VALUE ? 0 : maximum - getOrigineY();
    }

    public Door connecter(Room salleA, int xA, int yA, Room salleB, int xB, int yB) {
        PlacementSalle placementA = trouverPlacement(salleA);
        PlacementSalle placementB = trouverPlacement(salleB);
        if (placementA == null || placementB == null) {
            throw new IllegalArgumentException("Les deux salles doivent appartenir au monde.");
        }
        if (salleA.getTuile(xA, yA) != 'D' || salleA.getPorte(xA, yA) != null
                || salleB.getTuile(xB, yB) != 'D' || salleB.getPorte(xB, yB) != null) {
            throw new IllegalArgumentException("Chaque extremite doit etre une porte libre.");
        }

        int mondeXA = placementA.x + xA;
        int mondeYA = placementA.y + yA;
        int mondeXB = placementB.x + xB;
        int mondeYB = placementB.y + yB;
        long clePorte = cle(mondeXA, mondeYA);
        CaseMonde cellulePorte = cases.get(clePorte);
        if ((salleA == salleB && xA == xB && yA == yB)
                || mondeXA != mondeXB || mondeYA != mondeYB
                || cellulePorte == null || cellulePorte.salles.size() != 2
                || portes.containsKey(clePorte)) {
            throw new IllegalArgumentException("Les portes doivent partager une seule case libre du monde.");
        }
        if (salleA.getAxePorte(xA, yA) != salleB.getAxePorte(xB, yB)) {
            throw new IllegalArgumentException("Les deux portes doivent avoir la meme orientation.");
        }

        Door porte = new Door(salleA, xA, yA, salleB, xB, yB);
        salleA.ajouterPorte(xA, yA, porte);
        salleB.ajouterPorte(xB, yB, porte);
        portes.put(clePorte, porte);
        return porte;
    }

    char getTuile(int x, int y) {
        CaseMonde cellule = cases.get(cle(x, y));
        return cellule == null ? '#' : cellule.tuile;
    }

    Door getPorte(int x, int y) {
        return portes.get(cle(x, y));
    }

    Room getSalleA(double x, double y, Room preference) {
        int caseX = (int) Math.floor(x);
        int caseY = (int) Math.floor(y);
        CaseMonde cellule = cases.get(cle(caseX, caseY));
        if (cellule != null) {
            for (PlacementSalle placement : cellule.salles) {
                if (placement.salle == preference && cellule.tuile != '#') {
                    return preference;
                }
            }
            if (cellule.tuile != '#') {
                return cellule.salles.get(0).salle;
            }
        }
        return preference != null ? preference : getPremiereSalle();
    }

    Room getSallePourTuile(int x, int y, Room preference) {
        CaseMonde cellule = cases.get(cle(x, y));
        if (cellule != null) {
            for (PlacementSalle placement : cellule.salles) {
                if (placement.salle == preference) {
                    return preference;
                }
            }
            return cellule.salles.get(0).salle;
        }
        return getPremiereSalle();
    }

    private PlacementSalle getPremierPlacement() {
        if (salles.isEmpty()) {
            throw new IllegalStateException("Le monde ne contient aucune salle.");
        }
        return salles.get(0);
    }

    private boolean contient(Room salle) {
        return trouverPlacement(salle) != null;
    }

    private PlacementSalle trouverPlacement(Room salle) {
        for (PlacementSalle placement : salles) {
            if (placement.salle == salle) {
                return placement;
            }
        }
        return null;
    }

    private long cle(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }

    public static World creerMondeDemo() {
        return creerLabyrinthe(6, 6, 2000L, true);
    }

    public static World creerLabyrinthe(int colonnes, int rangees, long graine) {
        return creerLabyrinthe(colonnes, rangees, graine, false);
    }

    private static World creerLabyrinthe(int colonnes, int rangees, long graine,
            boolean ajouterObjetsDemo) {
        if (colonnes < 1 || rangees < 1) {
            throw new IllegalArgumentException("Le labyrinthe doit contenir au moins une salle.");
        }

        Random aleatoire = new Random(graine);
        boolean[][] visitees = new boolean[rangees][colonnes];
        boolean[][] est = new boolean[rangees][colonnes];
        boolean[][] sud = new boolean[rangees][colonnes];
        List<int[]> pile = new ArrayList<int[]>();
        visitees[0][0] = true;
        pile.add(new int[] { 0, 0 });
        boolean premierPassage = true;
        double directionDepart = 0;
        int premiereVoisineX = 0;
        int premiereVoisineY = 0;
        int[] dx = { 1, 0, -1, 0 };
        int[] dy = { 0, 1, 0, -1 };

        while (!pile.isEmpty()) {
            int[] courant = pile.get(pile.size() - 1);
            List<Integer> directions = new ArrayList<Integer>();
            for (int direction = 0; direction < dx.length; direction++) {
                int voisinX = courant[0] + dx[direction];
                int voisinY = courant[1] + dy[direction];
                if (voisinX >= 0 && voisinX < colonnes && voisinY >= 0 && voisinY < rangees
                        && !visitees[voisinY][voisinX]) {
                    directions.add(direction);
                }
            }
            if (directions.isEmpty()) {
                pile.remove(pile.size() - 1);
                continue;
            }

            int direction = directions.get(aleatoire.nextInt(directions.size()));
            int voisinX = courant[0] + dx[direction];
            int voisinY = courant[1] + dy[direction];
            if (dx[direction] == 1) {
                est[courant[1]][courant[0]] = true;
            } else if (dx[direction] == -1) {
                est[courant[1]][voisinX] = true;
            } else if (dy[direction] == 1) {
                sud[courant[1]][courant[0]] = true;
            } else {
                sud[voisinY][courant[0]] = true;
            }
            if (premierPassage) {
                directionDepart = Math.atan2(dy[direction], dx[direction]);
                premiereVoisineX = voisinX;
                premiereVoisineY = voisinY;
                premierPassage = false;
            }
            visitees[voisinY][voisinX] = true;
            pile.add(new int[] { voisinX, voisinY });
        }

        World monde = new World();
        Room[][] cellules = new Room[rangees][colonnes];
        for (int y = 0; y < rangees; y++) {
            for (int x = 0; x < colonnes; x++) {
                Room salle = creerSalleLabyrinthe(x, y, x > 0 && est[y][x - 1],
                        y > 0 && sud[y - 1][x], est[y][x], sud[y][x]);
                cellules[y][x] = salle;
                monde.ajouterSalle(salle, x * PAS_SALLE, y * PAS_SALLE);
            }
        }
        for (int y = 0; y < rangees; y++) {
            for (int x = 0; x < colonnes; x++) {
                if (est[y][x]) {
                    monde.connecter(cellules[y][x], TAILLE_SALLE - 1, 4,
                            cellules[y][x + 1], 0, 4);
                }
                if (sud[y][x]) {
                    monde.connecter(cellules[y][x], 4, TAILLE_SALLE - 1,
                            cellules[y + 1][x], 4, 0);
                }
            }
        }
        monde.angleDepart = directionDepart;
        if (ajouterObjetsDemo) {
            int origineSalleX = premiereVoisineX * PAS_SALLE;
            int origineSalleY = premiereVoisineY * PAS_SALLE;
            monde.ajouterObjet(new Personnage("Sentinelle", origineSalleX + 3.3,
                    origineSalleY + 4.5, new Color(112, 62, 54), 0.25));
            monde.ajouterObjet(new Personnage("Archiviste", origineSalleX + 5.7,
                    origineSalleY + 4.5, new Color(67, 94, 103)));
            monde.ajouterObjet(new Personnage("Voyageuse", origineSalleX + 4.5,
                    origineSalleY + 3.2, new Color(128, 102, 54)));
            monde.ajouterObjet(Objet3D.torche(origineSalleX + 4.5, origineSalleY + 2.0));
            monde.ajouterObjet(Objet3D.torche(origineSalleX + 4.5, origineSalleY + 6.0));
            monde.ajouterObjet(Objet3D.torche(origineSalleX + 6.3, origineSalleY + 4.5));
            monde.ajouterObjet(Objet3D.caisse(origineSalleX + 2.2, origineSalleY + 4.5));
        }
        return monde;
    }

    private static Room creerSalleLabyrinthe(int x, int y, boolean porteOuest,
            boolean porteNord, boolean porteEst, boolean porteSud) {
        char[][] plan = new char[TAILLE_SALLE][TAILLE_SALLE];
        for (int ligne = 0; ligne < TAILLE_SALLE; ligne++) {
            for (int colonne = 0; colonne < TAILLE_SALLE; colonne++) {
                plan[ligne][colonne] = '#';
            }
        }
        int motif = Math.floorMod(x * 7 + y * 11, 5);
        for (int ligne = 1; ligne < TAILLE_SALLE - 1; ligne++) {
            for (int colonne = 1; colonne < TAILLE_SALLE - 1; colonne++) {
                boolean axeCentral = ligne == 4 || colonne == 4;
                boolean obstacle = !axeCentral
                        && Math.floorMod(colonne * 3 + ligne * 5 + motif, 7) < 2;
                plan[ligne][colonne] = obstacle ? '#' : '.';
            }
        }
        if (porteNord) {
            plan[0][4] = 'D';
        }
        if (porteSud) {
            plan[TAILLE_SALLE - 1][4] = 'D';
        }
        if (porteOuest) {
            plan[4][0] = 'D';
        }
        if (porteEst) {
            plan[4][TAILLE_SALLE - 1] = 'D';
        }

        String[] lignes = new String[TAILLE_SALLE];
        for (int ligne = 0; ligne < TAILLE_SALLE; ligne++) {
            lignes[ligne] = new String(plan[ligne]);
        }
        int nuance = Math.floorMod(x * 17 + y * 23, 17);
        double hauteur = 0.78 + Math.floorMod(x * 3 + y * 5, 4) * 0.16;
        Color plafond = new Color(65 + nuance, 73 + nuance, 81 + nuance);
        Color sol = new Color(51 + nuance / 2, 45 + nuance / 3, 39 + nuance / 4);
        return new Room(String.format("Secteur %02d-%02d", x + 1, y + 1),
                hauteur, plafond, sol, lignes);
    }

    private static final class PlacementSalle {
        private final Room salle;
        private final int x;
        private final int y;

        private PlacementSalle(Room salle, int x, int y) {
            this.salle = salle;
            this.x = x;
            this.y = y;
        }

    }

    private static final class CaseMonde {
        private final char tuile;
        private final List<PlacementSalle> salles = new ArrayList<PlacementSalle>();

        private CaseMonde(char tuile) {
            this.tuile = tuile;
        }
    }
}
