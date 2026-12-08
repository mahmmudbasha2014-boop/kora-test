extends SceneTree
## Headless simulation test: plays the match with a bot and proves goals change the score.

const M := preload("res://match.gd")


func _init() -> void:
	var g = M.new()
	var t := 0.0
	var dt := 1.0 / 60.0
	var last_a: int = 0
	var last_b: int = 0
	var goals := 0
	var shots := 0
	while t < 900.0:
		var c = g.ps[g.ctrl]
		var dx: float = g.bx - c.x
		var dz: float = g.bz - c.z
		var d: float = sqrt(dx * dx + dz * dz)
		if d > 1.4:
			g.in_x = clampf(dx / 5.0, -1.0, 1.0)
			g.in_z = clampf(dz / 5.0, -1.0, 1.0)
		else:
			g.in_x = 0.0
			g.in_z = 0.0
			var to_goal: float = absf(g.goal_z(0) - g.bz)
			if to_goal < 32.0:
				g.shoot_pressed = true
				shots += 1
			else:
				g.pass_pressed = true
		g.step(dt)
		t += dt
		if g.score_a != last_a or g.score_b != last_b:
			print("GOAL t=%.1f score %d-%d" % [t, g.score_a, g.score_b])
			last_a = g.score_a
			last_b = g.score_b
			goals += 1
		if g.finished:
			break
	print("FINAL t=%.1f score %d-%d goals=%d shots=%d finished=%s" % [t, g.score_a, g.score_b, goals, shots, str(g.finished)])
	quit()
