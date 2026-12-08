extends SceneTree
## Headless simulation test with a goal-seeking bot, plus diagnostics.

const M := preload("res://match.gd")


func _init() -> void:
	var g = M.new()
	var t := 0.0
	var dt := 1.0 / 60.0
	var last_a: int = 0
	var last_b: int = 0
	var goals := 0
	var shots := 0
	var passes := 0
	var have_ball := 0
	var max_z := -999.0
	while t < 900.0:
		var c = g.ps[g.ctrl]
		var dx: float = g.bx - c.x
		var dz: float = g.bz - c.z
		var d: float = sqrt(dx * dx + dz * dz)
		var gz: float = g.goal_z(0)
		if d < 1.0:
			have_ball += 1
			# dribble at goal
			var gx: float = 0.0 - c.x
			var gzz: float = gz - c.z
			var gd: float = sqrt(gx * gx + gzz * gzz)
			g.in_x = gx / gd
			g.in_z = gzz / gd
			if gd < 26.0:
				g.shoot_pressed = true
				shots += 1
		else:
			g.in_x = clampf(dx / 5.0, -1.0, 1.0)
			g.in_z = clampf(dz / 5.0, -1.0, 1.0)
		g.step(dt)
		t += dt
		if g.bz > max_z:
			max_z = g.bz
		if g.score_a != last_a or g.score_b != last_b:
			print("GOAL t=%.1f score %d-%d" % [t, g.score_a, g.score_b])
			last_a = g.score_a
			last_b = g.score_b
			goals += 1
		if g.finished:
			break
	print("FINAL t=%.1f score %d-%d goals=%d shots=%d have_ball_frames=%d max_ball_z=%.1f" % [t, g.score_a, g.score_b, goals, shots, have_ball, max_z])
	quit()
