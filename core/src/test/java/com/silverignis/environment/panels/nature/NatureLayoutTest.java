package com.silverignis.environment.panels.nature;

import com.silverignis.entities.Battlefield;
import com.silverignis.environment.panels.nature.NatureLayout.Plant;
import com.silverignis.environment.panels.nature.NatureLayout.Tile;
import com.silverignis.util.PanelGenerator;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static com.silverignis.entities.Battlefield.PanelType.*;
import static org.junit.jupiter.api.Assertions.*;

class NatureLayoutTest {
    private final Battlefield board = new Battlefield(PanelGenerator.generateMixedPanels());

    @Test
    void stableAcrossRegrowthAndIndependentOfOtherTiles() {
        var layout = new NatureLayout(42);
        List<Tile> original = layout.generate(board);
        assertEquals(8, original.size());
        assertEquals(original, new NatureLayout(42).generate(board));
        assertNotEquals(original, new NatureLayout(43).generate(board));
        board.setColumn(3, FIRE);
        assertEquals(original.stream().filter(t -> t.column() == 4).toList(), layout.generate(board));
        board.setColumn(4, NORMAL);
        assertTrue(layout.generate(board).isEmpty());
        board.setColumn(3, NATURE);
        board.setColumn(4, NATURE);
        assertEquals(original, layout.generate(board));
    }

    @Test
    void variedLayoutsStayWithinCompositionRules() {
        for (int c = 0; c < Battlefield.COLS; c++) board.setColumn(c, NATURE);
        var colors = EnumSet.noneOf(NatureLayout.Palette.class);
        boolean sawTendril = false, sawQuietTile = false;
        for (int seed = 0; seed < 64; seed++) {
            var tiles = new NatureLayout(seed).generate(board);
            assertEquals(Battlefield.COLS * Battlefield.ROWS, tiles.size());
            int lastBloom = -1;
            for (int c = 0; c < Battlefield.COLS; c++) {
                int bloom = -1;
                for (int r = 0; r < Battlefield.ROWS; r++) {
                    int index = c * Battlefield.ROWS + r;
                    Tile tile = tiles.get(index);
                    if (c > 0) assertDifferentReflection(tile, tiles.get(index - Battlefield.ROWS));
                    if (r > 0) assertDifferentReflection(tile, tiles.get(index - 1));
                    var seen = EnumSet.noneOf(Plant.class);
                    for (var p : tile.plants()) {
                        assertTrue(seen.add(p.plant()));
                        if (p.plant() == Plant.ORCHID) {
                            assertEquals(-1, bloom);
                            bloom = r;
                            colors.add(p.palette());
                        }
                    }
                    assertTrue(seen.containsAll(EnumSet.of(Plant.MOSS, Plant.CREEPER,
                        Plant.FAN, Plant.GRASS_0, Plant.GRASS_3)));
                    sawTendril |= seen.contains(Plant.TENDRIL);
                    sawQuietTile |= !seen.contains(Plant.TENDRIL);
                }
                assertTrue(bloom >= 0);
                if (c > 0) assertEquals(2, Math.abs(lastBloom - bloom));
                lastBloom = bloom;
            }
        }
        assertEquals(EnumSet.allOf(NatureLayout.Palette.class), colors);
        assertTrue(sawQuietTile && sawTendril);
    }

    @Test
    void eachSharedEdgeHasOneOwnerAndTheBorderStaysLighter() {
        for (int c = 0; c < Battlefield.COLS; c++) board.setColumn(c, NATURE);
        for (int seed = 0; seed < 64; seed++) {
            int borders = 0;
            for (Tile tile : new NatureLayout(seed).generate(board)) {
                var edges = EnumSet.noneOf(NatureLayout.Edge.class);
                for (var link : tile.connections()) {
                    assertTrue(edges.add(link.edge()));
                    if (link.edge() == NatureLayout.Edge.EAST && tile.column() == 3) {
                        assertTrue(link.width() < .90f);
                        borders++;
                    } else {
                        assertTrue(link.width() >= .92f);
                    }
                }
                assertEquals(tile.row() < Battlefield.ROWS - 1, edges.contains(NatureLayout.Edge.NORTH));
                if (tile.column() != 3) {
                    assertEquals(tile.column() < Battlefield.COLS - 1, edges.contains(NatureLayout.Edge.EAST));
                }
            }
            assertEquals(3, borders);
        }
    }

    @Test
    void changingTheNeighborRemovesOnlyItsLinksAndRegrowthRestoresThem() {
        NatureLayout layout = new NatureLayout(42);
        var original = layout.generate(board);
        assertEquals(9, original.stream().mapToInt(t -> t.connections().size()).sum());
        board.setColumn(4, FIRE);
        for (Tile tile : layout.generate(board)) {
            Tile before = original.get(tile.row());
            assertEquals(before.plants(), tile.plants());
            assertEquals(before.connections().stream()
                .filter(link -> link.edge() == NatureLayout.Edge.NORTH).toList(), tile.connections());
        }
        board.setColumn(4, NATURE);
        assertEquals(original, layout.generate(board));
        board.setColumn(3, NORMAL);
        board.setColumn(4, NORMAL);
        board.setPanel(2, 1, NATURE);
        board.setPanel(3, 2, NATURE);
        assertTrue(layout.generate(board).stream().allMatch(t -> t.connections().isEmpty()));
    }

    private static void assertDifferentReflection(Tile a, Tile b) {
        assertTrue(a.mirrorX() != b.mirrorX() || a.mirrorZ() != b.mirrorZ());
    }
}
