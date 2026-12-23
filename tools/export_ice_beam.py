"""Blender -b --factory-startup -P tools/export_ice_beam.py [-- --create]
X points down the lane. Blender Z becomes game Y. U runs along each stroke.
"""
import bpy
import sys
from mathutils import Vector
from mathutils.geometry import interpolate_bezier
from math import sin, cos, tau, pi
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = root / "art/blender/vfx/ice_beam.blend"
output = root / "assets/skills/meshes/ice_beam.glb"


def build(name, strips):
    verts, faces, uv = [], [], []
    for steps, shape in strips:
        base = len(verts)
        for i in range(steps + 1):
            u = i / steps
            for side in (0, 1):
                verts.append(shape(u, side))
                uv.append((u, side))
            if i:
                a = base + 2 * (i-1)
                faces.append((a, a+2, a+3, a+1))
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(verts, [], faces)
    layer = mesh.uv_layers.new()
    for loop in mesh.loops:
        layer.data[loop.index].uv = uv[loop.vertex_index]
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)


def core(i):
    def point(u, side):
        a = tau*(i+side)/16
        throat = min(1, u/.22)
        r = .012 + .47*(throat*(2-throat))**.5 - .055*sin(pi*u)**2
        r *= 1 + .018*sin(14*u+3*a)
        return u, -r*cos(a), r*sin(a)
    return 64, point


def stroke(i):
    start = [.0, .03, .18, .39, .02, .56, .25][i]
    end = [.82, .98, .65, .92, .46, 1., .88][i]
    def point(u, side):
        x = start + (end-start)*u
        a = i*2.4 + x*2.24 + .21*sin(9*x+i)
        taper = .008 + sin(pi*u)**.74
        radius = (.31 + (.13 + .055*(i%3))*taper)*min(1, .08+6*x)
        a += (side-.5)*taper*(1.36 if i < 2 else .64)
        return x, -radius*cos(a), radius*sin(a)
    return 56, point


# Local XYZ in game space. The last point of every path is the focus.
# The narrow return curves leave the half-space behind the caster clear.
PATHS = [
    [(1.18,.34,-.12), (.67,.56,-.18), (.16,.32,-.12), (.02,.12,.04)],
    [(.58,.94,.04), (.28,.72,.11), (-.035,.31,.08), (-.055,.11,.025)],
    [(.95,-.61,.14), (.53,-.58,.22), (.19,-.32,.16), (.04,-.12,.055)],
    [(.26,-.73,-.08), (.02,-.49,-.12), (-.08,-.23,-.07), (-.045,-.09,-.01)],
    [(1.35,.03,.09), (.88,-.12,.16), (.42,.02,.1), (.16,.06,.04)],
    [(.96,.72,-.17), (.55,.36,-.24), (.29,.12,-.13), (.13,.018,-.035)],
    [(1.13,-.22,-.12), (.61,-.32,-.22), (.24,-.19,-.12), (.1,-.06,-.04)],
]


def guides():
    curve = bpy.data.curves.new("Gather paths", "CURVE")
    curve.dimensions = "3D"
    curve.bevel_depth = .012
    for points in PATHS:
        spline = curve.splines.new("BEZIER")
        spline.bezier_points.add(len(points))
        for i, (point, (x,y,z)) in enumerate(zip(spline.bezier_points, points+[(0,0,0)])):
            point.co = (x,-z,y)
            point.handle_left_type = point.handle_right_type = "AUTO"
            point.radius = (.025,.6,1.,.5,.025)[i]
    obj = bpy.data.objects.new("Gather guides",curve)
    bpy.context.collection.objects.link(obj)


def gather_strip(spline, index):
    points = spline.bezier_points
    path = []
    for a,b in zip(points,points[1:]):
        path.extend(interpolate_bezier(a.co,a.handle_right,b.handle_left,b.co,13)[:-1])
    path.append(points[-1].co.copy())
    assert path[-1].length < .0001, "End each guide at the cast point"
    steps = len(path)-1
    def point(u,side):
        i = round(u*steps)
        tangent = path[min(steps,i+1)] - path[max(0,i-1)]
        normal = tangent.cross(Vector((0,-.8,.6))).normalized()
        w = .0006 + (.046 if index < 4 else .019)*sin(pi*u)**1.3
        return path[i] + normal*w*(side-.5)
    return steps, point


def focus_orb():
    # The two UVs carry the projected surface coordinates, with no longitude seam.
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3, radius=1, calc_uvs=False)
    obj = bpy.context.object
    obj.name = obj.data.name = "Orb"
    uv = obj.data.uv_layers.new()
    for loop in obj.data.loops:
        x, y, z = obj.data.vertices[loop.vertex_index].co
        uv.data[loop.index].uv = (.5+.5*x, .5+.5*z)


def splinter(i):
    def point(u, side):
        a = tau*i/23 + .09*sin(47*i)
        r = .06 + u*(.40+.43*(.5+.5*cos(37*i)))
        w = (side-.5)*(.014+.135*(1-u)**2)
        return -u*(.14+.32*(i%4)/3)+w, -r*cos(a)-w*sin(a), r*sin(a)+w*cos(a)
    return 6, point


if "--create" in sys.argv:
    bpy.ops.wm.read_factory_settings(use_empty=True)
    build("Lance", map(core, range(16)))
    build("Fins", map(stroke, range(7)))
    build("Fracture", map(splinter, range(23)))
    guides()
    focus_orb()
    bpy.context.preferences.filepaths.save_version = 0
    bpy.ops.wm.save_as_mainfile(filepath=str(source))
else:
    bpy.ops.wm.open_mainfile(filepath=str(source))

paths = bpy.data.objects["Gather guides"]
build("Gather", [gather_strip(s, i) for i,s in enumerate(paths.data.splines)])
parts = ("Lance", "Fins", "Fracture", "Gather", "Orb")
for obj in bpy.context.scene.objects:
    obj.select_set(obj.name in parts)
bpy.ops.export_scene.gltf(filepath=str(output), export_format="GLB", export_yup=True, use_selection=True,
                         export_materials="NONE", export_normals=False, export_texcoords=True)
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=str(output))
for name in parts:
    obj = bpy.data.objects[name]
    mesh = obj.data
    assert mesh.uv_layers and all(p.area > 0 for p in mesh.polygons)
    assert obj.matrix_world.is_identity
    if name == "Gather":
        assert min(v.co.x for v in mesh.vertices) > -.13
    if name == "Lance":
        assert abs(obj.dimensions.x - 1) < .0001
    if name == "Orb":
        assert all(abs(v.co.length-1) < .0001 for v in mesh.vertices)
    print(name, len(mesh.polygons), "triangles", tuple(obj.dimensions))
