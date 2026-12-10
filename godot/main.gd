extends Node3D
## Builds the stadium, the 22 players and the ball in code, runs the match, follows the ball.

const M := preload("res://match.gd")
const HudScript := preload("res://hud.gd")
const PlayerScript := preload("res://player.gd")

const HOME_SHIRT := Color(0.47, 0.17, 0.88)
const HOME_SHORTS := Color(0.96, 0.96, 0.98)
const AWAY_SHIRT := Color(0.88, 0.13, 0.18)
const AWAY_SHORTS := Color(0.09, 0.09, 0.13)
const KEEPER_SHIRT := Color(0.97, 0.79, 0.16)

var game: RefCounted = null
var ball: MeshInstance3D = null
var players: Array = []
var ring: MeshInstance3D = null
var cam: Camera3D = null
var hud: Control = null

var amb: AudioStreamPlayer = null
var voice: AudioStreamPlayer = null
var pool: Array = []
var pool_i := 0

var commentary := ""
var commentary_t := 0.0
var cam_pos := Vector3(0, 15, -21)
var autoplay := false
var shots_dir := ""
var shot_t := 0.0
var shot_i := 0
var frame_mode := false
var sim_speed := 1
var frames_max := 1200
var skip_steps := 0
var frame_i := 0
var cam_look := Vector3.ZERO


func _ready() -> void:
	autoplay = OS.get_environment("GOAL_AUTOPLAY") == "1"
	shots_dir = OS.get_environment("GOAL_SHOTS_DIR")
	frame_mode = OS.get_environment("GOAL_FRAMES") == "1"
	sim_speed = int(OS.get_environment("GOAL_SIM_SPEED"))
	if sim_speed < 1:
		sim_speed = 1
	frames_max = int(OS.get_environment("GOAL_FRAMES_MAX"))
	if frames_max < 10:
		frames_max = 1200
	skip_steps = int(OS.get_environment("GOAL_SKIP_STEPS"))
	if skip_steps > 0:
		var sd := int(OS.get_environment("GOAL_SEED"))
		if sd != 0:
			seed(sd)
		for _k in range(skip_steps):
			_bot_drive()
			game.step(1.0 / 60.0)
		_handle_events()
	game = M.new()
	_build_environment()
	_build_stadium()
	_build_pitch()
	_build_players()
	_build_ball()
	_build_camera()
	_build_audio()
	_build_hud()
	_sync(0.0)


func _mat(c: Color) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = 0.85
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


func _build_environment() -> void:
	var env := Environment.new()
	var sky_mat := ProceduralSkyMaterial.new()
	sky_mat.sky_top_color = Color(0.04, 0.03, 0.12)
	sky_mat.sky_horizon_color = Color(0.16, 0.09, 0.28)
	sky_mat.ground_bottom_color = Color(0.03, 0.02, 0.06)
	sky_mat.ground_horizon_color = Color(0.14, 0.08, 0.24)
	sky_mat.sun_angle_max = 40.0
	var sky := Sky.new()
	sky.sky_material = sky_mat
	env.background_mode = Environment.BG_SKY
	env.sky = sky
	env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
	env.ambient_light_energy = 1.0
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	var key := DirectionalLight3D.new()
	key.rotation_degrees = Vector3(-58.0, -30.0, 0.0)
	key.light_energy = 1.35
	key.light_color = Color(1.0, 0.98, 0.94)
	add_child(key)

	var fill := DirectionalLight3D.new()
	fill.rotation_degrees = Vector3(-40.0, 150.0, 0.0)
	fill.light_energy = 0.45
	fill.light_color = Color(0.75, 0.80, 1.0)
	add_child(fill)


