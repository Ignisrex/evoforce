"""Blender -b --factory-startup -P tools/export_flame_claw.py
Use -- --create once to build the editable source. Default exports saved edits.
"""
import math
from pathlib import Path
import struct
import sys

import bpy

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art/blender/vfx/flame_claw.blend"
OUTPUT = ROOT / "assets/skills/meshes/flame_claw.quads"


def create():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    for lane in (-1, 0, 1):
        verts, faces = [], []
        for i in range(81):
            u = i / 80
            # The middle of the outer edge hits the target. Both points
            # trail back to the caster, on opposite sides of the panel.
            angle = math.pi * u
            arc, depth = math.sin(angle), math.cos(angle)
            width = .003 + .19 * arc ** 1.65
            for side in (-1, 1):
                offset = lane * .30 + side * width
                x = 2.5 * arc + offset * (.72 + .28 * arc)
                y = .58 + .78 * depth + offset * .58 * depth
                verts.append((x, y, 0))
            if i:
                n = len(verts)
                faces.append((n-4, n-2, n-1, n-3))
        mesh = bpy.data.meshes.new(f"Talon {lane:+}")
        mesh.from_pydata(verts, [], faces)
        uv = mesh.uv_layers.new()
        for loop in mesh.loops:
            i, side = divmod(loop.vertex_index, 2)
            uv.data[loop.index].uv = (i / 80, side)
        obj = bpy.data.objects.new(mesh.name, mesh)
        obj["lane"] = lane
        bpy.context.scene.collection.objects.link(obj)
    SOURCE.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(SOURCE), compress=True)


if "--create" in sys.argv:
    create()
else:
    bpy.ops.wm.open_mainfile(filepath=str(SOURCE))

# SpriteBatch quads: normalized reach, height, longitudinal UV, transverse UV.
# Each talon has its own UV band for independent noise and reveal timing.
data = bytearray()
for obj in sorted(bpy.context.scene.objects, key=lambda o: o.name):
    if "lane" not in obj:
        continue
    mesh = obj.data
    for face in mesh.polygons:
        if len(face.vertices) != 4:
            raise ValueError("Keep talon faces as quads")
        for index in face.loop_indices:
            p = obj.matrix_world @ mesh.vertices[mesh.loops[index].vertex_index].co
            u, v = mesh.uv_layers.active.data[index].uv
            data.extend(struct.pack(">4f", p.x / 2.5, p.y, u, v + 2 * (1 + obj["lane"])))
if not data:
    raise ValueError("No talons found")
OUTPUT.parent.mkdir(parents=True, exist_ok=True)
OUTPUT.write_bytes(data)
