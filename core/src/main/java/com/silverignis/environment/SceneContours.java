package com.silverignis.environment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Batch ink for static, faceted meshes using the fixed battle camera. */
final class SceneContours {
    private static final Vector3 EYE = new Vector3(SceneCamera.CAM_X, SceneCamera.CAM_Y, SceneCamera.CAM_Z);

    // Match by position because a hard normal or vertex tint splits a GLB vertex.
    private record Edge(Vector3 a, Vector3 b) {}

    private enum Surface { STONE, CRYSTAL }

    static ModelInstance build(List<ModelInstance> stone, List<ModelInstance> crystals) {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        Material material = new Material(new BlendingAttribute(), IntAttribute.createCullFace(GL20.GL_NONE),
            new DepthTestAttribute(GL20.GL_LEQUAL, false));
        MeshPartBuilder ink = builder.part("ink", GL20.GL_TRIANGLES, Usage.Position | Usage.ColorUnpacked, material);
        append(ink, stone, Surface.STONE);
        append(ink, crystals, Surface.CRYSTAL);
        return new ModelInstance(builder.end());
    }

    private static void append(MeshPartBuilder ink, List<ModelInstance> scenery, Surface surface) {
        for (ModelInstance instance : scenery) {
            Map<Edge, Vector3> edges = new HashMap<>();
            SceneTriangles triangles = (a, b, c) -> {
                Vector3 normal = b.cpy().sub(a).crs(c.cpy().sub(a)).nor();
                edge(edges, ink, a, b, normal, surface);
                edge(edges, ink, b, c, normal, surface);
                edge(edges, ink, c, a, normal, surface);
            };
            triangles.visit(instance);
        }
    }

    private static void edge(Map<Edge, Vector3> edges, MeshPartBuilder ink, Vector3 a, Vector3 b,
                             Vector3 normal, Surface surface) {
        Vector3 other = edges.remove(new Edge(b, a));
        if (other == null) {
            edges.put(new Edge(a, b), normal);
            return;
        }
        Vector3 view = EYE.cpy().sub(a).nor();
        float angle = normal.dot(other);
        boolean silhouette = normal.dot(view) * other.dot(view) < 0;
        if (surface == Surface.CRYSTAL) {
            if (normal.dot(view) > 0 || other.dot(view) > 0) {
                crystalEdge(ink, a, b, view, silhouette, angle);
            }
            return;
        }
        if (angle > (silhouette ? .92f : .32f) || a.dst2(b) < .0144f) return;
        Vector3 across = b.cpy().sub(a).crs(view).nor().scl(silhouette ? .014f : .008f);
        Vector3 start = a.cpy().lerp(b, .025f).mulAdd(view, .017f);
        Vector3 end = b.cpy().lerp(a, .045f).mulAdd(view, .017f);
        Color tint = new Color(.022f, .046f, .097f, silhouette ? .94f : .69f);
        short first = ink.vertex(start, null, tint, null);
        Vector3 mid = start.cpy().lerp(end, .38f);
        short left = ink.vertex(mid.cpy().add(across), null, tint, null);
        short right = ink.vertex(mid.sub(across), null, tint, null);
        short last = ink.vertex(end, null, tint, null);
        ink.triangle(first, left, right);
        ink.triangle(left, last, right);
    }

    private static void crystalEdge(MeshPartBuilder ink, Vector3 a, Vector3 b, Vector3 view,
                                    boolean silhouette, float angle) {
        // Skip the tiny cap and near-coplanar triangulation inside a facet.
        if (a.dst2(b) < .0064f || angle > (silhouette ? .98f : .83f)) return;
        Vector3 across = b.cpy().sub(a).crs(view).nor().scl(silhouette ? .0085f : .005f);
        Vector3 start = a.cpy().mulAdd(view, .018f);
        Vector3 end = b.cpy().mulAdd(view, .018f);
        Color inkColor = new Color(.02f, .13f, .22f, silhouette ? .93f : .45f);
        short first = ink.vertex(start.cpy().sub(across), null, inkColor, null);
        short second = ink.vertex(start.add(across), null, inkColor, null);
        short third = ink.vertex(end.cpy().add(across), null, inkColor, null);
        short last = ink.vertex(end.sub(across), null, inkColor, null);
        ink.rect(first, second, third, last);
    }
}