func _build_stadium() -> void:
	# outfield ground
	_box(Vector3(260.0, 0.4, 320.0), Vector3(0.0, -0.30, 0.0), Color(0.035, 0.10, 0.05))

	# tiered stands with a crowd sitting on the steps
	var stand_col := Color(0.13, 0.12, 0.20)
	var back_col := Color(0.07, 0.06, 0.13)
	var near := 63.0
	var rows := 9
	var row_dz := 2.3
	var row_dy := 1.0
	var first_y := 1.5
	var seats: Array = []
	var palette := [
		Color(0.85, 0.25, 0.30), Color(0.25, 0.45, 0.90), Color(0.95, 0.85, 0.35),
		Color(0.90, 0.90, 0.95), Color(0.30, 0.75, 0.45), Color(0.70, 0.35, 0.85),
		Color(0.95, 0.55, 0.20), Color(0.22, 0.22, 0.30),
	]
	for side in range(4):
		for r in range(rows):
			var d := near + float(r) * row_dz
			var top := first_y + float(r) * row_dy
			var along := 190.0
			var step_size := Vector3(along, row_dy, row_dz) if side < 2 else Vector3(row_dz, row_dy, along)
			var step_pos := Vector3(0, top - row_dy * 0.5, -d) if side == 0 else (
				Vector3(0, top - row_dy * 0.5, d) if side == 1 else (
					Vector3(-d, top - row_dy * 0.5, 0) if side == 2 else Vector3(d, top - row_dy * 0.5, 0)))
			_box(step_size, step_pos, stand_col)
			var count := 44
			for i in range(count):
				var t := (float(i) / float(count - 1) - 0.5) * 178.0
				var pos := Vector3(t, top + 0.32, -d) if side == 0 else (
					Vector3(t, top + 0.32, d) if side == 1 else (
						Vector3(-d, top + 0.32, t) if side == 2 else Vector3(d, top + 0.32, t)))
				seats.append({"p": pos, "c": palette[randi() % palette.size()]})
		# back wall behind the last row
		var bw := 12.0
		var wall_size := Vector3(190.0, bw, 1.0) if side < 2 else Vector3(1.0, bw, 190.0)
		var wall_d := near + float(rows) * row_dz + 1.0
		var wall_pos := Vector3(0, bw * 0.5, -wall_d) if side == 0 else (
			Vector3(0, bw * 0.5, wall_d) if side == 1 else (
				Vector3(-wall_d, bw * 0.5, 0) if side == 2 else Vector3(wall_d, bw * 0.5, 0)))
		_box(wall_size, wall_pos, back_col)

	var crowd := MultiMesh.new()
	crowd.transform_format = MultiMesh.TRANSFORM_3D
	crowd.use_colors = true
	var cm := BoxMesh.new()
	cm.size = Vector3(0.42, 0.62, 0.42)
	crowd.mesh = cm
	crowd.instance_count = seats.size()
	for i in range(seats.size()):
		var sd: Dictionary = seats[i]
		crowd.set_instance_transform(i, Transform3D(Basis(), sd["p"]))
		crowd.set_instance_color(i, sd["c"])
	var mmi := MultiMeshInstance3D.new()
	mmi.multimesh = crowd
	var crowd_mat := StandardMaterial3D.new()
	crowd_mat.vertex_color_use_as_albedo = true
	crowd_mat.roughness = 1.0
	mmi.material_override = crowd_mat
	add_child(mmi)

	# floodlight towers
	for sx in [-1.0, 1.0]:
		for sz in [-1.0, 1.0]:
			var pole := MeshInstance3D.new()
			var cyl := CylinderMesh.new()
			cyl.top_radius = 0.5
			cyl.bottom_radius = 0.8
			cyl.height = 26.0
			pole.mesh = cyl
			pole.position = Vector3(sx * 92.0, 13.0, sz * 86.0)
			pole.material_override = _mat(Color(0.16, 0.16, 0.22))
			add_child(pole)
			var head := _box(Vector3(7.0, 3.4, 0.7), Vector3(sx * 92.0, 26.5, sz * 86.0), Color(1.0, 0.98, 0.86))
			head.rotation_degrees = Vector3(0.0, 0.0, 0.0)
			var hm := StandardMaterial3D.new()
			hm.albedo_color = Color(1.0, 0.97, 0.85)
			hm.emission_enabled = true
			hm.emission = Color(1.0, 0.95, 0.80)
			hm.emission_energy_multiplier = 2.0
			head.material_override = hm


