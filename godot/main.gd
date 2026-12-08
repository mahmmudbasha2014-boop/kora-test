extends Node3D
## Builds the stadium, the 22 players and the ball in code, runs the match, follows the ball.

const M := preload("res://match.gd")
const HudScript := preload("res://hud.gd")

var game: RefCounted = null
var ball: MeshInstance3D = null
var players: Array = []
var ring: MeshInstance3D = null
var cam: Camera3D = null
var hud: Control = null

const HOME := Color(0.47, 0.17, 0.88)
const AWAY := Color(0.87, 0.16, 0.22)
const KEEPER := Color(0.96, 0.78, 0.16)


func _ready() -> void:
	game = M.new()
	_build_world()
	_build_players()
	_build_hud()
	_sync(0.0)


func _mat(c: Color) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = 0.9
	return m


func _box(size: Vector3, pos: Vector3, c: Color) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	var bm := BoxMesh.new()
	bm.size = size
	mi.mesh = bm
	mi.position = pos
	mi.material_override = _mat(c)
	add_child(mi)
	return mi


func _build_world() -> void:
	var env := Environment.new()
	env.background_mode = Environment.BG_COLOR
	env.background_color = Color(0.05, 0.02, 0.11)
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color(0.66, 0.63, 0.78)
	env.ambient_light_energy = 0.7
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	var light := DirectionalLight3D.new()
	light.rotation_degrees = Vector3(-55.0, -35.0, 0.0)
	light.light_energy = 1.15
	light.shadow_enabled = false
	add_child(light)

	# outfield ground
	_box(Vector3(140.0, 0.3, 190.0), Vector3(0.0, -0.22, 0.0), Color(0.04, 0.13, 0.06))

	# striped pitch
	var stripes := 12
	var total := M.HALF_L * 2.0
	var depth := total / float(stripes)
	for i in range(stripes):
		var z0 := -M.HALF_L + depth * float(i)
		var c := Color(0.10, 0.45, 0.17) if i % 2 == 0 else Color(0.08, 0.38, 0.14)
		_box(Vector3(M.HALF_W * 2.0, 0.12, depth), Vector3(0.0, -0.06, z0 + depth * 0.5), c)

	# white lines
	var line := Color(0.95, 0.96, 1.0)
	var lw := 0.16
	var ly := 0.02
	_box(Vector3(lw, 0.04, total), Vector3(-M.HALF_W, ly, 0.0), line)
	_box(Vector3(lw, 0.04, total), Vector3(M.HALF_W, ly, 0.0), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, -M.HALF_L), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, M.HALF_L), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, 0.0), line)

	# centre circle
	var circle := MeshInstance3D.new()
	var tor := TorusMesh.new()
	tor.inner_radius = 9.0
	tor.outer_radius = 9.2
	tor.rings = 48
	tor.ring_segments = 8
	circle.mesh = tor
	circle.position = Vector3(0.0, 0.03, 0.0)
	circle.material_override = _mat(line)
	add_child(circle)

	# penalty and goal areas
	for side in [-1.0, 1.0]:
		var gz: float = side * M.HALF_L
		# penalty box: 16.5 deep, 40.3 wide
		_box(Vector3(40.3, 0.04, lw), Vector3(0.0, ly, gz - side * 16.5), line)
		_box(Vector3(lw, 0.04, 16.5), Vector3(-20.15, ly, gz - side * 8.25), line)
		_box(Vector3(lw, 0.04, 16.5), Vector3(20.15, ly, gz - side * 8.25), line)
		# six yard box: 5.5 deep, 18.32 wide
		_box(Vector3(18.32, 0.04, lw), Vector3(0.0, ly, gz - side * 5.5), line)
		_box(Vector3(lw, 0.04, 5.5), Vector3(-9.16, ly, gz - side * 2.75), line)
		_box(Vector3(lw, 0.04, 5.5), Vector3(9.16, ly, gz - side * 2.75), line)
		# goal frame
		_box(Vector3(0.12, M.GOAL_H, 0.12), Vector3(-M.GOAL_HALF, M.GOAL_H * 0.5, gz), line)
		_box(Vector3(0.12, M.GOAL_H, 0.12), Vector3(M.GOAL_HALF, M.GOAL_H * 0.5, gz), line)
		_box(Vector3(M.GOAL_HALF * 2.0, 0.12, 0.12), Vector3(0.0, M.GOAL_H, gz), line)
		# net hint: a flat panel behind the goal
		_box(Vector3(M.GOAL_HALF * 2.0, M.GOAL_H, 0.05), Vector3(0.0, M.GOAL_H * 0.5, gz + side * 1.6), Color(0.09, 0.11, 0.16))

	# ball
	ball = MeshInstance3D.new()
	var sm := SphereMesh.new()
	sm.radius = M.BALL_R
	sm.height = M.BALL_R * 2.0
	sm.radial_segments = 16
	sm.rings = 8
	ball.mesh = sm
	var bmat := StandardMaterial3D.new()
	bmat.albedo_color = Color(1.0, 1.0, 1.0)
	bmat.emission_enabled = true
	bmat.emission = Color(0.25, 0.25, 0.3)
	ball.material_override = bmat
	add_child(ball)

	# selection ring under the controlled player
	ring = MeshInstance3D.new()
	var cm := CylinderMesh.new()
	cm.top_radius = 0.62
	cm.bottom_radius = 0.62
	cm.height = 0.03
	cm.radial_segments = 24
	ring.mesh = cm
	var rmat := StandardMaterial3D.new()
	rmat.albedo_color = Color(1.0, 0.9, 0.35)
	rmat.emission_enabled = true
	rmat.emission = Color(0.9, 0.75, 0.2)
	ring.material_override = rmat
	add_child(ring)

	cam = Camera3D.new()
	cam.fov = 58.0
	cam.near = 0.3
	cam.far = 260.0
	cam.current = true
	add_child(cam)


