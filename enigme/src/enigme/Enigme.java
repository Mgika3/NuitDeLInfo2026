package enigme;

import javax.swing.*;
import java.awt.*;

public class Enigme extends JPanel {

    // Première grille : carré
    private final char[][] grilleCarree = {
        {'R', 'G', 'L'},
        {'O', 'I', 'D'},
        {'C', 'U', 'T'}
    };

    // Deuxième grille : croix
    private final char[][] grilleCroix = {
        {'P', 'A', 'S'},
        {'X', 'J', 'N'},
        {'F', 'M', 'E'}
    };
    
    
    private final String message = "IL NE FAUT PAS MANGER LE DINDON DE LA FARCE JE PREFERE LES GATEAUX";
    
    // Constructeur
    public Enigme() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1100, 700));
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2.5f));

        // Dessin des deux grilles
        dessinerGrilleCarree(g2, 55, 75, 270);
        dessinerGrilleCroix(g2, 465, 65, 65);

        // Titre du message
        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        g2.drawString("POUR SORTIR, DECHIFFREZ-MOI", 55, 425);

        // Dessin du message codé
        dessinerMessage(g2);

        g2.dispose();
    }
    
    // PREMIERE GRILLE : CARRE
    private void dessinerGrilleCarree(Graphics2D g, int x, int y, int taille) {

        int t = taille / 3;

        // Traits verticaux
        g.drawLine(x + t, y, x + t, y + taille);
        g.drawLine(x + 2 * t, y, x + 2 * t, y + taille);

        // Traits horizontaux
        g.drawLine(x, y + t, x + taille, y + t);
        g.drawLine(x, y + 2 * t, x + taille, y + 2 * t);

        // Lettres
        g.setFont(new Font("SansSerif", Font.PLAIN, 30));

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {

                dessinerLettre(
                    g,
                    grilleCarree[i][j],
                    x + j * t + t / 2,
                    y + i * t + t / 2
                );
            }
        }
    }
    
    // DEUXIEME GRILLE : CROIX
    private void dessinerGrilleCroix(
        Graphics2D g, int x, int y, int r
    ) {

        int cx = x + 2 * r;
        int cy = y + 2 * r;

        // Les quatre diagonales du dessin
        g.drawLine(
            cx - r, cy - 2 * r,
            cx + 2 * r, cy + r
        );

        g.drawLine(
            cx - 2 * r, cy - r,
            cx + r, cy + 2 * r
        );

        g.drawLine(
            cx - 2 * r, cy + r,
            cx + r, cy - 2 * r
        );

        g.drawLine(
            cx - r, cy + 2 * r,
            cx + 2 * r, cy - r
        );

        // Placement des lettres
        // Chaque lettre est centrée dans sa zone

        dessinerLettre(g, grilleCroix[0][0],
            cx - r, cy - r);

        dessinerLettre(g, grilleCroix[0][1],
            cx, cy - 2 * r);

        dessinerLettre(g, grilleCroix[0][2],
            cx + r, cy - r);

        dessinerLettre(g, grilleCroix[1][0],
            cx - 2 * r, cy);

        dessinerLettre(g, grilleCroix[1][1],
            cx, cy);

        dessinerLettre(g, grilleCroix[1][2],
            cx + 2 * r, cy);

        dessinerLettre(g, grilleCroix[2][0],
            cx - r, cy + r);

        dessinerLettre(g, grilleCroix[2][1],
            cx, cy + 2 * r);

        dessinerLettre(g, grilleCroix[2][2],
            cx + r, cy + r);
    }

    // ==================================
    // CENTRER UNE LETTRE
    // ==================================

    private void dessinerLettre(
        Graphics2D g, char lettre, int x, int y
    ) {

        g.setFont(new Font("SansSerif", Font.PLAIN, 27));

        FontMetrics fm = g.getFontMetrics();

        int largeur = fm.charWidth(lettre);
        int hauteur = fm.getAscent();

        g.drawString(
            String.valueOf(lettre),
            x - largeur / 2,
            y + (hauteur - fm.getDescent()) / 2
        );
    }

    // ==================================
    // RECHERCHER ET DESSINER UN SYMBOLE
    // ==================================

    private void dessinerSymbole(
        Graphics2D g, char lettre, int x, int y, int taille
    ) {

        // Recherche dans le premier tableau
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {

                if (grilleCarree[i][j] == lettre) {
                    dessinerSymboleCarre(g, x, y, taille, i, j);
                    return;
                }
            }
        }

        // Recherche dans le deuxième tableau
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {

                if (grilleCroix[i][j] == lettre) {
                    dessinerSymboleCroix(g, x, y, taille, i, j);
                    return;
                }
            }
        }
    }

    // ==================================
    // SYMBOLES DE LA GRILLE CARREE
    // ==================================

    private void dessinerSymboleCarre(
        Graphics2D g, int x, int y, int t,
        int ligne, int colonne
    ) {

        int droite = x + t;
        int bas = y + t;

        // Bord gauche
        if (colonne > 0) {
            g.drawLine(x, y, x, bas);
        }

        // Bord droit
        if (colonne < 2) {
            g.drawLine(droite, y, droite, bas);
        }

        // Bord supérieur
        if (ligne > 0) {
            g.drawLine(x, y, droite, y);
        }

        // Bord inférieur
        if (ligne < 2) {
            g.drawLine(x, bas, droite, bas);
        }
    }

    // ==================================
    // SYMBOLES DE LA GRILLE EN CROIX
    // ==================================

    private void dessinerSymboleCroix(
    	    Graphics2D g, int x, int y, int t,
    	    int ligne, int colonne
    	) {

    	    // Coordonnées du symbole
    	    int gauche = x;
    	    int droite = x + t;
    	    int haut = y;
    	    int bas = y + t;

    	    int cx = x + t / 2;
    	    int cy = y + t / 2;

    	    // J : losange central
    	    if (ligne == 1 && colonne == 1) {

    	        g.drawLine(cx, haut, droite, cy);
    	        g.drawLine(droite, cy, cx, bas);
    	        g.drawLine(cx, bas, gauche, cy);
    	        g.drawLine(gauche, cy, cx, haut);

    	        return;
    	    }

    	    char lettre = grilleCroix[ligne][colonne];

    	    switch (lettre) {

    	        // A : pointe vers le bas
    	        case 'A':
    	            g.drawLine(gauche, haut, cx, bas);
    	            g.drawLine(droite, haut, cx, bas);
    	            break;
    	            
    	        // X : pointe vers la droite
    	        case 'X':
    	            g.drawLine(gauche, haut, droite, cy);
    	            g.drawLine(gauche, bas, droite, cy);
    	            break;

    	        // N : pointe vers la gauche
    	        case 'N':
    	            g.drawLine(droite, haut, gauche, cy);
    	            g.drawLine(droite, bas, gauche, cy);
    	            break;

    	        // M : pointe vers le haut
    	        case 'M':
    	            g.drawLine(gauche, bas, cx, haut);
    	            g.drawLine(droite, bas, cx, haut);
    	            break;

    	         // P : secteur supérieur gauche
    	        case 'P':
    	            g.drawLine(gauche, cy, cx, bas);
    	            g.drawLine(cx, bas, droite, cy);
    	            g.drawLine(droite, cy, cx, haut);
    	            break;

    	        // S : secteur supérieur droit
    	        case 'S':
    	            g.drawLine(cx, haut, gauche, cy);
    	            g.drawLine(gauche, cy, cx, bas);
    	            g.drawLine(cx, bas, droite, cy);
    	            break;

    	        // F : secteur inférieur gauche
    	        case 'F':
    	            g.drawLine(gauche, cy, cx, haut);
    	            g.drawLine(cx, haut, droite, cy);
    	            g.drawLine(droite, cy, cx, bas);
    	            break;

    	        // E : secteur inférieur droit
    	        case 'E':
    	            g.drawLine(cx, bas, gauche, cy);
    	            g.drawLine(gauche, cy, cx, haut);
    	            g.drawLine(cx, haut, droite, cy);
    	            break;
    	    }}

    // DESSINER LE MESSAGE CODE
    private void dessinerMessage(Graphics2D g) {

        int x = 55;
        int y = 475;

        int taille = 25;
        int avancement = 36;
        int hauteurLigne = 55;

        for (char c : message.toCharArray()) {

            // Espaces entre les mots
            if (c == ' ') {
                x += 22;
                continue;
            }

            // Retour à la ligne automatique
            if (x + taille > getWidth() - 40) {
                x = 55;
                y += hauteurLigne;
            }

            dessinerSymbole(g, c, x, y, taille);

            x += avancement;
        }
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame fenetre = new JFrame("Enigme");

            Enigme panel = new Enigme();

            fenetre.setContentPane(panel);

            fenetre.setDefaultCloseOperation(
                JFrame.EXIT_ON_CLOSE
            );

            fenetre.pack();
            fenetre.setLocationRelativeTo(null);
            fenetre.setVisible(true);
        });
    }
}