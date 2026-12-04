package moteur;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CarteLumiere {
    private static final int ECHANTILLONS_PAR_CASE = 3;
    private static final double FACTEUR_LUMIERE = 2.4;

    private final World monde;
    private final int origineX;
    private final int origineY;
    private final int largeur;
    private final int hauteur;
    private final int[] eclairage;
    private final List<Objet3D> sources = new ArrayList<Objet3D>();
    private final Map<Long, Integer> cacheSurfaces = new HashMap<Long, Integer>();
    private Objet3D sourceJoueur;
    private long signature = Long.MIN_VALUE;

    CarteLumiere(World monde) {
        this(monde, null);
    }

    CarteLumiere(World monde, Objet3D sourceJoueur) {
        this.monde = monde;
        origineX = monde.getOrigineX();
        origineY = monde.getOrigineY();
        largeur = Math.max(1, monde.getLargeurMonde() * ECHANTILLONS_PAR_CASE);
        hauteur = Math.max(1, monde.getHauteurMonde() * ECHANTILLONS_PAR_CASE);
        eclairage = new int[largeur * hauteur];
        actualiser(sourceJoueur);
    }

    boolean convientA(World monde) {
        return this.monde == monde && origineX == monde.getOrigineX()
                && origineY == monde.getOrigineY()
                && largeur == Math.max(1, monde.getLargeurMonde() * ECHANTILLONS_PAR_CASE)
                && hauteur == Math.max(1, monde.getHauteurMonde() * ECHANTILLONS_PAR_CASE);
    }

    void actualiser() {
        actualiser(sourceJoueur);
    }

    void actualiser(Objet3D sourceJoueur) {
        this.sourceJoueur = sourceJoueur;
        sources.clear();
        long nouvelleSignature = 0xcbf29ce484222325L;
        for (Objet3D objet : monde.getObjets()) {
            nouvelleSignature = ajouterSource(objet, nouvelleSignature);
        }
        if (sourceJoueur != null && !monde.getObjets().contains(sourceJoueur)) {
            nouvelleSignature = ajouterSource(sourceJoueur, nouvelleSignature);
        }
        for (int y = origineY; y < origineY + monde.getHauteurMonde(); y++) {
            for (int x = origineX; x < origineX + monde.getLargeurMonde(); x++) {
                char tuile = monde.getTuile(x, y);
                nouvelleSignature = melanger(nouvelleSignature,
                        (((long) x << 32) ^ (y & 0xffffffffL)) ^ tuile);
                if (tuile == 'D') {
                    Door porte = monde.getPorte(x, y);
                    nouvelleSignature = melanger(nouvelleSignature,
                            (((long) x << 32) ^ (y & 0xffffffffL))
                                    ^ (porte != null && porte.estOuverte() ? 1 : 0));
                    if (porte != null) {
                        nouvelleSignature = melanger(nouvelleSignature,
                                Double.doubleToLongBits(porte.getCentreOuverture()));
                    }
                }
            }
        }
        if (nouvelleSignature == signature) {
            return;
        }
        signature = nouvelleSignature;
        Arrays.fill(eclairage, 0);
        cacheSurfaces.clear();
        for (Objet3D source : sources) {
            calculerLumiere(source);
        }
    }

    private long ajouterSource(Objet3D objet, long signatureSources) {
        if (objet.getIntensiteLumineuse() <= 0 || objet.getPorteeLumineuse() <= 0
                || estDansSalleNoire(objet.getX(), objet.getY())) {
            return signatureSources;
        }
        sources.add(objet);
        signatureSources = melanger(signatureSources, Double.doubleToLongBits(objet.getX()));
        signatureSources = melanger(signatureSources, Double.doubleToLongBits(objet.getY()));
        signatureSources = melanger(signatureSources,
                Double.doubleToLongBits(objet.getIntensiteLumineuse()));
        signatureSources = melanger(signatureSources,
                Double.doubleToLongBits(objet.getPorteeLumineuse()));
        return melanger(signatureSources, objet.getCouleurLumiere().getRGB());
    }

    int obtenir(double x, double y) {
        int tuile = monde.getTuile((int) Math.floor(x), (int) Math.floor(y));
        if (tuile == '#' || estPorteFermee(x, y) || estDansSalleNoire(x, y)) {
            return 0;
        }
        double gx = (x - origineX) * ECHANTILLONS_PAR_CASE - 0.5;
        double gy = (y - origineY) * ECHANTILLONS_PAR_CASE - 0.5;
        int x0 = (int) Math.floor(gx);
        int y0 = (int) Math.floor(gy);
        double tx = gx - x0;
        double ty = gy - y0;
        int x1 = borner(x0 + 1, largeur);
        int y1 = borner(y0 + 1, hauteur);
        x0 = borner(x0, largeur);
        y0 = borner(y0, hauteur);
        int c1 = y0 * largeur + x0;
        int c2 = y0 * largeur + x1;
        int c3 = y1 * largeur + x0;
        int c4 = y1 * largeur + x1;
        int r = interpoler(eclairage, c1, c2, c3, c4, tx, ty, 16);
        int v = interpoler(eclairage, c1, c2, c3, c4, tx, ty, 8);
        int b = interpoler(eclairage, c1, c2, c3, c4, tx, ty, 0);
        return (r << 16) | (v << 8) | b;
    }

    int obtenirSurSurface(double x, double y) {
        if (estDansSalleNoire(x, y)) {
            return 0;
        }
        int discretX = (int) Math.floor(x * 2.0);
        int discretY = (int) Math.floor(y * 2.0);
        long cle = ((long) discretX << 32) ^ (discretY & 0xffffffffL);
        Integer enCache = cacheSurfaces.get(cle);
        if (enCache != null) {
            return enCache;
        }
        double r = 0;
        double v = 0;
        double b = 0;
        for (Objet3D source : sources) {
            double contribution = contribution(source, x, y);
            if (contribution == 0 || ligneBloquee(source, x, y)) {
                continue;
            }
            r += contribution * source.getCouleurLumiere().getRed() / 255.0;
            v += contribution * source.getCouleurLumiere().getGreen() / 255.0;
            b += contribution * source.getCouleurLumiere().getBlue() / 255.0;
        }
        int resultat = empaqueter(r, v, b);
        cacheSurfaces.put(cle, resultat);
        return resultat;
    }

    private void calculerLumiere(Objet3D source) {
        double portee = source.getPorteeLumineuse();
        int debutX = borner((int) Math.floor(
                (source.getX() - portee - origineX) * ECHANTILLONS_PAR_CASE), largeur);
        int finX = borner((int) Math.ceil(
                (source.getX() + portee - origineX) * ECHANTILLONS_PAR_CASE), largeur);
        int debutY = borner((int) Math.floor(
                (source.getY() - portee - origineY) * ECHANTILLONS_PAR_CASE), hauteur);
        int finY = borner((int) Math.ceil(
                (source.getY() + portee - origineY) * ECHANTILLONS_PAR_CASE), hauteur);
        for (int gy = debutY; gy < finY; gy++) {
            double y = origineY + (gy + 0.5) / ECHANTILLONS_PAR_CASE;
            for (int gx = debutX; gx < finX; gx++) {
                double x = origineX + (gx + 0.5) / ECHANTILLONS_PAR_CASE;
                int tuile = monde.getTuile((int) Math.floor(x), (int) Math.floor(y));
                if (tuile == '#' || estPorteFermee(x, y) || estDansSalleNoire(x, y)) {
                    continue;
                }
                double contribution = contribution(source, x, y);
                if (contribution == 0 || ligneBloquee(source, x, y)) {
                    continue;
                }
                int index = gy * largeur + gx;
                Color couleur = source.getCouleurLumiere();
                int pixel = eclairage[index];
                int rouge = Math.min(255, ((pixel >>> 16) & 0xff)
                        + (int) Math.round(contribution * couleur.getRed()));
                int vert = Math.min(255, ((pixel >>> 8) & 0xff)
                        + (int) Math.round(contribution * couleur.getGreen()));
                int bleu = Math.min(255, (pixel & 0xff)
                        + (int) Math.round(contribution * couleur.getBlue()));
                eclairage[index] = (rouge << 16) | (vert << 8) | bleu;
            }
        }
    }

    private double contribution(Objet3D source, double x, double y) {
        double distance = Math.hypot(source.getX() - x, source.getY() - y);
        double portee = source.getPorteeLumineuse();
        if (distance >= portee) {
            return 0;
        }
        double attenuation = 1.0 - distance / portee;
        return Math.min(1.0, FACTEUR_LUMIERE * source.getIntensiteLumineuse()
                * attenuation * attenuation);
    }

    private boolean ligneBloquee(Objet3D source, double cibleX, double cibleY) {
        double dx = cibleX - source.getX();
        double dy = cibleY - source.getY();
        if (Math.hypot(dx, dy) < 0.01) {
            return false;
        }
        int caseX = (int) Math.floor(source.getX());
        int caseY = (int) Math.floor(source.getY());
        int pasX = dx > 0 ? 1 : -1;
        int pasY = dy > 0 ? 1 : -1;
        double deltaX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double deltaY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double bordX = dx > 0
                ? (caseX + 1.0 - source.getX()) * deltaX
                : (source.getX() - caseX) * deltaX;
        double bordY = dy > 0
                ? (caseY + 1.0 - source.getY()) * deltaY
                : (source.getY() - caseY) * deltaY;

        while (true) {
            double t = Math.min(bordX, bordY);
            if (t >= 1.0 - 1.0e-8) {
                return false;
            }
            double x = source.getX() + dx * t;
            double y = source.getY() + dy * t;
            if (Math.abs(bordX - bordY) < 1.0e-10) {
                if (bloqueCellule(caseX + pasX, caseY, x, y, dx, dy)
                        || bloqueCellule(caseX, caseY + pasY, x, y, dx, dy)) {
                    return true;
                }
                caseX += pasX;
                caseY += pasY;
                if (bloqueCellule(caseX, caseY, x, y, dx, dy)) {
                    return true;
                }
                bordX += deltaX;
                bordY += deltaY;
            } else if (bordX < bordY) {
                caseX += pasX;
                if (bloqueCellule(caseX, caseY, x, y, dx, dy)) {
                    return true;
                }
                bordX += deltaX;
            } else {
                caseY += pasY;
                if (bloqueCellule(caseX, caseY, x, y, dx, dy)) {
                    return true;
                }
                bordY += deltaY;
            }
        }
    }

    private boolean bloqueCellule(int x, int y, double pointX, double pointY,
            double directionX, double directionY) {
        char tuile = (char) monde.getTuile(x, y);
        if (tuile == '#') {
            return true;
        }
        if (estDansSalleNoire(x + 0.5, y + 0.5)) {
            return true;
        }
        if (tuile != 'D') {
            return false;
        }
        Door porte = monde.getPorte(x, y);
        if (porte == null || !porte.estOuverte()) {
            return true;
        }
        boolean axeCorrect = porte.getAxePassage() == 0
                ? Math.abs(directionX) >= Math.abs(directionY)
                : Math.abs(directionY) >= Math.abs(directionX);
        double positionOuverture = porte.getAxePassage() == 0
                ? pointY - Math.floor(pointY) : pointX - Math.floor(pointX);
        return !axeCorrect
                || positionOuverture < porte.getBordOuvertureInferieur()
                || positionOuverture > porte.getBordOuvertureSuperieur();
    }

    private boolean estPorteFermee(double x, double y) {
        if (monde.getTuile((int) Math.floor(x), (int) Math.floor(y)) != 'D') {
            return false;
        }
        Door porte = monde.getPorte((int) Math.floor(x), (int) Math.floor(y));
        return porte == null || !porte.estOuverte();
    }

    private boolean estDansSalleNoire(double x, double y) {
        Room salle = monde.getSalleA(x, y, null);
        return salle != null && salle.getTheme() == Room.Theme.DANS_LE_NOIR;
    }

    private int interpoler(int[] valeurs, int c1, int c2, int c3, int c4,
            double tx, double ty, int decalage) {
        double haut = ((valeurs[c1] >>> decalage) & 0xff) * (1.0 - tx)
                + ((valeurs[c2] >>> decalage) & 0xff) * tx;
        double bas = ((valeurs[c3] >>> decalage) & 0xff) * (1.0 - tx)
                + ((valeurs[c4] >>> decalage) & 0xff) * tx;
        return (int) Math.round(Math.min(255.0, haut * (1.0 - ty) + bas * ty));
    }

    private int empaqueter(double r, double v, double b) {
        int rouge = borner((int) Math.round(Math.min(1.0, r) * 255), 256);
        int vert = borner((int) Math.round(Math.min(1.0, v) * 255), 256);
        int bleu = borner((int) Math.round(Math.min(1.0, b) * 255), 256);
        return (rouge << 16) | (vert << 8) | bleu;
    }

    private int borner(int valeur, int maximum) {
        return Math.max(0, Math.min(maximum - 1, valeur));
    }

    private long melanger(long hash, long valeur) {
        return (hash ^ valeur) * 0x100000001b3L;
    }
}
