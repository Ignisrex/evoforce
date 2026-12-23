package com.silverignis.render;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;

/** Local-space triangle geometry. The caller owns each returned Mesh. */
public final class MeshPrimitives {
    private MeshPrimitives() {}

    /** Dynamic XYZ, packed color and UV, shared by particles and attached sprite layers. */
    public static Mesh quads(int capacity) {
        if (capacity < 1 || capacity > 16384) throw new IllegalArgumentException("Quad index range");
        short[] indices = new short[capacity * 6];
        for (int i = 0, v = 0; i < indices.length; v += 4) {
            indices[i++] = (short) v;
            indices[i++] = (short) (v + 1);
            indices[i++] = (short) (v + 2);
            indices[i++] = (short) (v + 2);
            indices[i++] = (short) (v + 3);
            indices[i++] = (short) v;
        }
        return new Mesh(false, capacity * 4, indices.length, VertexAttribute.Position(),
            VertexAttribute.ColorPacked(), VertexAttribute.TexCoords(0)).setIndices(indices);
    }

    /** Expand the authored XY vertices onto a local XY plane, retaining normalized UV and lane. */
    public static Mesh ribbon(RibbonGeometry geometry) {
        float[] source = geometry.vertices();
        int count = source.length / 5;
        float[] vertices = new float[count * 6];
        for (int i = 0; i < count; i++) {
            System.arraycopy(source, i * 5, vertices, i * 6, 2);
            System.arraycopy(source, i * 5 + 2, vertices, i * 6 + 3, 3);
        }
        return new Mesh(true, count, geometry.indices().length, VertexAttribute.Position(),
            VertexAttribute.TexCoords(0), new VertexAttribute(Usage.Generic, 1, "a_lane"))
            .setVertices(vertices).setIndices(geometry.indices());
    }

    /** Open unit-radius tube along +X from 0 to 1. U runs along its length, V around it. */
    public static Mesh cylinder(int sides) {
        var geometry = cylinderData(sides);
        return new Mesh(true, geometry.vertices.length / 8, geometry.indices.length,
            VertexAttribute.Position(), VertexAttribute.Normal(), VertexAttribute.TexCoords(0))
            .setVertices(geometry.vertices).setIndices(geometry.indices);
    }

    record Geometry(float[] vertices, short[] indices) {}

    static Geometry cylinderData(int sides) {
        if (sides < 3 || sides > 32767) throw new IllegalArgumentException("Expected 3 to 32767 sides");
        float[] vertices = new float[(sides + 1) * 2 * 8];
        short[] indices = new short[sides * 6];
        int v = 0, j = 0;
        // Duplicate the seam at V=1 so no triangle interpolates across the texture wrap.
        for (int i = 0; i <= sides; i++) {
            double angle = i == sides ? 0 : Math.TAU * i / sides;
            float y = (float) Math.cos(angle), z = (float) Math.sin(angle);
            for (int x = 0; x <= 1; x++) {
                vertices[v++] = x;
                vertices[v++] = y;
                vertices[v++] = z;
                vertices[v++] = 0;
                vertices[v++] = y;
                vertices[v++] = z;
                vertices[v++] = x;
                vertices[v++] = (float) i / sides;
            }
            if (i == sides) break;
            int a = i * 2;
            indices[j++] = (short) a;
            indices[j++] = (short) (a + 2);
            indices[j++] = (short) (a + 1);
            indices[j++] = (short) (a + 1);
            indices[j++] = (short) (a + 2);
            indices[j++] = (short) (a + 3);
        }
        return new Geometry(vertices, indices);
    }
}
