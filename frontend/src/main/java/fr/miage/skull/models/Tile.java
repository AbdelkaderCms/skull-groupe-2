package fr.miage.skull.models;

/**
 * Une tuile conserve son identifiant, même lorsque plusieurs tuiles ont le même rôle.
 */
public enum Tile {
    CRANE(0),
    FLEUR_1(1),
    FLEUR_2(2),
    FLEUR_3(3);

    private final int id;

    Tile(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public String nom() {
        return this == CRANE ? "Crâne" : "Fleur " + id;
    }

    public String symbole() {
        return this == CRANE ? "☠" : "✿";
    }

    public static Tile depuisId(int id) {
        return switch (id) {
            case 0 -> CRANE;
            case 1 -> FLEUR_1;
            case 2 -> FLEUR_2;
            case 3 -> FLEUR_3;
            default -> throw new IllegalArgumentException("Identifiant de tuile invalide : " + id);
        };
    }
}
