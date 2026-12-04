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

    static BufferedImage creerBalle() {
        BufferedImage image = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 17, 100));
        g.fillOval(7, 37, 34, 8);
        g.setPaint(new GradientPaint(11, 9, new Color(255, 164, 87),
                38, 39, new Color(178, 38, 44)));
        g.fillOval(8, 5, 32, 32);
        g.setColor(new Color(255, 218, 164));
        g.setStroke(new BasicStroke(2.4f));
        g.drawArc(12, 9, 23, 23, 35, 155);
        g.setColor(new Color(90, 25, 34, 180));
        g.drawArc(11, 8, 25, 25, 210, 115);
        g.dispose();
        return image;
    }

    static BufferedImage creerTelevision() {
        BufferedImage image = new BufferedImage(96, 84, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 13, 18, 90));
        g.fillOval(13, 71, 70, 9);
        g.setColor(new Color(55, 60, 67));
        g.fillRoundRect(44, 58, 8, 12, 3, 3);
        g.fillRoundRect(32, 68, 32, 5, 3, 3);
        g.setColor(new Color(21, 25, 30));
        g.fillRoundRect(7, 5, 82, 57, 6, 6);
        g.setPaint(new GradientPaint(12, 9, new Color(32, 76, 130),
                80, 57, new Color(13, 28, 54)));
        g.fillRoundRect(12, 10, 72, 47, 3, 3);
        Path2D fondEcran = new Path2D.Double();
        fondEcran.moveTo(12, 48);
        fondEcran.curveTo(30, 20, 42, 57, 57, 30);
        fondEcran.curveTo(67, 13, 75, 32, 84, 20);
        fondEcran.lineTo(84, 57);
        fondEcran.lineTo(12, 57);
        fondEcran.closePath();
        g.setColor(new Color(40, 139, 191, 170));
        g.fill(fondEcran);
        g.setColor(new Color(169, 222, 237, 210));
        g.setStroke(new BasicStroke(1.5f));
        g.drawArc(24, 18, 46, 34, 210, 115);
        g.setColor(new Color(143, 191, 220));
        g.fillOval(68, 14, 5, 5);
        g.setColor(new Color(120, 214, 255));
        g.fillOval(77, 60, 3, 3);
        g.dispose();
        return image;
    }

    static BufferedImage creerOrdinateurPortable() {
        BufferedImage image = new BufferedImage(88, 76, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 16, 85));
        g.fillOval(8, 65, 72, 8);
        g.setColor(new Color(34, 39, 45));
        g.fillRoundRect(20, 5, 49, 45, 4, 4);
        g.setPaint(new GradientPaint(24, 10, new Color(46, 116, 179),
                65, 47, new Color(14, 34, 65)));
        g.fillRoundRect(24, 9, 41, 36, 2, 2);
        g.setColor(new Color(147, 220, 239, 190));
        g.drawArc(28, 13, 33, 25, 195, 120);
        g.setColor(new Color(117, 204, 231));
        g.fillOval(56, 14, 4, 4);
        Path2D base = new Path2D.Double();
        base.moveTo(18, 51);
        base.lineTo(71, 51);
        base.lineTo(84, 64);
        base.quadTo(85, 67, 80, 68);
        base.lineTo(8, 68);
        base.quadTo(4, 66, 7, 63);
        base.closePath();
        g.setPaint(new GradientPaint(13, 52, new Color(179, 190, 199),
                70, 67, new Color(87, 100, 111)));
        g.fill(base);
        g.setColor(new Color(45, 54, 64));
        g.setStroke(new BasicStroke(1));
        g.draw(base);
        g.setColor(new Color(53, 65, 76));
        for (int ligne = 0; ligne < 2; ligne++) {
            for (int touche = 0; touche < 10; touche++) {
                g.fillRoundRect(15 + touche * 5 + ligne * 2,
                        54 + ligne * 4, 3, 2, 1, 1);
            }
        }
        g.setColor(new Color(201, 214, 219));
        g.drawLine(18, 51, 70, 51);
        g.dispose();
        return image;
    }

    static BufferedImage creerSmartphone() {
        BufferedImage image = new BufferedImage(48, 88, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(9, 11, 14, 85));
        g.fillOval(7, 80, 34, 6);
        g.setColor(new Color(25, 29, 34));
        g.fillRoundRect(8, 3, 32, 80, 6, 6);
        g.setPaint(new GradientPaint(11, 10, new Color(52, 126, 181),
                37, 70, new Color(17, 44, 75)));
        g.fillRoundRect(11, 12, 26, 59, 2, 2);
        g.setColor(new Color(221, 231, 236));
        g.fillRect(11, 12, 26, 5);
        g.setColor(new Color(96, 225, 238));
        g.fillRect(30, 14, 4, 1);
        Color[] icones = {
                new Color(244, 181, 75), new Color(94, 195, 220),
                new Color(109, 211, 125), new Color(225, 109, 116),
                new Color(174, 145, 225), new Color(236, 214, 116)
        };
        int index = 0;
        for (int ligne = 0; ligne < 2; ligne++) {
            for (int colonne = 0; colonne < 3; colonne++) {
                g.setColor(icones[index++]);
                g.fillRoundRect(14 + colonne * 7, 28 + ligne * 12, 5, 5, 2, 2);
            }
        }
        g.setColor(new Color(177, 209, 224));
        g.fillRoundRect(14, 62, 20, 4, 2, 2);
        g.setColor(new Color(136, 146, 155));
        g.fillOval(22, 75, 4, 4);
        g.dispose();
        return image;
    }

    static BufferedImage creerConsoleJeu() {
        BufferedImage image = new BufferedImage(84, 58, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 15, 80));
        g.fillOval(5, 48, 74, 8);
        g.setPaint(new GradientPaint(12, 15, new Color(76, 84, 91),
                68, 44, new Color(29, 34, 41)));
        g.fillRoundRect(7, 12, 70, 34, 7, 7);
        g.setColor(new Color(20, 24, 29));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(7, 12, 70, 34, 7, 7);
        g.setColor(new Color(154, 165, 172));
        g.drawLine(17, 20, 67, 20);
        g.setColor(new Color(28, 33, 38));
        g.fillRoundRect(17, 27, 38, 4, 2, 2);
        g.setColor(new Color(123, 225, 255));
        g.fillOval(63, 26, 5, 5);
        g.setColor(new Color(170, 179, 184));
        g.fillOval(72, 26, 3, 3);
        g.dispose();
        return image;
    }

    static BufferedImage creerEnceinte() {
        BufferedImage image = new BufferedImage(50, 84, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 15, 85));
        g.fillOval(5, 76, 40, 6);
        g.setPaint(new GradientPaint(9, 8, new Color(73, 82, 91),
                41, 75, new Color(25, 30, 36)));
        g.fillRoundRect(7, 4, 36, 73, 5, 5);
        g.setColor(new Color(18, 22, 27));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(7, 4, 36, 73, 5, 5);
        g.setColor(new Color(143, 158, 168));
        g.fillOval(15, 15, 20, 20);
        g.setColor(new Color(44, 52, 59));
        g.fillOval(18, 18, 14, 14);
        g.setColor(new Color(132, 147, 157));
        g.fillOval(19, 42, 12, 12);
        g.setColor(new Color(44, 52, 59));
        g.fillOval(22, 45, 6, 6);
        g.setColor(new Color(111, 218, 255));
        g.fillOval(22, 65, 5, 5);
        g.dispose();
        return image;
    }

    static BufferedImage creerSapinNoel() {
        BufferedImage image = new BufferedImage(72, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 14, 90));
        g.fillOval(7, 91, 58, 7);
        g.setColor(new Color(117, 69, 21));
        g.fillRect(31, 77, 11, 16);
        Path2D sapin = new Path2D.Double();
        sapin.moveTo(36, 4);
        sapin.lineTo(13, 36);
        sapin.lineTo(23, 34);
        sapin.lineTo(7, 59);
        sapin.lineTo(22, 56);
        sapin.lineTo(2, 82);
        sapin.lineTo(70, 82);
        sapin.lineTo(50, 56);
        sapin.lineTo(65, 59);
        sapin.lineTo(49, 34);
        sapin.lineTo(59, 36);
        sapin.closePath();
        g.setPaint(new GradientPaint(15, 22, new Color(40, 240, 24),
                58, 78, new Color(0, 89, 36)));
        g.fill(sapin);
        g.setColor(new Color(255, 43, 168));
        g.setStroke(new BasicStroke(3));
        g.drawArc(13, 39, 45, 37, 10, 165);
        g.setColor(new Color(255, 231, 20));
        g.fillOval(32, 31, 8, 8);
        Color[] boules = {
                new Color(255, 23, 45), new Color(0, 240, 255),
                new Color(255, 43, 196), new Color(255, 251, 28),
                new Color(134, 39, 255), new Color(255, 119, 0)
        };
        int[][] positions = {
                { 22, 45 }, { 43, 50 }, { 15, 65 }, { 51, 67 },
                { 31, 58 }, { 27, 75 }, { 44, 75 }
        };
        for (int i = 0; i < positions.length; i++) {
            g.setColor(boules[i % boules.length]);
            g.fillOval(positions[i][0], positions[i][1], 8, 8);
            g.setColor(new Color(255, 255, 255, 210));
            g.fillOval(positions[i][0] + 2, positions[i][1] + 1, 2, 2);
        }
        g.setColor(new Color(255, 0, 0));
        g.fillRect(12, 83, 48, 7);
        g.setColor(new Color(255, 238, 0));
        g.fillRect(16, 85, 40, 3);
        g.dispose();
        return image;
    }

    static BufferedImage creerCadeauNoel(Color couleurRuban) {
        if (couleurRuban == null) {
            throw new IllegalArgumentException("La couleur du ruban ne peut pas etre nulle.");
        }
        BufferedImage image = new BufferedImage(64, 58, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 14, 85));
        g.fillOval(4, 49, 56, 8);
        g.setColor(new Color(255, 19, 129));
        g.fillRoundRect(8, 15, 48, 36, 4, 4);
        g.setColor(new Color(255, 107, 184));
        g.fillRect(10, 18, 12, 28);
        g.setColor(couleurRuban);
        g.fillRect(27, 13, 10, 38);
        g.fillRect(8, 28, 48, 8);
        g.setStroke(new BasicStroke(3));
        g.drawArc(18, 2, 15, 19, 20, 220);
        g.drawArc(31, 2, 15, 19, -40, 220);
        g.setColor(new Color(255, 248, 95));
        g.fillOval(29, 11, 7, 7);
        g.setColor(new Color(255, 231, 42));
        g.drawRect(8, 15, 47, 35);
        g.dispose();
        return image;
    }

    static BufferedImage creerBonhommeNeige() {
        BufferedImage image = new BufferedImage(72, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(10, 12, 14, 85));
        g.fillOval(8, 91, 57, 8);
        g.setColor(new Color(225, 251, 255));
        g.fillOval(12, 52, 48, 43);
        g.fillOval(20, 25, 33, 36);
        g.fillOval(25, 7, 24, 25);
        g.setColor(new Color(32, 54, 72));
        g.setStroke(new BasicStroke(2));
        g.drawOval(12, 52, 48, 43);
        g.drawOval(20, 25, 33, 36);
        g.drawOval(25, 7, 24, 25);
        g.setColor(new Color(255, 103, 10));
        Path2D nez = new Path2D.Double();
        nez.moveTo(36, 17);
        nez.lineTo(55, 22);
        nez.lineTo(36, 26);
        nez.closePath();
        g.fill(nez);
        g.setColor(new Color(27, 42, 53));
        g.fillOval(31, 15, 3, 3);
        g.fillOval(42, 15, 3, 3);
        g.setColor(new Color(255, 18, 102));
        g.fillRoundRect(19, 40, 36, 8, 4, 4);
        g.setColor(new Color(255, 238, 20));
        g.fillRoundRect(30, 44, 8, 7, 2, 2);
        g.setColor(new Color(255, 16, 12));
        g.fillRect(23, 4, 28, 7);
        g.fillRoundRect(29, 0, 17, 7, 4, 4);
        g.setColor(new Color(37, 49, 56));
        g.fillOval(34, 60, 5, 5);
        g.fillOval(34, 72, 5, 5);
        g.fillOval(34, 84, 5, 5);
        g.setColor(new Color(134, 50, 23));
        g.setStroke(new BasicStroke(3));
        g.drawLine(18, 61, 4, 49);
        g.drawLine(54, 61, 68, 49);
        g.dispose();
        return image;
    }

    static BufferedImage creerGuirlandeNoel() {
        BufferedImage image = new BufferedImage(112, 62, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.setColor(new Color(15, 20, 17, 100));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D branche = new Path2D.Double();
        branche.moveTo(5, 13);
        branche.curveTo(30, 18, 34, 48, 56, 42);
        branche.curveTo(77, 36, 84, 11, 107, 16);
        g.draw(branche);
        g.setColor(new Color(31, 220, 48));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(branche);
        Color[] ampoules = {
                new Color(255, 21, 18), new Color(255, 243, 0),
                new Color(15, 225, 255), new Color(254, 23, 199),
                new Color(255, 130, 0), new Color(255, 255, 255)
        };
        int[][] positions = {
                { 15, 18 }, { 30, 28 }, { 46, 39 }, { 62, 41 },
                { 78, 31 }, { 94, 20 }, { 105, 18 }
        };
        for (int i = 0; i < positions.length; i++) {
            int x = positions[i][0];
            int y = positions[i][1];
            g.setColor(new Color(35, 40, 37));
            g.drawLine(x, y - 3, x, y);
            g.setColor(ampoules[i % ampoules.length]);
            g.fillOval(x - 4, y, 9, 12);
            g.setColor(new Color(255, 255, 255, 220));
            g.fillOval(x - 2, y + 2, 3, 3);
        }
        g.setColor(new Color(255, 17, 152));
        g.setStroke(new BasicStroke(3));
        g.drawLine(8, 53, 105, 53);
        g.dispose();
        return image;
    }

    static BufferedImage creerPistolet() {
        BufferedImage image = new BufferedImage(560, 440, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preparer(image);
        g.scale(2, 2);

        g.setColor(new Color(16, 13, 11, 90));
        g.fillOval(82, 184, 176, 25);

        Path2D manche = new Path2D.Double();
        manche.moveTo(143, 111);
        manche.lineTo(189, 121);
        manche.lineTo(280, 164);
        manche.lineTo(280, 220);
        manche.lineTo(235, 220);
        manche.lineTo(112, 161);
        manche.closePath();
        g.setPaint(new GradientPaint(150, 112, new Color(93, 62, 43),
                250, 210, new Color(39, 31, 28)));
        g.fill(manche);
        g.setColor(new Color(31, 25, 22));
        g.setStroke(new BasicStroke(3));
        g.draw(manche);

        Path2D poignet = new Path2D.Double();
        poignet.moveTo(119, 124);
        poignet.lineTo(151, 132);
        poignet.lineTo(135, 165);
        poignet.lineTo(103, 151);
        poignet.closePath();
        g.setPaint(new GradientPaint(108, 128, new Color(176, 124, 84),
                151, 163, new Color(104, 67, 47)));
        g.fill(poignet);
        g.setColor(new Color(76, 48, 34));
        g.setStroke(new BasicStroke(5));
        g.drawLine(113, 132, 145, 145);

        Path2D main = new Path2D.Double();
        main.moveTo(49, 51);
        main.lineTo(155, 66);
        main.lineTo(158, 83);
        main.lineTo(48, 67);
        main.closePath();
        g.setPaint(new GradientPaint(52, 50, new Color(104, 112, 111),
                155, 82, new Color(40, 45, 45)));
        g.fill(main);
        g.setColor(new Color(24, 28, 29));
        g.setStroke(new BasicStroke(3));
        g.draw(main);
        g.setColor(new Color(172, 176, 164));
        g.setStroke(new BasicStroke(2));
        g.drawLine(58, 54, 146, 67);
        g.setColor(new Color(196, 198, 185));
        g.setStroke(new BasicStroke(1));
        g.drawLine(62, 57, 141, 68);
        g.setColor(new Color(31, 35, 36));
        g.fillRect(61, 48, 4, 6);
        g.fillRect(141, 59, 5, 6);
        g.setColor(new Color(20, 23, 24));
        g.fillOval(42, 51, 8, 15);
        g.setColor(new Color(128, 132, 126));
        g.drawOval(43, 52, 5, 12);

        Path2D carcasse = new Path2D.Double();
        carcasse.moveTo(95, 65);
        carcasse.lineTo(164, 75);
        carcasse.lineTo(159, 104);
        carcasse.lineTo(133, 110);
        carcasse.lineTo(121, 145);
        carcasse.lineTo(99, 135);
        carcasse.lineTo(112, 98);
        carcasse.lineTo(91, 91);
        carcasse.closePath();
        g.setPaint(new GradientPaint(104, 73, new Color(157, 111, 63),
                145, 135, new Color(67, 43, 30)));
        g.fill(carcasse);
        g.setColor(new Color(34, 29, 26));
        g.setStroke(new BasicStroke(3));
        g.draw(carcasse);

        g.setColor(new Color(179, 137, 83));
        g.setStroke(new BasicStroke(2));
        g.drawLine(103, 99, 118, 104);
        g.drawLine(116, 105, 107, 131);
        g.setColor(new Color(179, 138, 82));
        g.fillOval(101, 100, 5, 5);
        g.fillOval(151, 82, 5, 5);

        Path2D chien = new Path2D.Double();
        chien.moveTo(158, 72);
        chien.lineTo(168, 61);
        chien.lineTo(176, 63);
        chien.lineTo(170, 77);
        chien.closePath();
        g.setColor(new Color(43, 47, 45));
        g.fill(chien);
        g.setColor(new Color(142, 145, 132));
        g.setStroke(new BasicStroke(2));
        g.draw(chien);

        g.setColor(new Color(186, 145, 83));
        g.setStroke(new BasicStroke(3));
        g.drawLine(96, 93, 119, 99);
        g.drawLine(124, 72, 124, 82);
        g.drawLine(154, 76, 153, 85);
        g.setColor(new Color(39, 32, 27));
        g.setStroke(new BasicStroke(4));
        g.drawArc(112, 91, 29, 32, 185, 155);

        Path2D mainDoigt = new Path2D.Double();
        mainDoigt.moveTo(129, 97);
        mainDoigt.quadTo(119, 105, 121, 117);
        mainDoigt.lineTo(135, 124);
        mainDoigt.quadTo(144, 116, 145, 105);
        mainDoigt.closePath();
        g.setPaint(new GradientPaint(122, 102, new Color(207, 157, 111),
                143, 122, new Color(134, 83, 58)));
        g.fill(mainDoigt);
        g.setColor(new Color(91, 56, 41));
        g.setStroke(new BasicStroke(2));
        g.draw(mainDoigt);
        g.setColor(new Color(225, 180, 130));
        g.drawArc(121, 105, 17, 8, 185, 140);
        g.drawArc(119, 112, 16, 8, 185, 140);
        g.drawArc(118, 118, 14, 7, 185, 140);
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
