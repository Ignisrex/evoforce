package com.silverignis.render;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

final class RibbonMesh implements Disposable {
    private final Mesh mesh;

    RibbonMesh(RibbonGeometry geometry) {
        mesh = new Mesh(true, geometry.vertices().length / 5, geometry.indices().length,
            new VertexAttribute(Usage.Position, 2, ShaderProgram.POSITION_ATTRIBUTE),
            VertexAttribute.TexCoords(0), new VertexAttribute(Usage.Generic, 1, "a_lane"));
        mesh.setVertices(geometry.vertices());
        mesh.setIndices(geometry.indices());
    }

    void render(ShaderProgram program) {
        mesh.render(program, GL20.GL_TRIANGLES);
    }

    @Override public void dispose() { mesh.dispose(); }
}
