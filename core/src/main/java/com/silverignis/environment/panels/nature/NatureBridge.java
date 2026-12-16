package com.silverignis.environment.panels.nature;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.panels.nature.NatureLayout.Connection;
import com.silverignis.environment.panels.nature.NatureLayout.Edge;
import com.silverignis.environment.panels.nature.NatureLayout.Tile;

/** A low moss strip with a curved vine on top. Built only when the Nature batch changes. */
final class NatureBridge {
    private static final int SEGMENTS = 10;
    // Each cross-section runs from the moss edge up over the vine and back down.
    // Duplicate both seams so the style ID never interpolates between moss and vine.
    private static final float[] ACROSS = {-1, -.55f, -.23f, -.23f, -.16f, 0, .16f, .23f, .23f, .55f, 1};
    private static final float[] RISE = {0, .005f, .009f, .009f, .033f, .042f, .033f, .009f, .009f, .005f, 0};
    static final int VERTICES = (SEGMENTS + 1) * ACROSS.length;

    static float lengthwise(int vertex) {
        return 1f - (vertex / ACROSS.length) / (float) SEGMENTS;
    }

    private final Vector3[] moss;
    private final float[] ground, vine;
    private final int position, normal;
    private final Vector3 start = new Vector3();
    private final Vector3 end = new Vector3();

    NatureBridge(Vector3[] moss, float[] ground, float[] vine, int position, int normal) {
        this.moss = moss;
        this.ground = ground;
        this.vine = vine;
        this.position = position;
        this.normal = normal;
    }

    /** Land in actual moss on each reflected tile, avoiding the authored holes. */
    private void land(Vector3 result, Tile tile, float x, float z) {
        float cx = Battlefield.floorX(tile.column());
        float cz = Battlefield.floorZ(tile.row());
        float best = Float.POSITIVE_INFINITY;
        for (Vector3 point : moss) {
            float px = cx + (tile.mirrorX() ? -point.x : point.x);
            float pz = cz + (tile.mirrorZ() ? -point.z : point.z);
            float distance = (px - x) * (px - x) + (pz - z) * (pz - z);
            if (distance < best) {
                result.set(px, point.y, pz);
                best = distance;
            }
        }
    }

    void append(Tile from, Tile to, Connection link, FloatArray vertices, ShortArray indices) {
        boolean east = link.edge() == Edge.EAST;
        float x = Battlefield.floorX((from.column() + to.column()) * .5f) + (east ? 0 : link.offset());
        float z = Battlefield.floorZ((from.row() + to.row()) * .5f) + (east ? link.offset() : 0);
        float dx = east ? .19f : 0;
        float dz = east ? 0 : -.19f;
        land(start, from, x - dx, z - dz);
        land(end, to, x + dx, z + dz);

        int stride = ground.length;
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = (float) i / SEGMENTS;
            float arc = 4 * t * (1 - t);
            float centerX = start.x + (end.x - start.x) * t;
            float centerZ = start.z + (end.z - start.z) * t;
            float baseY = start.y + (end.y - start.y) * t - .003f + .009f * arc;
            float radius = .096f * link.width() * (.15f + .85f * arc);
            for (int j = 0; j < ACROSS.length; j++) {
                float lateral = link.bend() * arc + ACROSS[j] * radius;
                int offset = vertices.size;
                // Reuse complete GLB records to retain the palette and shader style without
                // depending on the loader's packed color representation.
                vertices.addAll(j >= 3 && j <= 7 ? vine : ground);
                float[] data = vertices.items;
                data[offset + position] = centerX + (east ? 0 : lateral);
                data[offset + position + 1] = baseY + RISE[j] * arc * link.width();
                data[offset + position + 2] = centerZ + (east ? lateral : 0);
                float slope = j == 3 || j == 4 ? -.94f : j == 6 || j == 7 ? .94f : ACROSS[j] * .25f;
                data[offset + normal] = east ? 0 : slope;
                data[offset + normal + 1] = (float) Math.sqrt(1 - slope * slope);
                data[offset + normal + 2] = east ? slope : 0;
                if (i > 0 && j > 0 && ACROSS[j] != ACROSS[j - 1]) {
                    int b = offset / stride;
                    int a = b - ACROSS.length;
                    indices.add((short) (a - 1), (short) (b - 1), (short) b);
                    indices.add((short) (a - 1), (short) b, (short) a);
                }
            }
        }
    }
}
