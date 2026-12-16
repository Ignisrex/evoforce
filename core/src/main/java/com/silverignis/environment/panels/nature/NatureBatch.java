package com.silverignis.environment.panels.nature;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.panels.nature.NatureLayout.Placement;
import com.silverignis.environment.panels.nature.NatureLayout.Plant;
import com.silverignis.environment.panels.nature.NatureLayout.Tile;
import net.mgsx.gltf.loaders.glb.GLBLoader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;

/** CPU copies of the anchored models and reusable GPU pages for the current board. */
public final class NatureBatch implements Disposable {
    static final int MAX_VERTICES = 1 << 16;

    private record Source(Matrix4 anchor, float[] vertices, short[] indices) {}

    private final EnumMap<Plant, Source> sources = new EnumMap<>(Plant.class);
    private final NatureBridge bridge;
    private final Tile[][] grid = new Tile[Battlefield.COLS][Battlefield.ROWS];
    private final VertexAttributes format;
    private final int stride, position, normal, style, cells, blade;
    private final List<Mesh> pages = new ArrayList<>();
    private int active;

    // One staging buffer, reused even when the full board needs multiple pages.
    private final FloatArray vertices = new FloatArray();
    private final ShortArray indices = new ShortArray();
    private final Matrix4 tileTransform = new Matrix4();
    private final Matrix4 transform = new Matrix4();
    private final Matrix3 normalTransform = new Matrix3();
    private final Vector3 vector = new Vector3();

    public NatureBatch() {
        var asset = new GLBLoader().load(Gdx.files.internal("models/panels/nature_panel.glb"));
        try {
            var model = asset.scene.model;
            model.calculateTransforms();
            VertexAttributes original = model.meshes.first().getVertexAttributes();
            VertexAttribute[] attributes = new VertexAttribute[original.size() + 1];
            for (int i = 0; i < original.size(); i++) attributes[i] = original.get(i).copy();
            attributes[original.size()] = new VertexAttribute(VertexAttributes.Usage.Generic, 2, "a_cells");
            format = new VertexAttributes(attributes);
            stride = format.vertexSize / Float.BYTES;
            cells = offset("a_cells", 2);
            blade = offset("a_texCoord0", 2);
            position = offset("a_position", 3);
            normal = offset("a_normal", 3);
            style = offset("a_texCoord1", 2);
            for (Plant plant : Plant.values()) {
                var anchor = model.getNode("Anchor_" + plant.node);
                if (anchor == null || anchor.getChildCount() != 1) {
                    throw new IllegalArgumentException("Missing Nature anchor for " + plant);
                }
                var node = anchor.getChild(0);
                if (!plant.node.equals(node.id) || node.parts.size != 1) {
                    throw new IllegalArgumentException("Invalid Nature model " + plant);
                }
                var part = node.parts.first().meshPart;
                Mesh mesh = part.mesh;
                if (!original.equals(mesh.getVertexAttributes()) || part.primitiveType != GL20.GL_TRIANGLES
                        || mesh.getNumVertices() > MAX_VERTICES || mesh.getNumIndices() == 0) {
                    throw new IllegalArgumentException("Incompatible Nature geometry for " + plant);
                }
                float[] data = new float[mesh.getNumVertices() * stride];
                short[] faces = new short[part.size];
                // Expand once at load. Ordinary vertices use their tile twice, bridges use both endpoints.
                int originalStride = original.vertexSize / Float.BYTES;
                float[] raw = new float[mesh.getNumVertices() * originalStride];
                mesh.getVertices(raw);
                for (int i = 0; i < mesh.getNumVertices(); i++) {
                    System.arraycopy(raw, i * originalStride, data, i * stride, originalStride);
                }
                mesh.getIndices(part.offset, part.size, faces, 0);
                sources.put(plant, new Source(node.globalTransform.cpy(), data, faces));
            }
            Source moss = sources.get(Plant.MOSS);
            Vector3[] points = new Vector3[moss.vertices.length / stride];
            for (int i = 0; i < points.length; i++) {
                int p = i * stride + position;
                points[i] = new Vector3(moss.vertices[p], moss.vertices[p + 1], moss.vertices[p + 2])
                    .mul(moss.anchor);
            }
            bridge = new NatureBridge(points, sample(moss, 0), sample(sources.get(Plant.CREEPER), 2),
                position, normal);
        } finally {
            asset.dispose();
        }
    }

    /** Pick an upward-facing sample of a specific Blender Style, excluding attached leaves. */
    private float[] sample(Source source, int id) {
        int best = -1;
        for (int i = 0; i < source.vertices.length; i += stride) {
            if (source.vertices[i + style] != id) continue;
            if (best < 0 || source.vertices[i + normal + 1] > source.vertices[best + normal + 1]) best = i;
        }
        if (best < 0) throw new IllegalArgumentException("Missing Nature style " + id);
        float[] sample = Arrays.copyOfRange(source.vertices, best, best + stride);
        // Negative palette marks a fixed connector. Both sides of a seam must move together.
        sample[style + 1] = -1;
        return sample;
    }

