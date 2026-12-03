package moteur;

import java.awt.Color;
import java.awt.image.BufferedImage;

public final class Personnage extends Objet3D {
    private final String nom;
    private final double positionPatrouille;
    private final double rayonPatrouille;
    private double directionPatrouille = 1;

    public Personnage(String nom, double x, double y, Color couleurTunique) {
        this(nom, x, y, couleurTunique, 0);
    }

    public Personnage(String nom, double x, double y, Color couleurTunique,
            double rayonPatrouille) {
        this(nom, x, y, couleurTunique, rayonPatrouille, 0, 0, Color.WHITE);
    }

    public Personnage(String nom, double x, double y, Color couleurTunique,
            double rayonPatrouille, double intensiteLumineuse, double porteeLumineuse) {
        this(nom, x, y, couleurTunique, rayonPatrouille,
                intensiteLumineuse, porteeLumineuse, Color.WHITE);
    }

    public Personnage(String nom, double x, double y, Color couleurTunique,
            double rayonPatrouille, double intensiteLumineuse,
            double porteeLumineuse, Color couleurLumiere) {
        super(x, y, 0.52, 0.84, 0,
                creerSprites(couleurTunique), 7.0, intensiteLumineuse,
                porteeLumineuse, couleurLumiere);
        if (nom == null || rayonPatrouille < 0
                || !Double.isFinite(rayonPatrouille)) {
            throw new IllegalArgumentException("Personnage invalide.");
        }
        this.nom = nom;
        this.positionPatrouille = x;
        this.rayonPatrouille = rayonPatrouille;
    }

    private static BufferedImage[][] creerSprites(Color couleurTunique) {
        if (couleurTunique == null) {
            throw new IllegalArgumentException("La couleur du personnage ne peut pas etre nulle.");
        }
        return SpriteProcedural.creerPersonnage(couleurTunique);
    }

    public String getNom() {
        return nom;
    }

    @Override
    public void actualiser(double deltaSecondes) {
        if (rayonPatrouille > 0) {
            double prochainePosition = getX() + directionPatrouille * 0.38 * deltaSecondes;
            double limiteGauche = positionPatrouille - rayonPatrouille;
            double limiteDroite = positionPatrouille + rayonPatrouille;
            if (prochainePosition < limiteGauche || prochainePosition > limiteDroite) {
                directionPatrouille *= -1;
            }
            prochainePosition = Math.max(limiteGauche, Math.min(limiteDroite, prochainePosition));
            placerA(prochainePosition, getY());
            definirAnimation(1);
        } else {
            definirAnimation(0);
        }
        super.actualiser(deltaSecondes);
    }
}
