package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

final class VerifObjets {
    public static void main(String[] args) {
        World monde = World.creerMondeDemo();
        if (monde.getObjets().size() != 7) {
            throw new AssertionError("La demo doit contenir sept objets.");
        }

        Joueur depart = new Joueur(monde, monde.getXDepart(), monde.getYDepart(),
                monde.getAngleDepart());
        Room premiereSalle = depart.getSalle();
        Room deuxiemeSalle = monde.getSalleA(
                monde.getXDepart() + Math.cos(monde.getAngleDepart()) * 4.5,
                monde.getYDepart() + Math.sin(monde.getAngleDepart()) * 4.5,
                premiereSalle);
        if (premiereSalle == deuxiemeSalle) {
            throw new AssertionError("La direction de depart ne rejoint pas la deuxieme salle.");
        }

        List<Objet3D> objets = new ArrayList<Objet3D>(monde.getObjets());
        for (Objet3D objet : objets) {
            if (monde.getSalleA(objet.getX(), objet.getY(), null) != deuxiemeSalle) {
                throw new AssertionError("Un objet n'est pas place dans la deuxieme salle.");
            }
        }

        BufferedImage vide = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        BufferedImage avecObjet = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        for (Objet3D objet : objets) {
            for (Objet3D autre : objets) {
                monde.retirerObjet(autre);
            }
            Objet3D torcheTest = null;
            if (objet.getIntensiteLumineuse() == 0) {
                torcheTest = Objet3D.torche(objet.getX(), objet.getY());
                monde.ajouterObjet(torcheTest);
            }
            double vueX = Math.floor(objet.getX()) + 0.5;
            double vueY = Math.floor(objet.getY()) + 0.5;
            double angle = Math.atan2(objet.getY() - vueY, objet.getX() - vueX);
            if (Math.hypot(objet.getX() - vueX, objet.getY() - vueY) < 0.2) {
                vueX = deuxiemeSalle.getLargeur() / 2.0 + 8.0;
                vueY = deuxiemeSalle.getHauteur() / 2.0 + 8.0;
            }
            Joueur joueur = new Joueur(monde, vueX, vueY, angle);
            dessiner(vide, joueur);
            monde.ajouterObjet(objet);
            dessiner(avecObjet, joueur);
            if (differences(vide, avecObjet) < 10) {
                throw new AssertionError("Un objet de la deuxieme salle ne se rend pas.");
            }
            monde.retirerObjet(objet);
            if (torcheTest != null) {
                monde.retirerObjet(torcheTest);
            }
        }
        verifierNoirSansSource();
        verifierTamponHauteResolution();
        verifierEchelleObjet();
        verifierTransitionDePorte();
        verifierOmbresEtPortes();
        System.out.println("Sept objets dans la deuxieme salle, tous rendus.");
    }

