"""Run with Blender --background --factory-startup --python-exit-code 1 -P tools/export_nature_panel.py."""
from pathlib import Path
from uuid import uuid4

import bpy

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / "assets/models/panels/nature_panel.glb"
# Relative wind displacement at each component's highest point.
FLEX = {"Moss": 0, "Creeper": .12, "Tendril": .12, "Sorrel": .38, "Moonveil": .56,
        **{f"Grass{i}": 1 for i in range(4)}}


def prepare(name, flexibility):
    anchor = bpy.data.objects["Anchor_" + name]
    obj, = anchor.children
    mesh = obj.data
    if (anchor.type != "EMPTY" or anchor.parent or obj.name.split(" | ")[0] != name
            or mesh.uv_layers.keys() != ["Blade", "Style"]):
        raise ValueError(f"Check {name} anchor, model and UV layers")
    obj.name = name
    mesh.materials.clear()
    mesh.shade_smooth()
    albedo = mesh.color_attributes["Albedo"]
    if albedo.domain != "POINT":
        raise ValueError(f"{name} needs per-vertex Albedo")
    height = max(v.co.z for v in mesh.vertices)
    for v, color in zip(mesh.vertices, albedo.data, strict=True):
        color.color[3] = flexibility * (max(0, v.co.z) / height) ** 2
    anchor.select_set(True)
    obj.select_set(True)
    return len(mesh.loop_triangles), obj.matrix_world.copy()


def verify(expected):
    objects = bpy.context.scene.objects
    if len(objects) != 2 * len(expected):
        raise ValueError("Expected only paired anchors and vegetation models")
    for name, (triangles, matrix) in expected.items():
        obj = objects[name]
        mesh = obj.data
        weights = [c.color[3] for c in mesh.color_attributes[0].data]
        if (obj.parent != objects["Anchor_" + name] or len(mesh.loop_triangles) != triangles
                or len(mesh.uv_layers) != 2 or abs(max(weights) - FLEX[name]) > .005
                or any(abs(a - b) > .0001 for row, out in zip(matrix, obj.matrix_world)
                       for a, b in zip(row, out))):
            raise ValueError(f"{name} changed on round trip")


def export():
    bpy.ops.wm.open_mainfile(filepath=str(ROOT / "art/blender/libraries/NaturePanel.blend"))
    bpy.ops.object.select_all(action="DESELECT")
    expected = {name: prepare(name, flex) for name, flex in FLEX.items()}
    path = TARGET.with_name(f"nature-{uuid4().hex}.glb")
    try:
        bpy.ops.export_scene.gltf(
            filepath=str(path), export_format="GLB", use_selection=True,
            export_yup=True, export_animations=False, export_vertex_color="ACTIVE",
            export_active_vertex_color_when_no_material=True, export_normals=True,
            export_texcoords=True)
        bpy.ops.wm.read_factory_settings(use_empty=True)
        bpy.ops.import_scene.gltf(filepath=str(path))
        verify(expected)
        path.replace(TARGET)
        print(f"Verified {len(expected)} anchors and {sum(t for t, _ in expected.values())} triangles")
    finally:
        path.unlink(missing_ok=True)


export()
