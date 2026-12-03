package moteur;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

public class CalculMoteur {
    private static final double CHAMP_VISION = Math.toRadians(66);
    private static final double DISTANCE_MAX = 24.0;
    private static final double LARGEUR_PORTE = 0.14;

    public void dessiner(Graphics2D g, int largeur, int hauteur, Joueur joueur) {
        int horizon = hauteur / 2;
        g.setPaint(new GradientPaint(0, 0, new Color(31, 40, 50),
                0, horizon, new Color(80, 78, 67)));
        g.fillRect(0, 0, largeur, horizon);
        g.setPaint(new GradientPaint(0, horizon, new Color(58, 49, 39),
                0, hauteur, new Color(27, 24, 21)));
        g.fillRect(0, horizon, largeur, hauteur - horizon);

        double correction = Math.tan(CHAMP_VISION / 2);
        for (int x = 0; x < largeur; x++) {
            double cameraX = 2.0 * x / largeur - 1.0;
            double angle = joueur.getAngle() + Math.atan(cameraX * correction);
            ResultatRayon impact = lancerRayon(joueur.getSalle(), joueur.getX(), joueur.getY(),
                    Math.cos(angle), Math.sin(angle));
            double cosinus = Math.cos(angle - joueur.getAngle());
            dessinerImpact(g, x, hauteur, impact, cosinus);

            for (int i = impact.passages.size() - 1; i >= 0; i--) {
                dessinerCadreOuvert(g, x, hauteur, impact.passages.get(i).distance, cosinus);
            }
        }

        dessinerMiniCarte(g, joueur);
        dessinerInterface(g, largeur, hauteur, joueur);
    }

    public Door porteDevant(Joueur joueur) {
        double pas = 0.04;
        for (double distance = 0.2; distance <= 1.8; distance += pas) {
            double x = joueur.getX() + Math.cos(joueur.getAngle()) * distance;
            double y = joueur.getY() + Math.sin(joueur.getAngle()) * distance;
            int caseX = (int) x;
            int caseY = (int) y;
            Door porte = joueur.getSalle().getPorte(caseX, caseY);
            if (porte != null) {
                return porte;
            }
            if (joueur.getSalle().getTuile(caseX, caseY) == '#') {
                return null;
            }
        }
        return null;
    }

    private void dessinerImpact(Graphics2D g, int x, int hauteur, ResultatRayon impact,
            double correctionPoisson) {
        if (!impact.touche) {
            return;
        }
        double distanceCorrigee = Math.max(0.08, impact.distance * correctionPoisson);
        int hauteurMur = (int) Math.min(hauteur * 2.0, hauteur / distanceCorrigee);
        int haut = (hauteur - hauteurMur) / 2;

        if (impact.porteFermee) {
            dessinerPorteFermee(g, x, haut, hauteurMur, impact.textureU, distanceCorrigee);
        } else if (impact.jambage) {
            dessinerJambage(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee);
        } else {
            dessinerMurPierre(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee);
        }
    }

    private void dessinerMurPierre(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance) {
        int courses = 4;
        int blocU = (int) Math.floor(textureU * courses);
        double ombre = Math.max(0.28, 1.0 - distance / DISTANCE_MAX);
        if (cote == 1) {
            ombre *= 0.76;
        }

        for (int course = 0; course < courses; course++) {
            int y1 = haut + course * hauteurMur / courses;
            int y2 = haut + (course + 1) * hauteurMur / courses;
            int decalage = course % 2;
            double jointsVerticaux = textureU * courses + decalage * 0.5;
            double fraction = jointsVerticaux - Math.floor(jointsVerticaux);
            int variation = Math.floorMod(blocU * 17 + course * 29, 25) - 12;
            Color pierre = couleurPierre(ombre, variation);
            g.setColor(pierre);
            g.fillRect(x, y1, 1, Math.max(1, y2 - y1));

            if (y1 > haut) {
                g.setColor(new Color(35, 36, 36));
                g.drawLine(x, y1, x, y1);
            }
            if (fraction < 0.045 || fraction > 0.955) {
                g.setColor(new Color(42, 42, 40));
                g.drawLine(x, y1, x, Math.max(y1, y2 - 1));
            }
        }
    }

    private Color couleurPierre(double ombre, int variation) {
        int rouge = borner((int) ((96 + variation) * ombre));
        int vert = borner((int) ((101 + variation) * ombre));
        int bleu = borner((int) ((103 + variation) * ombre));
        return new Color(rouge, vert, bleu);
    }

