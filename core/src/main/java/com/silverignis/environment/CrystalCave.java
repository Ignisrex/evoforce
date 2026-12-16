package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.lights.DirectionalLightEx;
import net.mgsx.gltf.scene3d.lights.DirectionalShadowLight;
import net.mgsx.gltf.scene3d.lights.PointLightEx;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Static GLBs share GPU resources across placements. Only the layout knows world positions. */
final class CrystalCave implements Disposable {
    private static final String CAVE = "models/environments/crystal_cave/";
    private static final String PROPS = "models/props/cave/";

    // World units and radians. Blender (x, y, z) maps to game (x, z, -y).
    record Placement(String file, float x, float y, float z, float yaw, float roll, float scale) {
        Matrix4 transform() {
            return new Matrix4().setToTranslation(x, y, z)
                .rotateRad(Vector3.Y, yaw).rotateRad(Vector3.Z, roll)
                .scale(scale, scale, scale);
        }
    }

    static List<Placement> layout() {
        return List.of(
            new Placement(CAVE + "terrain.glb", 0, 0, 0, 0, 0, 1),
            new Placement(CAVE + "water.glb", 0, 0, 0, 0, 0, 1),
            new Placement(PROPS + "basalt.glb", 4.71f, -.02f, -4.84f, -.32f, 0, 1.15f),
            new Placement(PROPS + "prism.glb", 6.94f, -.02f, .22f, -.21f, .34f, 1.08f),
            new Placement(PROPS + "ember_cap.glb", -6.92f, -.02f, -.16f, -.21f, 0, 1.33f),
            new Placement(PROPS + "sedge.glb", 6.99f, -.02f, -2.46f, -1f, 0, .88f),
            new Placement(PROPS + "prism_fan.glb", -4.5f, -.02f, -4.68f, -.18f, 0, 1.42f),
            new Placement(PROPS + "dawn_bloom.glb", 6.69f, -.02f, -1.03f, 0, 0, 1)
        );
    }

    private final Map<String, SceneAsset> assets = new HashMap<>();
    private final List<ModelInstance> plants = new ArrayList<>();
    private final List<ModelInstance> mushrooms = new ArrayList<>();
    private final List<CaveSway> swaying = new ArrayList<>();
    private float breezeTime;
    private final List<ModelInstance> stone = new ArrayList<>();
    private final List<ModelInstance> casters = new ArrayList<>();
    private final List<ModelInstance> contacts = new ArrayList<>();
    private final Model footprint = createFootprint();
    private ModelInstance contours;
    private SpringWater spring;
    private CaveCrystals crystals;
    private CaveAir air;
    private InkOutline ink;
    private final Map<CaveMaterial, ModelBatch> litBatches = new EnumMap<>(CaveMaterial.class);
    private final Environment lights = new Environment();
    private final DirectionalShadowLight key = new DirectionalShadowLight(2048, 2048, 26, 26, .1f, 36);

    CrystalCave() {
        lights.set(ColorAttribute.createAmbientLight(.003f, .007f, .016f, 1));
        key.setCenter(0, 1, -1);
        key.set(new Color(1, .86f, .68f, 1), new Vector3(.38f, -1, -.32f).nor(), 1.125f);
        lights.add(key); // slate.glsl projects the overhead opening along the first light.
        lights.shadowMap = key;
        lights.set(new PBRFloatAttribute(PBRFloatAttribute.ShadowBias, .0016f));
        light(-.68f, -.58f, -.56f, new Color(.46f, .68f, 1, 1), 1.02f);
        lights.add(new PointLightEx().set(new Color(.08f, .88f, 1, 1),
            new Vector3(.25f, 1.65f, -7.65f), 106, null));
        // Low bounce for the undersides of two-sided petals and leaves.
        light(0, 1, .4f, new Color(.91f, .94f, 1, 1), 2.2f);
        try {
            for (CaveMaterial material : CaveMaterial.values()) {
                litBatches.put(material, material.createBatch());
            }
            ink = new InkOutline();
            crystals = new CaveCrystals();
            ModelInstance water = null;
            List<ModelInstance> crystalModels = new ArrayList<>();
            Vector2 fan = new Vector2();
            Vector2 prism = new Vector2();
            for (Placement placement : layout()) {
                SceneAsset asset = assets.computeIfAbsent(placement.file(), this::load);
                ModelInstance instance = new ModelInstance(asset.scene.model, placement.transform());
                if (placement.file().equals(CAVE + "water.glb")) {
                    water = instance;
                    continue;
                }
                boolean isStone = placement.file().equals(CAVE + "terrain.glb")
                    || placement.file().equals(PROPS + "basalt.glb");
                if (placement.file().startsWith(PROPS)) {
                    casters.add(instance);
                    addContact(placement);
                }
                if (placement.file().equals(PROPS + "prism.glb") || placement.file().equals(PROPS + "prism_fan.glb")) {
                    boolean single = placement.file().equals(PROPS + "prism.glb");
                    Vector2 source = single ? prism : fan;
                    source.set(placement.x(), placement.z());
                    // Keep the single prism's pool of light close to its base beside the grid.
                    float height = (single ? .88f : 1f) * placement.scale();
                    float intensity = (single ? 12f : 21f) * placement.scale();
                    var glow = new PointLightEx().set(new Color(.08f, .77f, 1, 1),
                        new Vector3(placement.x(), placement.y() + height, placement.z() + .38f),
                        intensity, null);
                    lights.add(glow);
                    crystals.add(instance, glow);
                    crystalModels.add(instance);
                } else if (isStone) {
                    stone.add(instance);
                } else if (placement.file().equals(PROPS + "ember_cap.glb")) {
                    mushrooms.add(instance);
                } else {
                    plants.add(instance);
                    if (placement.file().equals(PROPS + "dawn_bloom.glb")) {
                        swaying.add(new CaveSway(instance.transform, .069f, .6f));
                    } else if (placement.file().equals(PROPS + "sedge.glb")) {
                        swaying.add(new CaveSway(instance.transform, .046f, 0));
                    }
                }
            }
            spring = new SpringWater(water, stone, fan, prism);
            air = new CaveAir(water, fan, prism);
            contours = SceneContours.build(stone, crystalModels);
            bakeShadows();
            updateBreeze(0);
        } catch (RuntimeException failure) {
            dispose();
            throw failure;
        }
    }

