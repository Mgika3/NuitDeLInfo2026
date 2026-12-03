package moteur;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Moteur3D {
    public void run() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                World monde = World.creerMondeDemo();
                afficher(monde);
            }
        });
    }

    private void afficher(World monde) {
        Joueur joueur = new Joueur(monde, monde.getXDepart(), monde.getYDepart(),
                monde.getAngleDepart());
        FenetreJeu jeu = new FenetreJeu(joueur, new CalculMoteur());
        jeu.demarrer();
    }

    private static final class FenetreJeu extends JPanel {
        private final Joueur joueur;
        private final CalculMoteur moteur;
        private final JFrame fenetre;
        private final Timer minuterie;
        private long dernierTemps;
        private boolean porteDejaBasculee;

        private FenetreJeu(Joueur joueur, CalculMoteur moteur) {
            this.joueur = joueur;
            this.moteur = moteur;
            setPreferredSize(new Dimension(960, 600));
            setFocusable(true);
            installerTouches();

            fenetre = new JFrame("Labyrinthe 2000 - Raycasting");
            fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            fenetre.setContentPane(this);
            fenetre.pack();
            fenetre.setLocationRelativeTo(null);

            minuterie = new Timer(16, event -> actualiser());
        }

        private void demarrer() {
            fenetre.setVisible(true);
            requestFocusInWindow();
            dernierTemps = System.nanoTime();
            minuterie.start();
        }

        private void actualiser() {
            long maintenant = System.nanoTime();
            double delta = Math.min(0.05, (maintenant - dernierTemps) / 1_000_000_000.0);
            dernierTemps = maintenant;
            joueur.actualiser(delta);
            joueur.getMonde().actualiserObjets(delta);
            repaint();
        }

        private void installerTouches() {
            int[] touches = { KeyEvent.VK_Z, KeyEvent.VK_Q, KeyEvent.VK_S, KeyEvent.VK_D,
                    KeyEvent.VK_SHIFT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT };
            InputMap entrees = getInputMap(WHEN_IN_FOCUSED_WINDOW);
            ActionMap actions = getActionMap();
            for (int touche : touches) {
                String nom = "touche-" + touche;
                entrees.put(KeyStroke.getKeyStroke(touche, 0, false), nom + "-down");
                entrees.put(KeyStroke.getKeyStroke(touche, 0, true), nom + "-up");
                actions.put(nom + "-down", new ActionTouche(touche, true));
                actions.put(nom + "-up", new ActionTouche(touche, false));
            }
            entrees.put(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0), "porte");
            entrees.put(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0, true), "porte-relachee");
            actions.put("porte", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!porteDejaBasculee) {
                        joueur.basculerPorte(moteur.porteDevant(joueur));
                        porteDejaBasculee = true;
                    }
                }
            });
            actions.put("porte-relachee", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    porteDejaBasculee = false;
                }
            });
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            super.paintComponent(graphics);
            moteur.dessiner((java.awt.Graphics2D) graphics, getWidth(), getHeight(), joueur);
        }

        private final class ActionTouche extends AbstractAction {
            private final int touche;
            private final boolean enfoncee;

            private ActionTouche(int touche, boolean enfoncee) {
                this.touche = touche;
                this.enfoncee = enfoncee;
            }

            @Override
            public void actionPerformed(ActionEvent event) {
                joueur.definirTouche(touche, enfoncee);
            }
        }
    }
}