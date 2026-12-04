package moteur;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class CalculMoteur {
    private static final double CHAMP_VISION = Math.toRadians(66);
    private static final double DISTANCE_MAX = 24.0;
    private static final double HAUTEUR_CAMERA = 0.45;
    private static final Color[] COULEURS_CLIGNOTANTES = {
            new Color(255, 0, 170), new Color(0, 238, 255),
            new Color(255, 236, 0), new Color(103, 0, 255),
            new Color(36, 255, 0), new Color(255, 56, 0)
    };
    private static final BufferedImage ARME_JOUEUR = SpriteProcedural.creerPistolet();
    private static final BufferedImage TEXTURE_MATRICE = creerTextureMatrice();
    private CarteLumiere carteLumiere;
    private BufferedImage tamponScene;
    private Graphics2D graphicsTamponScene;
    private BufferedImage tamponFond;
    private double[][] profondeurPixels;
    private int largeurProfondeur;
    private int hauteurProfondeur;
    private final List<EclatVert> eclatsVerts = new ArrayList<EclatVert>();
    private double reculArme;
    private double tempsFlash;
    private double tempsAnimation;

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
            carteLumiere = new CarteLumiere(monde, joueur.getSourceTorche());
        } else {
            carteLumiere.actualiser(joueur.getSourceTorche());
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
        dessinerEclatsVerts(g, largeur, hauteur, joueur, focale);

        dessinerMiniCarte(g, joueur, facteurAffichage);
        dessinerTorcheMain(g, largeur, hauteur, joueur, facteurAffichage);
        dessinerArme(g, largeur, hauteur, facteurAffichage);
        dessinerInterface(g, largeur, hauteur, joueur);
    }

    public void actualiser(double deltaSecondes) {
        if (deltaSecondes <= 0 || !Double.isFinite(deltaSecondes)) {
            return;
        }
        tempsAnimation = (tempsAnimation + deltaSecondes) % 10000.0;
        reculArme = Math.max(0, reculArme - deltaSecondes * 9.0);
        tempsFlash = Math.max(0, tempsFlash - deltaSecondes);
        Iterator<EclatVert> eclat = eclatsVerts.iterator();
        while (eclat.hasNext()) {
            EclatVert courant = eclat.next();
            courant.actualiser(deltaSecondes);
            if (courant.estTermine()) {
                eclat.remove();
            }
        }
    }

    public boolean tirer(Joueur joueur) {
        if (joueur == null) {
            throw new IllegalArgumentException("Le joueur ne peut pas etre nul.");
        }
        reculArme = 1.0;
        tempsFlash = 0.09;
        double directionX = Math.cos(joueur.getAngle());
        double directionY = Math.sin(joueur.getAngle());
        ResultatRayon obstacle = lancerRayon(joueur.getMonde(), joueur.getSalle(),
                joueur.getX(), joueur.getY(), directionX, directionY);
        double distanceObstacle = obstacle.touche ? obstacle.distance : DISTANCE_MAX;
        Personnage cible = null;
        double distanceCible = Double.POSITIVE_INFINITY;
        for (Objet3D objet : joueur.getMonde().getObjets()) {
            if (!(objet instanceof Personnage)) {
                continue;
            }
            double deltaX = objet.getX() - joueur.getX();
            double deltaY = objet.getY() - joueur.getY();
            double profondeur = deltaX * directionX + deltaY * directionY;
            double ecart = Math.abs(-deltaX * directionY + deltaY * directionX);
            double rayon = Math.max(0.18, objet.getLargeur() * 0.5);
            if (profondeur > 0.05 && profondeur < distanceObstacle
                    && profondeur < distanceCible && ecart <= rayon) {
                cible = (Personnage) objet;
                distanceCible = profondeur;
            }
        }
        if (cible == null) {
            return false;
        }
        eclatsVerts.add(new EclatVert(cible.getX(), cible.getY()));
        joueur.getMonde().retirerObjet(cible);
        return true;
    }

    private void dessinerEclatsVerts(Graphics2D g, int largeur, int hauteur,
            Joueur joueur, double focale) {
        if (eclatsVerts.isEmpty()) {
            return;
        }
        double cos = Math.cos(joueur.getAngle());
        double sin = Math.sin(joueur.getAngle());
        Composite compositeInitial = g.getComposite();
        Object hints = g.getRenderingHints();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        try {
            for (EclatVert eclat : eclatsVerts) {
                for (ParticuleVerte particule : eclat.particules) {
                    if (particule.estTerminee()) {
                        continue;
                    }
                    double deltaX = particule.x - joueur.getX();
                    double deltaY = particule.y - joueur.getY();
                    double profondeur = deltaX * cos + deltaY * sin;
                    if (profondeur <= 0.05 || profondeur > DISTANCE_MAX) {
                        continue;
                    }
                    double decalageLateral = -deltaX * sin + deltaY * cos;
                    int centreX = (int) Math.round(largeur / 2.0
                            + decalageLateral * focale / profondeur);
                    int centreY = (int) Math.round(hauteur / 2.0
                            + (HAUTEUR_CAMERA - particule.z) * focale / profondeur);
                    if (centreX < 0 || centreX >= largeur
                            || centreY < 0 || centreY >= hauteur
                            || profondeur >= profondeurPixels[centreX][centreY]) {
                        continue;
                    }

                    int taille = Math.max(2, Math.min(6,
                            (int) Math.round(particule.rayon * 2 * focale / profondeur)));
                    int halo = taille + Math.max(2, taille / 2);
                    float opacite = (float) Math.min(1.0,
                            (particule.duree - particule.age) / 0.1);
                    g.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, opacite * 0.32f));
                    g.setColor(new Color(74, 232, 45));
                    g.fillOval(centreX - halo / 2, centreY - halo / 2, halo, halo);
                    g.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, opacite));
                    g.setColor(particule.couleur);
                    g.fillOval(centreX - taille / 2, centreY - taille / 2,
                            taille, taille);
                    if (taille >= 4) {
                        g.setColor(new Color(205, 255, 164));
                        g.fillOval(centreX - taille / 4, centreY - taille / 4,
                                Math.max(1, taille / 3), Math.max(1, taille / 3));
                    }
                }
            }
        } finally {
            g.setComposite(compositeInitial);
            g.setRenderingHints((RenderingHints) hints);
        }
    }

    private void dessinerTorcheMain(Graphics2D g, int largeur, int hauteur, Joueur joueur,
            int facteurAffichage) {
        if (!joueur.isTorcheAllumee()) {
            return;
        }
        int x = 20 / facteurAffichage;
        int y = hauteur - 158 / facteurAffichage;
        int largeurTorche = 72 / facteurAffichage;
        int hauteurTorche = 144 / facteurAffichage;
        g.drawImage(joueur.getImageTorche(), x, y,
                largeurTorche, hauteurTorche, null);
    }

    private void dessinerArme(Graphics2D g, int largeur, int hauteur, int facteurAffichage) {
        int largeurArme = 270 / facteurAffichage;
        int hauteurArme = 212 / facteurAffichage;
        int marge = 8 / facteurAffichage;
        int x = largeur - largeurArme - marge;
        int y = hauteur - hauteurArme + marge + (int) (reculArme * 12 / facteurAffichage);
        g.drawImage(ARME_JOUEUR, x, y, largeurArme, hauteurArme, null);
        if (tempsFlash > 0) {
            int flashX = x + largeurArme * 44 / 280;
            int flashY = y + hauteurArme * 57 / 220;
            int taille = Math.max(3, 18 / facteurAffichage);
            g.setColor(new Color(255, 166, 52, 210));
            g.fillOval(flashX - taille, flashY - taille, taille * 2, taille * 2);
            Path2D eclat = new Path2D.Double();
            eclat.moveTo(flashX, flashY);
            eclat.lineTo(flashX - taille * 2, flashY - taille);
            eclat.lineTo(flashX - taille * 3, flashY);
            eclat.lineTo(flashX - taille * 2, flashY + taille);
            eclat.closePath();
            g.setColor(new Color(255, 226, 130, 235));
            g.fill(eclat);
        }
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
                            couleurSurface(monde, salleJoueur, false,
                                    joueur.getX(), joueur.getY()),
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
                Color couleur = couleurSurface(monde, salleSurface, plafond, pointX, pointY);
                pixels[y * largeurFond + x] = eclairerRgb(couleur, eclairage);
            }
        }
        RenderingHints hints = g.getRenderingHints();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(fond, 0, 0, largeur, hauteur, null);
        g.setRenderingHints(hints);
    }

    private Color couleurSurface(World monde, Room salle, boolean plafond, double x, double y) {
        if (salle.getTheme() == Room.Theme.LIGNOTANTS) {
            return couleurClignotante(tempsAnimation + (x + y) * 0.08);
        }
        if (salle.getTheme() == Room.Theme.NOEL) {
            if (plafond) {
                return new Color(221, 0, 112);
            }
            int carre = (int) Math.floor(x) + (int) Math.floor(y);
            return Math.floorMod(carre, 2) == 0
                    ? new Color(224, 0, 52) : new Color(0, 232, 36);
        }
        if (salle.getTheme() == Room.Theme.CASES_MUSICALES && !plafond) {
            int localX = (int) Math.floor(x) - monde.getOrigineX(salle);
            int localY = (int) Math.floor(y) - monde.getOrigineY(salle);
            if (localX == 2 && localY == 4) {
                return new Color(50, 126, 238);
            }
            if (localX == 4 && localY == 2) {
                return new Color(45, 205, 221);
            }
            if (localX == 6 && localY == 4) {
                return new Color(74, 205, 115);
            }
            if (localX == 4 && localY == 6) {
                return new Color(237, 154, 63);
            }
        }
        return plafond ? salle.getCouleurPlafond() : salle.getCouleurSol();
    }

    private Color couleurClignotante(double temps) {
        double phase = (temps / 0.82) % COULEURS_CLIGNOTANTES.length;
        int index = (int) phase;
        double interpolation = phase - index;
        interpolation = interpolation * interpolation * (3 - 2 * interpolation);
        Color debut = COULEURS_CLIGNOTANTES[index];
        Color fin = COULEURS_CLIGNOTANTES[(index + 1) % COULEURS_CLIGNOTANTES.length];
        double pulsation = 0.82 + 0.18 * (0.5 + 0.5 * Math.sin(temps * Math.PI * 2 / 0.9));
        return new Color(
                (int) ((debut.getRed() * (1 - interpolation)
                        + fin.getRed() * interpolation) * pulsation),
                (int) ((debut.getGreen() * (1 - interpolation)
                        + fin.getGreen() * interpolation) * pulsation),
                (int) ((debut.getBlue() * (1 - interpolation)
                        + fin.getBlue() * interpolation) * pulsation));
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
        return porteDevant(joueur, 1.8);
    }

    public Door porteDevant(Joueur joueur, double distanceMaximale) {
        double pas = 0.04;
        World monde = joueur.getMonde();
        for (double distance = 0.2; distance <= distanceMaximale; distance += pas) {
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
        Color couleurMur = impact.couleurMur;
        if (impact.theme == Room.Theme.LIGNOTANTS) {
            couleurMur = couleurClignotante(tempsAnimation + impact.textureU * 0.6);
        }

        if (impact.porteFermee) {
            dessinerPorteFermee(g, x, haut, hauteurMur, impact.textureU,
                    distanceCorrigee, eclairage);
        } else if (impact.theme == Room.Theme.MATRICE) {
            dessinerMurMatrice(g, x, haut, hauteurMur, impact.textureU,
                    distanceCorrigee);
        } else if (impact.theme == Room.Theme.NOEL) {
            dessinerMurNoel(g, x, haut, hauteurMur, impact.textureU,
                    distanceCorrigee, eclairage);
        } else if (impact.jambage) {
            dessinerJambage(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee, eclairage,
                    couleurMur, impact.styleMur);
        } else if (impact.styleMur == Room.StyleMur.PANNEAUX_MODERNES) {
            dessinerPanneauModerne(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee, eclairage, couleurMur);
        } else {
            dessinerMurPierre(g, x, haut, hauteurMur, impact.textureU,
                    impact.cote, distanceCorrigee, eclairage, couleurMur);
        }
    }

    private void dessinerMurMatrice(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, double distance) {
        int textureX = Math.min(TEXTURE_MATRICE.getWidth() - 1,
                (int) (textureU * TEXTURE_MATRICE.getWidth()));
        double attenuation = Math.max(0.35, 1.0 - distance / (DISTANCE_MAX * 1.8));
        for (int y = Math.max(0, haut); y < haut + hauteurMur; y++) {
            int textureY = Math.floorMod((y - haut) * TEXTURE_MATRICE.getHeight()
                    / Math.max(1, hauteurMur), TEXTURE_MATRICE.getHeight());
            int pixel = TEXTURE_MATRICE.getRGB(textureX, textureY);
            int vert = (int) (((pixel >>> 8) & 0xff) * attenuation);
            g.setColor(new Color(0, vert, Math.min(110, vert / 4)));
            g.drawLine(x, y, x, y);
        }
    }

    private static BufferedImage creerTextureMatrice() {
        BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(new Color(0, 184, 45));
        graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 10));
        Random random = new Random(404L);
        for (int x = 0; x < image.getWidth(); x += 16) {
            int decalage = random.nextInt(16);
            for (int y = -16 + decalage; y < image.getHeight(); y += 14) {
                graphics.drawString(random.nextBoolean() ? "1" : "0", x, y);
            }
        }
        graphics.dispose();
        return image;
    }

    private void dessinerMurPierre(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance, int eclairage, Color couleurBase) {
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
            Color pierre = couleurPierre(ombre, variation, eclairage, couleurBase);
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

    private void dessinerPanneauModerne(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, int cote, double distance, int eclairage, Color couleurBase) {
        double ombre = Math.max(0.35, 1.0 - distance / DISTANCE_MAX);
        if (cote == 1) {
            ombre *= 0.82;
        }
        int variation = Math.floorMod((int) (textureU * 8) * 7, 13) - 6;
        Color panneau = eclairer(new Color(
                borner((couleurBase.getRed() + variation) * ombre),
                borner((couleurBase.getGreen() + variation) * ombre),
                borner((couleurBase.getBlue() + variation) * ombre)), eclairage);
        g.setColor(panneau);
        g.fillRect(x, haut, 1, hauteurMur);

        double fraction = textureU * 4 - Math.floor(textureU * 4);
        if (fraction < 0.035 || fraction > 0.965) {
            g.setColor(eclairer(new Color(38, 48, 57), eclairage));
            g.drawLine(x, haut, x, haut + hauteurMur - 1);
        }
        for (int position = 24; position <= 76; position += 52) {
            int y = haut + hauteurMur * position / 100;
            g.setColor(eclairer(new Color(41, 52, 61), eclairage));
            g.drawLine(x, y, x, y);
            if (fraction > 0.12 && fraction < 0.88) {
                g.setColor(eclairer(new Color(117, 153, 170), eclairage));
                g.drawLine(x, y + 1, x, y + 1);
            }
        }
    }

    private void dessinerMurNoel(Graphics2D g, int x, int haut, int hauteurMur,
            double textureU, double distance, int eclairage) {
        double ombre = Math.max(0.55, 1.0 - distance / (DISTANCE_MAX * 1.5));
        int panneau = (int) Math.floor(textureU * 4);
        for (int course = 0; course < 4; course++) {
            int y1 = haut + course * hauteurMur / 4;
            int y2 = haut + (course + 1) * hauteurMur / 4;
            Color couleur = Math.floorMod(panneau + course, 2) == 0
                    ? new Color(255, 13, 61) : new Color(15, 255, 35);
            g.setColor(eclairer(new Color(
                    (int) (couleur.getRed() * ombre),
                    (int) (couleur.getGreen() * ombre),
                    (int) (couleur.getBlue() * ombre)), eclairage));
            g.fillRect(x, y1, 1, Math.max(1, y2 - y1));
            if (course > 0) {
                g.setColor(eclairer(new Color(255, 231, 0), eclairage));
                g.drawLine(x, y1, x, y1);
            }
        }
        double fraction = textureU * 4 - Math.floor(textureU * 4);
        if (fraction < 0.04 || fraction > 0.96) {
            g.setColor(eclairer(new Color(255, 225, 0), eclairage));
            g.drawLine(x, haut, x, haut + hauteurMur - 1);
        }
    }

    private Color couleurPierre(double ombre, int variation, int eclairage, Color couleurBase) {
        int rouge = borner((int) ((couleurBase.getRed() + variation) * ombre));
        int vert = borner((int) ((couleurBase.getGreen() + variation) * ombre));
        int bleu = borner((int) ((couleurBase.getBlue() + variation) * ombre));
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
            double textureU, int cote, double distance, int eclairage, Color couleurMur,
            Room.StyleMur styleMur) {
        if (styleMur == Room.StyleMur.PANNEAUX_MODERNES) {
            dessinerPanneauModerne(g, x, haut, hauteurMur, textureU, cote,
                    distance, eclairage, couleurMur);
        } else {
            dessinerMurPierre(g, x, haut, hauteurMur, textureU, cote,
                    distance, eclairage, couleurMur);
        }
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
            if (porte != null && porte.estOuverte() && porte.permetDepuis(salleDepart)) {
                int axeDominant = Math.abs(directionX) >= Math.abs(directionY) ? 0 : 1;
                double positionOuverture = porte.getAxePassage() == 0
                        ? fraction(y) : fraction(x);
                double directionNormale = porte.getAxePassage() == 0 ? directionX : directionY;
                if (axeDominant == porte.getAxePassage()
                        && positionOuverture >= porte.getBordOuvertureInferieur()
                        && positionOuverture <= porte.getBordOuvertureSuperieur()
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
                    return ResultatRayon.vide(passages, salleCourante.getCouleurMur(),
                            salleCourante.getStyleMur(), salleCourante.getTheme());
                }

                double impactX = x + directionX * distanceLocale;
                double impactY = y + directionY * distanceLocale;
                double textureU = fraction(cote == 0 ? impactY : impactX);
                char tuile = monde.getTuile(caseX, caseY);
                salleCourante = monde.getSallePourTuile(caseX, caseY, salleCourante);
                if (tuile == '#') {
                    return ResultatRayon.mur(distanceImpact, cote, textureU,
                            salleCourante.getHauteurPlafond(), salleCourante.getCouleurMur(),
                            salleCourante.getStyleMur(), salleCourante.getTheme(),
                            impactX, impactY, passages);
                }
                if (tuile == 'D') {
                    Door porte = monde.getPorte(caseX, caseY);
                    if (porte == null) {
                        return ResultatRayon.mur(distanceImpact, cote, textureU,
                                salleCourante.getHauteurPlafond(), salleCourante.getCouleurMur(),
                                salleCourante.getStyleMur(), salleCourante.getTheme(),
                                impactX, impactY, passages);
                    }
                    if (!porte.estOuverte() || !porte.permetDepuis(salleCourante)
                            || porte.estPassageFixe() && !porte.permetMouvement(cote,
                                    cote == 0 ? directionX : directionY)) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, false,
                                porte.getHauteurOuverture(), salleCourante.getCouleurMur(),
                                salleCourante.getStyleMur(), salleCourante.getTheme(),
                                impactX, impactY, passages);
                    }
                    if (porte.getAxePassage() != cote
                            || textureU < porte.getBordOuvertureInferieur()
                            || textureU > porte.getBordOuvertureSuperieur()) {
                        return ResultatRayon.porte(distanceImpact, cote, textureU, true,
                                porte.getHauteurOuverture(), salleCourante.getCouleurMur(),
                                salleCourante.getStyleMur(), salleCourante.getTheme(),
                                impactX, impactY, passages);
                    }
                    passages.add(new Passage(distanceImpact, porte.getHauteurOuverture(),
                            impactX, impactY));
                }
            }
        }
        return ResultatRayon.vide(passages, salleCourante.getCouleurMur(),
                salleCourante.getStyleMur(), salleCourante.getTheme());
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
        g.drawString(joueur.getSalle().getNom() + "  |  F : torche "
                + (joueur.isTorcheAllumee() ? "ON" : "OFF")
                + "  |  clic G : tir  |  clic D : rocket  |  E : porte  |  1-4 : enigme",
                16, hauteur - 16);
        if (!joueur.getMessage().isEmpty()) {
            g.setColor(new Color(24, 23, 23, 220));
            g.fillRoundRect(largeur / 2 - 240, hauteur - 62, 480, 23, 8, 8);
            g.setColor(new Color(246, 224, 156));
            g.drawString(joueur.getMessage(), Math.max(12, largeur / 2 - 230),
                    hauteur - 46);
        }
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

    private static final class EclatVert {
        private static final double DUREE = 0.48;
        private static final int NOMBRE_PARTICULES = 20;
        private final List<ParticuleVerte> particules =
                new ArrayList<ParticuleVerte>(NOMBRE_PARTICULES);
        private double age;

        private EclatVert(double x, double y) {
            Random hasard = new Random(System.nanoTime()
                    ^ Double.doubleToLongBits(x)
                    ^ Double.doubleToLongBits(y));
            for (int i = 0; i < NOMBRE_PARTICULES; i++) {
                double angle = Math.PI * 2 * i / NOMBRE_PARTICULES
                        + (hasard.nextDouble() - 0.5) * 0.28;
                double vitesse = 0.75 + hasard.nextDouble() * 1.15;
                double decalageInitial = 0.025 + hasard.nextDouble() * 0.035;
                particules.add(new ParticuleVerte(
                        x + Math.cos(angle) * decalageInitial,
                        y + Math.sin(angle) * decalageInitial,
                        0.43 + hasard.nextDouble() * 0.04,
                        Math.cos(angle) * vitesse,
                        Math.sin(angle) * vitesse,
                        0.35 + hasard.nextDouble() * 0.85,
                        0.30 + hasard.nextDouble() * 0.17,
                        0.018 + hasard.nextDouble() * 0.022,
                        hasard.nextInt(ParticuleVerte.COULEURS.length)));
            }
        }

        private void actualiser(double deltaSecondes) {
            age += deltaSecondes;
            for (ParticuleVerte particule : particules) {
                particule.actualiser(deltaSecondes);
            }
        }

        private boolean estTermine() {
            return age >= DUREE;
        }
    }

    private static final class ParticuleVerte {
        private static final double GRAVITE = 2.6;
        private static final Color[] COULEURS = {
                new Color(72, 230, 46),
                new Color(127, 247, 66),
                new Color(47, 183, 41),
                new Color(175, 255, 96)
        };
        private double x;
        private double y;
        private double z;
        private final double vitesseX;
        private final double vitesseY;
        private double vitesseZ;
        private final double duree;
        private final double rayon;
        private final Color couleur;
        private double age;

        private ParticuleVerte(double x, double y, double z, double vitesseX,
                double vitesseY, double vitesseZ, double duree, double rayon,
                int indexCouleur) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vitesseX = vitesseX;
            this.vitesseY = vitesseY;
            this.vitesseZ = vitesseZ;
            this.duree = duree;
            this.rayon = rayon;
            this.couleur = COULEURS[indexCouleur];
        }

        private void actualiser(double deltaSecondes) {
            x += vitesseX * deltaSecondes;
            y += vitesseY * deltaSecondes;
            z += vitesseZ * deltaSecondes;
            vitesseZ -= GRAVITE * deltaSecondes;
            age += deltaSecondes;
        }

        private boolean estTerminee() {
            return age >= duree || z < 0;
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
        private final Color couleurMur;
        private final Room.StyleMur styleMur;
        private final Room.Theme theme;
        private final boolean touche;
        private final boolean porteFermee;
        private final boolean jambage;
        private final double x;
        private final double y;
        private final List<Passage> passages;

        private ResultatRayon(double distance, int cote, double textureU, double hauteurPlafond,
                Color couleurMur, Room.StyleMur styleMur, Room.Theme theme,
                boolean touche, boolean porteFermee, boolean jambage,
                double x, double y, List<Passage> passages) {
            this.distance = distance;
            this.cote = cote;
            this.textureU = textureU;
            this.hauteurPlafond = hauteurPlafond;
            this.couleurMur = couleurMur;
            this.styleMur = styleMur;
            this.theme = theme;
            this.touche = touche;
            this.porteFermee = porteFermee;
            this.jambage = jambage;
            this.x = x;
            this.y = y;
            this.passages = passages;
        }

        private static ResultatRayon mur(double distance, int cote, double textureU,
                double hauteurPlafond, Color couleurMur, Room.StyleMur styleMur,
                Room.Theme theme, double x, double y, List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, hauteurPlafond,
                    couleurMur, styleMur, theme, true, false, false, x, y, passages);
        }

        private static ResultatRayon porte(double distance, int cote, double textureU,
                boolean ouverte, double hauteurPlafond, Color couleurMur,
                Room.StyleMur styleMur, Room.Theme theme, double x, double y,
                List<Passage> passages) {
            return new ResultatRayon(distance, cote, textureU, hauteurPlafond,
                    couleurMur, styleMur, theme, true, !ouverte, ouverte, x, y, passages);
        }

        private static ResultatRayon vide(List<Passage> passages, Color couleurMur,
                Room.StyleMur styleMur, Room.Theme theme) {
            return new ResultatRayon(DISTANCE_MAX, 0, 0, 1.0,
                    couleurMur, styleMur, theme, false, false, false, 0, 0, passages);
        }
    }
}