    private void dessinerPorteFermee(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, double distance) {
        double ombre = Math.max(0.3, 1.0 - distance / DISTANCE_MAX);
        int planche = (int) Math.floor(textureU * 5);
        int variation = Math.floorMod(planche * 21, 28);
        g.setColor(new Color(borner((105 + variation) * ombre),
                borner((61 + variation / 2) * ombre), borner((31 + variation / 3) * ombre)));
        g.fillRect(x, haut, 1, hauteurMur);

        double bord = textureU - Math.floor(textureU);
        if (bord < 0.035 || bord > 0.965) {
            g.setColor(new Color(34, 28, 23));
            g.drawLine(x, haut, x, haut + hauteurMur);
        }

        int[] sangles = { 32, 68 };
        for (int position : sangles) {
            int y = haut + hauteurMur * position / 100;
            g.setColor(new Color(68, 61, 48));
            g.drawLine(x, y, x, y + Math.max(1, hauteurMur / 45));
            if (textureU > 0.16 && textureU < 0.22
                    || textureU > 0.78 && textureU < 0.84) {
                g.setColor(new Color(181, 151, 92));
                g.fillRect(x, y, 1, Math.max(1, hauteurMur / 65));
            }
        }

        if (textureU > 0.70 && textureU < 0.76) {
            int poigneeY = haut + hauteurMur * 53 / 100;
            g.setColor(new Color(205, 164, 83));
            g.fillRect(x, poigneeY, 1, Math.max(2, hauteurMur / 35));
        }
    }

    private void dessinerJambage(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance) {
        dessinerMurPierre(g, x, haut, hauteurMur, textureU, cote, distance);
        int bordInterieur = textureU < 0.5
                ? (int) (hauteurMur * 0.09)
                : (int) (hauteurMur * 0.91);
        int y = haut + bordInterieur;
        g.setColor(new Color(38, 31, 25));
        g.drawLine(x, y, x, Math.min(haut + hauteurMur, y + Math.max(2, hauteurMur / 3)));
    }

    private void dessinerCadreOuvert(Graphics2D g, int x, int hauteur,
            double distance, double correctionPoisson) {
        double distanceCorrigee = Math.max(0.08, distance * correctionPoisson);
        int hauteurPorte = (int) Math.min(hauteur * 2.0, hauteur / distanceCorrigee);
        int haut = (hauteur - hauteurPorte) / 2;
        int epaisseurLinteau = Math.max(1, hauteurPorte / 7);
        int seuil = Math.max(1, hauteurPorte / 35);

        double ombre = Math.max(0.3, 1.0 - distance / DISTANCE_MAX);
        g.setColor(new Color(borner(94 * ombre), borner(77 * ombre), borner(54 * ombre)));
        g.fillRect(x, haut, 1, epaisseurLinteau);
        g.setColor(new Color(37, 32, 27));
        g.drawLine(x, haut + epaisseurLinteau, x, haut + epaisseurLinteau);
        g.setColor(new Color(borner(101 * ombre), borner(82 * ombre), borner(55 * ombre)));
        g.fillRect(x, haut + hauteurPorte - seuil, 1, seuil);
    }

    private ResultatRayon lancerRayon(Room salleDepart, double x, double y,
            double directionX, double directionY) {
        Room salle = salleDepart;
        double distanceParcourue = 0;
        List<Passage> passages = new ArrayList<Passage>();

        while (distanceParcourue < DISTANCE_MAX) {
            int caseX = (int) x;
            int caseY = (int) y;
            double deltaX = directionX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / directionX);
            double deltaY = directionY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / directionY);
            int pasX = directionX < 0 ? -1 : 1;
            int pasY = directionY < 0 ? -1 : 1;
            double bordX = directionX < 0 ? (x - caseX) * deltaX : (caseX + 1.0 - x) * deltaX;
            double bordY = directionY < 0 ? (y - caseY) * deltaY : (caseY + 1.0 - y) * deltaY;

