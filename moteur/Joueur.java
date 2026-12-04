package moteur;

import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class Joueur {
    private static final int[] TOUCHES_DIRECTION = {
            KeyEvent.VK_Z, KeyEvent.VK_Q, KeyEvent.VK_S, KeyEvent.VK_D
    };
    private static final int[] FREQUENCES_MUSICALES = { 262, 330, 392, 523 };
    private final Set<Integer> touches = new HashSet<Integer>();
    private final World monde;
    private final Random hasard = new Random();
    private final Objet3D torcheMain = Objet3D.torche(0, 0, 0.35);
    private final int[] touchesMelangees = TOUCHES_DIRECTION.clone();
    private Room salle;
    private double x;
    private double y;
    private double angle;
    private boolean torcheAllumee = true;
    private boolean torcheAvantSalleNoire = true;
    private int deplacementsMurs;
    private int indexMusique;
    private boolean musiqueResolue;
    private boolean enigmeResolue;
    private double cheminEntreeX;
    private double cheminEntreeY;
    private double vitesseGlisseX;
    private double vitesseGlisseY;
    private double delaiPorteFuyante;
    private String message = "";
    private double dureeMessage;
    private boolean partieTerminee;
    private int numeroSalleFixe = -1;

    public Joueur(World monde, double x, double y, double angle) {
        if (monde == null) {
            throw new IllegalArgumentException("Le monde du joueur ne peut pas etre nul.");
        }
        this.monde = monde;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.salle = monde.getSalleA(x, y, null);
        this.numeroSalleFixe = monde.getNumeroSalle(salle);
        if (salle.getTheme() == Room.Theme.DANS_LE_NOIR) {
            torcheAllumee = false;
        }
        placerTorcheMain();
        initialiserTheme(salle);
    }

    public Room getSalle() {
        actualiserSalle();
        return salle;
    }

    World getMonde() {
        return monde;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getAngle() {
        return angle;
    }

    String getMessage() {
        return dureeMessage > 0 ? message : "";
    }

    boolean isMusiqueResolue() {
        return musiqueResolue;
    }

    boolean isEnigmeResolue() {
        return enigmeResolue;
    }

    public boolean isTorcheAllumee() {
        actualiserSalle();
        return torcheAllumee;
    }

    public void basculerTorche() {
        actualiserSalle();
        if (salle.getTheme() == Room.Theme.DANS_LE_NOIR) {
            torcheAllumee = false;
            return;
        }
        torcheAllumee = !torcheAllumee;
        torcheAvantSalleNoire = torcheAllumee;
    }

    Objet3D getSourceTorche() {
        actualiserSalle();
        return torcheAllumee ? torcheMain : null;
    }

    BufferedImage getImageTorche() {
        return torcheMain.getImage();
    }

    void definirTouche(int touche, boolean enfoncee) {
        if (enfoncee) {
            touches.add(touche);
        } else {
            touches.remove(touche);
        }
    }

    void actualiser(double deltaSecondes) {
        if (partieTerminee || deltaSecondes <= 0 || !Double.isFinite(deltaSecondes)) {
            return;
        }
        Room salleCourante = getSalle();
        dureeMessage = Math.max(0, dureeMessage - deltaSecondes);
        delaiPorteFuyante = Math.max(0, delaiPorteFuyante - deltaSecondes);
        if (dureeMessage == 0) {
            message = "";
        }
        if (salleCourante.getTheme() != Room.Theme.VISION_UNIQUE) {
            if (toucheEnfoncee(KeyEvent.VK_LEFT)) {
                angle -= 2.4 * deltaSecondes;
            }
            if (toucheEnfoncee(KeyEvent.VK_RIGHT)) {
                angle += 2.4 * deltaSecondes;
            }
        } else if (toucheEnfoncee(KeyEvent.VK_LEFT)
                || toucheEnfoncee(KeyEvent.VK_RIGHT)) {
            afficherMessage("Vision unique : la camera est verrouillee.", 1.0);
        }
        if (salleCourante.getTheme() == Room.Theme.TOURS_ET_DETOURS) {
            angle += 1.45 * deltaSecondes;
        }
        placerTorcheMain();

        double avant = (toucheDirection(0) ? 1 : 0) - (toucheDirection(2) ? 1 : 0);
        double cote = (toucheDirection(3) ? 1 : 0) - (toucheDirection(1) ? 1 : 0);
        if (salleCourante.getTheme() == Room.Theme.DEPLACEMENTS_RESTREINTS) {
            avant = Math.max(0, avant);
            cote = Math.max(0, cote);
        }
        if (salleCourante.getTheme() == Room.Theme.INVERSE) {
            avant = -avant;
        }
        double longueur = Math.hypot(avant, cote);
        double directionX = longueur == 0 ? 0
                : (Math.cos(angle) * avant - Math.sin(angle) * cote) / longueur;
        double directionY = longueur == 0 ? 0
                : (Math.sin(angle) * avant + Math.cos(angle) * cote) / longueur;
        double vitesse = toucheEnfoncee(KeyEvent.VK_SHIFT) ? 5.2 : 3.2;
        if (salleCourante.getTheme() == Room.Theme.RALENTISSEMENT) {
            vitesse *= 0.32;
        }

        double ancienX = x;
        double ancienY = y;
        if (salleCourante.getTheme() == Room.Theme.PATINAGE_ARTISTIQUE) {
            if (longueur > 0) {
                vitesseGlisseX += directionX * 4.0 * deltaSecondes;
                vitesseGlisseY += directionY * 4.0 * deltaSecondes;
            } else {
                double frein = Math.pow(0.10, deltaSecondes);
                vitesseGlisseX *= frein;
                vitesseGlisseY *= frein;
            }
            double vitesseGlisse = Math.hypot(vitesseGlisseX, vitesseGlisseY);
            if (vitesseGlisse > 3.4) {
                vitesseGlisseX *= 3.4 / vitesseGlisse;
                vitesseGlisseY *= 3.4 / vitesseGlisse;
            }
            deplacer(vitesseGlisseX * deltaSecondes, 0);
            deplacer(0, vitesseGlisseY * deltaSecondes);
            if (Math.abs(x - ancienX) < 1.0e-8) {
                vitesseGlisseX *= -0.22;
            }
            if (Math.abs(y - ancienY) < 1.0e-8) {
                vitesseGlisseY *= -0.22;
            }
        } else if (longueur > 0) {
            double distance = vitesse * deltaSecondes;
            double dx = directionX * distance;
            double dy = directionY * distance;
            deplacer(dx, 0);
            deplacer(0, dy);
        }

        if (salleCourante.getTheme() == Room.Theme.SEISME
                && (x != ancienX || y != ancienY)) {
            ajouterDeplacementSeisme(directionX, directionY,
                    Math.max(0.08, vitesse * deltaSecondes * 0.65));
        }
        if (salleCourante.getTheme() == Room.Theme.PORTE_FUYANTE
                && longueur > 0 && delaiPorteFuyante == 0
                && monde.getDistancePorteLaPlusProche(salleCourante, x, y) < 5.0
                && monde.getDistancePorteLaPlusProche(
                        salleCourante, x, y) < monde.getDistancePorteLaPlusProche(
                                salleCourante, ancienX, ancienY)) {
            Door porte = monde.getPorteLaPlusProche(salleCourante, x, y);
            if (porte != null) {
                porte.faireFuirOuverture();
                delaiPorteFuyante = 0.28;
                afficherMessage("La porte s'eloigne quand tu t'en approches !", 1.0);
            }
        }
        placerTorcheMain();
        torcheMain.actualiser(deltaSecondes);
    }

    private boolean toucheDirection(int indexLogique) {
        int touche = salle.getTheme() == Room.Theme.CONFUSION
                ? touchesMelangees[indexLogique] : TOUCHES_DIRECTION[indexLogique];
        return toucheEnfoncee(touche);
    }

    private void ajouterDeplacementSeisme(double directionX, double directionY,
            double distance) {
        int directionInverse;
        if (Math.abs(directionX) >= Math.abs(directionY)) {
            directionInverse = directionX >= 0 ? 2 : 3;
        } else {
            directionInverse = directionY >= 0 ? 0 : 1;
        }
        int choix = hasard.nextInt(3);
        if (choix >= directionInverse) {
            choix++;
        }
        switch (choix) {
            case 0:
                deplacer(0, -distance);
                break;
            case 1:
                deplacer(0, distance);
                break;
            case 2:
                deplacer(-distance, 0);
                break;
            default:
                deplacer(distance, 0);
                break;
        }
        afficherMessage("Seisme ! Le sol t'entraine.", 0.7);
    }

    private void placerTorcheMain() {
        double directionX = Math.cos(angle);
        double directionY = Math.sin(angle);
        torcheMain.placerA(x + directionX * 0.35 + Math.sin(angle) * 0.2,
                y + directionY * 0.35 - Math.cos(angle) * 0.2);
    }

    void basculerPorte(Door porte) {
        int caseX = (int) Math.floor(x);
        int caseY = (int) Math.floor(y);
        if (porte == null || porte.estDetruite()
                || porte.estOuverte() && monde.getPorte(caseX, caseY) == porte) {
            return;
        }
        if (porte.estVerrouillee()) {
            afficherMessage(salle.getTheme() == Room.Theme.CHEMIN_UNIQUE
                    ? "Porte blindee : clic droit pour tirer une roquette."
                    : "La porte est verrouillee. Resous l'enigme.", 2.0);
            return;
        }
        boolean ouverture = !porte.estOuverte();
        porte.basculer();
        if (ouverture && porte.estOuverte()
                && porte.relieTheme(Room.Theme.TELEPORTATION)) {
            if (!monde.teleporterVersTheme(this, Room.Theme.CHEMIN_UNIQUE)) {
                afficherMessage("La salle Chemin unique est introuvable.", 2.0);
            } else {
                afficherMessage("Teleportation vers Chemin unique !", 2.0);
            }
        }
    }

    void tirerRocket(Door porte) {
        if (porte == null) {
            afficherMessage("La roquette n'a touche aucune porte.", 1.0);
            return;
        }
        if (porte.casser()) {
            afficherMessage("BOUM ! La porte blindee est detruite.", 2.0);
            return;
        }
        afficherMessage("Cette porte ne peut pas etre detruite.", 1.0);
    }

    void repondreEnigme(int reponse) {
        if (salle.getTheme() != Room.Theme.RENDEZ_VOUS_EN_PRISON || enigmeResolue) {
            return;
        }
        if (reponse == 4) {
            enigmeResolue = true;
            monde.verrouillerPortesSalle(salle, false);
            afficherMessage("Exact ! La porte de la prison est deverrouillee.", 3.0);
        } else {
            afficherMessage("Faux. Combien de cotes a une salle carree ? Appuie sur 4.", 2.5);
        }
    }

    void teleporterA(double nouvelleX, double nouvelleY, double nouvelAngle) {
        x = nouvelleX;
        y = nouvelleY;
        angle = nouvelAngle;
        placerTorcheMain();
        actualiserSalle();
    }

    void afficherMessage(String texte, double duree) {
        message = texte;
        dureeMessage = duree;
    }

    private void jouerNoteCase(int caseX, int caseY) {
        int origineX = monde.getOrigineX(salle);
        int origineY = monde.getOrigineY(salle);
        int localX = caseX - origineX;
        int localY = caseY - origineY;
        int note = -1;
        if (localX == 2 && localY == 4) {
            note = 0;
        } else if (localX == 4 && localY == 2) {
            note = 1;
        } else if (localX == 6 && localY == 4) {
            note = 2;
        } else if (localX == 4 && localY == 6) {
            note = 3;
        }
        if (note < 0 || musiqueResolue) {
            return;
        }
        AudioJeu.jouerNote(FREQUENCES_MUSICALES[note]);
        int[] sequence = { 0, 2, 1, 3 };
        if (note != sequence[indexMusique]) {
            indexMusique = 0;
            AudioJeu.jouerMelodie(new int[] {
                    FREQUENCES_MUSICALES[0], FREQUENCES_MUSICALES[2],
                    FREQUENCES_MUSICALES[1], FREQUENCES_MUSICALES[3]
            });
            afficherMessage("Mauvaise note : ecoute et recommence la melodie.", 2.0);
            return;
        }
        indexMusique++;
        if (indexMusique == sequence.length) {
            musiqueResolue = true;
            monde.verrouillerPortesSalle(salle, false);
            afficherMessage("Melodie reproduite ! Les portes sont deverrouillees.", 3.0);
        } else {
            afficherMessage("Note correcte (" + indexMusique + "/4).", 0.8);
        }
    }

    private void activerPorteMouvante(int caseX, int caseY) {
        int origineX = monde.getOrigineX(salle);
        int origineY = monde.getOrigineY(salle);
        int localX = caseX - origineX;
        int localY = caseY - origineY;
        if ((localX == 2 || localX == 6) && (localY == 2 || localY == 6)) {
            Door porte = monde.getPorteLaPlusProche(salle, x, y);
            if (porte != null) {
                porte.deplacerOuverture(localX < 4 ? -0.11 : 0.11);
                afficherMessage("La porte a glisse le long du mur.", 1.0);
            }
        }
    }

    private void activerCaseTheme(Room salleDeplacement, int caseX, int caseY) {
        if (salleDeplacement.getTheme() == Room.Theme.CASES_MUSICALES) {
            jouerNoteCase(caseX, caseY);
        } else if (salleDeplacement.getTheme() == Room.Theme.PORTE_MOUVANTE) {
            activerPorteMouvante(caseX, caseY);
        }
    }

    private void initialiserTheme(Room nouvelleSalle) {
        Room.Theme theme = nouvelleSalle.getTheme();
        if (theme == Room.Theme.CONFUSION) {
            for (int i = touchesMelangees.length - 1; i > 0; i--) {
                int j = hasard.nextInt(i + 1);
                int temp = touchesMelangees[i];
                touchesMelangees[i] = touchesMelangees[j];
                touchesMelangees[j] = temp;
            }
            afficherMessage("Confusion : les touches ZQSD ont ete melangees.", 2.5);
        } else if (theme == Room.Theme.CASES_MUSICALES) {
            indexMusique = 0;
            musiqueResolue = false;
            monde.verrouillerPortesSalle(nouvelleSalle, true);
            AudioJeu.jouerMelodie(new int[] {
                    FREQUENCES_MUSICALES[0], FREQUENCES_MUSICALES[2],
                    FREQUENCES_MUSICALES[1], FREQUENCES_MUSICALES[3]
            });
            afficherMessage("Ecoute la melodie, puis rejoue-la sur les cases colorees.", 4.0);
        } else if (theme == Room.Theme.RENDEZ_VOUS_EN_PRISON) {
            enigmeResolue = false;
            monde.verrouillerPortesSalle(nouvelleSalle, true);
            afficherMessage("Enigme : combien de cotes a une salle carree ? Reponse avec 1-4.", 5.0);
        } else if (theme == Room.Theme.CHEMIN_UNIQUE) {
            cheminEntreeX = x;
            cheminEntreeY = y;
            afficherMessage("Suis l'axe central. Clic droit pour briser la porte blindee.", 4.0);
        } else if (theme == Room.Theme.TELEPORTATION) {
            afficherMessage("Ouvre la porte pour rejoindre Chemin unique.", 3.0);
        } else if (theme == Room.Theme.VISION_UNIQUE) {
            afficherMessage("Vision unique : ta camera ne peut plus tourner.", 3.0);
        } else {
            message = "";
            dureeMessage = 0;
        }
    }

    private boolean toucheEnfoncee(int touche) {
        return touches.contains(touche);
    }

    private void deplacer(double dx, double dy) {
        actualiserSalle();
        if (partieTerminee || salle.estFin()) return;
        Room salleDepart = salle;
        int ancienneCaseX = (int) Math.floor(x);
        int ancienneCaseY = (int) Math.floor(y);
        double nouveauX = x + dx;
        double nouveauY = y + dy;
        int caseX = (int) Math.floor(nouveauX);
        int caseY = (int) Math.floor(nouveauY);
        Room salleCible = monde.getSalleA(nouveauX, nouveauY, salle);
        int cibleFixe = monde.getNumeroSalle(salleCible);
        if (numeroSalleFixe == 48 && cibleFixe == 48 && (caseX != ancienneCaseX || caseY != ancienneCaseY)
                && monde.passageFixeAutorise(salle, monde.getSalleNumero(29))) {
            if (nouveauX > monde.getOrigineX(salle) + 6 && nouveauY > monde.getOrigineY(salle) + 6) {
                int x29 = (29 - 1) % 8, y29 = (29 - 1) / 8;
                x = x29 * 8 + 4.5; y = y29 * 8 + 4.5;
                numeroSalleFixe = 29; actualiserSalle(); return;
            }
        }
        if (salle.getTheme() == Room.Theme.CHEMIN_UNIQUE) {
            int origineX = monde.getOrigineX(salle);
            int origineY = monde.getOrigineY(salle);
            int localX = caseX - origineX;
            int localY = caseY - origineY;
            if (localX != 4 && localY != 4) {
                x = cheminEntreeX;
                y = cheminEntreeY;
                placerTorcheMain();
                afficherMessage("Hors du chemin ! Retour a l'entree.", 1.5);
                return;
            }
        }
        char tuile = monde.getTuile(caseX, caseY);
        if (monde.getTuile(ancienneCaseX, ancienneCaseY) == 'D'
                || tuile == 'D') {
            Door porteSeuil = monde.getPorte(tuile == 'D' ? caseX : ancienneCaseX,
                    tuile == 'D' ? caseY : ancienneCaseY);
            if (porteSeuil != null) {
                int axe = dx != 0 ? 0 : 1;
                double mouvementAxe = axe == 0 ? dx : dy;
                if (mouvementAxe != 0 && !porteSeuil.permetMouvement(axe, mouvementAxe)) return;
            }
        }

        if (tuile == '#') {
            return;
        }
        if (tuile == 'D') {
            Door porte = monde.getPorte(caseX, caseY);
            if (ancienneCaseX == caseX && ancienneCaseY == caseY) {
                x = nouveauX;
                y = nouveauY;
                actualiserSalle();
                return;
            }
            if (porte == null || !porte.estOuverte() || !porte.permetDepuis(salle)) {
                return;
            }
            int axeMouvement = dx != 0 ? 0 : 1;
            if (porte.getAxePassage() != axeMouvement) {
                return;
            }
            double ouverture = axeMouvement == 0 ? nouveauY - caseY : nouveauX - caseX;
            if (ouverture < porte.getBordOuvertureInferieur()
                    || ouverture > porte.getBordOuvertureSuperieur()) {
                return;
            }
        }
        x = nouveauX;
        y = nouveauY;
        actualiserSalle();
        numeroSalleFixe = monde.getNumeroSalle(salle);
        boolean nouvelleCase = ancienneCaseX != (int) Math.floor(x)
                || ancienneCaseY != (int) Math.floor(y);
        if (nouvelleCase && salle == salleDepart
                && salle.getTheme() == Room.Theme.MURS_MOUVANTS) {
            deplacementsMurs++;
            if (deplacementsMurs >= 2) {
                deplacementsMurs = 0;
                monde.deplacerMurs(salle, x, y);
            }
        } else if (salle != salleDepart) {
            deplacementsMurs = 0;
        }
        if (nouvelleCase) {
            activerCaseTheme(salle, (int) Math.floor(x), (int) Math.floor(y));
        }
    }

    private void actualiserSalle() {
        Room ancienneSalle = salle;
        Room nouvelleSalle = monde.getSalleA(x, y, salle);
        if (ancienneSalle == nouvelleSalle) {
            return;
        }
        boolean quitteSalleNoire = ancienneSalle != null
                && ancienneSalle.getTheme() == Room.Theme.DANS_LE_NOIR;
        boolean entreSalleNoire = nouvelleSalle.getTheme() == Room.Theme.DANS_LE_NOIR;
        salle = nouvelleSalle;
        if (nouvelleSalle.estFin()) {
            partieTerminee = true;
            afficherMessage("BOUM ! Fin de partie — STOP.", 1000000.0);
            return;
        }
        if (ancienneSalle != null
                && ancienneSalle.getTheme() == Room.Theme.CONFUSION
                && nouvelleSalle.getTheme() != Room.Theme.CONFUSION) {
            System.arraycopy(TOUCHES_DIRECTION, 0,
                    touchesMelangees, 0, TOUCHES_DIRECTION.length);
        }
        if (entreSalleNoire && !quitteSalleNoire) {
            torcheAvantSalleNoire = torcheAllumee;
            torcheAllumee = false;
        } else if (quitteSalleNoire) {
            torcheAllumee = torcheAvantSalleNoire;
        }
        deplacementsMurs = 0;
        initialiserTheme(nouvelleSalle);
    }
}
