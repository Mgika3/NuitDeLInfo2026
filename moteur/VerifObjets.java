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
        Objet3D torcheParDefaut = Objet3D.torche(2.5, 2.5);
        if (torcheParDefaut.getIntensiteLumineuse() != 0.4
                || torcheParDefaut.getPorteeLumineuse() != 5.0) {
            throw new AssertionError("La torche par defaut n'est pas moins lumineuse.");
        }
        BufferedImage pistolet = SpriteProcedural.creerPistolet();
        if (pistolet.getWidth() != 560 || pistolet.getHeight() != 440
                || (pistolet.getRGB(0, 0) >>> 24) != 0
                || (pistolet.getRGB(280, 140) >>> 24) == 0) {
            throw new AssertionError("Le sprite du pistolet est invalide.");
        }
        if (monde.getObjets().size() <= 12) {
            throw new AssertionError("Le labyrinthe demo doit contenir ses decors et ses lumieres.");
        }

        Joueur depart = new Joueur(monde, monde.getXDepart(), monde.getYDepart(),
                monde.getAngleDepart());
        Room premiereSalle = depart.getSalle();
        verifierSalle2010(monde);
        verifierSallesThematiques(monde);
        verifierNouveauxThemes(monde);
        verifierSalleNoireEtTorche();
        verifierDeplacementInverse();
        verifierMursMouvants();
        Room deuxiemeSalle = monde.getSalleA(
                monde.getXDepart() + Math.cos(monde.getAngleDepart()) * 4.5,
                monde.getYDepart() + Math.sin(monde.getAngleDepart()) * 4.5,
                premiereSalle);
        if (premiereSalle == deuxiemeSalle) {
            throw new AssertionError("La direction de depart ne rejoint pas la deuxieme salle.");
        }

        List<Objet3D> objets = new ArrayList<Objet3D>();
        for (Objet3D objet : monde.getObjets()) {
            if (monde.getSalleA(objet.getX(), objet.getY(), null) == deuxiemeSalle) {
                objets.add(objet);
            }
        }
        if (objets.size() != 7) {
            throw new AssertionError("Les sept objets de la deuxieme salle sont absents.");
        }
        List<Objet3D> tousObjets = new ArrayList<Objet3D>(monde.getObjets());

        BufferedImage vide = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        BufferedImage avecObjet = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        for (Objet3D objet : objets) {
            for (Objet3D autre : tousObjets) {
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
        verifierTorcheJoueur();
        verifierTir();
        verifierTamponHauteResolution();
        verifierEchelleObjet();
        verifierTransitionDePorte();
        verifierOmbresEtPortes();
        System.out.println("Salle 2010 configuree et sept objets de la deuxieme salle rendus.");
    }

    private static void verifierSalle2010(World monde) {
        Room salle = monde.getSalleA(1.5, 1.5, null);
        if (salle == null || !salle.getNom().endsWith("Studio 2010")
                || !new Color(133, 147, 158).equals(salle.getCouleurMur())
                || !new Color(75, 96, 116).equals(salle.getCouleurPlafond())
                || !new Color(48, 55, 64).equals(salle.getCouleurSol())
                || salle.getStyleMur() != Room.StyleMur.PANNEAUX_MODERNES) {
            throw new AssertionError("La salle (0,0) n'a pas son theme des annees 2010.");
        }
        int objetsTheme = 0;
        int sourcesEcran = 0;
        List<Objet3D> objetsSalle = new ArrayList<Objet3D>();
        for (Objet3D objet : monde.getObjets()) {
            if (monde.getSalleA(objet.getX(), objet.getY(), null) == salle) {
                objetsTheme++;
                objetsSalle.add(objet);
                if (objet.getIntensiteLumineuse() > 0) {
                    sourcesEcran++;
                }
            }
        }
        if (objetsTheme != 5 || sourcesEcran < 3) {
            throw new AssertionError("Le studio 2010 n'a pas son mobilier numerique.");
        }
        verifierRenduObjetsTheme(monde, salle, objetsSalle);
    }

    private static void verifierSallesThematiques(World monde) {
        int pas = 8;
        verifierTheme(monde, 0, 0, Room.Theme.ANNEES_2010, pas);
        verifierTheme(monde, 2, 0, Room.Theme.LIGNOTANTS, pas);
        verifierTheme(monde, 7, 1, Room.Theme.MURS_MOUVANTS, pas);
        verifierTheme(monde, 4, 2, Room.Theme.DANS_LE_NOIR, pas);
        verifierTheme(monde, 6, 6, Room.Theme.NOEL, pas);
        verifierTheme(monde, 1, 5, Room.Theme.INVERSE, pas);
        Room noir = monde.getSalleA(4 * pas + 4.5, 2 * pas + 4.5, null);
        Objet3D torcheSalleNoire = null;
        for (Objet3D objet : monde.getObjets()) {
            if (monde.getSalleA(objet.getX(), objet.getY(), null) == noir
                    && objet.getIntensiteLumineuse() > 0) {
                torcheSalleNoire = objet;
                break;
            }
        }
        if (torcheSalleNoire != null) {
            throw new AssertionError("Une source lumineuse a ete placee dans la salle noire.");
        }
        Room noel = monde.getSalleA(6 * pas + 4.5, 6 * pas + 4.5, null);
        int objetsNoel = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                Room salle = monde.getSalleA(x * pas + 4.5, y * pas + 4.5, null);
                boolean sourcePresente = false;
                for (Objet3D objet : monde.getObjets()) {
                    if (monde.getSalleA(objet.getX(), objet.getY(), null) == salle) {
                        if (salle == noel) {
                            objetsNoel++;
                        }
                        if (objet.getIntensiteLumineuse() > 0) {
                            sourcePresente = true;
                        }
                    }
                }
                if (salle.getTheme() != Room.Theme.DANS_LE_NOIR && !sourcePresente) {
                    throw new AssertionError("La salle (" + x + "," + y
                            + ") est privee de lumiere.");
                }
            }
        }
        if (objetsNoel < 6) {
            throw new AssertionError("La salle de Noel n'a pas ses decorations.");
        }
    }

    private static void verifierNouveauxThemes(World monde) {
        int pas = 8;
        verifierTheme(monde, 7, 3, Room.Theme.TOURS_ET_DETOURS, pas);
        verifierTheme(monde, 1, 3, Room.Theme.CASES_MUSICALES, pas);
        verifierTheme(monde, 0, 5, Room.Theme.BALLES_REBONDISSANTES, pas);
        verifierTheme(monde, 6, 7, Room.Theme.SEISME, pas);
        verifierTheme(monde, 5, 4, Room.Theme.VISION_UNIQUE, pas);
        verifierTheme(monde, 2, 1, Room.Theme.DEPLACEMENTS_RESTREINTS, pas);
        verifierTheme(monde, 4, 7, Room.Theme.MATRICE, pas);
        verifierTheme(monde, 6, 2, Room.Theme.PATINAGE_ARTISTIQUE, pas);
        verifierTheme(monde, 7, 5, Room.Theme.TELEPORTATION, pas);
        verifierTheme(monde, 3, 6, Room.Theme.RENDEZ_VOUS_EN_PRISON, pas);
        verifierTheme(monde, 3, 2, Room.Theme.CONFUSION, pas);
        verifierTheme(monde, 4, 5, Room.Theme.RALENTISSEMENT, pas);
        verifierTheme(monde, 4, 3, Room.Theme.CHEMIN_UNIQUE, pas);
        verifierTheme(monde, 3, 0, Room.Theme.PORTE_FUYANTE, pas);
        verifierTheme(monde, 7, 0, Room.Theme.PORTE_MOUVANTE, pas);
        int[][] bordsTeleportation = { { 60, 40 }, { 60, 48 }, { 56, 44 }, { 64, 44 } };
        boolean porteTeleportationTrouvee = false;
        for (int[] bord : bordsTeleportation) {
            Door porte = monde.getPorte(bord[0], bord[1]);
            if (porte != null && porte.relieTheme(Room.Theme.TELEPORTATION)) {
                porteTeleportationTrouvee = true;
                if (porte.estOuverte()) {
                    throw new AssertionError("Une porte de teleportation est ouverte au depart.");
                }
            }
        }
        if (!porteTeleportationTrouvee) {
            throw new AssertionError("La salle de teleportation n'a aucune porte connectee.");
        }
        Door porteSortie = monde.getPorte(40, 28);
        if (monde.getTuile(34, 26) != '#' || monde.getTuile(36, 28) != '.'
                || porteSortie == null || !porteSortie.estVerrouillee()) {
            throw new AssertionError("Le chemin central ou sa porte blindee est mal configure.");
        }
        if (monde.getLargeurMonde() != 65 || monde.getHauteurMonde() != 65) {
            throw new AssertionError("Le labyrinthe ne contient pas les huit rangees de salles.");
        }
        boolean ballePresente = false;
        for (Objet3D objet : monde.getObjets()) {
            ballePresente |= objet instanceof BalleRebondissante;
        }
        if (!ballePresente) {
            throw new AssertionError("La salle aux balles ne contient pas de balle rebondissante.");
        }
        verifierToursEtVision();
        verifierDeplacementsSpeciaux();
        verifierEnigmesEtMusique();
        verifierTeleportationEtChemin();
        verifierPortesMobiles();
        verifierBalleRebondissante();
        verifierMatrice();
    }

    private static void verifierToursEtVision() {
        Joueur joueur = joueurDansTheme(Room.Theme.TOURS_ET_DETOURS);
        double angleInitial = joueur.getAngle();
        joueur.actualiser(0.5);
        if (joueur.getAngle() <= angleInitial) {
            throw new AssertionError("Le personnage ne tourne pas dans Tours et detours.");
        }

        joueur = joueurDansTheme(Room.Theme.VISION_UNIQUE);
        angleInitial = joueur.getAngle();
        joueur.definirTouche(KeyEvent.VK_LEFT, true);
        joueur.actualiser(0.5);
        if (joueur.getAngle() != angleInitial) {
            throw new AssertionError("La camera tourne dans Vision unique.");
        }
    }

    private static void verifierDeplacementsSpeciaux() {
        Joueur restreint = joueurDansTheme(Room.Theme.DEPLACEMENTS_RESTREINTS);
        double departX = restreint.getX();
        double departY = restreint.getY();
        restreint.definirTouche(KeyEvent.VK_S, true);
        restreint.definirTouche(KeyEvent.VK_Q, true);
        restreint.actualiser(0.25);
        if (restreint.getX() != departX || restreint.getY() != departY) {
            throw new AssertionError("Les mouvements arriere et gauche devraient etre bloques.");
        }
        restreint.definirTouche(KeyEvent.VK_S, false);
        restreint.definirTouche(KeyEvent.VK_Q, false);
        restreint.definirTouche(KeyEvent.VK_Z, true);
        restreint.actualiser(0.25);
        if (restreint.getX() <= departX) {
            throw new AssertionError("Le deplacement avant devrait rester autorise.");
        }

        Joueur normal = joueurDansTheme(Room.Theme.STANDARD);
        Joueur ralenti = joueurDansTheme(Room.Theme.RALENTISSEMENT);
        normal.definirTouche(KeyEvent.VK_Z, true);
        ralenti.definirTouche(KeyEvent.VK_Z, true);
        normal.actualiser(0.25);
        ralenti.actualiser(0.25);
        if (ralenti.getX() - 4.5 >= normal.getX() - 4.5) {
            throw new AssertionError("Le deplacement n'est pas ralenti dans la salle dediee.");
        }

        Joueur glace = joueurDansTheme(Room.Theme.PATINAGE_ARTISTIQUE);
        glace.definirTouche(KeyEvent.VK_Z, true);
        glace.actualiser(0.2);
        double xApresImpulsion = glace.getX();
        glace.definirTouche(KeyEvent.VK_Z, false);
        glace.actualiser(0.2);
        if (glace.getX() <= xApresImpulsion) {
            throw new AssertionError("Le joueur ne conserve pas son elan sur la glace.");
        }

        Joueur seisme = joueurDansTheme(Room.Theme.SEISME);
        seisme.definirTouche(KeyEvent.VK_Z, true);
        seisme.actualiser(0.2);
        if (Math.hypot(seisme.getX() - 4.5, seisme.getY() - 4.5) <= 0.64) {
            throw new AssertionError("Le seisme n'ajoute pas de deplacement aleatoire.");
        }

        Joueur confusion = joueurDansTheme(Room.Theme.CONFUSION);
        double departConfusionX = confusion.getX();
        double departConfusionY = confusion.getY();
        confusion.definirTouche(KeyEvent.VK_Z, true);
        confusion.actualiser(0.2);
        if (confusion.getX() == departConfusionX
                && confusion.getY() == departConfusionY) {
            throw new AssertionError("Les touches melangees ne deplacent pas le joueur.");
        }
    }

    private static void verifierEnigmesEtMusique() {
        Room salleMusicale = creerSalleTheme(Room.Theme.CASES_MUSICALES, 8);
        Room couloir = creerSalleTheme(Room.Theme.STANDARD, 0);
        World monde = new World();
        monde.ajouterSalle(salleMusicale, 0, 0);
        monde.ajouterSalle(couloir, 8, 0);
        Door porteMusicale = monde.connecter(salleMusicale, 8, 4, couloir, 0, 4);
        Joueur joueur = new Joueur(monde, 4.5, 4.5, 0);
        if (!porteMusicale.estVerrouillee()) {
            throw new AssertionError("Les portes musicales ne se verrouillent pas a l'entree.");
        }
        appuyer(joueur, KeyEvent.VK_S, 0.7);
        appuyer(joueur, KeyEvent.VK_Z, 1.4);
        appuyer(joueur, KeyEvent.VK_Q, 0.7);
        appuyer(joueur, KeyEvent.VK_S, 0.7);
        appuyer(joueur, KeyEvent.VK_D, 1.4);
        if (!joueur.isMusiqueResolue() || porteMusicale.estVerrouillee()) {
            throw new AssertionError("La melodie reproduite ne deverrouille pas les portes.");
        }

        Room prison = creerSalleTheme(Room.Theme.RENDEZ_VOUS_EN_PRISON, 8);
        Room entree = creerSalleTheme(Room.Theme.STANDARD, 0);
        World mondePrison = new World();
        mondePrison.ajouterSalle(prison, 0, 0);
        mondePrison.ajouterSalle(entree, 8, 0);
        Door portePrison = mondePrison.connecter(prison, 8, 4, entree, 0, 4);
        Joueur prisonnier = new Joueur(mondePrison, 4.5, 4.5, 0);
        prisonnier.repondreEnigme(3);
        if (prisonnier.isEnigmeResolue() || !portePrison.estVerrouillee()) {
            throw new AssertionError("Une mauvaise reponse ouvre la prison.");
        }
        prisonnier.repondreEnigme(4);
        if (!prisonnier.isEnigmeResolue() || portePrison.estVerrouillee()) {
            throw new AssertionError("La bonne reponse ne libere pas le joueur.");
        }
    }

    private static void verifierTeleportationEtChemin() {
        Room teleporteur = creerSalleTheme(Room.Theme.TELEPORTATION, 8);
        Room voisinTeleporteur = creerSalleTheme(Room.Theme.STANDARD, 0);
        Room chemin = creerSalleTheme(Room.Theme.CHEMIN_UNIQUE, 8);
        Room sortie = creerSalleTheme(Room.Theme.STANDARD, 0);
        World monde = new World();
        monde.ajouterSalle(teleporteur, 0, 0);
        monde.ajouterSalle(voisinTeleporteur, 8, 0);
        monde.ajouterSalle(chemin, 20, 0);
        monde.ajouterSalle(sortie, 28, 0);
        Door porteTeleporteur = monde.connecter(
                teleporteur, 8, 4, voisinTeleporteur, 0, 4);
        monde.connecter(chemin, 8, 4, sortie, 0, 4).rendreDestructible();
        porteTeleporteur.basculer();
        Joueur joueur = new Joueur(monde, 7.5, 4.5, 0);
        joueur.basculerPorte(porteTeleporteur);
        if (joueur.getSalle() != chemin || !porteTeleporteur.estOuverte()) {
            throw new AssertionError("L'ouverture de la porte ne teleporte pas vers Chemin unique.");
        }
        Door porteBlindee = new CalculMoteur().porteDevant(joueur, 12.0);
        if (porteBlindee == null || !porteBlindee.estVerrouillee()) {
            throw new AssertionError("La sortie de Chemin unique n'est pas verrouillee.");
        }
        joueur.tirerRocket(porteBlindee);
        if (!porteBlindee.estDetruite() || !porteBlindee.estOuverte()) {
            throw new AssertionError("La roquette ne detruit pas la porte blindee.");
        }
        joueur.definirTouche(KeyEvent.VK_Z, true);
        joueur.definirTouche(KeyEvent.VK_D, true);
        for (int i = 0; i < 10; i++) {
            joueur.actualiser(0.05);
        }
        if (Math.abs(joueur.getX() - 24.5) > 0.01
                || Math.abs(joueur.getY() - 4.5) > 0.01) {
            throw new AssertionError("Un ecart du chemin ne renvoie pas a l'entree.");
        }
    }

    private static void verifierPortesMobiles() {
        Room fuyante = creerSalleTheme(Room.Theme.PORTE_FUYANTE, 8);
        Room salleSortie = creerSalleTheme(Room.Theme.STANDARD, 0);
        World monde = new World();
        monde.ajouterSalle(fuyante, 0, 0);
        monde.ajouterSalle(salleSortie, 8, 0);
        Door porte = monde.connecter(fuyante, 8, 4, salleSortie, 0, 4);
        Joueur joueur = new Joueur(monde, 4.5, 4.5, 0);
        joueur.definirTouche(KeyEvent.VK_Z, true);
        joueur.actualiser(0.1);
        if (porte.getCentreOuverture() == 0.5) {
            throw new AssertionError("La porte ne s'eloigne pas du joueur.");
        }

        Room mouvante = creerSalleTheme(Room.Theme.PORTE_MOUVANTE, 8);
        Room autreSalle = creerSalleTheme(Room.Theme.STANDARD, 0);
        World mondeMouvant = new World();
        mondeMouvant.ajouterSalle(mouvante, 0, 0);
        mondeMouvant.ajouterSalle(autreSalle, 8, 0);
        Door porteMouvante = mondeMouvant.connecter(mouvante, 8, 4, autreSalle, 0, 4);
        Joueur joueurMouvant = new Joueur(mondeMouvant, 1.5, 2.5, 0);
        joueurMouvant.definirTouche(KeyEvent.VK_Z, true);
        joueurMouvant.actualiser(0.2);
        if (porteMouvante.getCentreOuverture() == 0.5) {
            throw new AssertionError("La porte ne bouge pas sur les cases de declenchement.");
        }
    }

    private static void verifierBalleRebondissante() {
        Room salle = creerSalleTheme(Room.Theme.BALLES_REBONDISSANTES, 0);
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Joueur joueur = new Joueur(monde, 3.5, 2.5, 0);
        BalleRebondissante balle = new BalleRebondissante(2.9, 2.5);
        monde.ajouterObjet(balle);
        monde.actualiserObjets(0.1, joueur);
        if (!joueur.getMessage().contains("Aie")) {
            throw new AssertionError("Une collision de balle ne signale pas Aie.");
        }
        if (nombreBalles(monde) != 2) {
            throw new AssertionError("Une collision avec le joueur ne duplique pas la balle.");
        }
        for (int i = 0; i < 80; i++) {
            monde.actualiserObjets(0.1, joueur);
        }
        if (nombreBalles(monde) > 5) {
            throw new AssertionError("La duplication depasse la limite de cinq balles.");
        }

        Room salleMur = creerSalleTheme(Room.Theme.BALLES_REBONDISSANTES, 0);
        World mondeMur = new World();
        mondeMur.ajouterSalle(salleMur, 0, 0);
        Joueur joueurMur = new Joueur(mondeMur, 4.5, 4.5, 0);
        mondeMur.ajouterObjet(new BalleRebondissante(7.6, 4.5));
        mondeMur.actualiserObjets(0.25, joueurMur);
        if (nombreBalles(mondeMur) != 2) {
            throw new AssertionError("Une collision avec un mur ne duplique pas la balle.");
        }
    }

    private static int nombreBalles(World monde) {
        int nombre = 0;
        for (Objet3D objet : monde.getObjets()) {
            if (objet instanceof BalleRebondissante) {
                nombre++;
            }
        }
        return nombre;
    }

    private static void verifierMatrice() {
        Room salle = creerSalleTheme(Room.Theme.MATRICE, 0);
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        BufferedImage rendu = new BufferedImage(960, 600, BufferedImage.TYPE_INT_RGB);
        dessiner(rendu, new Joueur(monde, 4.5, 4.5, 0));
        int pixelsVerts = 0;
        for (int y = 0; y < rendu.getHeight() - 70; y++) {
            for (int x = 0; x < rendu.getWidth(); x++) {
                Color couleur = new Color(rendu.getRGB(x, y));
                if (couleur.getGreen() > 100 && couleur.getGreen() > couleur.getRed() * 1.5
                        && couleur.getGreen() > couleur.getBlue() * 1.5) {
                    pixelsVerts++;
                }
            }
        }
        if (pixelsVerts < 5) {
            throw new AssertionError("Les murs de la matrice n'affichent pas de 0 et de 1 verts.");
        }
    }

    private static Joueur joueurDansTheme(Room.Theme theme) {
        World monde = new World();
        monde.ajouterSalle(creerSalleTheme(theme, 0), 0, 0);
        return new Joueur(monde, 4.5, 4.5, 0);
    }

    private static Room creerSalleTheme(Room.Theme theme, int porteCote) {
        char[][] plan = new char[9][9];
        for (int y = 0; y < plan.length; y++) {
            for (int x = 0; x < plan[y].length; x++) {
                plan[y][x] = x > 0 && x < 8 && y > 0 && y < 8 ? '.' : '#';
                if (theme == Room.Theme.CHEMIN_UNIQUE
                        && x > 0 && x < 8 && y > 0 && y < 8
                        && x != 4 && y != 4) {
                    plan[y][x] = '#';
                }
            }
        }
        if (porteCote == 8) {
            plan[4][8] = 'D';
        } else if (porteCote == 0) {
            plan[4][0] = 'D';
        }
        String[] lignes = new String[plan.length];
        for (int y = 0; y < plan.length; y++) {
            lignes[y] = new String(plan[y]);
        }
        return new Room(theme.name(), 1.0, Color.GRAY, Color.DARK_GRAY, Color.BLACK,
                Room.StyleMur.PANNEAUX_MODERNES, theme, lignes);
    }

    private static void appuyer(Joueur joueur, int touche, double duree) {
        joueur.definirTouche(touche, true);
        int images = (int) Math.ceil(duree / 0.05);
        for (int i = 0; i < images; i++) {
            joueur.actualiser(0.05);
        }
        joueur.definirTouche(touche, false);
    }

    private static void verifierTheme(World monde, int x, int y, Room.Theme theme, int pas) {
        Room salle = monde.getSalleA(x * pas + 4.5, y * pas + 4.5, null);
        if (salle == null || salle.getTheme() != theme) {
            throw new AssertionError("Le theme de salle est incorrect en (" + x + "," + y + ").");
        }
    }

    private static void verifierSalleNoireEtTorche() {
        Room hall = new Room("Hall", "#####", "#...#", "#...D", "#...#", "#####");
        Room noire = new Room("Noire", 1.0, Color.BLACK, Color.BLACK, Color.BLACK,
                Room.StyleMur.PANNEAUX_MODERNES, Room.Theme.DANS_LE_NOIR,
                "#####", "#...#", "D...#", "#...#", "#####");
        World monde = new World();
        monde.ajouterSalle(hall, 0, 0);
        monde.ajouterSalle(noire, 4, 0);
        monde.connecter(hall, 4, 2, noire, 0, 2);
        Joueur joueur = new Joueur(monde, 3.5, 2.5, 0);
        joueur.definirTouche(KeyEvent.VK_Z, true);
        for (int i = 0; i < 10; i++) {
            joueur.actualiser(0.1);
        }
        if (joueur.getSalle() != noire || joueur.isTorcheAllumee()
                || joueur.getSourceTorche() != null) {
            throw new AssertionError("La torche ne s'eteint pas dans la salle noire.");
        }
        CarteLumiere lumiere = new CarteLumiere(monde, joueur.getSourceTorche());
        if (lumiere.obtenir(6.5, 2.5) != 0) {
            throw new AssertionError("La salle noire n'est pas totalement sombre.");
        }
        joueur.definirTouche(KeyEvent.VK_Z, false);
        joueur.definirTouche(KeyEvent.VK_S, true);
        for (int i = 0; i < 10; i++) {
            joueur.actualiser(0.1);
        }
        if (joueur.getSalle() != hall || !joueur.isTorcheAllumee()) {
            throw new AssertionError("La torche ne se restaure pas a la sortie de la salle noire.");
        }
    }

    private static void verifierDeplacementInverse() {
        Room salle = new Room("Inverse", 1.0, Color.GRAY, Color.DARK_GRAY, Color.BLACK,
                Room.StyleMur.PANNEAUX_MODERNES, Room.Theme.INVERSE,
                "#####", "#...#", "#...#", "#...#", "#####");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Joueur joueur = new Joueur(monde, 2.5, 2.5, 0);
        joueur.definirTouche(KeyEvent.VK_Z, true);
        joueur.actualiser(0.2);
        if (joueur.getX() >= 2.5) {
            throw new AssertionError("Le deplacement avant n'est pas inverse dans la salle dediee.");
        }
    }

    private static void verifierMursMouvants() {
        Room salle = new Room("Murs mobiles", 1.0, Color.GRAY, Color.DARK_GRAY, Color.BLACK,
                Room.StyleMur.PANNEAUX_MODERNES, Room.Theme.MURS_MOUVANTS,
                "#########", "#.......#", "#.......#", "#.##....#",
                "#.......#", "#....##.#", "#.......#", "#.......#", "#########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Joueur joueur = new Joueur(monde, 1.5, 1.5, 0);
        joueur.definirTouche(KeyEvent.VK_Z, true);
        for (int i = 0; i < 3; i++) {
            joueur.actualiser(0.2);
        }
        if (monde.getTuile(2, 3) != '.' || monde.getTuile(4, 3) != '#') {
            throw new AssertionError("Les murs ne changent pas apres deux deplacements.");
        }
    }

    private static void verifierRenduObjetsTheme(World monde, Room salle,
            List<Objet3D> objetsTheme) {
        List<Objet3D> tousObjets = new ArrayList<Objet3D>(monde.getObjets());
        BufferedImage vide = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        BufferedImage avecObjet = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
        try {
            for (Objet3D objet : objetsTheme) {
                for (Objet3D existant : tousObjets) {
                    monde.retirerObjet(existant);
                }
                double centreX = salle.getLargeur() / 2.0;
                double centreY = salle.getHauteur() / 2.0;
                double angle = Math.atan2(objet.getY() - centreY, objet.getX() - centreX);
                Joueur joueur = new Joueur(monde, centreX, centreY, angle);
                dessiner(vide, joueur);
                monde.ajouterObjet(objet);
                dessiner(avecObjet, joueur);
                if (differences(vide, avecObjet) < 10) {
                    throw new AssertionError("Un objet du studio 2010 ne se rend pas.");
                }
                monde.retirerObjet(objet);
            }
        } finally {
            for (Objet3D objet : tousObjets) {
                monde.ajouterObjet(objet);
            }
        }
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
        Joueur joueur = new Joueur(monde, 2.5, 2.5, 0);
        joueur.basculerTorche();
        dessiner(rendu, joueur);
        if ((rendu.getRGB(280, 80) & 0x00ffffff) != 0) {
            throw new AssertionError("La salle sans source lumineuse n'est pas noire.");
        }
    }

    private static void verifierTorcheJoueur() {
        Room salle = new Room("Torche joueur",
                "########",
                "#......#",
                "#......#",
                "#......#",
                "########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Joueur joueur = new Joueur(monde, 2.5, 2.5, 0);
        CarteLumiere carte = new CarteLumiere(monde, joueur.getSourceTorche());
        if (joueur.getSourceTorche() == null
                || joueur.getSourceTorche().getIntensiteLumineuse() >= 0.4
                || carte.obtenir(joueur.getX(), joueur.getY()) == 0) {
            throw new AssertionError("La torche portee n'eclaire pas le joueur.");
        }
        joueur.basculerTorche();
        carte.actualiser(joueur.getSourceTorche());
        if (joueur.getSourceTorche() != null
                || carte.obtenir(joueur.getX(), joueur.getY()) != 0) {
            throw new AssertionError("La torche eteinte continue d'eclairer.");
        }
    }

    private static void verifierTir() {
        Room salle = new Room("Cible",
                "#########",
                "#.......#",
                "#.......#",
                "#.......#",
                "#########");
        World monde = new World();
        monde.ajouterSalle(salle, 0, 0);
        Personnage cible = new Personnage("Cible", 5.5, 2.5, Color.RED);
        monde.ajouterObjet(cible);
        Joueur joueur = new Joueur(monde, 2.5, 2.5, 0);
        CalculMoteur moteur = new CalculMoteur();
        if (!moteur.tirer(joueur) || monde.getObjets().contains(cible)) {
            throw new AssertionError("Un tir vise ne tue pas le personnage.");
        }
        BufferedImage renduEclat = new BufferedImage(960, 600, BufferedImage.TYPE_INT_RGB);
        dessiner(moteur, renduEclat, joueur);
        if (compterPixelsVerts(renduEclat) < 3) {
            throw new AssertionError("La mort du personnage ne produit pas d'eclat vert.");
        }
        moteur.actualiser(0.5);
        dessiner(moteur, renduEclat, joueur);
        if (compterPixelsVerts(renduEclat) != 0) {
            throw new AssertionError("L'eclat vert ne disparait pas apres son animation.");
        }

        Room couloir = new Room("Couloir masque",
                "#########",
                "#.......#",
                "#..#....#",
                "#.......#",
                "#########");
        World mondeMasque = new World();
        mondeMasque.ajouterSalle(couloir, 0, 0);
        Personnage protege = new Personnage("Protege", 5.5, 2.5, Color.RED);
        mondeMasque.ajouterObjet(protege);
        Joueur joueurMasque = new Joueur(mondeMasque, 1.5, 2.5, 0);
        if (new CalculMoteur().tirer(joueurMasque)
                || !mondeMasque.getObjets().contains(protege)) {
            throw new AssertionError("Un tir traverse un mur.");
        }

        Room hall = new Room("Hall", "#####", "#...#", "#...D", "#...#", "#####");
        Room crypte = new Room("Crypte", "#####", "#...#", "D...#", "#...#", "#####");
        World mondePorte = new World();
        mondePorte.ajouterSalle(hall, 0, 0);
        mondePorte.ajouterSalle(crypte, 4, 0);
        Door porte = mondePorte.connecter(hall, 4, 2, crypte, 0, 2);
        porte.basculer();
        Personnage derrierePorte = new Personnage("Derriere porte",
                6.5, 2.5, Color.RED);
        mondePorte.ajouterObjet(derrierePorte);
        Joueur joueurPorte = new Joueur(mondePorte, 2.5, 2.5, 0);
        if (new CalculMoteur().tirer(joueurPorte)
                || !mondePorte.getObjets().contains(derrierePorte)) {
            throw new AssertionError("Un tir traverse une porte fermee.");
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
        joueur.basculerTorche();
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
        Room salleClaire = new Room("Claire",
                "#######",
                "#.....#",
                "#.....#",
                "#.....#",
                "#######");
        World mondeClair = new World();
        mondeClair.ajouterSalle(salleClaire, 0, 0);
        mondeClair.ajouterObjet(Objet3D.torche(2.5, 2.5, 0.72));
        CarteLumiere lumiereRenforcee = new CarteLumiere(mondeClair);
        if (((lumiereRenforcee.obtenirSurSurface(4.5, 2.5) >>> 16) & 0xff) < 100) {
            throw new AssertionError("L'eclairage ambiant renforce reste trop faible.");
        }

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

    private static int compterPixelsVerts(BufferedImage image) {
        int pixelsVerts = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color couleur = new Color(image.getRGB(x, y));
                if (couleur.getGreen() > 150
                        && couleur.getGreen() > couleur.getRed() * 1.25
                        && couleur.getGreen() > couleur.getBlue() * 1.15) {
                    pixelsVerts++;
                }
            }
        }
        return pixelsVerts;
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
