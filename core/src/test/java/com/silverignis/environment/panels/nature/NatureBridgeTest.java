package com.silverignis.environment.panels.nature;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.panels.nature.NatureLayout.Connection;
import com.silverignis.environment.panels.nature.NatureLayout.Edge;
import com.silverignis.environment.panels.nature.NatureLayout.Tile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NatureBridgeTest {
    @Test
    void bothAxesReachReflectedMossAndPreserveDiscreteStylesAtTheIndexLimit() {
        Vector3[] moss = { new Vector3(.49f, .036f, -.43f) };
        float[] ground = new float[7];
        float[] vine = ground.clone();
        vine[6] = 2;
        NatureBridge bridge = new NatureBridge(moss, ground, vine, 0, 3);
        for (Edge edge : Edge.values()) {
            boolean east = edge == Edge.EAST;
            Tile a = new Tile(2, 1, false, false, List.of(), List.of());
            Tile b = new Tile(east ? 3 : 2, east ? 1 : 2, east, !east, List.of(), List.of());
            FloatArray vertices = new FloatArray();
            int base = NatureBatch.MAX_VERTICES - NatureBridge.VERTICES;
            vertices.setSize(base * 7);
            ShortArray indices = new ShortArray();
            bridge.append(a, b, new Connection(edge, .12f, .035f, .82f), vertices, indices);
            assertEquals(NatureBatch.MAX_VERTICES * 7, vertices.size);
            assertEquals(NatureBatch.MAX_VERTICES - 1, Short.toUnsignedInt(indices.get(indices.size - 2)));
            for (int i = 0; i < indices.size; i += 3) {
                int first = Short.toUnsignedInt(indices.get(i));
                for (int j = 0; j < 3; j++) {
                    int v = Short.toUnsignedInt(indices.get(i + j));
                    assertTrue(v >= base);
                    assertEquals(vertices.get(first * 7 + 6), vertices.get(v * 7 + 6));
                    assertTrue(vertices.get(v * 7 + 1) > .03f);
                }
            }
            int axis = east ? 0 : 2;
            float x = east ? Battlefield.floorX(2) : Battlefield.floorZ(1);
            float y = east ? Battlefield.floorX(3) : Battlefield.floorZ(2);
            float offset = east ? .49f : -.43f;
            assertEquals(x + offset, vertices.get(base * 7 + axis), .0001f);
            assertEquals(y - offset, vertices.get(vertices.size - 7 + axis), .0001f);
        }
    }
}