    private static void verifierNoirSansSource() {
        Room salle = new Room("Sans torche",
                "########",
                "#......#",
                "#......#",
                "#......#",
                "########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        BufferedImage rendu = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
        dessiner(rendu, new Joueur(monde, 2.5, 2.5, 0));
        if ((rendu.getRGB(280, 80) & 0x00ffffff) != 0) {
            throw new AssertionError("La salle sans source lumineuse n'est pas noire.");
        }
    }

    private static void verifierTamponHauteResolution() {
        Room salle = new Room("Tampon",
                "########",
                "#......#",
                "#......#",
                "#......#",
                "#......#",
                "########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Objet3D torche = Objet3D.torche(4.5, 2.5);
        monde.ajouterObjet(torche);
        Joueur joueur = new Joueur(monde, 2.5, 2.5, 0);
        CalculMoteur moteur = new CalculMoteur();
        BufferedImage rendu = new BufferedImage(960, 600, BufferedImage.TYPE_INT_RGB);
        dessiner(moteur, rendu, joueur);
        int pixelEclaire = rendu.getRGB(480, 500) & 0x00ffffff;
        monde.retirerObjet(torche);
        dessiner(moteur, rendu, joueur);
        if (pixelEclaire == 0 || (rendu.getRGB(480, 500) & 0x00ffffff) != 0) {
            throw new AssertionError("Le tampon haute resolution conserve des pixels obsoletes.");
        }
    }

    private static void verifierEchelleObjet() {
        Room salle = new Room("Test",
                "##########",
                "#........#",
                "#........#",
                "#........#",
                "#........#",
                "#........#",
                "#........#",
                "#........#",
                "##########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        BufferedImage sprite = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                sprite.setRGB(x, y, Color.RED.getRGB());
            }
        }
        monde.ajouterObjet(new Objet3D(4.5, 4.5, 0.4, 0.8, sprite, 1.0, 6.0));
        BufferedImage rendu = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
        dessiner(rendu, new Joueur(monde, 2.5, 4.5, 0));
        int[] limites = limitesRouges(rendu);
        if (limites == null || limites[3] - limites[2] + 1 < 70) {
            throw new AssertionError("L'echelle verticale des objets est incorrecte.");
        }
    }

    private static void verifierTransitionDePorte() {
        Room hall = new Room("Hall", "#####", "#...#", "#...D", "#...#", "#####");
        Room crypte = new Room("Crypte", "#####", "#...#", "D...#", "#...#", "#####");
        World monde = new World();
        monde.ajouterSalle(hall, 0, 0);
        monde.ajouterSalle(crypte, 4, 0);
        Door porte = monde.connecter(hall, 4, 2, crypte, 0, 2);
        Joueur joueur = new Joueur(monde, 3.5, 2.5, 0);
        joueur.definirTouche(KeyEvent.VK_Z, true);
        porte.basculer();
        for (int i = 0; i < 10; i++) {
            joueur.actualiser(0.1);
        }
        if (joueur.getSalle() != hall) {
            throw new AssertionError("Le joueur traverse une porte fermee.");
        }
        porte.basculer();
        for (int i = 0; i < 10; i++) {
            joueur.actualiser(0.1);
        }
        if (joueur.getSalle() != crypte || joueur.getX() < 5.0) {
            throw new AssertionError("Le joueur ne traverse pas naturellement la porte ouverte.");
        }

        Room salleNord = new Room("Nord", "##D##", "#...#", "#...#", "#...#", "#####");
        Room salleSud = new Room("Sud", "#####", "#...#", "#...#", "#...#", "##D##");
        World mondeVertical = new World();
        mondeVertical.ajouterSalle(salleNord, 0, 0);
        mondeVertical.ajouterSalle(salleSud, 0, -4);
        mondeVertical.connecter(salleSud, 2, 4, salleNord, 2, 0);
        Joueur joueurVertical = new Joueur(mondeVertical, 2.5, 1.5, -Math.PI / 2);
        joueurVertical.definirTouche(KeyEvent.VK_Z, true);
        for (int i = 0; i < 10; i++) {
            joueurVertical.actualiser(0.1);
        }
        if (joueurVertical.getSalle() != salleSud || joueurVertical.getY() >= 0) {
            throw new AssertionError("Le joueur ne traverse pas une porte sur l'axe vertical.");
        }
    }

    private static void verifierOmbresEtPortes() {
        Room salleAvecMur = new Room("Mur",
                "########",
                "#......#",
                "#..#...#",
                "#......#",
                "########");
        World mondeAvecMur = new World();
        mondeAvecMur.ajouterSalle(salleAvecMur, 0, 0);
        mondeAvecMur.ajouterObjet(Objet3D.torche(2.5, 2.5));
        CarteLumiere carteMur = new CarteLumiere(mondeAvecMur);
        if (carteMur.obtenir(2.5, 2.5) == 0
                || carteMur.obtenirSurSurface(3.0, 2.5) == 0
                || carteMur.obtenir(4.5, 2.5) != 0) {
            throw new AssertionError("La lumiere traverse un mur plein.");
        }

        Room hall = new Room("Hall", "#####", "#...#", "#...D", "#...#", "#####");
        Room crypte = new Room("Crypte", "#####", "#...#", "D...#", "#...#", "#####");
        World mondeAvecPorte = new World();
        mondeAvecPorte.ajouterSalle(hall, 0, 0);
        mondeAvecPorte.ajouterSalle(crypte, 4, 0);
        Door porte = mondeAvecPorte.connecter(hall, 4, 2, crypte, 0, 2);
        Objet3D torche = Objet3D.torche(2.5, 2.5);
        mondeAvecPorte.ajouterObjet(torche);
        CarteLumiere cartePorte = new CarteLumiere(mondeAvecPorte);
        if (cartePorte.obtenir(6.5, 2.5) == 0) {
            throw new AssertionError("Une porte ouverte ne laisse pas passer la lumiere.");
        }
        porte.basculer();
        cartePorte.actualiser();
        if (cartePorte.obtenir(6.5, 2.5) != 0) {
            throw new AssertionError("Une porte fermee laisse passer la lumiere.");
        }
        porte.basculer();
        cartePorte.actualiser();
        if (cartePorte.obtenir(6.5, 2.5) == 0) {
            throw new AssertionError("Une porte ouverte ne laisse pas passer la lumiere.");
        }
        torche.definirLumiere(0, 0);
        cartePorte.actualiser();
        if (cartePorte.obtenir(2.5, 2.5) != 0) {
            throw new AssertionError("Une source eteinte continue d'eclairer.");
        }
    }

    private static void dessiner(BufferedImage image, Joueur joueur) {
        dessiner(new CalculMoteur(), image, joueur);
    }

    private static void dessiner(CalculMoteur moteur, BufferedImage image, Joueur joueur) {
        Graphics2D graphics = image.createGraphics();
        try {
            moteur.dessiner(graphics,
                    image.getWidth(), image.getHeight(), joueur);
        } finally {
            graphics.dispose();
        }
    }

    private static int differences(BufferedImage a, BufferedImage b) {
        int differences = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    differences++;
                }
            }
        }
        return differences;
    }

    private static int[] limitesRouges(BufferedImage image) {
        int gauche = image.getWidth();
        int droite = -1;
        int haut = image.getHeight();
        int bas = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color couleur = new Color(image.getRGB(x, y));
                if (couleur.getRed() > 220 && couleur.getGreen() < 40
                        && couleur.getBlue() < 40) {
                    gauche = Math.min(gauche, x);
                    droite = Math.max(droite, x);
                    haut = Math.min(haut, y);
                    bas = Math.max(bas, y);
                }
            }
        }
        return droite < 0 ? null : new int[] { gauche, droite, haut, bas };
    }
}
