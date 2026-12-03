package moteur;

import java.util.ArrayList;
import java.util.List;

public final class World {
    private final List<Room> salles = new ArrayList<Room>();

    public void ajouterSalle(Room salle) {
        if (salle == null || salles.contains(salle)) {
            throw new IllegalArgumentException("La salle est invalide ou deja presente dans le monde.");
        }
        salles.add(salle);
    }

    public Room getPremiereSalle() {
        if (salles.isEmpty()) {
            throw new IllegalStateException("Le monde ne contient aucune salle.");
        }
        return salles.get(0);
    }

    public Door connecter(Room salleA, int xA, int yA, Room salleB, int xB, int yB) {
        if (!salles.contains(salleA) || !salles.contains(salleB)) {
            throw new IllegalArgumentException("Les deux salles doivent appartenir au monde.");
        }
        if ((salleA == salleB && xA == xB && yA == yB)
                || salleA.getTuile(xA, yA) != 'D' || salleA.getPorte(xA, yA) != null
                || salleB.getTuile(xB, yB) != 'D' || salleB.getPorte(xB, yB) != null) {
            throw new IllegalArgumentException("Chaque extremite doit etre une porte libre distincte.");
        }
        if (salleA.getAxePorte(xA, yA) != salleB.getAxePorte(xB, yB)) {
            throw new IllegalArgumentException("Les deux portes doivent avoir la meme orientation.");
        }
        Door porte = new Door(salleA, xA, yA, salleB, xB, yB);
        salleA.ajouterPorte(xA, yA, porte);
        salleB.ajouterPorte(xB, yB, porte);
        return porte;
    }

    public static World creerMondeDemo() {
        World monde = new World();
        Room entree = new Room("Entree",
                "###########",
                "#.........#",
                "#.........#",
                "#.........#",
                "####D######",
                "#.........#",
                "#.........#",
                "#.........#",
                "###########");
        Room grandeSalle = new Room("Grande salle",
                "###########",
                "#.........#",
                "#..##.....#",
                "#.........#",
                "####D######",
                "#.........#",
                "#.....##..#",
                "#.........#",
                "###########");
        monde.ajouterSalle(entree);
        monde.ajouterSalle(grandeSalle);
        monde.connecter(entree, 4, 4, grandeSalle, 4, 4);
        return monde;
    }
}
