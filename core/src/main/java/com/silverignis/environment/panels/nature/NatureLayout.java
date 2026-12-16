package com.silverignis.environment.panels.nature;

import com.silverignis.entities.Battlefield;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Cosmetic choices only. Transforms are relative to the GLB anchors, in floor units. */
public final class NatureLayout {
    public enum Plant {
        MOSS("Moss"), CREEPER("Creeper"), TENDRIL("Tendril"), FAN("Sorrel"),
        GRASS_0("Grass0"), GRASS_1("Grass1"), GRASS_2("Grass2"), GRASS_3("Grass3"),
        ORCHID("Moonveil");

        final String node;

        Plant(String node) { this.node = node; }
    }

    // Matches the palette indices in nature.vert.
    public enum Palette { VIOLET, CORAL, AQUA }

    public record Placement(Plant plant, float x, float z, float yaw, float scale,
                            float height, Palette palette) {}

    /** Each tile owns only its east and north edges. North is increasing row (negative world Z). */
    public enum Edge { EAST, NORTH }

    public record Connection(Edge edge, float offset, float bend, float width) {}

    public record Tile(int column, int row, boolean mirrorX, boolean mirrorZ, List<Placement> plants,
                       List<Connection> connections) {}

    private final long seed;
    private final int flowerRow;
    private final int paletteOffset;
    private final int openBorderRow;

    public NatureLayout(long seed) {
        this.seed = seed;
        var flowers = random(0, 0, "flower-pattern");
        flowerRow = flowers.nextInt(4);
        paletteOffset = flowers.nextInt(Palette.values().length);
        openBorderRow = random(0, 0, "territory-gap").nextInt(Battlefield.ROWS);
    }

    // A stable name isolates each stream from changes to enumeration or placement order.
    private SplittableRandom random(int c, int r, String key) {
        long cell = ((long) c << 32) | Integer.toUnsignedLong(r);
        return new SplittableRandom(seed ^ cell ^ (key.hashCode() * 0x9E3779B97F4A7C15L));
    }

    public List<Tile> generate(Battlefield board) {
        return generate(board, null);
    }

    public List<Tile> generate(Battlefield board, NatureMotion motion) {
        List<Tile> tiles = new ArrayList<>();
        for (int c = 0; c < Battlefield.COLS; c++) {
            for (int r = 0; r < Battlefield.ROWS; r++) {
                if (board.getPanel(c, r) == Battlefield.PanelType.NATURE || motion != null && motion.wilting(c, r)) {
                    tiles.add(tile(board, c, r));
                }
            }
        }
        return List.copyOf(tiles);
    }

    private List<Connection> connections(Battlefield board, int c, int r) {
        if (board.getPanel(c, r) != Battlefield.PanelType.NATURE) return List.of();
        List<Connection> edges = new ArrayList<>(2);
        if (c + 1 < Battlefield.COLS && board.getPanel(c + 1, r) == Battlefield.PanelType.NATURE) {
            boolean border = board.isPlayerSide(c) != board.isPlayerSide(c + 1);
            if (!border || r != openBorderRow) edges.add(connection(c, r, Edge.EAST, border));
        }
        if (r + 1 < Battlefield.ROWS && board.getPanel(c, r + 1) == Battlefield.PanelType.NATURE) {
            edges.add(connection(c, r, Edge.NORTH, false));
        }
        return List.copyOf(edges);
    }

    private Connection connection(int c, int r, Edge edge, boolean border) {
        var rng = random(c, r, "connection-" + edge);
        float width = rng.nextFloat(.92f, 1.08f) * (border ? .82f : 1f);
        return new Connection(edge, jitter(rng, .29f), jitter(rng, .055f), width);
    }

    private Tile tile(Battlefield board, int c, int r) {
        List<Placement> plants = new ArrayList<>();
        boolean bloom = r % 4 == (flowerRow + 2 * c) % 4;
        for (Plant plant : Plant.values()) {
            var rng = random(c, r, plant.node);
            // Long vines pivot near a corner. Keep yaw small to stay on the slab.
            switch (plant) {
                case MOSS -> plants.add(new Placement(plant, 0, 0, 0, 1, 1, Palette.VIOLET));
                case CREEPER -> plants.add(vary(plant, rng, .006f, 2, .96f, 1f));
                case TENDRIL -> {
                    if (rng.nextDouble() < .72) plants.add(vary(plant, rng, .008f, 2, .94f, 1f));
                }
                case FAN -> plants.add(vary(plant, rng, .025f, 28, .82f, 1.09f));
                case GRASS_0, GRASS_1, GRASS_2, GRASS_3 -> {
                    // Keep two groups as a baseline. The other two vary the density.
                    if (plant == Plant.GRASS_0 || plant == Plant.GRASS_3 || rng.nextDouble() < .70) {
                        plants.add(vary(plant, rng, .006f, 3, .96f, 1.02f));
                    }
                }
                case ORCHID -> {
                    if (bloom) {
                        Palette[] colors = Palette.values();
                        plants.add(new Placement(plant, jitter(rng, .018f), jitter(rng, .018f),
                            jitter(rng, 16), rng.nextFloat(.88f, 1.04f), rng.nextFloat(.90f, 1.05f),
                            colors[(paletteOffset + c) % colors.length]));
                    }
                }
            }
        }
        // Restrict each checkerboard parity to two reflections so neighbors cannot repeat.
        boolean mirrorX = random(c, r, "reflection").nextBoolean();
        boolean mirrorZ = mirrorX ^ ((c + r) % 2 == 0);
        return new Tile(c, r, mirrorX, mirrorZ, List.copyOf(plants), connections(board, c, r));
    }

    private static Placement vary(Plant plant, SplittableRandom rng, float offset, float yaw,
                                  float minScale, float maxScale) {
        return new Placement(plant, jitter(rng, offset), jitter(rng, offset), jitter(rng, yaw),
            rng.nextFloat(minScale, maxScale), rng.nextFloat(.92f, 1.08f), Palette.VIOLET);
    }

    private static float jitter(SplittableRandom rng, float range) {
        return rng.nextFloat(-range, range);
    }
}
