package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.silverignis.render.WorldRenderer.WorldMesh;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.SceneAsset;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Owns one GLB per path for the lifetime of a scene. Placements and draw lists borrow its meshes. */
public final class GlbAssets implements Disposable {
    private final Map<String, SceneAsset> assets = new HashMap<>();

    public ModelInstance place(String path, Matrix4 transform) {
        var asset = assets.computeIfAbsent(path, GlbAssets::load);
        return new ModelInstance(asset.scene.model, transform);
    }

    private static SceneAsset load(String path) {
        try {
            return new GLBLoader().load(Gdx.files.internal(path));
        } catch (RuntimeException failure) {
            throw new GdxRuntimeException("Cannot load GLB " + path, failure);
        }
    }

    /** Snapshot a rigid placement once. The Java material replaces the imported surface material. */
    public static void collectStatic(ModelInstance instance, MeshMaterial material, List<WorldMesh> output) {
        instance.calculateTransforms();
        for (Node node : instance.nodes) collect(instance.transform, node, material, output);
    }

    private static void collect(Matrix4 placement, Node node, MeshMaterial material, List<WorldMesh> output) {
        Matrix4 world = new Matrix4(placement).mul(node.globalTransform);
        for (var part : node.parts) {
            if (!part.enabled) continue;
            var range = part.meshPart;
            if (part.bones != null || range.primitiveType != GL20.GL_TRIANGLES) {
                throw new IllegalArgumentException("Expected rigid triangles at GLB node " + node.id);
            }
            material.validate(range.mesh.getVertexAttributes());
            output.add(new WorldMesh(range.mesh, material, world, range.offset, range.size));
        }
        for (Node child : node.getChildren()) collect(placement, child, material, output);
    }

    @Override public void dispose() {
        for (SceneAsset asset : assets.values()) asset.dispose();
        assets.clear();
    }
}
