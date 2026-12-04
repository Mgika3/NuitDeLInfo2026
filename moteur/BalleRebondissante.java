package moteur;

public final class BalleRebondissante extends Objet3D {
    private static final double VITESSE = 2.4;
    private double vitesseX = VITESSE;
    private double vitesseY = VITESSE * 0.63;
    private Room salle;

    public BalleRebondissante(double x, double y) {
        super(x, y, 0.38, 0.38, SpriteProcedural.creerBalle());
    }

    private BalleRebondissante(double x, double y, double vitesseX, double vitesseY,
            Room salle) {
        this(x, y);
        this.vitesseX = vitesseX;
        this.vitesseY = vitesseY;
        this.salle = salle;
    }

    void actualiserDans(World monde, Joueur joueur, double deltaSecondes) {
        actualiser(deltaSecondes);
        if (salle == null) {
            salle = monde.getSalleA(getX(), getY(), null);
        }
        boolean toucheMur = false;
        double prochainX = getX() + vitesseX * deltaSecondes;
        if (bloque(monde, prochainX, getY())) {
            vitesseX = -vitesseX;
            toucheMur = true;
        } else {
            placerA(prochainX, getY());
        }
        double prochainY = getY() + vitesseY * deltaSecondes;
        if (bloque(monde, getX(), prochainY)) {
            vitesseY = -vitesseY;
            toucheMur = true;
        } else {
            placerA(getX(), prochainY);
        }
        if (toucheMur) {
            crier(monde, joueur);
        }

        double ecartX = getX() - joueur.getX();
        double ecartY = getY() - joueur.getY();
        if (Math.hypot(ecartX, ecartY) < 0.48) {
            double projection = vitesseX * ecartX + vitesseY * ecartY;
            if (projection < 0) {
                vitesseX = -vitesseX;
                vitesseY = -vitesseY;
                crier(monde, joueur);
                joueur.afficherMessage("Aie ! Une balle t'a percute.", 0.9);
            }
        }
    }

    BalleRebondissante creerCopie(World monde, Joueur joueur) {
        double vitesse = Math.hypot(vitesseX, vitesseY);
        double directionX = vitesseX / vitesse;
        double directionY = vitesseY / vitesse;
        double[][] decalages = {
                { directionX * 0.65, directionY * 0.65 },
                { -directionY * 0.65, directionX * 0.65 },
                { directionY * 0.65, -directionX * 0.65 },
                { -directionX * 0.65, -directionY * 0.65 }
        };
        for (double[] decalage : decalages) {
            double x = getX() + decalage[0];
            double y = getY() + decalage[1];
            if (monde.getTuile((int) Math.floor(x), (int) Math.floor(y)) == '.'
                    && monde.getSalleA(x, y, salle) == salle
                    && Math.hypot(x - joueur.getX(), y - joueur.getY()) >= 0.65) {
                return new BalleRebondissante(x, y, -vitesseY, vitesseX, salle);
            }
        }
        return null;
    }

    private boolean bloque(World monde, double x, double y) {
        int caseX = (int) Math.floor(x);
        int caseY = (int) Math.floor(y);
        if (monde.getTuile(caseX, caseY) != '.') {
            return true;
        }
        return monde.getSalleA(x, y, salle) != salle;
    }

    private void crier(World monde, Joueur joueur) {
        AudioJeu.jouerImpactMp3();
        monde.dupliquerBalle(this, joueur);
        joueur.afficherMessage("Aie ! La balle a rebondi.", 0.7);
    }
}
