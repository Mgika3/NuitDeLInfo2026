package moteur;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

public final class Joueur {
    private final Set<Integer> touches = new HashSet<Integer>();
    private final World monde;
    private Room salle;
    private double x;
    private double y;
    private double angle;

    public Joueur(World monde, double x, double y, double angle) {
        if (monde == null) {
            throw new IllegalArgumentException("Le monde du joueur ne peut pas etre nul.");
        }
        this.monde = monde;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.salle = monde.getSalleA(x, y, null);
    }

    public Room getSalle() {
        salle = monde.getSalleA(x, y, salle);
        return salle;
    }

    World getMonde() {
        return monde;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getAngle() {
        return angle;
    }

    void definirTouche(int touche, boolean enfoncee) {
        if (enfoncee) {
            touches.add(touche);
        } else {
            touches.remove(touche);
        }
    }

    void actualiser(double deltaSecondes) {
        double rotation = 2.4 * deltaSecondes;
        if (toucheEnfoncee(KeyEvent.VK_LEFT)) {
            angle -= rotation;
        }
        if (toucheEnfoncee(KeyEvent.VK_RIGHT)) {
            angle += rotation;
        }

        double avant = (toucheEnfoncee(KeyEvent.VK_Z) ? 1 : 0)
                - (toucheEnfoncee(KeyEvent.VK_S) ? 1 : 0);
        double cote = (toucheEnfoncee(KeyEvent.VK_D) ? 1 : 0)
                - (toucheEnfoncee(KeyEvent.VK_Q) ? 1 : 0);
        double longueur = Math.hypot(avant, cote);
        if (longueur == 0) {
            return;
        }

        double vitesse = toucheEnfoncee(KeyEvent.VK_SHIFT) ? 5.2 : 3.2;
        double distance = vitesse * deltaSecondes / longueur;
        double dx = (Math.cos(angle) * avant - Math.sin(angle) * cote) * distance;
        double dy = (Math.sin(angle) * avant + Math.cos(angle) * cote) * distance;
        deplacer(dx, 0);
        deplacer(0, dy);
    }

    void basculerPorte(Door porte) {
        int caseX = (int) Math.floor(x);
        int caseY = (int) Math.floor(y);
        if (porte != null && (!porte.estOuverte() || monde.getPorte(caseX, caseY) != porte)) {
            porte.basculer();
        }
    }

    private boolean toucheEnfoncee(int touche) {
        return touches.contains(touche);
    }

    private void deplacer(double dx, double dy) {
        double nouveauX = x + dx;
        double nouveauY = y + dy;
        int caseX = (int) Math.floor(nouveauX);
        int caseY = (int) Math.floor(nouveauY);
        char tuile = monde.getTuile(caseX, caseY);

        if (tuile == '#') {
            return;
        }
        if (tuile == 'D') {
            Door porte = monde.getPorte(caseX, caseY);
            int ancienneCaseX = (int) Math.floor(x);
            int ancienneCaseY = (int) Math.floor(y);
            if (ancienneCaseX == caseX && ancienneCaseY == caseY) {
                x = nouveauX;
                y = nouveauY;
                salle = monde.getSalleA(x, y, salle);
                return;
            }
            if (porte == null || !porte.estOuverte()) {
                return;
            }
            int axeMouvement = dx != 0 ? 0 : 1;
            if (porte.getAxePassage() != axeMouvement) {
                return;
            }
            double ouverture = axeMouvement == 0 ? nouveauY - caseY : nouveauX - caseX;
            if (ouverture < 0.14 || ouverture > 0.86) {
                return;
            }
        }
        x = nouveauX;
        y = nouveauY;
        salle = monde.getSalleA(x, y, salle);
    }
}