func _build_pitch() -> void:
	var stripes := 14
	var total := M.HALF_L * 2.0
	var depth := total / float(stripes)
	for i in range(stripes):
		var z0 := -M.HALF_L + depth * float(i)
		var c := Color(0.11, 0.46, 0.19) if i % 2 == 0 else Color(0.08, 0.38, 0.15)
		_box(Vector3(M.HALF_W * 2.0, 0.12, depth), Vector3(0.0, -0.06, z0 + depth * 0.5), c)

	var line := Color(0.96, 0.97, 1.0)
	var lw := 0.16
	var ly := 0.02
	_box(Vector3(lw, 0.04, total), Vector3(-M.HALF_W, ly, 0.0), line)
	_box(Vector3(lw, 0.04, total), Vector3(M.HALF_W, ly, 0.0), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, -M.HALF_L), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, M.HALF_L), line)
	_box(Vector3(M.HALF_W * 2.0, 0.04, lw), Vector3(0.0, ly, 0.0), line)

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

	for side in [-1.0, 1.0]:
		var gz: float = side * M.HALF_L
		_box(Vector3(40.3, 0.04, lw), Vector3(0.0, ly, gz - side * 16.5), line)
		_box(Vector3(lw, 0.04, 16.5), Vector3(-20.15, ly, gz - side * 8.25), line)
		_box(Vector3(lw, 0.04, 16.5), Vector3(20.15, ly, gz - side * 8.25), line)
		_box(Vector3(18.32, 0.04, lw), Vector3(0.0, ly, gz - side * 5.5), line)
		_box(Vector3(lw, 0.04, 5.5), Vector3(-9.16, ly, gz - side * 2.75), line)
		_box(Vector3(lw, 0.04, 5.5), Vector3(9.16, ly, gz - side * 2.75), line)
		# penalty spot
		var spot := MeshInstance3D.new()
		var cyl := CylinderMesh.new()
		cyl.top_radius = 0.22
		cyl.bottom_radius = 0.22
		cyl.height = 0.05
		spot.mesh = cyl
		spot.position = Vector3(0.0, ly, gz - side * 11.0)
		spot.material_override = _mat(line)
		add_child(spot)
		# goal frame
		_box(Vector3(0.12, M.GOAL_H, 0.12), Vector3(-M.GOAL_HALF, M.GOAL_H * 0.5, gz), line)
		_box(Vector3(0.12, M.GOAL_H, 0.12), Vector3(M.GOAL_HALF, M.GOAL_H * 0.5, gz), line)
		_box(Vector3(M.GOAL_HALF * 2.0, 0.12, 0.12), Vector3(0.0, M.GOAL_H, gz), line)
		# net: thin grid panels behind the goal
		for k in range(7):
			_box(Vector3(M.GOAL_HALF * 2.0, 0.03, 0.03), Vector3(0.0, 0.35 + float(k) * 0.35, gz + side * 1.5), Color(0.85, 0.88, 0.95))
		for k in range(7):
			_box(Vector3(0.03, M.GOAL_H, 0.03), Vector3(-M.GOAL_HALF + float(k) * (M.GOAL_HALF * 2.0 / 6.0), M.GOAL_H * 0.5, gz + side * 1.5), Color(0.85, 0.88, 0.95))


