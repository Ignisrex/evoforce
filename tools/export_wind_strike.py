"""Blender -b --factory-startup -P tools/export_wind_strike.py
Pass -- --create once to author the source. Default exports the saved meshes.
Local origin is the struck tile center at ground height. One Blender unit is one world unit.
"""
import math
from pathlib import Path
import struct
import sys

import bpy

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art/blender/vfx/wind_strike.blend"
OUTPUT = ROOT / "assets/skills/meshes/wind_strike.quads"


def ribbon(name, lane, curve, width, steps=96):
    vertices, faces = [], []
    for i in range(steps + 1):
        u = i / steps
        x, y = curve(u)
        a, b = curve(u - .0001), curve(u + .0001)
        dx, dy = b[0] - a[0], b[1] - a[1]
        radius = (.001 + width(u)) / math.hypot(dx, dy)
        for sign in (-1, 1):
            vertices.append((x + sign * radius * dy, y - sign * radius * dx, 0))
        if i:
            n = len(vertices)
            faces.append((n - 4, n - 2, n - 1, n - 3))
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    uv = mesh.uv_layers.new()
    for loop in mesh.loops:
        index, side = divmod(loop.vertex_index, 2)
        uv.data[loop.index].uv = (index / steps, side)
    obj = bpy.data.objects.new(name, mesh)
    obj["lane"] = lane
    bpy.context.scene.collection.objects.link(obj)


def create():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    # A low, nearly horizontal entry turns sharply upward past the target.
    def edge(u):
        t = -1.56 + 2.29 * u
        return (-1.05 + 1.25 * math.cos(t) + .24 * u,
                1.07 + 1.22 * math.sin(t) + .06 * u)

    ribbon("Rising edge", 0, edge, lambda u: .285 * math.sin(math.pi * u) ** 1.28)
    # Two thin return currents peel away from the main stroke.
    ribbon("Slipstream", 1, lambda u: (edge(u)[0] - .07 - .31 * u,
           edge(u)[1] + .24 * (1 - u)), lambda u: .058 * math.sin(math.pi * u))
    ribbon("Crosswind", 2, lambda u: (-1.09 + 1.66 * u,
           .39 + .62 * u - .45 * math.sin(math.pi * u)), lambda u: .079 * math.sin(math.pi * u))
    SOURCE.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(SOURCE), compress=True)


if "--create" in sys.argv:
    if SOURCE.exists():
        raise FileExistsError(SOURCE)
    create()
else:
    bpy.ops.wm.open_mainfile(filepath=str(SOURCE))

data = bytearray()
objects = sorted((o for o in bpy.context.scene.objects if "lane" in o), key=lambda o: o["lane"])
if [o["lane"] for o in objects] != [0, 1, 2]:
    raise ValueError("Expected edge, slipstream and crosswind lanes")
for obj in objects:
    mesh = obj.data
    for face in mesh.polygons:
        if len(face.vertices) != 4:
            raise ValueError("Keep wind ribbons as quads")
        for index in face.loop_indices:
            p = obj.matrix_world @ mesh.vertices[mesh.loops[index].vertex_index].co
            u, v = mesh.uv_layers.active.data[index].uv
            data.extend(struct.pack(">4f", p.x, p.y, u, v + 2 * obj["lane"]))
OUTPUT.parent.mkdir(parents=True, exist_ok=True)
OUTPUT.write_bytes(data)
print(f"Exported {len(data) // 64} wind quads to {OUTPUT}")
