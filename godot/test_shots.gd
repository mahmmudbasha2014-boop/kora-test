extends SceneTree
## Fifty shots at goal from realistic spots, through the game's own shoot(), to answer one question:
## does a shot ever go in? A zero here means the match can run for 90 minutes and end 0-0, which is
## what the emulator run showed, and no amount of formation or camera work fixes that.

const M := preload("res://match.gd")

func _init() -> void:
	seed(20261221)
	var n := 50
	var goals := 0
	var on := 0
	var blocked := 0
	var woodwork := 0
	var ev := {}
	var tally := func(k: String) -> void:
		ev[k] = int(ev.get(k, 0)) + 1
	for i in range(n):
		var g = M.new()
		var idx := -1
		for k in range(g.ps.size()):
			if g.ps[k].team == g.A:
				idx = k
				break
		if idx < 0:
			print("SUMMARY harness_error=1 (no player on team A)")
			quit(2)
			return
		# A fresh match starts on a kickoff, and the restart overwrites the ball. Wait for open play,
		# otherwise every "shot" is a kickoff, which is exactly what the first version of this test did.
		var guard := 0
		while g.phase != "play" and guard < 1200:
			g.step(1.0 / 60.0)
			guard += 1
		var p = g.ps[idx]
		p.x = randf_range(-9.0, 9.0)
		p.z = g.goal_z(p.team) - g._dir(p.team) * randf_range(12.0, 20.0)
		g.bx = p.x
		g.bz = p.z
		g.owner = idx
		var before: int = g.score_a + g.score_b
		var ev_before: int = g.events.size()
		g.shoot(idx, 1.0)
		if i < 3:
			print("  shot %d: player=(%.1f,%.1f) goal_z=%.1f bv=(%.1f,%.1f) by=%.2f" % [i, p.x, p.z, g.goal_z(p.team), g.bvx, g.bvz, g.by])
		if g.pend_shot_on:
			on += 1
		var t := 0.0
		var close := 999.0
		if i == 0:
			print("trace: phase=%s start bz=%.2f bvz=%.2f goal_z=%.2f player_z=%.2f owner=%d" % [g.phase, g.bz, g.bvz, g.goal_z(p.team), p.z, g.owner])
		while t < 4.0:
			g.step(1.0 / 60.0)
			t += 1.0 / 60.0
			close = minf(close, absf(g.bz - g.goal_z(p.team)))
			if i == 0 and int(t * 60.0) % 12 == 0:
				print("  trace t=%.2f bz=%.2f bx=%.2f by=%.2f bvz=%.2f owner=%d phase=%s" % [t, g.bz, g.bx, g.by, g.bvz, g.owner, g.phase])
			if g.score_a + g.score_b > before:
				break
		if i < 3:
			var tail := []
			for k in range(ev_before, g.events.size()):
				tail.append(String(g.events[k]))
			print("    end=(%.1f,%.1f,%.2f) phase=%s events=%s" % [g.bx, g.bz, g.by, g.phase, str(tail)])
		for e in g.events:
			tally.call(String(e))
		if g.score_a + g.score_b > before:
			goals += 1
		elif close < 1.2:
			woodwork += 1
		else:
			blocked += 1
	print("shots=%d on_target=%d goals=%d stopped_near_the_line=%d never_reached=%d" % [n, on, goals, woodwork, blocked])
	var rate := float(goals) / float(n)
	print("goal rate per shot = %.2f" % rate)
	print("events: %s" % str(ev))
	if goals == 0:
		print("SUMMARY shots=%d goals=0 FAIL: not one of %d shots went in" % [n, n])
		quit(1)
		return
	print("SUMMARY shots=%d goals=%d rate=%.2f" % [n, goals, rate])
	quit(0)