            while (distanceParcourue < DISTANCE_MAX) {
                double distanceLocale;
                int cote;
                if (bordX < bordY) {
                    distanceLocale = bordX;
                    bordX += deltaX;
                    caseX += pasX;
                    cote = 0;
                } else {
                    distanceLocale = bordY;
                    bordY += deltaY;
                    caseY += pasY;
                    cote = 1;
                }

                double distanceImpact = distanceParcourue + distanceLocale;
                if (distanceImpact >= DISTANCE_MAX) {
                    return ResultatRayon.vide(passages);
                }

                double impactX = x + directionX * distanceLocale;
                double impactY = y + directionY * distanceLocale;
                double textureU = fraction(cote == 0 ? impactY : impactX);
                char tuile = salle.getTuile(caseX, caseY);
                if (tuile == '#') {
                    return ResultatRayon.mur(distanceImpact, cote, textureU, passages);
                }
                if (tuile == 'D') {
                    Door porte = salle.getPorte(caseX, caseY);
                    if (porte == null) {
                        return ResultatRayon.mur(distanceImpact, cote, textureU, passages);
                    }
                    Door.Extremite extremite = porte.getExtremite(salle, caseX, caseY);
                    boolean axeCorrect = extremite != null && extremite.axePassage == cote;
                    if (!porte.estOuverte()) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, false, passages);
                    }
                    if (!axeCorrect || textureU < LARGEUR_PORTE || textureU > 1.0 - LARGEUR_PORTE) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, true, passages);
                    }
                    if (passages.size() >= 8) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, true, passages);
                    }

                    Door.Extremite autre = porte.getAutreExtremite(salle, caseX, caseY);
                    if (autre == null) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, true, passages);
                    }
                    passages.add(new Passage(distanceImpact));
                    distanceParcourue = distanceImpact;
                    salle = autre.salle;
                    if (cote == 0) {
                        x = autre.x + (directionX > 0 ? 0.0001 : 0.9999);
                        y = autre.y + textureU;
                    } else {
                        x = autre.x + textureU;
                        y = autre.y + (directionY > 0 ? 0.0001 : 0.9999);
                    }
                    break;
                }
            }
        }
        return ResultatRayon.vide(passages);
    }

    private double fraction(double valeur) {
        return valeur - Math.floor(valeur);
    }

    private void dessinerMiniCarte(Graphics2D g, Joueur joueur) {
        Room salle = joueur.getSalle();
        int taille = 12;
        int marge = 12;
        for (int y = 0; y < salle.getHauteur(); y++) {
            for (int x = 0; x < salle.getLargeur(); x++) {
                char tuile = salle.getTuile(x, y);
                if (tuile == '#') {
                    g.setColor(new Color(89, 87, 79));
                } else if (tuile == 'D') {
                    Door porte = salle.getPorte(x, y);
                    g.setColor(porte != null && porte.estOuverte()
                            ? new Color(96, 142, 102) : new Color(130, 77, 41));
                } else {
                    g.setColor(new Color(174, 151, 120, 160));
                }
                g.fillRect(marge + x * taille, marge + y * taille, taille - 1, taille - 1);
            }
        }
        int joueurX = marge + (int) (joueur.getX() * taille);
        int joueurY = marge + (int) (joueur.getY() * taille);
        g.setColor(new Color(206, 169, 96));
        g.fillOval(joueurX - 3, joueurY - 3, 7, 7);
        g.drawLine(joueurX, joueurY,
                joueurX + (int) (Math.cos(joueur.getAngle()) * 10),
                joueurY + (int) (Math.sin(joueur.getAngle()) * 10));
    }

    private void dessinerInterface(Graphics2D g, int largeur, int hauteur, Joueur joueur) {
        g.setColor(new Color(42, 31, 23, 220));
        g.fillRoundRect(8, hauteur - 33, largeur - 16, 25, 8, 8);
        g.setColor(new Color(223, 204, 165));
        g.drawString(joueur.getSalle().getNom() + "  |  E : porte", 16, hauteur - 16);
        int centreX = largeur / 2;
        int centreY = hauteur / 2;
        g.setColor(new Color(228, 207, 159));
        g.drawLine(centreX - 5, centreY, centreX + 5, centreY);
        g.drawLine(centreX, centreY - 5, centreX, centreY + 5);
    }

    private int borner(double valeur) {
        return (int) Math.max(0, Math.min(255, valeur));
    }

    private static final class Passage {
        private final double distance;

        private Passage(double distance) {
            this.distance = distance;
        }
    }

    private static final class ResultatRayon {
        private final double distance;
        private final int cote;
        private final double textureU;
        private final boolean touche;
        private final boolean porteFermee;
        private final boolean jambage;
        private final List<Passage> passages;

        private ResultatRayon(double distance, int cote, double textureU, boolean touche,
                boolean porteFermee, boolean jambage, List<Passage> passages) {
            this.distance = distance;
            this.cote = cote;
            this.textureU = textureU;
            this.touche = touche;
            this.porteFermee = porteFermee;
            this.jambage = jambage;
            this.passages = passages;
        }

        private static ResultatRayon mur(double distance, int cote, double textureU,
                List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, true, false, false, passages);
        }

        private static ResultatRayon porte(double distance, int cote, double textureU,
                boolean ouverte, List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, true, !ouverte, ouverte, passages);
        }

        private static ResultatRayon vide(List<Passage> passages) {
            return new ResultatRayon(DISTANCE_MAX, 0, 0, false, false, false, passages);
        }
    }
}
