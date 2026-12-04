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
    private static final int[][][] CONFIGURATIONS_MURS = {
            { { 2, 3 }, { 3, 3 }, { 5, 5 }, { 6, 5 } },
            { { 3, 3 }, { 4, 3 }, { 4, 5 }, { 5, 5 } },
            { { 4, 3 }, { 5, 3 }, { 3, 5 }, { 4, 5 } },
            { { 5, 3 }, { 6, 3 }, { 2, 5 }, { 3, 5 } }
    };
    private final List<PlacementSalle> salles = new ArrayList<PlacementSalle>();
    private final List<Objet3D> objets = new ArrayList<Objet3D>();
    private final Map<Long, CaseMonde> cases = new HashMap<Long, CaseMonde>();
    private final Map<Long, Door> portes = new HashMap<Long, Door>();
    private final Map<Room, Integer> phasesMurs = new HashMap<Room, Integer>();
    private final Map<Room, PlacementSalle> placements = new HashMap<Room, PlacementSalle>();
    private double angleDepart;
    private final Map<Integer, List<Integer>> destinationsFixes = new HashMap<Integer, List<Integer>>();
    private static final Map<Room, Integer> NUMEROS_SALLES = new HashMap<Room, Integer>();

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
        placements.put(salle, placement);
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

    boolean deplacerMurs(Room salle, double joueurX, double joueurY) {
        if (salle == null || salle.getTheme() != Room.Theme.MURS_MOUVANTS) {
            return false;
        }
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        int phaseActuelle = phasesMurs.containsKey(salle) ? phasesMurs.get(salle) : 0;
        int caseJoueurX = (int) Math.floor(joueurX) - placement.x;
        int caseJoueurY = (int) Math.floor(joueurY) - placement.y;
        int prochainePhase = -1;
        for (int decalage = 1; decalage < CONFIGURATIONS_MURS.length; decalage++) {
            int candidate = (phaseActuelle + decalage) % CONFIGURATIONS_MURS.length;
            if (configurationMursDisponible(salle, placement, candidate,
                    caseJoueurX, caseJoueurY)) {
                prochainePhase = candidate;
                break;
            }
        }
        if (prochainePhase < 0) {
            return false;
        }

        for (int[] position : CONFIGURATIONS_MURS[phaseActuelle]) {
            definirTuile(salle, placement, position[0], position[1], '.');
        }
        for (int[] position : CONFIGURATIONS_MURS[prochainePhase]) {
            definirTuile(salle, placement, position[0], position[1], '#');
        }
        phasesMurs.put(salle, prochainePhase);
        return true;
    }

    int getOrigineX(Room salle) {
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        return placement.x;
    }

    int getOrigineY(Room salle) {
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        return placement.y;
    }

    Room getSalle(Room.Theme theme) {
        for (PlacementSalle placement : salles) {
            if (placement.salle.getTheme() == theme) {
                return placement.salle;
            }
        }
        return null;
    }

    boolean teleporterVersTheme(Joueur joueur, Room.Theme theme) {
        for (PlacementSalle placement : salles) {
            if (placement.salle.getTheme() == theme) {
                joueur.teleporterA(placement.x + placement.salle.getLargeur() / 2.0,
                        placement.y + placement.salle.getHauteur() / 2.0, 0);
                return true;
            }
        }
        return false;
    }

    void verrouillerPortesSalle(Room salle, boolean verrouiller) {
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        for (int y = 0; y < salle.getHauteur(); y++) {
            for (int x = 0; x < salle.getLargeur(); x++) {
                if (salle.getTuile(x, y) != 'D') {
                    continue;
                }
                Door porte = getPorte(placement.x + x, placement.y + y);
                if (porte != null) {
                    if (verrouiller) {
                        porte.verrouiller();
                    } else {
                        porte.deverrouiller();
                    }
                }
            }
        }
    }

    Door getPorteLaPlusProche(Room salle, double x, double y) {
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        Door plusProche = null;
        double distanceMinimale = Double.POSITIVE_INFINITY;
        for (int localY = 0; localY < salle.getHauteur(); localY++) {
            for (int localX = 0; localX < salle.getLargeur(); localX++) {
                if (salle.getTuile(localX, localY) != 'D') {
                    continue;
                }
                Door porte = getPorte(placement.x + localX, placement.y + localY);
                double distance = Math.hypot(
                        placement.x + localX + 0.5 - x,
                        placement.y + localY + 0.5 - y);
                if (porte != null && distance < distanceMinimale) {
                    plusProche = porte;
                    distanceMinimale = distance;
                }
            }
        }
        return plusProche;
    }

    double getDistancePorteLaPlusProche(Room salle, double x, double y) {
        PlacementSalle placement = trouverPlacement(salle);
        if (placement == null) {
            throw new IllegalArgumentException("La salle ne fait pas partie de ce monde.");
        }
        double distanceMinimale = Double.POSITIVE_INFINITY;
        for (int localY = 0; localY < salle.getHauteur(); localY++) {
            for (int localX = 0; localX < salle.getLargeur(); localX++) {
                if (salle.getTuile(localX, localY) == 'D'
                        && getPorte(placement.x + localX, placement.y + localY) != null) {
                    distanceMinimale = Math.min(distanceMinimale,
                            Math.hypot(placement.x + localX + 0.5 - x,
                                    placement.y + localY + 0.5 - y));
                }
            }
        }
        return distanceMinimale;
    }

    private boolean configurationMursDisponible(Room salle, PlacementSalle placement,
            int phase, int caseJoueurX, int caseJoueurY) {
        for (int[] position : CONFIGURATIONS_MURS[phase]) {
            int localX = position[0];
            int localY = position[1];
            if (localX == caseJoueurX && localY == caseJoueurY
                    || salle.getTuile(localX, localY) == 'D') {
                return false;
            }
            int mondeX = placement.x + localX;
            int mondeY = placement.y + localY;
            for (Objet3D objet : objets) {
                if ((int) Math.floor(objet.getX()) == mondeX
                        && (int) Math.floor(objet.getY()) == mondeY) {
                    return false;
                }
            }
        }
        return true;
    }

    private void definirTuile(Room salle, PlacementSalle placement,
            int localX, int localY, char tuile) {
        salle.definirTuileInterieure(localX, localY, tuile);
        CaseMonde cellule = cases.get(cle(placement.x + localX, placement.y + localY));
        if (cellule == null) {
            throw new IllegalStateException("La case de mur mobile est absente du monde.");
        }
        cellule.tuile = tuile;
    }

    public void actualiserObjets(double deltaSecondes) {
        for (Objet3D objet : objets) {
            objet.actualiser(deltaSecondes);
        }
    }

    void actualiserObjets(double deltaSecondes, Joueur joueur) {
        int objetsAActualiser = objets.size();
        for (int i = 0; i < objetsAActualiser; i++) {
            Objet3D objet = objets.get(i);
            if (objet instanceof BalleRebondissante) {
                ((BalleRebondissante) objet).actualiserDans(this, joueur, deltaSecondes);
            } else {
                objet.actualiser(deltaSecondes);
            }
        }
    }

    void dupliquerBalle(BalleRebondissante balle, Joueur joueur) {
        int nombreBalles = 0;
        for (Objet3D objet : objets) {
            if (objet instanceof BalleRebondissante) {
                nombreBalles++;
            }
        }
        if (nombreBalles >= 5) {
            return;
        }
        BalleRebondissante copie = balle.creerCopie(this, joueur);
        if (copie != null) {
            ajouterObjet(copie);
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
        if (salleA.getTheme() == Room.Theme.PORTE_FUYANTE
                || salleA.getTheme() == Room.Theme.PORTE_MOUVANTE
                || salleB.getTheme() == Room.Theme.PORTE_FUYANTE
                || salleB.getTheme() == Room.Theme.PORTE_MOUVANTE) {
            porte.configurerPorteMobile();
        }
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

    int getNumeroSalle(Room salle) { return NUMEROS_SALLES.containsKey(salle) ? NUMEROS_SALLES.get(salle) : -1; }

    boolean passageFixeAutorise(Room origine, Room destination) {
        Integer a = NUMEROS_SALLES.get(origine), b = NUMEROS_SALLES.get(destination);
        if (a == null || b == null) return true;
        List<Integer> destinations = destinationsFixes.get(a);
        return destinations != null && destinations.contains(b);
    }

    Room getSalleNumero(int numero) {
        for (PlacementSalle p : salles) if (NUMEROS_SALLES.get(p.salle) != null
                && NUMEROS_SALLES.get(p.salle).intValue() == numero) return p.salle;
        return null;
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
        return placements.containsKey(salle);
    }

    private PlacementSalle trouverPlacement(Room salle) {
        return placements.get(salle);
    }

    private long cle(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }

    public static World creerMondeDemo() {
        return creerLabyrinthe(8, 8, 2000L, true);
    }

    public static World creerLabyrinthe(int colonnes, int rangees, long graine) {
        return creerLabyrinthe(colonnes, rangees, graine, false);
    }

    private static World creerLabyrinthe(int colonnes, int rangees, long graine,
            boolean ajouterObjetsDemo) {
        if (colonnes != 8 || rangees != 8) {
            throw new IllegalArgumentException("Le graphe fixe comprend 8 x 8 salles.");
        }
        World monde = new World();
        Room[][] cellules = new Room[8][8];
        boolean[][] ouvertures = new boolean[64][4]; // nord, est, sud, ouest
        int[][] arcs = {
            {1,9,0},{2,3,2},{3,4,0},{4,5,0},{5,6,0},{6,14,0},
            {7,8,2},{7,15,2},{8,16,2},
            {9,10,0},{9,17,0},{10,11,0},{11,3,0},{12,13,0},{13,14,0},
            {14,15,0},{15,23,0},{16,24,2},{18,10,0},
            {17,18,0},{17,25,0},{20,12,0},{20,19,2},{21,20,0},{23,22,0},
            {22,30,0},{23,31,0},            {29,21,0},{29,30,0},
            {25,26,0},{25,33,0},{26,34,0},{27,28,2},{28,29,0},{31,30,0},
            {31,32,2},{30,38,0},
            {34,35,0},{35,36,0},{35,43,2},{36,28,0},{38,37,2},{38,39,0},
            {39,40,2},{39,47,0},{33,41,0},{48,29,0},
            {41,42,0},{42,50,0},{43,51,2},{44,36,0},{44,45,2},{46,45,0},
            {47,48,0},
            {49,50,2},{49,57,2},{50,58,0},{52,44,0},{53,52,0},{53,54,0},
            {54,46,0},{61,53,0},{55,63,2},
            {58,59,0},{59,60,0},{60,61,0},{62,61,0},{63,62,0},{63,64,2},
            {48,56,0}
        };
        // Marquer les ouvertures aux deux extrémités des arcs, indépendamment du sens.
        for (int[] arc : arcs) {
            int aNo = arc[0], bNo = arc[1];
            int ax = (aNo - 1) % 8, ay = (aNo - 1) / 8;
            int bx = (bNo - 1) % 8, by = (bNo - 1) / 8;
            if (Math.abs(ax - bx) + Math.abs(ay - by) != 1) continue;
            int dir = bx > ax ? 1 : bx < ax ? 3 : by > ay ? 2 : 0;
            ouvertures[aNo - 1][dir] = true;
            ouvertures[bNo - 1][(dir + 2) % 4] = true;
        }
        for (int n = 1; n <= 64; n++) {
            int x = (n - 1) % 8, y = (n - 1) / 8;
            Room salle = creerSalleLabyrinthe(x, y, ouvertures[n-1][3],
                    ouvertures[n-1][0], ouvertures[n-1][1], ouvertures[n-1][2]);
            salle = renommerSalle(salle, n);
            if (estSpeciale(n)) salle.marquerSpeciale(n == 56);
            cellules[y][x] = salle;
            NUMEROS_SALLES.put(salle, n);
            monde.ajouterSalle(salle, x * PAS_SALLE, y * PAS_SALLE);
        }
        for (int[] arc : arcs) {
            List<Integer> destinations = monde.destinationsFixes.get(arc[0]);
            if (destinations == null) {
                destinations = new ArrayList<Integer>();
                monde.destinationsFixes.put(arc[0], destinations);
            }
            destinations.add(arc[1]);
            if (arc[2] == 2) {
                List<Integer> retour = monde.destinationsFixes.get(arc[1]);
                if (retour == null) { retour = new ArrayList<Integer>(); monde.destinationsFixes.put(arc[1], retour); }
                retour.add(arc[0]);
            }
        }
        for (int[] arc : arcs) {
            int aNo = arc[0], bNo = arc[1];
            int ax = (aNo - 1) % 8, ay = (aNo - 1) / 8;
            int bx = (bNo - 1) % 8, by = (bNo - 1) / 8;
            if (Math.abs(ax - bx) + Math.abs(ay - by) != 1) continue;
            int dir = bx > ax ? 1 : bx < ax ? 3 : by > ay ? 2 : 0;
            int xA = dir == 1 ? 8 : dir == 3 ? 0 : 4;
            int yA = dir == 2 ? 8 : dir == 0 ? 0 : 4;
            int xB = dir == 1 ? 0 : dir == 3 ? 8 : 4;
            int yB = dir == 2 ? 0 : dir == 0 ? 8 : 4;
            Door porte = monde.connecter(cellules[ay][ax], xA, yA,
                    cellules[by][bx], xB, yB);
            int sens = dir == 1 || dir == 2 ? 1 : -1;
            porte.configurerSens(cellules[ay][ax], cellules[by][bx], arc[2] == 2, sens);
            if (aNo == 29 && bNo == 30) {
                porte.rendreDestructible();
            }
            if (porte.relieTheme(Room.Theme.TELEPORTATION)) {
                porte.basculer();
            }
        }
        monde.angleDepart = Math.PI / 2.0; // salle 1 -> salle 9, vers le sud
        if (ajouterObjetsDemo) {
            monde.ajouterObjet(Objet3D.television(4.5, 1.6));
            monde.ajouterObjet(Objet3D.ordinateurPortable(6.5, 6.4));
            monde.ajouterObjet(Objet3D.smartphone(6.5, 5.5));
            monde.ajouterObjet(Objet3D.consoleJeu(4.5, 2.5));
            monde.ajouterObjet(Objet3D.enceinte(3.4, 1.7));
        }
        for (int n = 1; n <= 64; n++) {
            int x = (n - 1) % 8, y = (n - 1) / 8;
            Room salle = cellules[y][x];
            if (salle.getTheme() != Room.Theme.DANS_LE_NOIR
                    && salle.getTheme() != Room.Theme.ANNEES_2010
                    && !(ajouterObjetsDemo && x == 0 && y == 1)) {
                monde.ajouterObjet(Objet3D.torche(x * PAS_SALLE + 4.5, y * PAS_SALLE + 4.5, 0.72, 6.0));
            }
        }
        int origineNoelX = 6 * PAS_SALLE;
        int origineNoelY = 6 * PAS_SALLE;
        monde.ajouterObjet(Objet3D.sapinNoel(origineNoelX + 2.0, origineNoelY + 2.2));
        monde.ajouterObjet(Objet3D.cadeauNoel(origineNoelX + 3.2,
                origineNoelY + 2.2, new Color(0, 255, 255)));
        monde.ajouterObjet(Objet3D.cadeauNoel(origineNoelX + 4.2,
                origineNoelY + 2.2, new Color(255, 243, 0)));
        monde.ajouterObjet(Objet3D.bonhommeNeige(
                origineNoelX + 6.5, origineNoelY + 2.3));
        monde.ajouterObjet(Objet3D.guirlandeNoel(
                origineNoelX + 4.3, origineNoelY + 6.5));
        monde.ajouterObjet(new BalleRebondissante(2.5, 5 * PAS_SALLE + 2.5));
        if (ajouterObjetsDemo) {
            int origineSalleX = 0;
            int origineSalleY = PAS_SALLE;
            monde.ajouterObjet(new Personnage("Sentinelle", origineSalleX + 3.3,
                    origineSalleY + 4.5, new Color(112, 62, 54), 0.25));
            monde.ajouterObjet(new Personnage("Archiviste", origineSalleX + 5.7,
                    origineSalleY + 4.5, new Color(67, 94, 103)));
            monde.ajouterObjet(new Personnage("Voyageuse", origineSalleX + 4.5,
                    origineSalleY + 3.2, new Color(128, 102, 54)));
            monde.ajouterObjet(Objet3D.torche(
                    origineSalleX + 4.5, origineSalleY + 2.0, 0.72, 6.0));
            monde.ajouterObjet(Objet3D.torche(
                    origineSalleX + 4.5, origineSalleY + 6.0, 0.72, 6.0));
            monde.ajouterObjet(Objet3D.torche(
                    origineSalleX + 6.3, origineSalleY + 4.5, 0.72, 6.0));
            monde.ajouterObjet(Objet3D.caisse(
                    origineSalleX + 2.2, origineSalleY + 4.5));
        }
        return monde;
    }

    private static boolean estSpeciale(int numero) {
        return numero == 2 || numero == 19 || numero == 24 || numero == 27
                || numero == 37 || numero == 40 || numero == 51 || numero == 56
                || numero == 57 || numero == 64;
    }

    private static Room renommerSalle(Room salle, int numero) {
        // Le numéro est codé dans le nom pour faciliter l'identification en jeu.
        Room copie = new Room(String.format("Salle %02d — %s", numero, salle.getNom()),
                salle.getHauteurPlafond(), salle.getCouleurMur(), salle.getCouleurPlafond(),
                salle.getCouleurSol(), salle.getStyleMur(), salle.getTheme(),
                extrairePlan(salle));
        return copie;
    }

    private static String[] extrairePlan(Room salle) {
        String[] plan = new String[salle.getHauteur()];
        for (int y = 0; y < plan.length; y++) {
            StringBuilder ligne = new StringBuilder();
            for (int x = 0; x < salle.getLargeur(); x++) ligne.append(salle.getTuile(x, y));
            plan[y] = ligne.toString();
        }
        return plan;
    }

    private static Room creerSalleLabyrinthe(int x, int y, boolean porteOuest,
            boolean porteNord, boolean porteEst, boolean porteSud) {
        Room.Theme theme = themeSalle(x, y);
        boolean salleThematique = theme != Room.Theme.STANDARD;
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
                boolean obstacle = !salleThematique && !axeCentral
                        && Math.floorMod(colonne * 3 + ligne * 5 + motif, 7) < 2;
                plan[ligne][colonne] = obstacle ? '#' : '.';
            }
        }
        if (theme == Room.Theme.MURS_MOUVANTS) {
            for (int[] position : CONFIGURATIONS_MURS[0]) {
                plan[position[1]][position[0]] = '#';
            }
        }
        if (theme == Room.Theme.CHEMIN_UNIQUE) {
            for (int ligne = 1; ligne < TAILLE_SALLE - 1; ligne++) {
                for (int colonne = 1; colonne < TAILLE_SALLE - 1; colonne++) {
                    if (ligne != 4 && colonne != 4) {
                        plan[ligne][colonne] = '#';
                    }
                }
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
        switch (theme) {
            case ANNEES_2010:
                return new Room("Studio 2010", 1.18,
                        new Color(133, 147, 158), new Color(75, 96, 116),
                        new Color(48, 55, 64), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case LIGNOTANTS:
                return new Room("Lignotants", 1.08,
                        new Color(255, 0, 210), new Color(95, 10, 125),
                        new Color(125, 0, 89), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case MURS_MOUVANTS:
                return new Room("Murs mouvants", 1.08,
                        new Color(116, 135, 148), new Color(57, 78, 95),
                        new Color(39, 48, 57), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case DANS_LE_NOIR:
                return new Room("Dans le noir", 1.0,
                        Color.BLACK, Color.BLACK, Color.BLACK,
                        Room.StyleMur.PANNEAUX_MODERNES, theme, lignes);
            case NOEL:
                return new Room("Noel", 1.12,
                        new Color(0, 184, 37), new Color(158, 0, 65),
                        new Color(0, 73, 31), Room.StyleMur.PIERRE, theme, lignes);
            case INVERSE:
                return new Room("Le haut est en bas", 1.08,
                        new Color(93, 84, 146), new Color(60, 53, 109),
                        new Color(38, 36, 76), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case TOURS_ET_DETOURS:
                return new Room("Tours et detours", 1.0,
                        new Color(104, 67, 117), new Color(73, 47, 94),
                        new Color(38, 29, 47), Room.StyleMur.PIERRE, theme, lignes);
            case CASES_MUSICALES:
                return new Room("Cases musicales", 1.0,
                        new Color(94, 125, 141), new Color(54, 75, 96),
                        new Color(31, 40, 54), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case BALLES_REBONDISSANTES:
                return new Room("Balles rebondissantes", 1.0,
                        new Color(117, 70, 59), new Color(82, 44, 43),
                        new Color(46, 34, 36), Room.StyleMur.PIERRE, theme, lignes);
            case SEISME:
                return new Room("Seisme", 1.0,
                        new Color(129, 94, 59), new Color(93, 67, 42),
                        new Color(48, 39, 31), Room.StyleMur.PIERRE, theme, lignes);
            case VISION_UNIQUE:
                return new Room("Vision unique", 1.0,
                        new Color(77, 100, 115), new Color(48, 64, 82),
                        new Color(31, 40, 49), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case DEPLACEMENTS_RESTREINTS:
                return new Room("Deplacements restreints", 1.0,
                        new Color(102, 110, 75), new Color(68, 80, 51),
                        new Color(38, 45, 32), Room.StyleMur.PIERRE, theme, lignes);
            case MATRICE:
                return new Room("Bienvenue dans la matrice", 1.0,
                        Color.BLACK, Color.BLACK, Color.BLACK,
                        Room.StyleMur.PANNEAUX_MODERNES, theme, lignes);
            case PATINAGE_ARTISTIQUE:
                return new Room("Patinage artistique", 1.0,
                        new Color(109, 167, 193), new Color(88, 161, 197),
                        new Color(56, 114, 154), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case TELEPORTATION:
                return new Room("Teleportation", 1.0,
                        new Color(110, 62, 148), new Color(64, 32, 99),
                        new Color(38, 25, 58), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case RENDEZ_VOUS_EN_PRISON:
                return new Room("Rendez-vous en prison", 1.0,
                        new Color(107, 108, 91), new Color(66, 66, 54),
                        new Color(37, 39, 34), Room.StyleMur.PIERRE, theme, lignes);
            case CONFUSION:
                return new Room("Confusion", 1.0,
                        new Color(116, 87, 130), new Color(75, 55, 96),
                        new Color(40, 34, 49), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case RALENTISSEMENT:
                return new Room("Ralentissement", 1.0,
                        new Color(72, 87, 102), new Color(51, 61, 77),
                        new Color(31, 36, 44), Room.StyleMur.PIERRE, theme, lignes);
            case CHEMIN_UNIQUE:
                return new Room("Chemin unique", 1.0,
                        new Color(117, 109, 86), new Color(86, 78, 59),
                        new Color(46, 42, 34), Room.StyleMur.PIERRE, theme, lignes);
            case PORTE_FUYANTE:
                return new Room("Porte fuyante", 1.0,
                        new Color(93, 105, 117), new Color(59, 71, 84),
                        new Color(37, 43, 51), Room.StyleMur.PANNEAUX_MODERNES,
                        theme, lignes);
            case PORTE_MOUVANTE:
                return new Room("Porte mouvante", 1.0,
                        new Color(115, 86, 57), new Color(82, 61, 42),
                        new Color(45, 37, 29), Room.StyleMur.PIERRE, theme, lignes);
            default:
                return new Room(String.format("Secteur %02d-%02d", x + 1, y + 1),
                        hauteur, plafond, sol, lignes);
        }
    }

    private static Room.Theme themeSalle(int x, int y) {
        if (x == 0 && y == 0) {
            return Room.Theme.ANNEES_2010;
        }
        if (x == 2 && y == 0) {
            return Room.Theme.LIGNOTANTS;
        }
        if (x == 7 && y == 1) {
            return Room.Theme.MURS_MOUVANTS;
        }
        if (x == 4 && y == 2) {
            return Room.Theme.DANS_LE_NOIR;
        }
        if (x == 6 && y == 6) {
            return Room.Theme.NOEL;
        }
        if (x == 1 && y == 5) {
            return Room.Theme.INVERSE;
        }
        if (x == 7 && y == 3) {
            return Room.Theme.TOURS_ET_DETOURS;
        }
        if (x == 1 && y == 3) {
            return Room.Theme.CASES_MUSICALES;
        }
        if (x == 0 && y == 5) {
            return Room.Theme.BALLES_REBONDISSANTES;
        }
        if (x == 6 && y == 7) {
            return Room.Theme.SEISME;
        }
        if (x == 5 && y == 4) {
            return Room.Theme.VISION_UNIQUE;
        }
        if (x == 2 && y == 1) {
            return Room.Theme.DEPLACEMENTS_RESTREINTS;
        }
        if (x == 4 && y == 7) {
            return Room.Theme.MATRICE;
        }
        if (x == 6 && y == 2) {
            return Room.Theme.PATINAGE_ARTISTIQUE;
        }
        if (x == 7 && y == 5) {
            return Room.Theme.TELEPORTATION;
        }
        if (x == 3 && y == 6) {
            return Room.Theme.RENDEZ_VOUS_EN_PRISON;
        }
        if (x == 3 && y == 2) {
            return Room.Theme.CONFUSION;
        }
        if (x == 4 && y == 5) {
            return Room.Theme.RALENTISSEMENT;
        }
        if (x == 4 && y == 3) {
            return Room.Theme.CHEMIN_UNIQUE;
        }
        if (x == 3 && y == 0) {
            return Room.Theme.PORTE_FUYANTE;
        }
        if (x == 7 && y == 0) {
            return Room.Theme.PORTE_MOUVANTE;
        }
        return Room.Theme.STANDARD;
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
        private char tuile;
        private final List<PlacementSalle> salles = new ArrayList<PlacementSalle>();

        private CaseMonde(char tuile) {
            this.tuile = tuile;
        }
    }
}
