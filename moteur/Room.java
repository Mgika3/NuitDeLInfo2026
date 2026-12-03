package moteur;

import java.util.HashMap;
import java.util.Map;

public final class Room {
    private final String nom;
    private final char[][] tuiles;
    private final Map<Integer, Door> portes = new HashMap<Integer, Door>();

    public Room(String nom, String... plan) {
        if (plan.length == 0 || plan[0].length() == 0) {
            throw new IllegalArgumentException("Une salle doit avoir un plan non vide.");
        }
        this.nom = nom;
        int largeur = plan[0].length();
        tuiles = new char[plan.length][largeur];
        for (int y = 0; y < plan.length; y++) {
            if (plan[y].length() != largeur) {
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

    Door getPorte(int x, int y) {
        return portes.get(cle(x, y));
    }

    int getAxePorte(int x, int y) {
        int mursLateraux = (getTuile(x - 1, y) == '#' ? 1 : 0)
                + (getTuile(x + 1, y) == '#' ? 1 : 0);
        int mursVerticaux = (getTuile(x, y - 1) == '#' ? 1 : 0)
                + (getTuile(x, y + 1) == '#' ? 1 : 0);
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
