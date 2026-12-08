extends RefCounted
## Match simulation: 11 v 11, touch-controlled home side, simple AI.
## Ported 1:1 from the working Java prototype so behaviour is identical.

const HALF_L := 52.5
const HALF_W := 34.0
const GOAL_HALF := 3.66
const GOAL_H := 2.44
const BALL_R := 0.12
const A := 0
const B := 1

const FORM := [
	Vector2(0.00, 0.95),
	Vector2(-0.72, 0.66), Vector2(-0.26, 0.70), Vector2(0.26, 0.70), Vector2(0.72, 0.66),
	Vector2(-0.80, 0.32), Vector2(-0.28, 0.34), Vector2(0.28, 0.34), Vector2(0.80, 0.32),
	Vector2(-0.28, 0.12), Vector2(0.28, 0.12),
]

class Pl:
	var x := 0.0
	var z := 0.0
	var px := 0.0
	var pz := 0.0
	var hx := 0.0
	var hz := 0.0
	var team := 0
	var role := 0
	var speed := 7.0
	var num := 1

var ps: Array = []
var bx := 0.0
var bz := 0.0
var by := BALL_R
var bvx := 0.0
var bvz := 0.0
var bvy := 0.0
var score_a := 0
var score_b := 0
var clock := 0.0
var half := 1
var finished := false
var wait := 0.0
var banner := ""
var banner_t := 0.0
var now := 0.0
var last_touch_team := -1
var last_touch_time := -100.0
var ctrl := -1
var events: Array = []
var last_carrier := -1
var last_danger := -100.0
var carrier_hold := 0.0

var in_x := 0.0
var in_z := 0.0
var pass_pressed := false
var shoot_pressed := false


func _init() -> void:
	for t in range(2):
		for i in range(11):
			var p := Pl.new()
			p.team = t
			p.role = 0 if i == 0 else (1 if i <= 4 else (2 if i <= 8 else 3))
			p.num = i + 1
			p.speed = 7.6 if i == 0 else (7.6 if p.role == 3 else 7.2)
			p.hx = FORM[i].x * HALF_W
			p.hz = (-1.0 if t == A else 1.0) * FORM[i].y * HALF_L
			ps.append(p)
	reset_positions(A)


func reset_positions(kickoff: int) -> void:
	for p in ps:
		p.x = p.hx
		p.z = p.hz
		p.px = p.x
		p.pz = p.z
	var st: Pl = ps[kickoff * 11 + 9]
	st.x = -1.2
	st.z = -1.4 if kickoff == A else 1.4
	bx = 0.0
	bz = 0.0
	by = BALL_R
	bvx = 0.0
	bvz = 0.0
	bvy = 0.0
	wait = 1.2
	last_touch_team = -1
	last_touch_time = -100.0


func new_match() -> void:
	score_a = 0
	score_b = 0
	clock = 0.0
	half = 1
	finished = false
	banner = ""
	banner_t = 0.0
	reset_positions(A)


func _dist(ax: float, az: float, bx2: float, bz2: float) -> float:
	var dx := ax - bx2
	var dz := az - bz2
	return sqrt(dx * dx + dz * dz)


func nearest_to_ball(team: int) -> int:
	var best := -1
	var bd := 1.0e9
	for i in range(11):
		var p: Pl = ps[team * 11 + i]
		var d := _dist(p.x, p.z, bx, bz)
		if d < bd:
			bd = d
			best = team * 11 + i
	return best


func nearest_n(team: int, n: int) -> Array:
	var arr: Array = []
	for i in range(1, 11):
		var p: Pl = ps[team * 11 + i]
		arr.append([_dist(p.x, p.z, bx, bz), team * 11 + i])
	arr.sort_custom(func(a, b): return a[0] < b[0])
	var out: Array = []
	for k in range(mini(n, arr.size())):
		out.append(arr[k][1])
	return out


func nearest_outfield(team: int) -> int:
	var best := -1
	var bd := 1.0e9
	for i in range(1, 11):
		var p: Pl = ps[team * 11 + i]
		var d := _dist(p.x, p.z, bx, bz)
		if d < bd:
			bd = d
			best = team * 11 + i
	return best


func goal_z(team: int) -> float:
	return HALF_L if team == A else -HALF_L


func _set_banner(s: String) -> void:
	banner = s
	banner_t = 2.4


