extends SceneTree
## Headless AI-vs-AI harness: runs full 90-minute matches and prints match stats
## for both teams so symmetry and realism can be measured, not guessed.

const M := preload("res://match.gd")


func _init() -> void:
	var n := int(OS.get_environment("SIM_MATCHES")) if OS.get_environment("SIM_MATCHES") != "" else 3
	var dt := 1.0 / 30.0
	var keys := ["goals", "shots", "on_target", "corners", "offsides", "fouls", "yellow", "red", "passes", "passes_ok"]
	var tot := {}
	for k in keys:
		tot[k] = [0.0, 0.0]
	tot["poss"] = [0.0, 0.0]
	var evc := {}
	var dump := OS.get_environment("SIM_DUMP")
	var df: FileAccess = null
	if dump != "":
		df = FileAccess.open(dump, FileAccess.WRITE)
	var t0 := Time.get_ticks_msec()
	for m in range(n):
		seed(1000 + m)
		var g = M.new()
		g.ai_team = [true, true]
		var hsec := OS.get_environment("SIM_HALF")
		if hsec != "":
			g.half_seconds = float(hsec)
		var steps := 0
		while not g.finished and steps < 400000:
			g.step(dt)
			for e in g.events:
				var k: String = String(e).split(":")[0]
				evc[k] = int(evc.get(k, 0)) + 1
			g.events.clear()
			steps += 1
			if df != null and steps % 6 == 0:
				var line := "%.2f|%d|%d|%.2f|%.2f|%s|%s" % [g.clock + float(g.half - 1) * g.half_seconds, g.score_a, g.score_b, g.bx, g.bz, g.banner.replace("|", " "), g.phase]
				for pl in g.ps:
					line += "|%.2f,%.2f" % [pl.x, pl.z]
				df.store_line(line)
		var s: Dictionary = g.stats()
		print("MATCH %d  %d-%d  shots %s/%s  on %s/%s  corners %s/%s  offsides %s/%s  fouls %s/%s  cards %s+%s / %s+%s  pass%% %.0f/%.0f  poss %.0f/%.0f" % [
			m + 1, s["goals"][0], s["goals"][1],
			s["shots"][0], s["shots"][1], s["on_target"][0], s["on_target"][1],
			s["corners"][0], s["corners"][1], s["offsides"][0], s["offsides"][1],
			s["fouls"][0], s["fouls"][1],
			s["yellow"][0], s["red"][0], s["yellow"][1], s["red"][1],
			_acc(s["passes_ok"][0], s["passes"][0]), _acc(s["passes_ok"][1], s["passes"][1]),
			s["poss"][0], s["poss"][1]])
		for k in keys:
			tot[k][0] += float(s[k][0])
			tot[k][1] += float(s[k][1])
		tot["poss"][0] += float(s["poss"][0])
		tot["poss"][1] += float(s["poss"][1])
	var ms := Time.get_ticks_msec() - t0
	print("---- AVERAGE over %d matches (%.1f s wall, %.1f s per match) ----" % [n, ms / 1000.0, ms / 1000.0 / float(n)])
	print("goals      A %.2f  B %.2f" % [tot["goals"][0] / n, tot["goals"][1] / n])
	print("shots      A %.1f  B %.1f" % [tot["shots"][0] / n, tot["shots"][1] / n])
	print("on target  A %.1f  B %.1f" % [tot["on_target"][0] / n, tot["on_target"][1] / n])
	print("corners    A %.1f  B %.1f" % [tot["corners"][0] / n, tot["corners"][1] / n])
	print("offsides   A %.1f  B %.1f" % [tot["offsides"][0] / n, tot["offsides"][1] / n])
	print("fouls      A %.1f  B %.1f" % [tot["fouls"][0] / n, tot["fouls"][1] / n])
	print("cards      A %.1f+%.1f B %.1f+%.1f" % [tot["yellow"][0] / n, tot["red"][0] / n, tot["yellow"][1] / n, tot["red"][1] / n])
	print("passes     A %.0f  B %.0f" % [tot["passes"][0] / n, tot["passes"][1] / n])
	print("poss%%      A %.1f  B %.1f" % [tot["poss"][0] / n, tot["poss"][1] / n])
	print("events: ", evc)
	print("offside flags: ", evc.get("offside", 0))
	if df != null:
		df.close()
	quit()


func _acc(ok: float, total: float) -> float:
	if total <= 0.0:
		return 0.0
	return ok / total * 100.0