func _build_players() -> void:
	for i in range(22):
		var p = game.ps[i]
		var node := Node3D.new()
		node.set_script(PlayerScript)
		var shirt := HOME_SHIRT
		var shorts := HOME_SHORTS
		if p.team == M.B:
			shirt = AWAY_SHIRT
			shorts = AWAY_SHORTS
		if p.role == 0:
			shirt = KEEPER_SHIRT
			shorts = Color(0.10, 0.10, 0.12)
		add_child(node)
		node.setup(shirt, shorts, shirt.darkened(0.25))
		players.append(node)

	ball = MeshInstance3D.new()
	var sm := SphereMesh.new()
	sm.radius = M.BALL_R * 1.25
	sm.height = M.BALL_R * 2.5
	sm.radial_segments = 16
	sm.rings = 10
	ball.mesh = sm
	var bmat := StandardMaterial3D.new()
	bmat.albedo_color = Color(1.0, 1.0, 1.0)
	bmat.emission_enabled = true
	bmat.emission = Color(0.55, 0.55, 0.60)
	ball.material_override = bmat
	add_child(ball)

	ring = MeshInstance3D.new()
	var cm := CylinderMesh.new()
	cm.top_radius = 0.60
	cm.bottom_radius = 0.60
	cm.height = 0.03
	cm.radial_segments = 24
	ring.mesh = cm
	var rmat := StandardMaterial3D.new()
	rmat.albedo_color = Color(1.0, 0.92, 0.40)
	rmat.emission_enabled = true
	rmat.emission = Color(0.95, 0.82, 0.25)
	rmat.emission_energy_multiplier = 1.4
	ring.material_override = rmat
	add_child(ring)


func _build_ball() -> void:
	pass


func _build_camera() -> void:
	cam = Camera3D.new()
	cam.fov = 62.0
	cam.near = 0.3
	cam.far = 420.0
	cam.current = true
	cam_pos = Vector3(0.0, 15.0, -21.0)
	add_child(cam)


func _build_audio() -> void:
	amb = AudioStreamPlayer.new()
	var crowd: AudioStreamWAV = load("res://sfx/crowd.wav")
	if crowd != null:
		crowd.loop_mode = AudioStreamWAV.LOOP_FORWARD
		crowd.loop_begin = 0
		crowd.loop_end = 0
		amb.stream = crowd
		amb.volume_db = -26.0
		add_child(amb)
		amb.play()
	voice = AudioStreamPlayer.new()
	voice.volume_db = 1.0
	add_child(voice)
	for i in range(4):
		var p := AudioStreamPlayer.new()
		add_child(p)
		pool.append(p)


func _say_voice(name: String) -> void:
	if voice == null:
		return
	var path := "res://sfx/%s.wav" % name
	if not ResourceLoader.exists(path):
		return
	voice.stream = load(path)
	voice.play()


func _play(name: String, db := 0.0) -> void:
	if pool.is_empty():
		return
	var path := "res://sfx/%s.wav" % name
	if not ResourceLoader.exists(path):
		return
	var p: AudioStreamPlayer = pool[pool_i % pool.size()]
	pool_i += 1
	p.stream = load(path)
	p.volume_db = db
	p.play()


func _build_hud() -> void:
	var layer := CanvasLayer.new()
	add_child(layer)
	hud = Control.new()
	hud.set_script(HudScript)
	layer.add_child(hud)
	hud.game = game


func _process(delta: float) -> void:
	for _si in range(sim_speed):
		if autoplay:
			_bot_drive()
		game.step(1.0 / 60.0)
		_handle_events()
	_sync(delta)
	if commentary_t > 0.0:
		commentary_t -= delta
		if commentary_t <= 0.0:
			commentary = ""
	if hud != null:
		hud.commentary = commentary
		hud.refresh()
	_capture(delta)


func _say(text: String, seconds := 2.6) -> void:
	commentary = text
	commentary_t = seconds