func shoot(idx: int) -> void:
	var p: Pl = ps[idx]
	var gz := goal_z(p.team)
	var d := sqrt(bx * bx + (gz - bz) * (gz - bz))
	var spread := 0.8 + d * 0.12
	var aim_x := clampf(bx * 0.1 + (randf() - 0.5) * 2.0 * spread, -GOAL_HALF - 3.5, GOAL_HALF + 3.5)
	var dx := aim_x - bx
	var dz := gz - bz
	if d < 0.5:
		return
	var sp := 21.0 + randf() * 5.0
	var dl := sqrt(dx * dx + dz * dz)
	bvx = dx / dl * sp
	bvz = dz / dl * sp
	bvy = 2.6
	by = maxf(by, 0.4)
	last_touch_team = p.team
	last_touch_time = now + 0.35
	events.append("shot:%d" % idx)


func do_pass(idx: int) -> void:
	var p: Pl = ps[idx]
	var best := -1
	var bs := -1.0e9
	for i in range(11):
		var j := p.team * 11 + i
		if j == idx:
			continue
		var q: Pl = ps[j]
		var d := _dist(p.x, p.z, q.x, q.z)
		if d < 4.0 or d > 42.0:
			continue
		var forward := (q.z - p.z) * (1.0 if p.team == A else -1.0)
		var open := 0.0
		for k in range(1, 11):
			var o: Pl = ps[(1 - p.team) * 11 + k]
			open += _dist(o.x, o.z, q.x, q.z)
		var score := forward * 0.9 + open * 0.05 - absf(d - 18.0) * 0.25
		if score > bs:
			bs = score
			best = j
	if best < 0:
		shoot(idx)
		return
	var q2: Pl = ps[best]
	var dx := q2.x - bx
	var dz := q2.z - bz
	var d2 := sqrt(dx * dx + dz * dz)
	if d2 < 0.01:
		return
	var sp := clampf(d2 * 1.15, 11.0, 21.0)
	bvx = dx / d2 * sp
	bvz = dz / d2 * sp
	bvy = 1.2
	last_touch_team = p.team
	last_touch_time = now + 0.3
	events.append("pass:%d" % idx)


