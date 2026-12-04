package moteur;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

public final class Room {
    public enum StyleMur {
        PIERRE,
        PANNEAUX_MODERNES
    }

    public enum Theme {
        STANDARD,
        ANNEES_2010,
        LIGNOTANTS,
        MURS_MOUVANTS,
        DANS_LE_NOIR,
        NOEL,
        INVERSE,
        TOURS_ET_DETOURS,
        CASES_MUSICALES,
        BALLES_REBONDISSANTES,
        SEISME,
        VISION_UNIQUE,
        DEPLACEMENTS_RESTREINTS,
        MATRICE,
        PATINAGE_ARTISTIQUE,
        TELEPORTATION,
        RENDEZ_VOUS_EN_PRISON,
        CONFUSION,
        RALENTISSEMENT,
        CHEMIN_UNIQUE,
        PORTE_FUYANTE,
        PORTE_MOUVANTE
    }

    private static final Color COULEUR_MUR_DEFAUT = new Color(96, 101, 103);
    private String nom;
    private final char[][] tuiles;
    private final double hauteurPlafond;
    private Color couleurMur;
    private final StyleMur styleMur;
    private final Theme theme;
    private Color couleurPlafond;
    private Color couleurSol;
    private final Map<Integer, Door> portes = new HashMap<Integer, Door>();
    private boolean speciale;
    private boolean fin;

    public Room(String nom, String... plan) {
        this(nom, 1.0, COULEUR_MUR_DEFAUT,
                new Color(72, 77, 80), new Color(55, 48, 42), plan);
    }

    public Room(String nom, double hauteurPlafond, String... plan) {
        this(nom, hauteurPlafond, COULEUR_MUR_DEFAUT,
                new Color(72, 77, 80), new Color(55, 48, 42), plan);
    }

    public Room(String nom, double hauteurPlafond, Color couleurPlafond, Color couleurSol,
            String... plan) {
        this(nom, hauteurPlafond, COULEUR_MUR_DEFAUT,
                couleurPlafond, couleurSol, plan);
    }

    public Room(String nom, double hauteurPlafond, Color couleurMur,
            Color couleurPlafond, Color couleurSol, String... plan) {
        this(nom, hauteurPlafond, couleurMur, couleurPlafond, couleurSol,
                StyleMur.PIERRE, plan);
    }

    public Room(String nom, double hauteurPlafond, Color couleurMur,
            Color couleurPlafond, Color couleurSol, StyleMur styleMur, String... plan) {
        this(nom, hauteurPlafond, couleurMur, couleurPlafond, couleurSol,
                styleMur, Theme.STANDARD, plan);
    }

    public Room(String nom, double hauteurPlafond, Color couleurMur,
            Color couleurPlafond, Color couleurSol, StyleMur styleMur, Theme theme,
            String... plan) {
        if (nom == null || plan == null || plan.length == 0
                || plan[0] == null || plan[0].length() == 0) {
            throw new IllegalArgumentException("Une salle doit avoir un plan non vide.");
        }
        if (hauteurPlafond <= 0.55 || Double.isNaN(hauteurPlafond)
                || Double.isInfinite(hauteurPlafond) || couleurMur == null
                || couleurPlafond == null || couleurSol == null
                || styleMur == null || theme == null) {
            throw new IllegalArgumentException("Hauteur ou couleurs de salle invalides.");
        }
        this.nom = nom;
        this.hauteurPlafond = hauteurPlafond;
        this.couleurMur = couleurMur;
        this.styleMur = styleMur;
        this.theme = theme;
        this.couleurPlafond = couleurPlafond;
        this.couleurSol = couleurSol;
        int largeur = plan[0].length();
        tuiles = new char[plan.length][largeur];
        for (int y = 0; y < plan.length; y++) {
            if (plan[y] == null || plan[y].length() != largeur) {
                throw new IllegalArgumentException("Toutes les lignes d'une salle doivent avoir la meme largeur.");
            }
            for (int x = 0; x < largeur; x++) {
                char tuile = plan[y].charAt(x);
                if (tuile != '#' && tuile != '.' && tuile != 'D') {
                    throw new IllegalArgumentException("Tuile inconnue dans la salle : " + tuile);
                }
                tuiles[y][x] = tuile;
            }
        }
    }

    public String getNom() {
        return nom;
    }

    boolean estSpeciale() { return speciale; }
    boolean estFin() { return fin; }

    void marquerSpeciale(boolean fin) {
        this.speciale = true;
        this.fin = fin;
        this.couleurMur = new Color(225, 112, 35);
        this.couleurPlafond = new Color(112, 55, 24);
        this.couleurSol = new Color(76, 43, 24);
        if (fin) this.nom = "BOUM — STOP";
        else this.nom = "★ " + this.nom;
    }

    public double getHauteurPlafond() {
        return hauteurPlafond;
    }

    public Color getCouleurMur() {
        return couleurMur;
    }

    public StyleMur getStyleMur() {
        return styleMur;
    }

    public Theme getTheme() {
        return theme;
    }

    public Color getCouleurPlafond() {
        return couleurPlafond;
    }

    public Color getCouleurSol() {
        return couleurSol;
    }

    public int getLargeur() {
        return tuiles[0].length;
    }

    public int getHauteur() {
        return tuiles.length;
    }

    char getTuile(int x, int y) {
        if (x < 0 || y < 0 || x >= getLargeur() || y >= getHauteur()) {
            return '#';
        }
        return tuiles[y][x];
    }

    void definirTuileInterieure(int x, int y, char tuile) {
        if (x <= 0 || y <= 0 || x >= getLargeur() - 1 || y >= getHauteur() - 1
                || (tuile != '#' && tuile != '.') || tuiles[y][x] == 'D') {
            throw new IllegalArgumentException("La case a deplacer n'est pas un mur interieur.");
        }
        tuiles[y][x] = tuile;
    }

    Door getPorte(int x, int y) {
        return portes.get(cle(x, y));
    }

    int getAxePorte(int x, int y) {
        int mursLateraux = (getTuile(x - 1, y) == '#' ? 1 : 0)
                + (getTuile(x + 1, y) == '#' ? 1 : 0);
        int mursVerticaux = (getTuile(x, y - 1) == '#' ? 1 : 0)
                + (getTuile(x, y + 1) == '#' ? 1 : 0);
        int passagesLateraux = (getTuile(x - 1, y) == '#' ? 0 : 1)
                + (getTuile(x + 1, y) == '#' ? 0 : 1);
        int passagesVerticaux = (getTuile(x, y - 1) == '#' ? 0 : 1)
                + (getTuile(x, y + 1) == '#' ? 0 : 1);
        if (passagesLateraux != passagesVerticaux) {
            return passagesLateraux > passagesVerticaux ? 0 : 1;
        }
        return mursLateraux >= mursVerticaux ? 1 : 0;
    }

    void ajouterPorte(int x, int y, Door porte) {
        if (getTuile(x, y) != 'D' || portes.containsKey(cle(x, y))) {
            throw new IllegalArgumentException("L'emplacement doit contenir une porte non connectee.");
        }
        portes.put(cle(x, y), porte);
    }

    private int cle(int x, int y) {
        return y * getLargeur() + x;
    }
}
