package moteur;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

public final class Joueur {
    private final Set<Integer> touches = new HashSet<Integer>();
    private Room salle;
    private double x;
    private double y;
    private double angle;

    public Joueur(Room salle, double x, double y, double angle) {
        this.salle = salle;
        this.x = x;
        this.y = y;
        this.angle = angle;
    }

    public Room getSalle() {
        return salle;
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
        if (porte != null) {
            porte.basculer();
        }
    }

    private boolean toucheEnfoncee(int touche) {
        return touches.contains(touche);
    }

    private void deplacer(double dx, double dy) {
        double nouveauX = x + dx;
        double nouveauY = y + dy;
        int caseX = (int) nouveauX;
        int caseY = (int) nouveauY;
        char tuile = salle.getTuile(caseX, caseY);

        if (tuile == '#') {
            return;
        }
        if (tuile == 'D') {
            Door porte = salle.getPorte(caseX, caseY);
            if ((int) x == caseX && (int) y == caseY) {
                x = nouveauX;
                y = nouveauY;
                return;
            }
            if (porte == null || !porte.estOuverte()) {
                return;
            }
            Door.Extremite extremite = porte.getExtremite(salle, caseX, caseY);
            int axeMouvement = dx != 0 ? 0 : 1;
            if (extremite == null || extremite.axePassage != axeMouvement) {
                return;
            }
            double ouverture = axeMouvement == 0 ? nouveauY - caseY : nouveauX - caseX;
            if (ouverture < 0.14 || ouverture > 0.86) {
                return;
            }
            Door.Extremite autre = porte.getAutreExtremite(salle, caseX, caseY);
            if (autre == null) {
                return;
            }
            salle = autre.salle;
            x = autre.x + nouveauX - caseX;
            y = autre.y + nouveauY - caseY;
            return;
        }
        x = nouveauX;
        y = nouveauY;
    }
}
