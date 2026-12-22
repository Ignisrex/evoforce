"""Blender -b --factory-startup -P tools/export_fire_particles.py
Append -- --create to rebuild the editable source instead of rendering saved edits.
Coordinates are in atlas pixels, measured from the upper left.
"""
from math import cos, sin, pi, tau
from pathlib import Path
import sys

import bpy

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art/blender/vfx/fire_particles.blend"
OUTPUT = ROOT / "assets/particles/fire.png"


def pigment(name, color):
    mat = bpy.data.materials.new(name)
    if mat.node_tree is None:
        mat.use_nodes = True
    nodes = mat.node_tree.nodes
    emission = nodes.new("ShaderNodeEmission")
    emission.inputs[0].default_value = (*color, 1)
    mat.node_tree.links.new(emission.outputs[0], nodes.get("Material Output").inputs[0])
    return mat


def cell(name, x, y, size, kind, t, variant, palette):
    vertices, faces, indices = [], [], []

    def stroke(color, path, width, count=24):
        # Paired vertices along a tapered spine. Use material depth for
        # interlocking bands of ember, orange, gold and white.
        for i in range(count + 1):
            u = i / count
            for side in (-1, 1):
                a, b = path(u, side * width * sin(pi*u)**.82)
                if max(abs(a), abs(b)) > .489:
                    raise ValueError((name, a, b))
                vertices.append((size*a, size*b, color*.04))
            if i:
                n = len(vertices)
                faces.append((n-4, n-2, n-1, n-3))
                indices.append(color)

    if kind == "flame":
        lift = .16*t
        scale = (.54 + .46*sin(pi*min(t*1.45, 1))) * (1-.83*t**3)
        for branch in (0, -1, 1):
            for k in range(5 if not branch else 4):
                def lick(u, w):
                    h = u * (1-.112*k) * (1 if not branch else .55+.09*branch)
                    bend = .12*sin(7*h-7*t+variant*2)*h + .05*sin(12*h+t*6)
                    a = bend + branch*(.065+.24*h) + w*(1.35-h)
                    return scale*a, lift+scale*(-.39+.82*h)
                stroke(k, lick, (.205-.042*k)*(.51 if branch else 1))
    elif kind == "impact":
        for j in range(15):
            angle = j*tau/15 + .16*sin(j*27)
            length = (.32+.135*sin(17*j)) * (.32+.68*(1-(1-t)**6))
            start = length*t**.58
            for k in range(5):
                def ray(u, w):
                    r = start + (length-start)*u*(1-.115*k)
                    bend = w + .043*sin(pi*u)*(1-t)*sin(4*j)
                    return r*cos(angle)-bend*sin(angle), r*sin(angle)+bend*cos(angle)
                stroke(k, ray, (.042-.008*k)*(1-t)**1.6, 12)
    elif kind == "smoke":
        for j in range(5):
            angle = j*2.4 + variant*3 + t*1.3
            r = .055 + .23*t
            for k in range(2):
                def curl(u, w):
                    a = angle + (u-.5)*3.9
                    b = .084 + w + .025*k
                    return r*cos(angle)+b*cos(a), r*sin(angle)+b*sin(a)
                stroke(5+k, curl, (.115-.054*k)*(1-t**2))
    else:
        for k in range(5):
            def shard(u, w):
                return (u-.5)*(.89-.12*k), w + .048*variant*sin(pi*u)
            stroke(k, shard, (.12-.022*k)*(1+.14*variant), 8)

    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    for mat in palette:
        mesh.materials.append(mat)
    mesh.polygons.foreach_set("material_index", indices)
    obj = bpy.data.objects.new(name, mesh)
    obj.location = (x+size/2, -y-size/2, 0)
    bpy.context.scene.collection.objects.link(obj)


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    palette = [pigment(name, rgb) for name, rgb in [
        ("Carmine", (.47, .006, .002)), ("Scarlet", (1, .05, .003)),
        ("Orange", (1, .29, .005)), ("Gold", (1, .79, .05)),
        ("Hot", (1, 1, .75)), ("Ash", (.026, .009, .02)), ("Cinder", (.115, .029, .026))
    ]]
    for i in range(16):
        cell(f"Impact {i:02}", i%8*256, i//8*256, 256, "impact", i/16, 0, palette)
    for row in range(5):
        kind = "flame" if row < 3 else "smoke"
        for i in range(12):
            cell(f"{kind} {row} {i:02}", i*128, 512+row*128, 128, kind, i/12, row, palette)
    for i in range(4):
        cell(f"Shard {i}", 1536+i*64, 512, 64, "shard", 0, i, palette)

    bpy.ops.object.camera_add(location=(1024, -576, 20))
    scene = bpy.context.scene
    scene.camera = bpy.context.object
    scene.camera.data.type = 'ORTHO'
    scene.camera.data.ortho_scale = 2048
    scene.view_settings.view_transform = 'Standard'
    scene.render.engine = 'CYCLES'
    scene.cycles.samples = 12
    scene.cycles.use_denoising = False
    scene.render.film_transparent = True
    scene.render.resolution_x, scene.render.resolution_y = 2048, 1152
    scene.render.resolution_percentage = 100
    scene.render.image_settings.color_mode = 'RGBA'
    SOURCE.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(SOURCE), compress=True)


if "--create" in sys.argv:
    build()
else:
    bpy.ops.wm.open_mainfile(filepath=str(SOURCE))
OUTPUT.parent.mkdir(parents=True, exist_ok=True)
bpy.context.scene.render.filepath = str(OUTPUT)
bpy.ops.render.render(write_still=True)