    private int offset(String alias, int components) {
        for (var attr : format) {
            if (alias.equals(attr.alias) && attr.type == GL20.GL_FLOAT && attr.numComponents == components) {
                return attr.offset / Float.BYTES;
            }
        }
        throw new IllegalArgumentException("Invalid Nature vertex attribute " + alias);
    }

    public void rebuild(List<Tile> tiles) {
        active = 0;
        for (Tile[] column : grid) Arrays.fill(column, null);
        for (Tile tile : tiles) grid[tile.column()][tile.row()] = tile;
        for (Tile tile : tiles) {
            tileTransform.setToTranslation(Battlefield.floorX(tile.column()), 0, Battlefield.floorZ(tile.row()))
                .scale(tile.mirrorX() ? -1 : 1, 1, tile.mirrorZ() ? -1 : 1);
            int cell = NatureMotion.index(tile.column(), tile.row());
            for (Placement plant : tile.plants()) append(plant, tile.mirrorZ(), cell);
            for (var link : tile.connections()) {
                Tile neighbor = switch (link.edge()) {
                    case EAST -> grid[tile.column() + 1][tile.row()];
                    case NORTH -> grid[tile.column()][tile.row() + 1];
                };
                if (vertices.size / stride + NatureBridge.VERTICES > MAX_VERTICES) flush();
                int start = vertices.size;
                bridge.append(tile, neighbor, link, vertices, indices);
                for (int i = start; i < vertices.size; i += stride) {
                    vertices.items[i + cells] = cell;
                    vertices.items[i + cells + 1] = NatureMotion.index(neighbor.column(), neighbor.row());
                    vertices.items[i + blade + 1] = NatureBridge.lengthwise((i - start) / stride);
                }
            }
        }
        flush();
    }

    private void append(Placement plant, boolean mirrorZ, int cell) {
        Source source = sources.get(plant.plant());
        if (vertices.size / stride + source.vertices.length / stride > MAX_VERTICES) flush();
        int base = vertices.size / stride;
        int start = vertices.size;
        // Copy the whole interleaved record, including packed colors and wind weights.
        vertices.addAll(source.vertices);
        transform.set(tileTransform).translate(plant.x(), 0, plant.z()).mul(source.anchor);
        // Reflect the orchid's root with the moss, but keep its petals facing the battle camera.
        if (mirrorZ && plant.plant() == Plant.ORCHID) transform.scale(1, 1, -1);
        transform.rotate(Vector3.Y, plant.yaw()).scale(plant.scale(), plant.height(), plant.scale());
        normalTransform.set(transform).inv().transpose();
        float[] data = vertices.items;
        for (int i = start; i < vertices.size; i += stride) {
            int p = i + position;
            vector.set(data[p], data[p + 1], data[p + 2]).mul(transform);
            store(data, p);
            int n = i + normal;
            vector.set(data[n], data[n + 1], data[n + 2]).mul(normalTransform).nor();
            store(data, n);
            // UV1.x is the authored style. UV1.y is reserved for the runtime palette.
            data[i + style + 1] = plant.palette().ordinal();
            data[i + cells] = data[i + cells + 1] = cell;
        }
        for (short index : source.indices) indices.add((short) (base + Short.toUnsignedInt(index)));
    }

    private void store(float[] data, int i) {
        data[i] = vector.x;
        data[i + 1] = vector.y;
        data[i + 2] = vector.z;
    }

    private void flush() {
        if (indices.size == 0) return;
        int count = vertices.size / stride;
        Mesh mesh = active < pages.size() ? pages.get(active) : null;
        if (mesh == null || count > mesh.getMaxVertices() || indices.size > mesh.getMaxIndices()) {
            Mesh larger = new Mesh(false, MathUtils.nextPowerOfTwo(count),
                MathUtils.nextPowerOfTwo(indices.size), format);
            if (mesh == null) pages.add(larger);
            else pages.set(active, larger).dispose();
            mesh = larger;
        }
        mesh.setVertices(vertices.items, 0, vertices.size);
        mesh.setIndices(indices.items, 0, indices.size);
        active++;
        vertices.clear();
        indices.clear();
    }

    public void draw(ShaderProgram shader) {
        for (int i = 0; i < active; i++) pages.get(i).render(shader, GL20.GL_TRIANGLES);
    }

    @Override public void dispose() {
        for (Mesh mesh : pages) mesh.dispose();
    }
}
