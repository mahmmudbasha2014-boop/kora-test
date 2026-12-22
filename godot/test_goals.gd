extends SceneTree
## Headless: play three full matches with both sides on AI and report what football
## looks like: goals per match, shots, and how many shots found the target.

const M := preload("res://match.gd")


func _one(n: int) -> Array:
	var g = M.new()
	var t := 0.0
	var dt := 1.0 / 60.0
	var last_a: int = 0
	var last_b: int = 0
	var shots_a := 0
	var shots_b := 0
	var saves := 0
	var corners := 0
	while t < 900.0:
		g.in_x = 0.0
		g.in_z = 0.0
		g.step(dt)
		t += dt
		for e in g.events:
			var s := String(e)
			if s.begins_with("shot:"):
				if int(s.substr(5)) < 11:
					shots_a += 1
				else:
					shots_b += 1
			elif s == "save":
				saves += 1
			elif s == "corner":
				corners += 1
		g.events.clear()
		last_a = g.score_a
		last_b = g.score_b
		if g.finished:
			break
	print("MATCH %d: t=%.0f score %d-%d shots %d-%d saves=%d corners=%d" % [n, t, g.score_a, g.score_b, shots_a, shots_b, saves, corners])
	return [g.score_a + g.score_b, t]


func _init() -> void:
	var total := 0
	var played := 0
	for i in range(3):
		var r := _one(i + 1)
		total += int(r[0])
		played += 1
	var avg := float(total) / float(max(1, played))
	print("GOALS total=%d matches=%d average=%.2f" % [total, played, avg])
	print("VERDICT %s" % ("in range 2-4" if avg >= 2.0 and avg <= 4.0 else "OUT of range 2-4"))
	quit()
