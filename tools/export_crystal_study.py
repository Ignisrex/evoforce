"""Run in background Blender. Export static GLBs and check each by reimporting it."""
import sys
from pathlib import Path
from tempfile import TemporaryDirectory

import bpy
from mathutils import Matrix

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "assets/models"
SOURCE = ROOT / "art/blender/environments/CrystalStudy.blend"


def colored_copy(source):
    """Flatten base tints and the study's UV/height gradients into corner colors."""
    mesh = source.data.copy()
    if not mesh.vertices or source.data.is_missing:
        raise ValueError(f"Missing geometry: {source.name}")
    colors = mesh.color_attributes.new(name="Albedo", type="FLOAT_COLOR", domain="CORNER")
    heights = [v.co.z for v in mesh.vertices]
    low, high = min(heights), max(heights)
    for material in mesh.materials:
        if material.is_missing:
            raise ValueError(f"Missing material: {material.name}")
    for face in mesh.polygons:
        material = mesh.materials[face.material_index]
        ramp = next((n for n in material.node_tree.nodes if n.type == "VALTORGB"), None)
        # Noise is a Blender preview detail. Use the original swatch on stone.
        axis = None
        if ramp and ramp.inputs[0].is_linked:
            socket = ramp.inputs[0].links[0].from_socket
            if socket.node.type == "SEPXYZ":
                axis = socket.name
        for j in face.loop_indices:
            color = material.diffuse_color
            if axis == "Y":
                color = ramp.color_ramp.evaluate(mesh.uv_layers.active.data[j].uv.y)
            elif axis == "Z":
                z = heights[mesh.loops[j].vertex_index]
                color = ramp.color_ramp.evaluate((z - low) / (high - low))
            colors.data[j].color = color
    mesh.materials.clear()
    white = bpy.data.materials.new("Vertex tint")
    if white.node_tree is None:
        white.use_nodes = True
    shader = next(n for n in white.node_tree.nodes if n.type == "BSDF_PRINCIPLED")
    shader.inputs["Base Color"].default_value = (1, 1, 1, 1)
    shader.inputs["Roughness"].default_value = 0.9
    mesh.materials.append(white)
    return mesh


def signature(objects):
    points = [o.matrix_world @ v.co for o in objects for v in o.data.vertices]
    bounds = [op(p[i] for p in points) for op in (min, max) for i in range(3)]
    return sum(len(o.data.loop_triangles) for o in objects), bounds


def prism_corners(objects):
    """Compare transformed geometry and UV seams independently of GLB vertex splits."""
    corners = set()
    for obj in objects:
        mesh = obj.data
        uv = mesh.uv_layers.active
        if not uv or not mesh.materials or any(face.area <= 1e-9 for face in mesh.polygons):
            raise ValueError(f"Invalid prism surfaces: {obj.name}")
        for loop in mesh.loops:
            point = obj.matrix_world @ mesh.vertices[loop.vertex_index].co
            corners.add((*point, *uv.data[loop.index].uv))
    return corners


def export(path, sources):
    bpy.ops.object.select_all(action="DESELECT")
    copies = {}
    objects = []
    for src, transform in sources:
        if src.data not in copies:
            copies[src.data] = colored_copy(src)
        obj = bpy.data.objects.new(src.name.split(".")[0], copies[src.data])
        bpy.context.scene.collection.objects.link(obj)
        obj.matrix_world = transform
        obj.select_set(True)
        objects.append(obj)
    bpy.context.view_layer.update()
    expected = signature(objects)
    corners = prism_corners(objects) if path.stem in ("prism", "prism_fan") else None
    path.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(filepath=str(path), use_selection=True, export_format="GLB",
                              export_yup=True, export_animations=False, export_vertex_color="ACTIVE",
                              export_normals=True, export_texcoords=True, export_extras=False)
    for obj in objects:
        bpy.data.objects.remove(obj, do_unlink=True)
    return expected, corners


def main():
    if not bpy.app.background:
        raise RuntimeError("Use background Blender to avoid replacing an open scene")
    bpy.ops.wm.open_mainfile(filepath=str(SOURCE), load_ui=False)
    scene = bpy.context.scene
    shell = bpy.data.collections["02   Shell"]
    review = bpy.data.collections["04   Review | one of each"]
    jobs = {
        "environments/crystal_cave/terrain.glb": [(o, o.matrix_world.copy()) for o in shell.objects],
        "environments/crystal_cave/water.glb": [(scene.objects["Spring | Water"], Matrix.Identity(4))],
    }
    for name, file in [("Prism", "prism"), ("Basalt", "basalt"), ("Ember cap", "ember_cap"),
                       ("Sedge", "sedge"), ("Dawn bloom", "dawn_bloom")]:
        # Scene suffixes vary. Retain only the master mesh and its local origin.
        obj, = [o for o in review.objects if o.name.split(".")[0] == name]
        jobs[f"props/cave/{file}.glb"] = [(obj, Matrix.Identity(4))]
    # The .blend can contain an unused local collection with the same name.
    # Follow the visible instance to the linked library, never a global name lookup.
    fan, = [o.instance_collection for o in review.objects if o.instance_collection]
    # Collection members are outside the active view layer. Read their authored
    # transforms directly, since matrix_local can still be identity here.
    members = [(o, Matrix.LocRotScale(o.location, o.rotation_euler, o.scale)) for o in fan.objects]
    if any(o.data != jobs["props/cave/prism.glb"][0][0].data for o, _ in members):
        raise ValueError("Prism fan must instance the standalone prism mesh")
    if len({tuple(m.translation) for _, m in members}) < 2:
        raise ValueError("The fan requires distinct local crystal pivots")
    jobs["props/cave/prism_fan.glb"] = members
    check = "--check-prisms" in sys.argv
    if check:
        jobs = {key: value for key, value in jobs.items() if Path(key).stem in ("prism", "prism_fan")}
    staging = ROOT / "build/arena-export"
    staging.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(dir=staging) as folder:
        temp = Path(folder)
        expected = {key: export(temp / key, objects) for key, objects in jobs.items()}
        deliveries = [(key, temp / key) for key in expected]
        if check:
            deliveries.extend((key, DEST / key) for key in expected)
        for key, path in deliveries:
            (count, bounds), corners = expected[key]
            bpy.ops.wm.read_factory_settings(use_empty=True)
            bpy.ops.import_scene.gltf(filepath=str(path))
            meshes = [o for o in bpy.context.scene.objects if o.type == "MESH"]
            triangles, actual = signature(meshes)
            if triangles != count or max(abs(x-y) for x, y in zip(actual, bounds)) > 0.0001:
                raise ValueError(f"{key} geometry changed during export")
            if not all(o.data.color_attributes for o in meshes):
                raise ValueError(f"{key} lost vertex colors")
            if corners is not None:
                imported = prism_corners(meshes)
                for source, target in ((corners, imported), (imported, corners)):
                    for corner in source:
                        error = min(max(abs(x - y) for x, y in zip(corner, other)) for other in target)
                        if error > .0001:
                            raise ValueError(f"{path} changed prism position or UV {corner} by {error}")
            print(f"Verified {path}: {triangles} triangles")
        if check:
            return
        for key in expected:
            target = DEST / key
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes((temp / key).read_bytes())


if __name__ == "__main__":
    main()
