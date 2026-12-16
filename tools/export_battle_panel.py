"""Run in background Blender. Export the shared slab and both ownership palettes."""
from pathlib import Path
from uuid import uuid4

import bpy
from mathutils import Vector

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "assets/models/panels/battle_panel.glb"


def check_panel(obj):
    bounds = [obj.matrix_world @ Vector(corner) for corner in obj.bound_box]
    for axis, span in enumerate(((-.6675, .6675), (-.605, .605), (0, .03))):
        values = [point[axis] for point in bounds]
        if max(abs(min(values) - span[0]), abs(max(values) - span[1])) > 1e-5:
            raise ValueError("Panel must fit the 8 by 4 board with its pivot at bottom center")
    if len(obj.data.color_attributes) != 2:
        raise ValueError("Expected two ownership palettes")
    return len(obj.data.loop_triangles)


def export():
    bpy.ops.wm.open_mainfile(filepath=str(ROOT / "art/blender/libraries/BattlePanel.blend"))
    panel = bpy.data.objects["BattlePanel"]
    triangles = check_panel(panel)
    mesh = panel.data
    if list(mesh.color_attributes.keys()) != ["Player", "Opponent"]:
        raise ValueError("Expected Player and Opponent in that order")
    mesh.color_attributes.active_color = mesh.color_attributes["Player"]
    # The Blender preview uses Object Index. The game selects COLOR_0/1 per cell.
    mesh.materials.clear()
    bpy.ops.object.select_all(action="DESELECT")
    panel.select_set(True)
    bpy.context.view_layer.objects.active = panel
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    # Stage beside the destination to inherit its permissions on Windows.
    path = OUTPUT.with_name(f".panel-{uuid4().hex}.glb")
    try:
        bpy.ops.export_scene.gltf(
            filepath=str(path), export_format="GLB", use_selection=True,
            export_yup=True, export_animations=False, export_vertex_color="ACTIVE",
            export_all_vertex_colors=True, export_active_vertex_color_when_no_material=True,
            export_normals=True, export_texcoords=True)
        bpy.ops.wm.read_factory_settings(use_empty=True)
        bpy.ops.import_scene.gltf(filepath=str(path))
        obj, = bpy.context.scene.objects
        if check_panel(obj) != triangles:
            raise ValueError("Triangle count changed during export")
        path.replace(OUTPUT)
    finally:
        path.unlink(missing_ok=True)
    print(f"{OUTPUT} ({OUTPUT.stat().st_size} bytes, {triangles} triangles)")


if __name__ == "__main__":
    export()