func _build_players() -> void:
	for i in range(22):
		var root := Node3D.new()
		var p = game.ps[i]
		var c := HOME if p.team == M.A else AWAY
		if p.role == 0:
			c = KEEPER

		var body := MeshInstance3D.new()
		var cap := CapsuleMesh.new()
		cap.radius = 0.30
		cap.height = 1.30
		cap.radial_segments = 12
		body.mesh = cap
		body.position = Vector3(0.0, 0.95, 0.0)
		body.material_override = _mat(c)
		root.add_child(body)

		var head := MeshInstance3D.new()
		var hs := SphereMesh.new()
		hs.radius = 0.17
		hs.height = 0.34
		hs.radial_segments = 12
		hs.rings = 6
		head.mesh = hs
		head.position = Vector3(0.0, 1.78, 0.0)
		head.material_override = _mat(Color(0.72, 0.55, 0.42))
		root.add_child(head)

		var legs := MeshInstance3D.new()
		var lb := BoxMesh.new()
		lb.size = Vector3(0.34, 0.7, 0.26)
		legs.mesh = lb
		legs.position = Vector3(0.0, 0.35, 0.0)
		legs.material_override = _mat(c.darkened(0.25))
		root.add_child(legs)

		add_child(root)
		players.append(root)


func _build_hud() -> void:
	var layer := CanvasLayer.new()
	add_child(layer)
	hud = Control.new()
	hud.set_script(HudScript)
	layer.add_child(hud)
	hud.game = game


func _process(delta: float) -> void:
	game.step(delta)
	_sync(delta)
	if hud != null:
		hud.refresh()


func _sync(_delta: float) -> void:
	if game == null:
		return
	for i in range(players.size()):
		var p = game.ps[i]
		var node: Node3D = players[i]
		node.position = Vector3(p.x, 0.0, p.z)
		var dx: float = p.x - p.px
		var dz: float = p.z - p.pz
		if absf(dx) + absf(dz) > 0.0005:
			node.rotation.y = atan2(dx, dz)
	if ball != null:
		ball.position = Vector3(game.bx, game.by, game.bz)
	if ring != null and game.ctrl >= 0:
		var cp = game.ps[game.ctrl]
		ring.position = Vector3(cp.x, 0.03, cp.z)
	if cam != null:
		var cz: float = clampf(game.bz - 21.0, -M.HALF_L + 1.0, M.HALF_L - 1.0)
		cam.position = Vector3(game.bx * 0.42, 15.0, cz)
		cam.look_at(Vector3(game.bx * 0.6, 0.0, game.bz + 8.0), Vector3.UP)
