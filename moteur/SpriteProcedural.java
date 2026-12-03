package moteur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

final class SpriteProcedural {
    private SpriteProcedural() {
    }

    static BufferedImage[][] creerPersonnage(Color tunique) {
        BufferedImage[] repos = new BufferedImage[2];
        BufferedImage[] marche = new BufferedImage[4];
        for (int i = 0; i < repos.length; i++) {
            repos[i] = dessinerPersonnage(tunique, i, false);
        }
        for (int i = 0; i < marche.length; i++) {
            marche[i] = dessinerPersonnage(tunique, i, true);
        }
        return new BufferedImage[][] { repos, marche };
    }

    static BufferedImage[] creerTorche() {
        BufferedImage[] images = new BufferedImage[4];
        for (int i = 0; i < images.length; i++) {
            images[i] = dessinerTorche(i);
        }
        return images;
    }

    static BufferedImage creerCaisse() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(26, 22, 18, 90));
        g.fill(new Ellipse2D.Double(6, 51, 52, 10));
        Path2D face = new Path2D.Double();
        face.moveTo(11, 15);
        face.lineTo(51, 15);
        face.lineTo(56, 49);
        face.lineTo(8, 49);
        face.closePath();
        g.setPaint(new GradientPaint(12, 16, new Color(157, 105, 57),
                50, 50, new Color(75, 43, 26)));
        g.fill(face);
        g.setColor(new Color(45, 28, 19));
        g.setStroke(new BasicStroke(3));
        g.draw(face);
        g.setColor(new Color(188, 135, 75));
        g.setStroke(new BasicStroke(4));
        g.drawLine(13, 23, 53, 23);
        g.drawLine(10, 43, 55, 43);
        g.drawLine(31, 17, 31, 48);
        g.setColor(new Color(220, 183, 117));
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(15, 20, 15, 44);
        g.drawLine(48, 20, 48, 44);
        g.dispose();
        return image;
    }

    private static BufferedImage dessinerPersonnage(Color tunique, int frame, boolean marche) {
        BufferedImage image = new BufferedImage(64, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        int pas = marche ? (frame % 2 == 0 ? -3 : 3) : 0;
        int rebond = marche ? frame % 2 : frame;

        g.setColor(new Color(20, 18, 16, 75));
        g.fill(new Ellipse2D.Double(10, 84, 44, 8));

        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(45, 38, 34));
        g.drawLine(25, 68 + rebond, 23 + pas, 82);
        g.drawLine(39, 68 + rebond, 41 - pas, 82);
        g.setColor(new Color(33, 29, 27));
        g.fillRoundRect(15 + pas, 79, 16, 8, 5, 5);
        g.fillRoundRect(34 - pas, 79, 16, 8, 5, 5);
        g.setColor(new Color(145, 105, 59));
        g.drawLine(18 + pas, 84, 27 + pas, 84);
        g.drawLine(37 - pas, 84, 46 - pas, 84);

        Path2D manteau = new Path2D.Double();
        manteau.moveTo(22, 34 + rebond);
        manteau.quadTo(32, 29 + rebond, 42, 34 + rebond);
        manteau.lineTo(49, 69 + rebond);
        manteau.quadTo(33, 76 + rebond, 15, 69 + rebond);
        manteau.closePath();
        g.setPaint(new GradientPaint(17, 37, eclaircir(tunique, 1.18),
                47, 70, assombrir(tunique, 0.58)));
        g.fill(manteau);
        g.setColor(assombrir(tunique, 0.46));
        g.setStroke(new BasicStroke(2));
        g.draw(manteau);
        g.setColor(eclaircir(tunique, 1.2));
        g.drawLine(24, 39 + rebond, 31, 68 + rebond);

        g.setColor(new Color(100, 66, 39));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(22, 40 + rebond, 15 - pas, 58 + rebond);
        g.drawLine(42, 40 + rebond, 49 + pas, 56 + rebond);
        g.setColor(new Color(192, 145, 91));
        g.fillOval(11 - pas, 55 + rebond, 8, 8);
        g.fillOval(45 + pas, 53 + rebond, 8, 8);

        g.setColor(new Color(166, 120, 71));
        g.fillRoundRect(20, 59 + rebond, 25, 5, 3, 3);
        g.setColor(new Color(222, 187, 116));
        g.fillRoundRect(30, 58 + rebond, 7, 7, 2, 2);

        g.setColor(new Color(196, 143, 104));
        g.fillOval(23, 12 + rebond, 19, 23);
        g.setColor(new Color(80, 46, 31));
        g.fillOval(24, 9 + rebond, 20, 14);
        g.setColor(new Color(102, 62, 39));
        Path2D capuche = new Path2D.Double();
        capuche.moveTo(20, 23 + rebond);
        capuche.quadTo(22, 5 + rebond, 33, 5 + rebond);
        capuche.quadTo(45, 7 + rebond, 47, 23 + rebond);
        capuche.lineTo(40, 18 + rebond);
        capuche.lineTo(25, 18 + rebond);
        capuche.closePath();
        g.fill(capuche);
        g.setColor(new Color(173, 131, 76));
        g.setStroke(new BasicStroke(2));
        g.drawArc(22, 8 + rebond, 23, 18, 190, 160);
        g.setColor(new Color(37, 32, 29));
        g.fillOval(28, 23 + rebond, 2, 2);
        g.fillOval(36, 23 + rebond, 2, 2);
        g.setColor(new Color(231, 190, 148));
        g.drawLine(31, 29 + rebond, 35, 29 + rebond);

        g.setColor(new Color(200, 161, 98));
        g.fillOval(18, 39 + rebond, 7, 7);
        g.setColor(new Color(95, 58, 34));
        g.drawLine(19, 42 + rebond, 24, 42 + rebond);
        g.dispose();
        return image;
    }

    private static BufferedImage dessinerTorche(int frame) {
        BufferedImage image = new BufferedImage(40, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        int scintillement = frame % 2 == 0 ? 0 : 2;
        g.setColor(new Color(255, 164, 64, 30));
        g.fill(new Ellipse2D.Double(2, 1, 36, 36));
        g.setColor(new Color(255, 194, 102, 45));
        g.fill(new Ellipse2D.Double(9, 5, 22, 24));

        g.setColor(new Color(74, 43, 28));
        g.fillRoundRect(16, 24, 9, 45, 4, 4);
        g.setColor(new Color(152, 100, 54));
        g.fillRoundRect(14, 29, 13, 5, 2, 2);
        g.fillRoundRect(14, 54, 13, 5, 2, 2);
        g.setColor(new Color(192, 149, 84));
        g.drawLine(18, 35, 18, 53);

        Path2D flamme = new Path2D.Double();
        flamme.moveTo(20, 26);
        flamme.curveTo(10 - scintillement, 17, 18, 12 - scintillement, 16, 5);
        flamme.curveTo(28, 11, 27 + scintillement, 15, 22, 20);
        flamme.curveTo(31, 16, 28, 25, 20, 26);
        flamme.closePath();
        g.setPaint(new GradientPaint(17, 7, new Color(255, 244, 177),
                25, 25, new Color(228, 82, 32)));
        g.fill(flamme);
        g.setColor(new Color(255, 224, 124, 220));
        g.fillOval(17, 17, 6, 8);
        g.dispose();
        return image;
    }

    private static Graphics2D preparer(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    private static Color assombrir(Color couleur, double facteur) {
        return new Color(borner(couleur.getRed() * facteur),
                borner(couleur.getGreen() * facteur), borner(couleur.getBlue() * facteur));
    }

    private static Color eclaircir(Color couleur, double facteur) {
        return new Color(borner(couleur.getRed() * facteur),
                borner(couleur.getGreen() * facteur), borner(couleur.getBlue() * facteur));
    }

    private static int borner(double valeur) {
        return (int) Math.max(0, Math.min(255, valeur));
    }
}
