package moteur;

public final class Door {
    private final Extremite premiere;
    private final Extremite seconde;
    private boolean ouverte = true;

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

    double getHauteurOuverture() {
        return Math.min(premiere.salle.getHauteurPlafond(), seconde.salle.getHauteurPlafond());
    }

    int getAxePassage() {
        return premiere.axePassage;
    }

    static final class Extremite {
        final Room salle;
        final int axePassage;

        Extremite(Room salle, int x, int y) {
            this.salle = salle;
            axePassage = salle.getAxePorte(x, y);
        }
    }
}
