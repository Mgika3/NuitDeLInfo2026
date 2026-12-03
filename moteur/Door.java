package moteur;

public final class Door {
    private final Extremite premiere;
    private final Extremite seconde;
    private boolean ouverte;

    Door(Room salleA, int xA, int yA, Room salleB, int xB, int yB) {
        premiere = new Extremite(salleA, xA, yA);
        seconde = new Extremite(salleB, xB, yB);
    }

    public boolean estOuverte() {
        return ouverte;
    }

    public void basculer() {
        ouverte = !ouverte;
    }

    Extremite getAutreExtremite(Room salle, int x, int y) {
        if (premiere.correspond(salle, x, y)) {
            return seconde;
        }
        if (seconde.correspond(salle, x, y)) {
            return premiere;
        }
        return null;
    }

    Extremite getExtremite(Room salle, int x, int y) {
        if (premiere.correspond(salle, x, y)) {
            return premiere;
        }
        if (seconde.correspond(salle, x, y)) {
            return seconde;
        }
        return null;
    }

    static final class Extremite {
        final Room salle;
        final int x;
        final int y;
        final int axePassage;

        Extremite(Room salle, int x, int y) {
            this.salle = salle;
            this.x = x;
            this.y = y;
            axePassage = salle.getAxePorte(x, y);
        }

        private boolean correspond(Room autreSalle, int autreX, int autreY) {
            return salle == autreSalle && x == autreX && y == autreY;
        }
    }
}
