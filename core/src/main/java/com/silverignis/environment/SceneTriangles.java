package com.silverignis.environment;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

/** Read the arena's indexed triangle meshes in world space at load time. */
@FunctionalInterface
interface SceneTriangles {
    void accept(Vector3 a, Vector3 b, Vector3 c);

    default void visit(ModelInstance instance) {
        for (Node node : instance.nodes) visit(instance.transform, node);
    }

    private void visit(Matrix4 transform, Node node) {
        Matrix4 world = new Matrix4(transform).mul(node.globalTransform);
        for (var part : node.parts) {
            Mesh mesh = part.meshPart.mesh;
            int stride = mesh.getVertexSize() / Float.BYTES;
            int offset = mesh.getVertexAttribute(Usage.Position).offset / Float.BYTES;
            float[] data = mesh.getVertices(new float[mesh.getNumVertices() * stride]);
            Vector3[] points = new Vector3[mesh.getNumVertices()];
            for (int i = 0; i < points.length; i++) {
                int p = i * stride + offset;
                points[i] = new Vector3(data[p], data[p + 1], data[p + 2]).mul(world);
            }
            short[] indices = new short[part.meshPart.size];
            mesh.getIndices(part.meshPart.offset, indices.length, indices, 0);
            for (int i = 0; i < indices.length; i += 3) {
                Vector3 a = points[indices[i] & 0xffff];
                Vector3 b = points[indices[i + 1] & 0xffff];
                Vector3 c = points[indices[i + 2] & 0xffff];
                accept(a, b, c);
            }
        }
        for (Node child : node.getChildren()) visit(transform, child);
    }
}
