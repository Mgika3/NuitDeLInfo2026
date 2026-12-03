package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class CalculMoteur {
    private static final double CHAMP_VISION = Math.toRadians(66);
    private static final double DISTANCE_MAX = 24.0;
    private static final double LARGEUR_PORTE = 0.14;
    private static final double HAUTEUR_CAMERA = 0.45;
    private CarteLumiere carteLumiere;
    private BufferedImage tamponScene;
    private Graphics2D graphicsTamponScene;
    private BufferedImage tamponFond;
    private double[][] profondeurPixels;
    private int largeurProfondeur;
    private int hauteurProfondeur;

    public void dessiner(Graphics2D g, int largeur, int hauteur, Joueur joueur) {
        if (g == null || joueur == null || largeur <= 0 || hauteur <= 0) {
            return;
        }
        if (largeur >= 640 && hauteur >= 400) {
            int largeurInterne = (largeur + 1) / 2;
            int hauteurInterne = (hauteur + 1) / 2;
            if (tamponScene == null || tamponScene.getWidth() != largeurInterne
                    || tamponScene.getHeight() != hauteurInterne) {
                if (graphicsTamponScene != null) {
                    graphicsTamponScene.dispose();
                }
                tamponScene = new BufferedImage(largeurInterne, hauteurInterne,
                        BufferedImage.TYPE_INT_RGB);
                graphicsTamponScene = tamponScene.createGraphics();
            }
            dessinerScene(graphicsTamponScene, largeurInterne, hauteurInterne, joueur, 2);
            Object hints = g.getRenderingHints();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(tamponScene, 0, 0, largeur, hauteur, null);
            g.setRenderingHints((RenderingHints) hints);
            return;
        }
        dessinerScene(g, largeur, hauteur, joueur, 1);
    }

    private void dessinerScene(Graphics2D g, int largeur, int hauteur, Joueur joueur,
            int facteurAffichage) {
        Room salleJoueur = joueur.getSalle();
        int horizon = hauteur / 2;
        double correction = Math.tan(CHAMP_VISION / 2);
        double focale = largeur / (2.0 * correction);
        World monde = joueur.getMonde();
        if (carteLumiere == null || !carteLumiere.convientA(monde)) {
            carteLumiere = new CarteLumiere(monde);
        } else {
            carteLumiere.actualiser();
        }
        CarteLumiere lumiere = carteLumiere;
        dessinerFondEclaire(g, largeur, hauteur, joueur, focale, lumiere);
        double[] correctionsPoisson = new double[largeur];
        if (profondeurPixels == null || largeurProfondeur != largeur
                || hauteurProfondeur != hauteur) {
            profondeurPixels = new double[largeur][hauteur];
            largeurProfondeur = largeur;
            hauteurProfondeur = hauteur;
        }
        for (double[] colonne : profondeurPixels) {
            java.util.Arrays.fill(colonne, Double.POSITIVE_INFINITY);
        }
        List<List<Passage>> cadresParColonne = new ArrayList<List<Passage>>(largeur);
        for (int x = 0; x < largeur; x++) {
            double cameraX = 2.0 * (x + 0.5) / largeur - 1.0;
            double angle = joueur.getAngle() + Math.atan(cameraX * correction);
            ResultatRayon impact = lancerRayon(joueur.getMonde(), salleJoueur,
                    joueur.getX(), joueur.getY(), Math.cos(angle), Math.sin(angle));
            double cosinus = Math.cos(angle - joueur.getAngle());
            dessinerImpact(g, x, hauteur, impact, cosinus, focale, lumiere);
            if (impact.touche) {
                enregistrerProfondeurMur(profondeurPixels[x], hauteur, impact, cosinus, focale);
            }
            correctionsPoisson[x] = cosinus;
            cadresParColonne.add(impact.passages);
        }
        // Les cadres appartiennent a la geometrie statique: ils doivent etre traces
        // et inscrits dans le Z-buffer avant les sprites.
        for (int x = 0; x < largeur; x++) {
            List<Passage> passages = cadresParColonne.get(x);
            for (int i = passages.size() - 1; i >= 0; i--) {
                Passage passage = passages.get(i);
                dessinerCadreOuvert(g, x, hauteur, passage.distance,
                    passage.hauteur, correctionsPoisson[x], focale, profondeurPixels[x],
                    lumiere.obtenirSurSurface(passage.x, passage.y));
            }
        }
        dessinerObjets(g, largeur, hauteur, joueur, profondeurPixels, focale, lumiere);

        dessinerMiniCarte(g, joueur, facteurAffichage);
        dessinerInterface(g, largeur, hauteur, joueur);
    }

    private void dessinerFondEclaire(Graphics2D g, int largeur, int hauteur, Joueur joueur,
            double focale, CarteLumiere lumiere) {
        int largeurFond = Math.max(1, (largeur + 11) / 12);
        int hauteurFond = Math.max(1, (hauteur + 11) / 12);
        double echelleY = (double) hauteur / hauteurFond;
        double focaleFond = focale / echelleY;
        if (tamponFond == null || tamponFond.getWidth() != largeurFond
                || tamponFond.getHeight() != hauteurFond) {
            tamponFond = new BufferedImage(largeurFond, hauteurFond, BufferedImage.TYPE_INT_RGB);
        }
        BufferedImage fond = tamponFond;
        int[] pixels = ((DataBufferInt) fond.getRaster().getDataBuffer()).getData();
        int horizon = hauteurFond / 2;
        double correction = Math.tan(CHAMP_VISION / 2);
        World monde = joueur.getMonde();
        Room salleJoueur = joueur.getSalle();

        for (int x = 0; x < largeurFond; x++) {
            double cameraX = 2.0 * (x + 0.5) / largeurFond - 1.0;
            double angle = joueur.getAngle() + Math.atan(cameraX * correction);
            double directionX = Math.cos(angle);
            double directionY = Math.sin(angle);
            for (int y = 0; y < hauteurFond; y++) {
                if (y == horizon) {
                    pixels[y * largeurFond + x] = eclairerRgb(
                            salleJoueur.getCouleurSol(),
                            lumiere.obtenir(joueur.getX(), joueur.getY()));
                    continue;
                }
                boolean plafond = y < horizon;
                Room salleSurface = salleJoueur;
                double distance;
                double pointX;
                double pointY;
                if (plafond) {
                    double hauteurPlafond = salleSurface.getHauteurPlafond();
                    distance = (hauteurPlafond - HAUTEUR_CAMERA) * focaleFond
                            / (horizon - y);
                    pointX = joueur.getX() + directionX * distance;
                    pointY = joueur.getY() + directionY * distance;
                    Room salleRayon = monde.getSalleA(pointX, pointY, salleSurface);
                    if (salleRayon != salleSurface) {
                        salleSurface = salleRayon;
                        distance = (salleSurface.getHauteurPlafond() - HAUTEUR_CAMERA)
                                * focaleFond / (horizon - y);
                        pointX = joueur.getX() + directionX * distance;
                        pointY = joueur.getY() + directionY * distance;
                    }
                } else {
                    distance = HAUTEUR_CAMERA * focaleFond / (y - horizon);
                    pointX = joueur.getX() + directionX * distance;
                    pointY = joueur.getY() + directionY * distance;
                    salleSurface = monde.getSalleA(pointX, pointY, salleSurface);
                }
                if (distance > DISTANCE_MAX
                        || estBloquePourFond(monde, pointX, pointY)) {
                    continue;
                }
                int eclairage = lumiere.obtenir(pointX, pointY);
                Color couleur = plafond
                        ? salleSurface.getCouleurPlafond() : salleSurface.getCouleurSol();
                pixels[y * largeurFond + x] = eclairerRgb(couleur, eclairage);
            }
        }
        RenderingHints hints = g.getRenderingHints();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(fond, 0, 0, largeur, hauteur, null);
        g.setRenderingHints(hints);
    }

    private boolean estBloquePourFond(World monde, double x, double y) {
        int tuile = monde.getTuile((int) Math.floor(x), (int) Math.floor(y));
        if (tuile == '#') {
            return true;
        }
        if (tuile != 'D') {
            return false;
        }
        Door porte = monde.getPorte((int) Math.floor(x), (int) Math.floor(y));
        return porte == null || !porte.estOuverte();
    }

    private Color eclairer(Color couleur, int eclairage) {
        int rgb = eclairerRgb(couleur, eclairage);
        int rouge = (rgb >>> 16) & 0xff;
        int vert = (rgb >>> 8) & 0xff;
        int bleu = rgb & 0xff;
        return new Color(rouge, vert, bleu);
    }

    private int eclairerRgb(Color couleur, int eclairage) {
        int rouge = couleur.getRed() * ((eclairage >>> 16) & 0xff) / 255;
        int vert = couleur.getGreen() * ((eclairage >>> 8) & 0xff) / 255;
        int bleu = couleur.getBlue() * (eclairage & 0xff) / 255;
        return (rouge << 16) | (vert << 8) | bleu;
    }

    private void dessinerObjets(Graphics2D g, int largeur, int hauteur, Joueur joueur,
            double[][] profondeurPixels, double focale, CarteLumiere lumiere) {
        List<ObjetVisible> objetsVisibles = new ArrayList<ObjetVisible>();
        double cos = Math.cos(joueur.getAngle());
        double sin = Math.sin(joueur.getAngle());

        for (Objet3D objet : joueur.getMonde().getObjets()) {
            double deltaX = objet.getX() - joueur.getX();
            double deltaY = objet.getY() - joueur.getY();
            double profondeur = deltaX * cos + deltaY * sin;
            if (!Double.isFinite(profondeur) || profondeur <= 0.05 || profondeur > DISTANCE_MAX) {
                continue;
            }
            double decalageLateral = -deltaX * sin + deltaY * cos;
            double centreX = largeur / 2.0 + decalageLateral * focale / profondeur;
            Room salleObjet = joueur.getMonde().getSalleA(
                    objet.getX(), objet.getY(), joueur.getSalle());
            double hauteurObjet = Math.min(objet.getHauteur(),
                    salleObjet.getHauteurPlafond() - objet.getElevation());
            if (hauteurObjet <= 0 || !Double.isFinite(centreX)) {
                continue;
            }
            double pixelsParUnite = focale / profondeur;
            double largeurPixels = objet.getLargeur() * pixelsParUnite;
            double hauteurPixels = hauteurObjet * pixelsParUnite;
            double bas = hauteur / 2.0
                    + (HAUTEUR_CAMERA - objet.getElevation()) * pixelsParUnite;
            if (!Double.isFinite(largeurPixels) || !Double.isFinite(hauteurPixels)
                    || !Double.isFinite(bas)) {
                continue;
            }
            // Clamper en double avant cast: evite overflow et allocations impossibles
            // pour les objets quasiment confondus avec la camera.
            int gauche = (int) Math.floor(Math.max(-largeur,
                    Math.min(2.0 * largeur, centreX - largeurPixels / 2.0)));
            int droite = (int) Math.ceil(Math.max(-largeur,
                    Math.min(2.0 * largeur, centreX + largeurPixels / 2.0)));
            int haut = (int) Math.floor(Math.max(-hauteur,
                    Math.min(2.0 * hauteur, bas - hauteurPixels)));
            int basEcran = (int) Math.ceil(Math.max(-hauteur,
                    Math.min(2.0 * hauteur, bas)));
            if (droite <= 0 || gauche >= largeur || basEcran <= 0 || haut >= hauteur) {
                continue;
            }
            objetsVisibles.add(new ObjetVisible(objet, profondeur, gauche, droite, haut, basEcran));
        }

        // L'ordre reste utile pour les pixels transparents; le z-buffer rend aussi
        // correctement les recouvrements entre sprites de largeurs differentes.
        Collections.sort(objetsVisibles, new Comparator<ObjetVisible>() {
            @Override
            public int compare(ObjetVisible a, ObjetVisible b) {
                return Double.compare(b.profondeur, a.profondeur);
            }
        });
        for (ObjetVisible visible : objetsVisibles) {
            BufferedImage source = visible.objet.getImage();
            int xDebut = Math.max(0, visible.gauche);
            int xFin = Math.min(largeur, visible.droite);
            int yDebut = Math.max(0, visible.haut);
            int yFin = Math.min(hauteur, visible.bas);
            int w = Math.max(1, xFin - xDebut);
            int h = Math.max(1, yFin - yDebut);
            // Le tampon est limite a l'ecran : un sprite tres proche ou mal positionne
            // ne peut donc pas provoquer une allocation geante.
            BufferedImage echelle = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = echelle.createGraphics();
            try {
                sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                sg.drawImage(source, visible.gauche - xDebut, visible.haut - yDebut,
                        visible.droite - xDebut, visible.bas - yDebut,
                        0, 0, source.getWidth(), source.getHeight(), null);
            } finally {
                sg.dispose();
            }
            appliquerEclairage(echelle, eclairageObjet(visible.objet, lumiere));
            int[] pixelsEchelle = ((DataBufferInt) echelle.getRaster()
                    .getDataBuffer()).getData();
            for (int y = yDebut; y < yFin; y++) {
                int sy = y - yDebut;
                int run = -1;
                for (int x = xDebut; x <= xFin; x++) {
                    int sx = x - xDebut;
                    boolean visiblePixel = false;
                    if (x < xFin) {
                        int argb = pixelsEchelle[sy * w + sx];
                        int alpha = (argb >>> 24) & 0xff;
                        visiblePixel = alpha > 0
                                && visible.profondeur < profondeurPixels[x][y] - 0.0001;
                        if (visiblePixel && alpha >= 128) {
                            profondeurPixels[x][y] = visible.profondeur;
                        }
                    }
                    if (visiblePixel && run < 0) {
                        run = x;
                    } else if (!visiblePixel && run >= 0) {
                        g.drawImage(echelle, run, y, x, y + 1,
                                run - xDebut, sy, x - xDebut, sy + 1, null);
                        run = -1;
                    }
                }
            }
        }
    }

    private int eclairageObjet(Objet3D objet, CarteLumiere lumiere) {
        int eclairage = lumiere.obtenir(objet.getX(), objet.getY());
        double facteurEmission = Math.min(1.0, objet.getIntensiteLumineuse() * 1.8);
        int rouge = Math.max((eclairage >>> 16) & 0xff,
                (int) (objet.getCouleurLumiere().getRed() * facteurEmission));
        int vert = Math.max((eclairage >>> 8) & 0xff,
                (int) (objet.getCouleurLumiere().getGreen() * facteurEmission));
        int bleu = Math.max(eclairage & 0xff,
                (int) (objet.getCouleurLumiere().getBlue() * facteurEmission));
        return (rouge << 16) | (vert << 8) | bleu;
    }

    private void appliquerEclairage(BufferedImage image, int eclairage) {
        int rougeLumiere = (eclairage >>> 16) & 0xff;
        int vertLumiere = (eclairage >>> 8) & 0xff;
        int bleuLumiere = eclairage & 0xff;
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        for (int i = 0; i < pixels.length; i++) {
            int argb = pixels[i];
            int alpha = argb & 0xff000000;
            int rouge = ((argb >>> 16) & 0xff) * rougeLumiere / 255;
            int vert = ((argb >>> 8) & 0xff) * vertLumiere / 255;
            int bleu = (argb & 0xff) * bleuLumiere / 255;
            pixels[i] = alpha | (rouge << 16) | (vert << 8) | bleu;
        }
    }


    private void enregistrerProfondeurMur(double[] zColonne, int hauteur,
            ResultatRayon impact, double correctionPoisson, double focale) {
        double distance = Math.max(0.08, impact.distance * correctionPoisson);
        double echelle = focale / distance;
        int haut = (int) (hauteur / 2.0
                - (impact.hauteurPlafond - HAUTEUR_CAMERA) * echelle);
        int bas = (int) (hauteur / 2.0 + HAUTEUR_CAMERA * echelle);
        for (int y = Math.max(0, haut); y < Math.min(hauteur, bas); y++) {
            zColonne[y] = distance;
        }
    }

    public Door porteDevant(Joueur joueur) {
        double pas = 0.04;
        World monde = joueur.getMonde();
        for (double distance = 0.2; distance <= 1.8; distance += pas) {
            double x = joueur.getX() + Math.cos(joueur.getAngle()) * distance;
            double y = joueur.getY() + Math.sin(joueur.getAngle()) * distance;
            int caseX = (int) Math.floor(x);
            int caseY = (int) Math.floor(y);
            if (monde.getTuile(caseX, caseY) == 'D') {
                if (caseX == (int) Math.floor(joueur.getX())
                        && caseY == (int) Math.floor(joueur.getY())) {
                    return null;
                }
                return monde.getPorte(caseX, caseY);
            }
            if (monde.getTuile(caseX, caseY) == '#') {
                return null;
            }
        }
        return null;
    }

    private void dessinerImpact(Graphics2D g, int x, int hauteur, ResultatRayon impact,
            double correctionPoisson, double focale, CarteLumiere lumiere) {
        if (!impact.touche) {
            return;
        }
        int eclairage = lumiere.obtenirSurSurface(impact.x, impact.y);
        double distanceCorrigee = Math.max(0.08, impact.distance * correctionPoisson);
        double pixelsParUnite = Math.min(hauteur * 4.0, focale / distanceCorrigee);
        int haut = (int) (hauteur / 2.0
                - (impact.hauteurPlafond - HAUTEUR_CAMERA) * pixelsParUnite);
        int bas = (int) (hauteur / 2.0 + HAUTEUR_CAMERA * pixelsParUnite);
        int hauteurMur = Math.max(1, bas - haut);

        if (impact.porteFermee) {
            dessinerPorteFermee(g, x, haut, hauteurMur, impact.textureU,
                    distanceCorrigee, eclairage);
        } else if (impact.jambage) {
            dessinerJambage(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee, eclairage);
        } else {
            dessinerMurPierre(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee, eclairage);
        }
    }

    private void dessinerMurPierre(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance, int eclairage) {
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
            Color pierre = couleurPierre(ombre, variation, eclairage);
            g.setColor(pierre);
            g.fillRect(x, y1, 1, Math.max(1, y2 - y1));

            if (y1 > haut) {
                g.setColor(eclairer(new Color(35, 36, 36), eclairage));
                g.drawLine(x, y1, x, y1);
            }
            if (fraction < 0.045 || fraction > 0.955) {
                g.setColor(eclairer(new Color(42, 42, 40), eclairage));
                g.drawLine(x, y1, x, Math.max(y1, y2 - 1));
            }
        }
    }

    private Color couleurPierre(double ombre, int variation, int eclairage) {
        int rouge = borner((int) ((96 + variation) * ombre));
        int vert = borner((int) ((101 + variation) * ombre));
        int bleu = borner((int) ((103 + variation) * ombre));
        return eclairer(new Color(rouge, vert, bleu), eclairage);
    }

    private void dessinerPorteFermee(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, double distance, int eclairage) {
        double ombre = Math.max(0.3, 1.0 - distance / DISTANCE_MAX);
        int planche = (int) Math.floor(textureU * 5);
        int variation = Math.floorMod(planche * 21, 28);
        g.setColor(eclairer(new Color(borner((105 + variation) * ombre),
                borner((61 + variation / 2) * ombre),
                borner((31 + variation / 3) * ombre)), eclairage));
        g.fillRect(x, haut, 1, hauteurMur);

        double bord = textureU - Math.floor(textureU);
        if (bord < 0.035 || bord > 0.965) {
            g.setColor(eclairer(new Color(34, 28, 23), eclairage));
            g.drawLine(x, haut, x, haut + hauteurMur);
        }

        int[] sangles = { 32, 68 };
        for (int position : sangles) {
            int y = haut + hauteurMur * position / 100;
            g.setColor(eclairer(new Color(68, 61, 48), eclairage));
            g.drawLine(x, y, x, y + Math.max(1, hauteurMur / 45));
            if (textureU > 0.16 && textureU < 0.22
                    || textureU > 0.78 && textureU < 0.84) {
                g.setColor(eclairer(new Color(181, 151, 92), eclairage));
                g.fillRect(x, y, 1, Math.max(1, hauteurMur / 65));
            }
        }

        if (textureU > 0.70 && textureU < 0.76) {
            int poigneeY = haut + hauteurMur * 53 / 100;
            g.setColor(eclairer(new Color(205, 164, 83), eclairage));
            g.fillRect(x, poigneeY, 1, Math.max(2, hauteurMur / 35));
        }
    }

    private void dessinerJambage(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance, int eclairage) {
        dessinerMurPierre(g, x, haut, hauteurMur, textureU, cote, distance, eclairage);
        int bordInterieur = textureU < 0.5
                ? (int) (hauteurMur * 0.09)
                : (int) (hauteurMur * 0.91);
        int y = haut + bordInterieur;
        g.setColor(eclairer(new Color(38, 31, 25), eclairage));
        g.drawLine(x, y, x, Math.min(haut + hauteurMur, y + Math.max(2, hauteurMur / 3)));
    }

    private void dessinerCadreOuvert(Graphics2D g, int x, int hauteur,
            double distance, double hauteurPorte, double correctionPoisson,
            double focale, double[] zColonne, int eclairage) {
        double distanceCorrigee = Math.max(0.08, distance * correctionPoisson);
        double pixelsParUnite = Math.min(hauteur * 4.0, focale / distanceCorrigee);
        int haut = (int) (hauteur / 2.0
                - (hauteurPorte - HAUTEUR_CAMERA) * pixelsParUnite);
        int bas = (int) (hauteur / 2.0 + HAUTEUR_CAMERA * pixelsParUnite);
        int epaisseurLinteau = Math.max(1, (int) (hauteurPorte * pixelsParUnite / 8.0));
        int seuil = Math.max(1, (int) (hauteurPorte * pixelsParUnite / 35.0));

        double ombre = Math.max(0.3, 1.0 - distance / DISTANCE_MAX);
        g.setColor(eclairer(new Color(borner(94 * ombre),
                borner(77 * ombre), borner(54 * ombre)), eclairage));
        g.fillRect(x, haut, 1, epaisseurLinteau);
        enregistrerSegment(zColonne, haut, haut + epaisseurLinteau, distanceCorrigee);
        g.setColor(eclairer(new Color(37, 32, 27), eclairage));
        g.drawLine(x, haut + epaisseurLinteau, x, haut + epaisseurLinteau);
        g.setColor(eclairer(new Color(borner(101 * ombre),
                borner(82 * ombre), borner(55 * ombre)), eclairage));
        g.fillRect(x, bas - seuil, 1, seuil);
        enregistrerSegment(zColonne, bas - seuil, bas, distanceCorrigee);
    }

    private void enregistrerSegment(double[] z, int haut, int bas, double profondeur) {
        int debut = Math.max(0, haut);
        int fin = Math.min(z.length, bas);
        for (int y = debut; y < fin; y++) {
            z[y] = Math.min(z[y], profondeur);
        }
    }

    private ResultatRayon lancerRayon(World monde, Room salleDepart, double x, double y,
            double directionX, double directionY) {
        Room salleCourante = salleDepart;
        double distanceParcourue = 0;
        List<Passage> passages = new ArrayList<Passage>();
        int departX = (int) Math.floor(x);
        int departY = (int) Math.floor(y);
        if (monde.getTuile(departX, departY) == 'D') {
            Door porte = monde.getPorte(departX, departY);
            if (porte != null && porte.estOuverte()) {
                int axeDominant = Math.abs(directionX) >= Math.abs(directionY) ? 0 : 1;
                double positionOuverture = porte.getAxePassage() == 0
                        ? fraction(y) : fraction(x);
                double directionNormale = porte.getAxePassage() == 0 ? directionX : directionY;
                if (axeDominant == porte.getAxePassage()
                        && positionOuverture >= LARGEUR_PORTE
                        && positionOuverture <= 1.0 - LARGEUR_PORTE
                        && directionNormale != 0) {
                    double bord = porte.getAxePassage() == 0
                            ? (directionNormale > 0 ? departX + 1.0 - x : x - departX)
                            : (directionNormale > 0 ? departY + 1.0 - y : y - departY);
                    double distancePorte = bord / Math.abs(directionNormale);
                    passages.add(new Passage(distancePorte, porte.getHauteurOuverture(),
                            x + directionX * distancePorte, y + directionY * distancePorte));
                }
            }
        }

        while (distanceParcourue < DISTANCE_MAX) {
            int caseX = (int) Math.floor(x);
            int caseY = (int) Math.floor(y);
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
                char tuile = monde.getTuile(caseX, caseY);
                salleCourante = monde.getSallePourTuile(caseX, caseY, salleCourante);
                if (tuile == '#') {
                    return ResultatRayon.mur(distanceImpact, cote, textureU,
                            salleCourante.getHauteurPlafond(), impactX, impactY, passages);
                }
                if (tuile == 'D') {
                    Door porte = monde.getPorte(caseX, caseY);
                    if (porte == null) {
                        return ResultatRayon.mur(distanceImpact, cote, textureU,
                                salleCourante.getHauteurPlafond(), impactX, impactY, passages);
                    }
                    if (!porte.estOuverte()) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, false,
                                porte.getHauteurOuverture(), impactX, impactY, passages);
                    }
                    if (porte.getAxePassage() != cote
                            || textureU < LARGEUR_PORTE || textureU > 1.0 - LARGEUR_PORTE) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, true,
                                porte.getHauteurOuverture(), impactX, impactY, passages);
                    }
                    passages.add(new Passage(distanceImpact, porte.getHauteurOuverture(),
                            impactX, impactY));
                }
            }
        }
        return ResultatRayon.vide(passages);
    }

    private double fraction(double valeur) {
        return valeur - Math.floor(valeur);
    }

    private void dessinerMiniCarte(Graphics2D g, Joueur joueur, int facteurAffichage) {
        World monde = joueur.getMonde();
        int dimensionMonde = Math.max(1,
                Math.max(monde.getLargeurMonde(), monde.getHauteurMonde()));
        int taille = Math.max(1, Math.min(7, 120 / (facteurAffichage * dimensionMonde)));
        int marge = Math.max(4, 8 / facteurAffichage);
        int demiMarqueur = Math.max(2, (7 + facteurAffichage - 1) / (2 * facteurAffichage));
        int longueurDirection = Math.max(4, 10 / facteurAffichage);
        int origineX = monde.getOrigineX();
        int origineY = monde.getOrigineY();
        g.setColor(new Color(24, 22, 21, 190));
        g.fillRect(marge - 4, marge - 4,
                monde.getLargeurMonde() * taille + 8,
                monde.getHauteurMonde() * taille + 8);
        for (int y = 0; y < monde.getHauteurMonde(); y++) {
            for (int x = 0; x < monde.getLargeurMonde(); x++) {
                int mondeX = origineX + x;
                int mondeY = origineY + y;
                char tuile = monde.getTuile(mondeX, mondeY);
                if (tuile == '#') {
                    g.setColor(new Color(57, 57, 55));
                } else if (tuile == 'D') {
                    Door porte = monde.getPorte(mondeX, mondeY);
                    g.setColor(porte != null && porte.estOuverte()
                            ? new Color(114, 147, 108) : new Color(130, 77, 41));
                } else {
                    g.setColor(new Color(132, 116, 95, 190));
                }
                g.fillRect(marge + x * taille, marge + y * taille, taille, taille);
            }
        }
        int joueurX = marge + (int) ((joueur.getX() - origineX) * taille);
        int joueurY = marge + (int) ((joueur.getY() - origineY) * taille);
        g.setColor(new Color(206, 169, 96));
        g.fillOval(joueurX - demiMarqueur, joueurY - demiMarqueur,
                demiMarqueur * 2 + 1, demiMarqueur * 2 + 1);
        g.drawLine(joueurX, joueurY,
                joueurX + (int) (Math.cos(joueur.getAngle()) * longueurDirection),
                joueurY + (int) (Math.sin(joueur.getAngle()) * longueurDirection));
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

    private Color assombrir(Color couleur, double facteur) {
        return new Color((int) (couleur.getRed() * facteur),
                (int) (couleur.getGreen() * facteur),
                (int) (couleur.getBlue() * facteur));
    }

    private int borner(double valeur) {
        return (int) Math.max(0, Math.min(255, valeur));
    }

    private static final class Passage {
        private final double distance;
        private final double hauteur;
        private final double x;
        private final double y;

        private Passage(double distance, double hauteur, double x, double y) {
            this.distance = distance;
            this.hauteur = hauteur;
            this.x = x;
            this.y = y;
        }
    }

    private static final class ObjetVisible {
        private final Objet3D objet;
        private final double profondeur;
        private final int gauche;
        private final int droite;
        private final int haut;
        private final int bas;

        private ObjetVisible(Objet3D objet, double profondeur,
                int gauche, int droite, int haut, int bas) {
            this.objet = objet;
            this.profondeur = profondeur;
            this.gauche = gauche;
            this.droite = droite;
            this.haut = haut;
            this.bas = bas;
        }
    }

    private static final class ResultatRayon {
        private final double distance;
        private final int cote;
        private final double textureU;
        private final double hauteurPlafond;
        private final boolean touche;
        private final boolean porteFermee;
        private final boolean jambage;
        private final double x;
        private final double y;
        private final List<Passage> passages;

        private ResultatRayon(double distance, int cote, double textureU, double hauteurPlafond,
                boolean touche, boolean porteFermee, boolean jambage,
                double x, double y, List<Passage> passages) {
            this.distance = distance;
            this.cote = cote;
            this.textureU = textureU;
            this.hauteurPlafond = hauteurPlafond;
            this.touche = touche;
            this.porteFermee = porteFermee;
            this.jambage = jambage;
            this.x = x;
            this.y = y;
            this.passages = passages;
        }

        private static ResultatRayon mur(double distance, int cote, double textureU,
                double hauteurPlafond, double x, double y, List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, hauteurPlafond,
                    true, false, false, x, y, passages);
        }

        private static ResultatRayon porte(double distance, int cote, double textureU,
                boolean ouverte, double hauteurPlafond, double x, double y,
                List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, hauteurPlafond,
                    true, !ouverte, ouverte, x, y, passages);
        }

        private static ResultatRayon vide(List<Passage> passages) {
            return new ResultatRayon(DISTANCE_MAX, 0, 0, 1.0,
                    false, false, false, 0, 0, passages);
        }
    }
}
