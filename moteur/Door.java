package moteur;

public final class Door {
    private final Extremite premiere;
    private final Extremite seconde;
    private boolean ouverte = true;
    private boolean verrouillee;
    private boolean destructible;
    private boolean detruite;
    private Room origineAutorisee;
    private Room destinationAutorisee;
    private boolean bidirectionnelle;
    private int directionAutorisee;
    private double centreOuverture = 0.5;
    private double demiOuverture = 0.36;

    Door(Room salleA, int xA, int yA, Room salleB, int xB, int yB) {
        premiere = new Extremite(salleA, xA, yA);
        seconde = new Extremite(salleB, xB, yB);
    }

    public boolean estOuverte() {
        return ouverte && !verrouillee;
    }

    public void basculer() {
        if (verrouillee) {
            return;
        }
        ouverte = !ouverte;
    }

    void verrouiller() {
        verrouillee = true;
        ouverte = false;
    }

    void deverrouiller() {
        verrouillee = false;
    }

    void rendreDestructible() {
        destructible = true;
        verrouiller();
    }

    boolean casser() {
        if (!destructible || detruite) {
            return false;
        }
        detruite = true;
        verrouillee = false;
        ouverte = true;
        return true;
    }

    boolean estDetruite() {
        return detruite;
    }

    boolean estVerrouillee() {
        return verrouillee;
    }

    void configurerSens(Room origine, Room destination, boolean bidirectionnelle, int direction) {
        if (origine == null || destination == null || origine == destination) {
            throw new IllegalArgumentException("Sens de porte invalide.");
        }
        this.origineAutorisee = origine;
        this.destinationAutorisee = destination;
        this.bidirectionnelle = bidirectionnelle;
        this.directionAutorisee = direction;
    }

    boolean permetDepuis(Room salle) {
        return origineAutorisee == null || bidirectionnelle || salle == origineAutorisee;
    }

    boolean permetMouvement(int axe, double deplacement) {
        if (origineAutorisee == null || bidirectionnelle) return true;
        return axe == premiere.axePassage && deplacement * directionAutorisee > 0;
    }

    boolean estPassageFixe() { return origineAutorisee != null; }

    boolean relieTheme(Room.Theme theme) {
        return premiere.salle.getTheme() == theme || seconde.salle.getTheme() == theme;
    }

    double getCentreOuverture() {
        return centreOuverture;
    }

    double getBordOuvertureInferieur() {
        return centreOuverture - demiOuverture;
    }

    double getBordOuvertureSuperieur() {
        return centreOuverture + demiOuverture;
    }

    void deplacerOuverture(double decalage) {
        centreOuverture = Math.max(demiOuverture,
                Math.min(1.0 - demiOuverture, centreOuverture + decalage));
    }

    void configurerPorteMobile() {
        demiOuverture = 0.22;
    }

    void faireFuirOuverture() {
        deplacerOuverture(-0.055);
    }

    double getHauteurOuverture() {
        return Math.min(premiere.salle.getHauteurPlafond(), seconde.salle.getHauteurPlafond());
    }

    int getAxePassage() {
        return premiere.axePassage;
    }

    static final class Extremite {
        final Room salle;
        final int axePassage;

        Extremite(Room salle, int x, int y) {
            this.salle = salle;
            axePassage = salle.getAxePorte(x, y);
        }
    }
}
