extends Node3D
## Low-poly footballer built from primitives, with a run cycle and a kick.

var shirt := Color(0.47, 0.17, 0.88)
var shorts := Color(0.95, 0.95, 0.97)
var socks := Color(0.47, 0.17, 0.88)
var skin := Color(0.70, 0.52, 0.40)
var boot := Color(0.06, 0.06, 0.08)

var leg_l: Node3D
var leg_r: Node3D
var arm_l: Node3D
var arm_r: Node3D
var torso: Node3D
var phase := 0.0
var kick_t := -1.0


func _mat(c: Color) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = 0.75
	return m


func _mesh(parent: Node3D, m: Mesh, c: Color, pos: Vector3, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = m
	mi.material_override = _mat(c)
	mi.position = pos
	mi.scale = scl
	parent.add_child(mi)
	return mi


func setup(shirt_c: Color, shorts_c: Color, socks_c: Color) -> void:
	shirt = shirt_c
	shorts = shorts_c
	socks = socks_c

	var box := BoxMesh.new()

	# soft shadow blob so players sit on the grass
	var shadow_mesh := CylinderMesh.new()
	shadow_mesh.top_radius = 0.44
	shadow_mesh.bottom_radius = 0.44
	shadow_mesh.height = 0.02
	shadow_mesh.radial_segments = 16
	var sh := MeshInstance3D.new()
	sh.mesh = shadow_mesh
	var shmat := StandardMaterial3D.new()
	shmat.albedo_color = Color(0.02, 0.05, 0.02, 0.45)
	shmat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	shmat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	sh.material_override = shmat
	sh.position = Vector3(0, 0.03, 0)
	add_child(sh)

	# torso
	torso = Node3D.new()
	torso.position = Vector3(0, 1.12, 0)
	add_child(torso)
	_mesh(torso, box, shirt, Vector3.ZERO, Vector3(0.50, 0.62, 0.28))
	# shoulder band for a bit of kit detail
	_mesh(torso, box, shirt.lightened(0.18), Vector3(0, 0.30, 0), Vector3(0.54, 0.09, 0.30))
	# shorts
	_mesh(self, box, shorts, Vector3(0, 0.78, 0), Vector3(0.46, 0.30, 0.28))
	# head
	var sph := SphereMesh.new()
	sph.radius = 0.155
	sph.height = 0.31
	sph.radial_segments = 12
	sph.rings = 8
	_mesh(self, sph, skin, Vector3(0, 1.60, 0))
	# hair cap
	_mesh(self, sph, Color(0.10, 0.07, 0.06), Vector3(0, 1.645, -0.01), Vector3(1.02, 0.75, 1.02))

	# arms
	arm_l = Node3D.new()
	arm_l.position = Vector3(0.31, 1.36, 0)
	add_child(arm_l)
	_mesh(arm_l, box, shirt, Vector3(0, -0.20, 0), Vector3(0.11, 0.40, 0.12))
	_mesh(arm_l, box, skin, Vector3(0, -0.47, 0), Vector3(0.10, 0.16, 0.11))

	arm_r = Node3D.new()
	arm_r.position = Vector3(-0.31, 1.36, 0)
	add_child(arm_r)
	_mesh(arm_r, box, shirt, Vector3(0, -0.20, 0), Vector3(0.11, 0.40, 0.12))
	_mesh(arm_r, box, skin, Vector3(0, -0.47, 0), Vector3(0.10, 0.16, 0.11))

	# legs
	leg_l = Node3D.new()
	leg_l.position = Vector3(0.13, 0.78, 0)
	add_child(leg_l)
	_mesh(leg_l, box, shorts, Vector3(0, -0.10, 0), Vector3(0.17, 0.26, 0.19))
	_mesh(leg_l, box, skin, Vector3(0, -0.30, 0), Vector3(0.15, 0.22, 0.16))
	_mesh(leg_l, box, socks, Vector3(0, -0.55, 0), Vector3(0.145, 0.28, 0.155))
	_mesh(leg_l, box, boot, Vector3(0, -0.72, 0.04), Vector3(0.15, 0.09, 0.24))

	leg_r = Node3D.new()
	leg_r.position = Vector3(-0.13, 0.78, 0)
	add_child(leg_r)
	_mesh(leg_r, box, shorts, Vector3(0, -0.10, 0), Vector3(0.17, 0.26, 0.19))
	_mesh(leg_r, box, skin, Vector3(0, -0.30, 0), Vector3(0.15, 0.22, 0.16))
	_mesh(leg_r, box, socks, Vector3(0, -0.55, 0), Vector3(0.145, 0.28, 0.155))
	_mesh(leg_r, box, boot, Vector3(0, -0.72, 0.04), Vector3(0.15, 0.09, 0.24))


func kick() -> void:
	kick_t = 0.0


func animate(delta: float, speed: float) -> void:
	var amp := clampf(speed / 7.5, 0.0, 1.0)
	phase += delta * (4.0 + speed * 1.35)
	var swing := sin(phase) * 0.95 * amp
	leg_l.rotation.x = swing
	leg_r.rotation.x = -swing
	arm_l.rotation.x = -swing * 0.75
	arm_r.rotation.x = swing * 0.75
	torso.rotation.x = -0.10 * amp
	if kick_t >= 0.0:
		kick_t += delta
		var k := kick_t / 0.30
		if k >= 1.0:
			kick_t = -1.0
		else:
			var s := sin(k * PI)
			leg_r.rotation.x = -1.6 * s
			arm_l.rotation.x = -0.9 * s