func step(dt: float) -> void:
	if finished:
		return
	if dt > 0.06:
		dt = 0.06
	if dt <= 0.0:
		return
	now += dt
	if banner_t > 0.0:
		banner_t -= dt
		if banner_t <= 0.0:
			banner = ""
	if wait > 0.0:
		wait -= dt
		return

	var near_a := nearest_to_ball(A)
	var near_b := nearest_to_ball(B)
	var press_a := nearest_n(A, 2)
	var press_b := nearest_n(B, 2)
	ctrl = nearest_outfield(A)

	var carrier := -1
	var n := nearest_to_ball(A)
	var m := nearest_to_ball(B)
	var dn := _dist(ps[n].x, ps[n].z, bx, bz)
	var dm := _dist(ps[m].x, ps[m].z, bx, bz)
	if dn <= dm and dn < 1.1:
		carrier = n
	elif dm < 1.1:
		carrier = m

	if carrier != last_carrier:
		last_carrier = carrier
		carrier_hold = 0.0
	elif carrier >= 0:
		carrier_hold += dt

	# ---- movement ----
	for i in range(ps.size()):
		var p: Pl = ps[i]
		p.px = p.x
		p.pz = p.z
		var tx := 0.0
		var tz := 0.0
		if p.role == 0:
			tx = clampf(bx * 0.55, -4.6, 4.6)
			tz = -HALF_L + 1.4 if p.team == A else HALF_L - 1.4
			if _dist(p.x, p.z, bx, bz) < 11.0 and (last_touch_team == 1 - p.team or carrier == i):
				tx = bx
				tz = bz
		elif i == ctrl:
			tx = p.x + in_x * 4.5
			tz = p.z + in_z * 4.5
		elif i == carrier and p.team != A:
			tx = clampf(bx * 0.35, -GOAL_HALF * 1.6, GOAL_HALF * 1.6)
			tz = goal_z(p.team)
		elif ((i in press_a) if p.team == A else (i in press_b)) and _dist(p.x, p.z, bx, bz) < 42.0:
			tx = bx + bvx * 0.22
			tz = bz + bvz * 0.22
		else:
			var shift_x := clampf(bx * 0.26, -9.0, 9.0)
			var shift_z := clampf(bz * 0.34, -15.0, 15.0)
			tx = p.hx + shift_x
			tz = p.hz + shift_z
		tx = clampf(tx, -HALF_W + 0.8, HALF_W - 0.8)
		tz = clampf(tz, -HALF_L + 0.8, HALF_L - 0.8)
		var dx := tx - p.x
		var dz := tz - p.z
		var d := sqrt(dx * dx + dz * dz)
		if d > 0.12:
			var sp := minf(p.speed, d / dt)
			p.x += dx / d * sp * dt
			p.z += dz / d * sp * dt

	# ---- human input ----
	if ctrl >= 0:
		var c: Pl = ps[ctrl]
		if shoot_pressed:
			shoot_pressed = false
			if _dist(c.x, c.z, bx, bz) < 2.6:
				shoot(ctrl)
		if pass_pressed:
			pass_pressed = false
			if _dist(c.x, c.z, bx, bz) < 2.6:
				do_pass(ctrl)

	# ---- AI on the ball ----
	if carrier >= 0 and ps[carrier].team != A:
		var p2: Pl = ps[carrier]
		var to_goal := absf(goal_z(p2.team) - p2.z)
		var press := 99.0
		for k in range(1, 11):
			var o: Pl = ps[A * 11 + k]
			press = minf(press, _dist(o.x, o.z, p2.x, p2.z))
		if to_goal < 30.0 and carrier_hold > 0.45:
			shoot(carrier)
		elif press < 3.4 and carrier_hold > 0.5:
			do_pass(carrier)

	# ---- ball sticks to the nearest player ----
	var stick := -1
	var sd := 1.0e9
	for i in range(ps.size()):
		var p: Pl = ps[i]
		var d := _dist(p.x, p.z, bx, bz)
		if d < 0.95 and d < sd:
			sd = d
			stick = i
	var ball_speed := sqrt(bvx * bvx + bvz * bvz)
	if stick >= 0 and ball_speed < 15.0 and now >= last_touch_time:
		var p: Pl = ps[stick]
		var vx := (p.x - p.px) / dt
		var vz := (p.z - p.pz) / dt
		var vl := sqrt(vx * vx + vz * vz)
		if vl > 0.6:
			bx = p.x + vx / vl * 0.55
			bz = p.z + vz / vl * 0.55
			bvx = vx * 0.96
			bvz = vz * 0.96
		else:
			var fz := 1.0 if p.team == A else -1.0
			bx = p.x
			bz = p.z + fz * 0.5
			bvx = 0.0
			bvz = 0.0
		by = BALL_R
		bvy = 0.0
		last_touch_team = p.team
		last_touch_time = now

	# ---- ball physics ----
	bx += bvx * dt
	bz += bvz * dt
	by += bvy * dt
	bvy -= 17.0 * dt
	if by < BALL_R:
		by = BALL_R
		bvy = -bvy * 0.42 if absf(bvy) > 1.2 else 0.0
	var fr := exp(-1.05 * dt)
	bvx *= fr
	bvz *= fr
	if absf(bvx) < 0.06:
		bvx = 0.0
	if absf(bvz) < 0.06:
		bvz = 0.0

	# ---- goals and restarts ----
	if bz > HALF_L - BALL_R:
		if absf(bx) < GOAL_HALF and by < GOAL_H:
			score_a += 1
			events.append("goal_a")
			_set_banner("هدف!")
			wait = 2.2
			reset_positions(B)
		else:
			events.append("miss")
			bx = clampf(bx, -8.0, 8.0)
			bz = HALF_L - 6.0
			bvx = 0.0
			bvz = 0.0
			bvy = 0.0
			last_touch_team = B
			last_touch_time = now
	elif bz < -HALF_L + BALL_R:
		if absf(bx) < GOAL_HALF and by < GOAL_H:
			score_b += 1
			events.append("goal_b")
			_set_banner("هدف!")
			wait = 2.2
			reset_positions(A)
		else:
			events.append("miss")
			bx = clampf(bx, -8.0, 8.0)
			bz = -HALF_L + 6.0
			bvx = 0.0
			bvz = 0.0
			bvy = 0.0
			last_touch_team = A
			last_touch_time = now
	elif absf(bx) > HALF_W - BALL_R:
		bx = clampf(bx, -HALF_W + 1.2, HALF_W - 1.2)
		bvx = 0.0
		bvz = 0.0
		last_touch_time = now
		last_touch_team = B if last_touch_team == A else A

	# ---- danger call ----
	if bz > HALF_L - 16.0 and now - last_danger > 14.0 and wait <= 0.0:
		last_danger = now
		events.append("danger")

	# ---- clock ----
	clock += dt
	if clock >= 90.0:
		if half == 1:
			half = 2
			clock = 0.0
			events.append("whistle")
			_set_banner("الشوط التاني")
			reset_positions(B)
		else:
			finished = true
			events.append("whistle")
			_set_banner("نهاية الماتش")
