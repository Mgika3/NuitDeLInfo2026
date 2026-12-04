package moteur;

import java.awt.Color;
import java.awt.image.BufferedImage;

public class Objet3D {
    private final double largeur;
    private final double hauteur;
    private final double elevation;
    private final BufferedImage[][] animations;
    private final double imagesParSeconde;
    private double intensiteLumineuse;
    private double porteeLumineuse;
    private Color couleurLumiere;
    private double x;
    private double y;
    private double tempsAnimation;
    private int animationActuelle;
    private int imageActuelle;

    public Objet3D(double x, double y, double largeur, double hauteur, BufferedImage image) {
        this(x, y, largeur, hauteur, 0, image, 0, 0, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage image, double intensiteLumineuse) {
        this(x, y, largeur, hauteur, 0, image, intensiteLumineuse, 6.0, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage image, double intensiteLumineuse, double porteeLumineuse) {
        this(x, y, largeur, hauteur, 0, image, intensiteLumineuse,
                porteeLumineuse, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage image, double intensiteLumineuse,
            double porteeLumineuse, Color couleurLumiere) {
        this(x, y, largeur, hauteur, 0, image, intensiteLumineuse,
                porteeLumineuse, couleurLumiere);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            double elevation, BufferedImage image) {
        this(x, y, largeur, hauteur, elevation, image, 0, 0, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            double elevation, BufferedImage image, double intensiteLumineuse,
            double porteeLumineuse, Color couleurLumiere) {
        this(x, y, largeur, hauteur, elevation,
                new BufferedImage[][] { { image } }, 0, intensiteLumineuse,
                porteeLumineuse, couleurLumiere);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage[] images, double imagesParSeconde) {
        this(x, y, largeur, hauteur, 0, new BufferedImage[][] { images },
                imagesParSeconde, 0, 0, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage[] images, double imagesParSeconde,
            double intensiteLumineuse, double porteeLumineuse) {
        this(x, y, largeur, hauteur, 0, new BufferedImage[][] { images },
                imagesParSeconde, intensiteLumineuse, porteeLumineuse, Color.WHITE);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            BufferedImage[] images, double imagesParSeconde,
            double intensiteLumineuse, double porteeLumineuse, Color couleurLumiere) {
        this(x, y, largeur, hauteur, 0, new BufferedImage[][] { images },
                imagesParSeconde, intensiteLumineuse, porteeLumineuse, couleurLumiere);
    }

    public Objet3D(double x, double y, double largeur, double hauteur,
            double elevation, BufferedImage[] images, double imagesParSeconde) {
        this(x, y, largeur, hauteur, elevation,
                new BufferedImage[][] { images }, imagesParSeconde, 0, 0, Color.WHITE);
    }

    protected Objet3D(double x, double y, double largeur, double hauteur, double elevation,
            BufferedImage[][] animations, double imagesParSeconde) {
        this(x, y, largeur, hauteur, elevation, animations, imagesParSeconde,
                0, 0, Color.WHITE);
    }

    protected Objet3D(double x, double y, double largeur, double hauteur, double elevation,
            BufferedImage[][] animations, double imagesParSeconde,
            double intensiteLumineuse, double porteeLumineuse, Color couleurLumiere) {
        if (largeur <= 0 || hauteur <= 0 || animations == null || animations.length == 0
                || !Double.isFinite(x) || !Double.isFinite(y)
                || !Double.isFinite(largeur) || !Double.isFinite(hauteur)
                || !Double.isFinite(elevation) || imagesParSeconde < 0
                || !Double.isFinite(imagesParSeconde)
                || !Double.isFinite(intensiteLumineuse) || intensiteLumineuse < 0
                || intensiteLumineuse > 1 || !Double.isFinite(porteeLumineuse)
                || porteeLumineuse < 0
                || (intensiteLumineuse > 0 && (porteeLumineuse == 0
                        || couleurLumiere == null))) {
            throw new IllegalArgumentException("Dimensions, position ou animation invalides.");
        }
        for (BufferedImage[] animation : animations) {
            if (animation == null || animation.length == 0) {
                throw new IllegalArgumentException("Une animation doit contenir au moins une image.");
            }
            for (BufferedImage frame : animation) {
                if (frame == null) {
                    throw new IllegalArgumentException("Une image d'animation ne peut pas etre nulle.");
                }
            }
        }
        this.x = x;
        this.y = y;
        this.largeur = largeur;
        this.hauteur = hauteur;
        this.elevation = elevation;
        this.animations = animations;
        this.imagesParSeconde = imagesParSeconde;
        this.intensiteLumineuse = intensiteLumineuse;
        this.porteeLumineuse = porteeLumineuse;
        this.couleurLumiere = couleurLumiere == null ? Color.WHITE : couleurLumiere;
    }

    public static Objet3D torche(double x, double y) {
        return torche(x, y, 0.8, 5.0);
    }

    public static Objet3D torche(double x, double y, double intensiteLumineuse) {
        return torche(x, y, intensiteLumineuse, 5.0);
    }

    public static Objet3D torche(double x, double y, double intensiteLumineuse,
            double porteeLumineuse) {
        return new Objet3D(x, y, 0.32, 0.78,
                SpriteProcedural.creerTorche(), 9.0, intensiteLumineuse, porteeLumineuse,
                new Color(255, 190, 118));
    }

    public static Objet3D caisse(double x, double y) {
        return new Objet3D(x, y, 0.64, 0.62,
                SpriteProcedural.creerCaisse());
    }

    public static Objet3D television(double x, double y) {
        return new Objet3D(x, y, 0.92, 0.8, SpriteProcedural.creerTelevision(),
                0.32, 4.0, new Color(101, 183, 255));
    }

    public static Objet3D ordinateurPortable(double x, double y) {
        return new Objet3D(x, y, 0.76, 0.66,
                SpriteProcedural.creerOrdinateurPortable(),
                0.2, 3.0, new Color(103, 191, 255));
    }

    public static Objet3D smartphone(double x, double y) {
        return new Objet3D(x, y, 0.34, 0.56, SpriteProcedural.creerSmartphone(),
                0.12, 1.8, new Color(112, 199, 255));
    }

    public static Objet3D consoleJeu(double x, double y) {
        return new Objet3D(x, y, 0.72, 0.5,
                SpriteProcedural.creerConsoleJeu());
    }

    public static Objet3D enceinte(double x, double y) {
        return new Objet3D(x, y, 0.4, 0.78,
                SpriteProcedural.creerEnceinte());
    }

    public static Objet3D sapinNoel(double x, double y) {
        return new Objet3D(x, y, 0.72, 1.0, SpriteProcedural.creerSapinNoel(),
                0.22, 3.2, new Color(255, 104, 35));
    }

    public static Objet3D cadeauNoel(double x, double y, Color couleurRuban) {
        return new Objet3D(x, y, 0.56, 0.5,
                SpriteProcedural.creerCadeauNoel(couleurRuban));
    }

    public static Objet3D bonhommeNeige(double x, double y) {
        return new Objet3D(x, y, 0.62, 0.92,
                SpriteProcedural.creerBonhommeNeige());
    }

    public static Objet3D guirlandeNoel(double x, double y) {
        return new Objet3D(x, y, 1.05, 0.58, SpriteProcedural.creerGuirlandeNoel(),
                0.16, 2.8, new Color(255, 44, 190));
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getLargeur() {
        return largeur;
    }

    public double getHauteur() {
        return hauteur;
    }

    public double getElevation() {
        return elevation;
    }

    public double getIntensiteLumineuse() {
        return intensiteLumineuse;
    }

    public double getPorteeLumineuse() {
        return porteeLumineuse;
    }

    public Color getCouleurLumiere() {
        return couleurLumiere;
    }

    public BufferedImage getImage() {
        return animations[animationActuelle][imageActuelle];
    }

    public void placerA(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("La position de l'objet doit etre finie.");
        }
        this.x = x;
        this.y = y;
    }

    public void definirLumiere(double intensiteLumineuse, double porteeLumineuse) {
        definirLumiere(intensiteLumineuse, porteeLumineuse, couleurLumiere);
    }

    public void definirLumiere(double intensiteLumineuse, double porteeLumineuse,
            Color couleurLumiere) {
        if (!Double.isFinite(intensiteLumineuse) || intensiteLumineuse < 0
                || intensiteLumineuse > 1 || !Double.isFinite(porteeLumineuse)
                || porteeLumineuse < 0
                || (intensiteLumineuse > 0
                        && (porteeLumineuse == 0 || couleurLumiere == null))) {
            throw new IllegalArgumentException("Les parametres de lumiere sont invalides.");
        }
        this.intensiteLumineuse = intensiteLumineuse;
        this.porteeLumineuse = porteeLumineuse;
        this.couleurLumiere = couleurLumiere == null ? Color.WHITE : couleurLumiere;
    }

    public void actualiser(double deltaSecondes) {
        if (deltaSecondes <= 0 || imagesParSeconde <= 0) {
            return;
        }
        BufferedImage[] images = animations[animationActuelle];
        if (images.length < 2) {
            return;
        }
        tempsAnimation += deltaSecondes;
        double dureeImage = 1.0 / imagesParSeconde;
        while (tempsAnimation >= dureeImage) {
            tempsAnimation -= dureeImage;
            imageActuelle = (imageActuelle + 1) % images.length;
        }
    }

    protected void definirAnimation(int animation) {
        if (animation < 0 || animation >= animations.length) {
            throw new IllegalArgumentException("Animation inconnue.");
        }
        if (animationActuelle != animation) {
            animationActuelle = animation;
            imageActuelle = 0;
            tempsAnimation = 0;
        }
    }
}
