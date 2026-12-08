extends SceneTree
## Headless test: home side does nothing, so we can see whether the away AI attacks and scores.

const M := preload("res://match.gd")


func _init() -> void:
	var g = M.new()
	var t := 0.0
	var dt := 1.0 / 60.0
	var last_a: int = 0
	var last_b: int = 0
	var goals_a := 0
	var goals_b := 0
	var shots_a := 0
	var shots_b := 0
	while t < 900.0:
		g.in_x = 0.0
		g.in_z = 0.0
		g.step(dt)
		t += dt
		for e in g.events:
			if e.begins_with("shot:"):
				var idx: int = int(String(e).substr(5))
				if idx < 11:
					shots_a += 1
				else:
					shots_b += 1
		g.events.clear()
		if g.score_a != last_a or g.score_b != last_b:
			last_a = g.score_a
			last_b = g.score_b
		if g.finished:
			break
	print("IDLE-HOME FINAL t=%.1f score %d-%d shots home=%d away=%d" % [t, g.score_a, g.score_b, shots_a, shots_b])
	quit()