    // The open cave shell receives shadows. Only props cast them, keeping the
    // high outer walls from covering the entire left side of the battlefield.
    private void bakeShadows() {
        ModelBatch depth = new ModelBatch(PBRShaderProvider.createDefaultDepth(0));
        key.begin();
        try {
            depth.begin(key.getCamera());
            for (ModelInstance instance : casters) depth.render(instance);
            depth.end();
        } finally {
            key.end();
            depth.dispose();
        }
    }

    // One shared radial falloff for soft occlusion where props touch the flat floor.
    private static Model createFootprint() {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        Material material = new Material(new BlendingAttribute(), new DepthTestAttribute(GL20.GL_LEQUAL, false));
        var mesh = builder.part("contact", GL20.GL_TRIANGLES, Usage.Position | Usage.ColorUnpacked, material);
        int segments = 32;
        short[] inner = new short[segments];
        short[] outer = new short[segments];
        Color tint = new Color(.018f, .04f, .08f, .78f);
        short center = mesh.vertex(Vector3.Zero, null, tint, null);
        for (int i = 0; i < segments; i++) {
            float angle = MathUtils.PI2 * i / segments;
            Vector3 edge = new Vector3(MathUtils.cos(angle), 0, -MathUtils.sin(angle));
            tint.a = 0;
            outer[i] = mesh.vertex(edge, null, tint, null);
            tint.a = .44f;
            inner[i] = mesh.vertex(edge.scl(.48f), null, tint, null);
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            mesh.triangle(center, inner[i], inner[j]);
            mesh.rect(inner[i], outer[i], outer[j], inner[j]);
        }
        return builder.end();
    }

    private void addContact(Placement p) {
        float radius = switch (p.file()) {
            case PROPS + "basalt.glb" -> 1.62f;
            case PROPS + "prism_fan.glb" -> .94f;
            case PROPS + "sedge.glb" -> .84f;
            case PROPS + "prism.glb" -> .53f;
            case PROPS + "ember_cap.glb" -> .36f;
            default -> .16f;
        };
        float size = p.scale() * radius;
        contacts.add(new ModelInstance(footprint, new Matrix4()
            .setToTranslation(p.x(), p.y() + .003f, p.z())
            .rotateRad(Vector3.Y, p.yaw()).scale(size, 1, size * .77f)));
    }

    void drawContacts(ModelBatch unlit) {
        unlit.render(contours);
        for (ModelInstance contact : contacts) unlit.render(contact);
    }

    private void light(float x, float y, float z, Color color, float intensity) {
        lights.add(new DirectionalLightEx().set(color, new Vector3(x, y, z).nor(), intensity));
    }

    private SceneAsset load(String file) {
        try {
            return new GLBLoader().load(Gdx.files.internal(file));
        } catch (RuntimeException failure) {
            throw new GdxRuntimeException("Cannot load arena asset " + file, failure);
        }
    }

    void update(float delta) {
        spring.update(delta);
        crystals.update(delta);
        updateBreeze(delta);
    }

    private void updateBreeze(float delta) {
        breezeTime = (breezeTime + delta) % CaveSway.PERIOD;
        for (CaveSway plant : swaying) plant.apply(breezeTime);
    }

    void render(Camera camera) {
        drawLit(camera, CaveMaterial.SLATE, stone);
        spring.render(camera);
        crystals.render(camera, key.direction);
        drawLit(camera, CaveMaterial.FLORA, plants);
        drawLit(camera, CaveMaterial.EMBER_CAP, mushrooms);
        air.render(camera, spring.phase());
    }

    private void drawLit(Camera camera, CaveMaterial material, List<ModelInstance> models) {
        ModelBatch batch = litBatches.get(material);
        batch.begin(camera);
        for (ModelInstance instance : models) batch.render(instance, lights);
        batch.end();
        if (material.ink != null) ink.render(camera, models, material.ink);
    }

    @Override
    public void dispose() {
        if (spring != null) spring.dispose();
        if (air != null) air.dispose();
        if (crystals != null) crystals.dispose();
        if (contours != null) contours.model.dispose();
        footprint.dispose();
        key.dispose();
        if (ink != null) ink.dispose();
        for (ModelBatch batch : litBatches.values()) batch.dispose();
        for (SceneAsset asset : assets.values()) asset.dispose();
    }
}
