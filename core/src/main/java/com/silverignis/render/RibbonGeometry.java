package com.silverignis.render;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Convert Blender's x,y,u,banded-v quads to indexed x,y,u,v,lane vertices. */
public final class RibbonGeometry {
    public record Segment(int lane, float u, float du, float x, float y, float dx, float dy) {}
    public record Bounds(float minX, float minY, float maxX, float maxY) {}

    private final float[] vertices;
    private final short[] indices;
    private final List<Segment> segments;
    private final Bounds bounds;

    private RibbonGeometry(float[] vertices, short[] indices, List<Segment> segments) {
        this.vertices = vertices;
        this.indices = indices;
        this.segments = List.copyOf(segments);
        float left = vertices[0], right = left, bottom = vertices[1], top = bottom;
        for (int i = 0; i < vertices.length; i += 5) {
            left = Math.min(left, vertices[i]);
            right = Math.max(right, vertices[i]);
            bottom = Math.min(bottom, vertices[i + 1]);
            top = Math.max(top, vertices[i + 1]);
        }
        bounds = new Bounds(left, bottom, right, top);
    }

    float[] vertices() { return vertices; }
    short[] indices() { return indices; }
    public List<Segment> segments() { return segments; }
    public Bounds bounds() { return bounds; }

    /** Keep the original draw order. Lane numbers can appear in any order. */
    public Segment segmentAt(int lane, float u) {
        for (Segment segment : segments) {
            if (segment.lane == lane && u >= segment.u && u <= segment.u + segment.du) return segment;
        }
        throw new IllegalArgumentException("No ribbon at lane " + lane + ", u=" + u);
    }

    static RibbonGeometry decode(byte[] bytes) {
        if (bytes.length % 64 != 0) throw new IllegalArgumentException("Incomplete ribbon quad");
        float[] data = new float[bytes.length / 4];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(data);
        return fromQuads(data);
    }


    static RibbonGeometry fromQuads(float[] source) {
        if (source.length == 0 || source.length % 16 != 0 || source.length / 4 > 65536) {
            throw new IllegalArgumentException("Expected whole quads addressable by unsigned short indices");
        }
        var segments = new ArrayList<Segment>();
        int count = source.length / 4;
        float[] vertices = new float[count * 5];
        short[] indices = new short[count / 4 * 6];
        for (int i = 0, j = 0, k = 0; i < count; i += 4) {
            int lane = (int) (source[4 * i + 3] / 2);
            for (int corner = 0; corner < 4; corner++) {
                int offset = 4 * (i + corner);
                float u = source[offset + 2];
                float v = source[offset + 3] - lane * 2f;
                if (!Float.isFinite(source[offset]) || !Float.isFinite(source[offset + 1])
                    || !(u >= 0 && u <= 1 && v >= 0 && v <= 1) || lane < 0) {
                    throw new IllegalArgumentException("Invalid ribbon vertex " + (i + corner));
                }
                vertices[j++] = source[offset];
                vertices[j++] = source[offset + 1];
                vertices[j++] = u;
                vertices[j++] = v;
                vertices[j++] = lane;
            }
            int a = 4 * i;
            float u = source[a + 2], next = source[a + 6];
            if (next <= u || source[a + 10] != next || source[a + 14] != u
                || source[a + 3] != source[a + 7] || source[a + 11] != source[a + 15]
                || Math.abs(source[a + 3] - source[a + 15]) != 1f) {
                throw new IllegalArgumentException("Expected two complete ribbon edges at vertex " + i);
            }
            float x = (source[a] + source[a + 12]) * .5f;
            float y = (source[a + 1] + source[a + 13]) * .5f;
            segments.add(new Segment(lane, u, next - u, x, y,
                (source[a + 4] + source[a + 8]) * .5f - x,
                (source[a + 5] + source[a + 9]) * .5f - y));
            // Same diagonal as SpriteBatch, including on mirrored casts.
            indices[k++] = (short) i;
            indices[k++] = (short) (i + 1);
            indices[k++] = (short) (i + 2);
            indices[k++] = (short) (i + 2);
            indices[k++] = (short) (i + 3);
            indices[k++] = (short) i;
        }
        return new RibbonGeometry(vertices, indices, segments);
    }
}