func _handle_events() -> void:
	for e in game.events:
		var ev: String = e
		if ev == "goal_a":
			_play("cheer", -4.0)
			_say_voice("v_goal")
			_say("جوووول! الشبكة اتفتحت", 3.4)
		elif ev == "goal_b":
			_play("ooh", -6.0)
			_say("هدف للخصم", 3.0)
		elif ev.begins_with("shot"):
			_play("kick", -5.0)
			var si: int = int(ev.substr(5)) if ev.length() > 5 else -1
			if si >= 0 and si < players.size():
				players[si].kick()
			if si < 11 and randf() < 0.45:
				_say_voice("v_shot")
				_say("تسديدة!", 1.8)
		elif ev == "miss":
			if randf() < 0.5:
				_say_voice("v_miss")
				_say("فرصة ضائعة!", 1.8)
		elif ev == "danger":
			_say_voice("v_danger")
			_say("كرة خطيرة قدام المرمى!", 2.0)
		elif ev.begins_with("pass"):
			_play("kick", -13.0)
			var pi: int = int(ev.substr(5)) if ev.length() > 5 else -1
			if pi >= 0 and pi < players.size():
				players[pi].kick()
			if pi < 11 and randf() < 0.3:
				_say_voice("v_pass")
				_say("باص جميل!", 1.6)
		elif ev == "whistle":
			_play("whistle", -7.0)
			_say_voice("v_whistle")
			_say("صافرة النهاية", 2.4)
		elif ev == "post":
			_play("post", -6.0)
			_say("في القائم!", 2.0)
	game.events.clear()


func _sync(delta: float) -> void:
	if game == null:
		return
	for i in range(players.size()):
		var p = game.ps[i]
		var node: Node3D = players[i]
		node.position = Vector3(p.x, 0.0, p.z)
		var dx: float = p.x - p.px
		var dz: float = p.z - p.pz
		var spd := 0.0
		if delta > 0.0:
			spd = sqrt(dx * dx + dz * dz) / delta
		if absf(dx) + absf(dz) > 0.0005:
			node.rotation.y = atan2(dx, dz)
		node.animate(delta, spd)

	if ball != null:
		ball.position = Vector3(game.bx, game.by, game.bz)
		var vx: float = game.bvx
		var vz: float = game.bvz
		var vlen: float = sqrt(vx * vx + vz * vz)
		if vlen > 0.2 and delta > 0.0:
			var axis := Vector3(vz, 0.0, -vx).normalized()
			ball.rotate(axis, vlen * delta / M.BALL_R * 0.35)

	if ring != null and game.ctrl >= 0:
		var cp = game.ps[game.ctrl]
		ring.position = Vector3(cp.x, 0.03, cp.z)

	if cam != null:
		var target := Vector3(game.bx * 0.42, 11.5, clampf(game.bz - 17.5, -M.HALF_L + 2.0, M.HALF_L - 2.0))
		var look := Vector3(game.bx * 0.62, 0.0, game.bz + 8.0)
		if delta > 0.0:
			var k: float = clampf(delta * 5.0, 0.0, 1.0)
			cam_pos = cam_pos.lerp(target, k)
			cam_look = cam_look.lerp(look, k)
		else:
			cam_pos = target
			cam_look = look
		cam.position = cam_pos
		cam.look_at(cam_look, Vector3.UP)


func _bot_drive() -> void:
	if game.ctrl < 0:
		return
	var c = game.ps[game.ctrl]
	var dx: float = game.bx - c.x
	var dz: float = game.bz - c.z
	var d: float = sqrt(dx * dx + dz * dz)
	if d < 1.0:
		var gz: float = game.goal_z(0)
		var gx: float = 0.0 - c.x
		var gzz: float = gz - c.z
		var gd: float = sqrt(gx * gx + gzz * gzz)
		if gd > 0.01:
			game.in_x = gx / gd
			game.in_z = gzz / gd
		if gd < 26.0:
			game.shoot_pressed = true
	else:
		game.in_x = clampf(dx / 5.0, -1.0, 1.0)
		game.in_z = clampf(dz / 5.0, -1.0, 1.0)


func _capture(delta: float) -> void:
	if shots_dir == "":
		return
	if frame_mode:
		frame_i += 1
		if frame_i % 2 == 0 and frame_i < frames_max:
			var fi := get_viewport().get_texture().get_image()
			if fi != null:
				fi.save_png("%s/f_%05d.png" % [shots_dir, frame_i / 2])
		return
	shot_t += delta
	if shot_t >= 2.5 and shot_i < 8:
		shot_t = 0.0
		shot_i += 1
		var img := get_viewport().get_texture().get_image()
		if img != null:
			img.save_png("%s/shot_%d.png" % [shots_dir, shot_i])
