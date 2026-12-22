extends RefCounted
## IN GOAL match engine v2.0
## One decision model for both teams, 45-minute halves with stoppage time,
## fouls / cards / free kicks / penalties, offside against the second-last defender,
## substitutions, stamina, and full match statistics.

const HALF_L := 52.5
const HALF_W := 34.0
const GOAL_HALF := 3.66
const GOAL_H := 2.44
const BALL_R := 0.12
const A := 0
const B := 1

const GK := 0
const DF := 1
const MF := 2
const FW := 3

const SLOTS := [
	Vector2(0.00, 0.035),
	Vector2(-0.68, 0.20), Vector2(-0.23, 0.16), Vector2(0.23, 0.16), Vector2(0.68, 0.20),
	Vector2(-0.44, 0.43), Vector2(0.00, 0.39), Vector2(0.44, 0.43),
	Vector2(-0.60, 0.70), Vector2(0.00, 0.75), Vector2(0.60, 0.70),
]
const ROLE_OF := [GK, DF, DF, DF, DF, MF, MF, MF, FW, FW, FW]
const NUM_OF := [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]
const BENCH_ROLE := [DF, DF, MF, MF, FW, FW, GK]
const KDIVE_T := 0.55


class Pl:
	var x := 0.0
	var z := 0.0
	var px := 0.0
	var pz := 0.0
	var vx := 0.0
	var vz := 0.0
	var fx := 0.0
	var fz := 1.0
	var team := 0
	var role := 0
	var speed := 7.0
	var num := 1
	var tx := 0.0
	var tz := 0.0
	var cool := 0.0
	var stumble := 0.0
	var mark := -1
	var stam := 1.0
	var off := false


# ---- squads ----
var ps: Array = []
var bench: Array = [[], []]
var subs_left := [3, 3]

# ---- ball & clock ----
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
var half_seconds := 2700.0
var added_time := 0.0
var stoppage := 0.0
var finished := false
var banner := ""
var banner_t := 0.0
var now := 0.0
var events: Array = []

# ---- control ----
var ai_team := [true, true]
var ctrl := -1
var sel := -1
var sel_t := 0.0
var switch_pressed := false
var pass_pressed := false
var shoot_pressed := false
var tackle_pressed := false
var sprint := false
var shoot_power := 1.0
var pass_buf := 0.0
var shoot_buf := 0.0
var uvel := Vector2.ZERO
var in_x := 0.0
var in_z := 0.0

# ---- play state ----
var owner := -1
var last_touch := -1
var lock_t := 0.0
## Who has already had their one chance to block the current kick.
var block_tried := {}
## The keeper gets one save roll per kick, not one per frame.
var keeper_tried := false
var phase := "kickoff"
var dead_t := 0.0
var dead_spot := Vector2.ZERO
var dead_team := A
var last_danger := -100.0
var ai_cool := 0.0

# ---- keeper dive (renderer hook) ----
var kdive_t := [0.0, 0.0]
var kdive_dir := [0.0, 0.0]
var kdive_x := [0.0, 0.0]

# ---- offside ----
var os_recv := -1
var os_team := -1
var os_spot := Vector2.ZERO
var pass_to := -1
var pass_t := -100.0
var pass_from := -1
var pend_shot_team := -1
var pend_shot_on := false
var pend_shot_t := -100.0
var team_shot_cool := [0.0, 0.0]
var os_flags := 0

# ---- stats (index 0 = team A, 1 = team B) ----
var shots := [0, 0]
var on_target := [0, 0]
var corners := [0, 0]
var offsides := [0, 0]
var fouls := [0, 0]
var yellows := [0, 0]
var reds := [0, 0]
var passes := [0, 0]
var passes_ok := [0, 0]
var poss := [0.0, 0.0]
var goals := [0, 0]
# mirrors kept for the HUD / renderer
var shots_a := 0
var shots_b := 0
var passes_a := 0
var passes_b := 0


func _init() -> void:
	for t in range(2):
		for i in range(11):
			var p := Pl.new()
			p.team = t
			p.role = ROLE_OF[i]
			p.num = NUM_OF[i]
			p.speed = _base_speed(p.role)
			ps.append(p)
		var n := 12
		for r in BENCH_ROLE:
			var b := Pl.new()
			b.team = t
			b.role = r
			b.num = n
			b.speed = _base_speed(r)
			bench[t].append(b)
			n += 1
	reset_positions(A)


func _base_speed(role: int) -> float:
	if role == GK:
		return 6.4
	if role == DF:
		return 7.0
	if role == MF:
		return 7.2
	return 7.4


func goal_z(team: int) -> float:
	return HALF_L if team == A else -HALF_L


func own_goal_z(team: int) -> float:
	return -HALF_L if team == A else HALF_L


func _dir(team: int) -> float:
	return 1.0 if team == A else -1.0


func minute() -> int:
	var m := int(clock / 60.0)
	return m + 45 if half == 2 else m


func slot_pos(i: int) -> Vector2:
	var p: Pl = ps[i]
	var s: Vector2 = SLOTS[i % 11]
	var sx := s.x * HALF_W * 0.92
	var sz := -HALF_L + s.y * 2.0 * HALF_L
	if p.team == B:
		sx = -sx
		sz = -sz
	return Vector2(sx, sz)


func reset_positions(kickoff: int) -> void:
	for i in range(ps.size()):
		var p: Pl = ps[i]
		var s := slot_pos(i)
		p.x = s.x
		p.z = s.y
		p.px = p.x
		p.pz = p.z
		p.vx = 0.0
		p.vz = 0.0
		p.stumble = 0.0
		p.cool = 0.0
		p.mark = -1
		p.fx = 0.0
		p.fz = _dir(p.team)
		if p.off:
			p.x = HALF_W + 4.0
			p.z = -HALF_L + float(i % 11) * 4.0
	owner = -1
	last_touch = -1
	bx = 0.0
	bz = 0.0
	by = BALL_R
	bvx = 0.0
	bvz = 0.0
	bvy = 0.0
	kdive_t = [0.0, 0.0]
	os_recv = -1
	os_team = -1
	dead_team = kickoff
	dead_spot = Vector2(0.0, 0.0)
	dead_t = 1.6
	phase = "kickoff"
	sel = nearest_outfield(A)
	ctrl = sel


func new_match() -> void:
	score_a = 0
	score_b = 0
	goals = [0, 0]
	clock = 0.0
	half = 1
	added_time = 0.0
	stoppage = 0.0
	finished = false
	shots = [0, 0]
	shots_a = 0
	shots_b = 0
	on_target = [0, 0]
	corners = [0, 0]
	offsides = [0, 0]
	fouls = [0, 0]
	yellows = [0, 0]
	reds = [0, 0]
	passes = [0, 0]
	passes_a = 0
	passes_b = 0
	passes_ok = [0, 0]
	poss = [0.0, 0.0]
	subs_left = [3, 3]
	banner = ""
	banner_t = 0.0
	events.clear()
	for t in range(2):
		for i in range(11):
			var p: Pl = ps[t * 11 + i]
			p.stam = 1.0
			p.off = false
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
		if p.off:
			continue
		var d := _dist(p.x, p.z, bx, bz)
		if d < bd:
			bd = d
			best = team * 11 + i
	return best


func nearest_n(team: int, n: int) -> Array:
	var arr: Array = []
	for i in range(11):
		var p: Pl = ps[team * 11 + i]
		if p.off:
			continue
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
		if p.off:
			continue
		var d := _dist(p.x, p.z, bx, bz)
		if d < bd:
			bd = d
			best = team * 11 + i
	return best


func switch_candidate() -> int:
	var arr: Array = []
	for i in range(1, 11):
		var q: Pl = ps[A * 11 + i]
		if q.off:
			continue
		arr.append([_dist(q.x, q.z, bx, bz), A * 11 + i])
	arr.sort_custom(func(a, b): return a[0] < b[0])
	for k in range(arr.size()):
		if arr[k][1] != sel:
			return arr[k][1]
	return arr[0][1] if arr.size() > 0 else -1


func _nearest_opp_dist(x: float, z: float, team: int) -> float:
	var bd := 1.0e9
	for i in range(11):
		var q: Pl = ps[(1 - team) * 11 + i]
		if q.off:
			continue
		bd = minf(bd, _dist(q.x, q.z, x, z))
	return bd


func _nearest_opponent(i: int) -> int:
	var p: Pl = ps[i]
	var best := -1
	var bd := 1.0e9
	for k in range(11):
		var j := (1 - p.team) * 11 + k
		var q: Pl = ps[j]
		if q.off:
			continue
		var d := _dist(p.x, p.z, q.x, q.z)
		if d < bd:
			bd = d
			best = j
	return best


func _lane_clear(ax: float, az: float, bx2: float, bz2: float, team: int) -> float:
	var dx := bx2 - ax
	var dz := bz2 - az
	var dl := sqrt(dx * dx + dz * dz)
	if dl < 0.01:
		return 0.0
	var best := 1.0
	for k in range(11):
		var o: Pl = ps[(1 - team) * 11 + k]
		if o.off:
			continue
		var t := ((o.x - ax) * dx + (o.z - az) * dz) / (dl * dl)
		if t < 0.05 or t > 0.95:
			continue
		var px2 := ax + dx * t
		var pz2 := az + dz * t
		var d := _dist(o.x, o.z, px2, pz2)
		if d < 3.2:
			best = minf(best, d / 3.2)
	return best


func pass_target(idx: int, dirx: float = 0.0, dirz: float = 0.0) -> int:
	var p: Pl = ps[idx]
	var dir := _dir(p.team)
	var best := -1
	var bs := -1.0e9
	for i in range(11):
		var j := p.team * 11 + i
		if j == idx:
			continue
		var q: Pl = ps[j]
		if q.role == GK or q.off:
			continue
		var d := _dist(p.x, p.z, q.x, q.z)
		if d < 3.0 or d > 46.0:
			continue
		var forward := (q.z - p.z) * dir
		var open := _nearest_opp_dist(q.x, q.z, p.team)
		var lane := _lane_clear(p.x, p.z, q.x, q.z, p.team)
		var align := 0.0
		if absf(dirx) + absf(dirz) > 0.25:
			var ddx := q.x - p.x
			var ddz := q.z - p.z
			var dl := maxf(sqrt(ddx * ddx + ddz * ddz), 0.01)
			align = (ddx / dl * dirx + ddz / dl * dirz) * 16.0
		var score := forward * 0.55 + open * 0.45 + lane * 7.0 - absf(d - 16.0) * 0.22 + align
		if score > bs:
			bs = score
			best = j
	return best


func _kick(from_i: int, to: Vector2, speed: float, loft: float) -> void:
	var p: Pl = ps[from_i]
	var dx := to.x - p.x
	var dz := to.y - p.z
	var d := sqrt(dx * dx + dz * dz)
	if d < 0.05:
		return
	bx = p.x
	bz = p.z
	bvx = dx / d * speed
	bvz = dz / d * speed
	bvy = loft
	by = maxf(by, 0.3)
	owner = -1
	last_touch = from_i
	lock_t = now + 0.10
	block_tried.clear()
	keeper_tried = false


func shoot(idx: int, power: float = 1.0) -> void:
	var p: Pl = ps[idx]
	var gz := goal_z(p.team)
	var d := _dist(p.x, p.z, 0.0, gz)
	if d < 1.0:
		return
	var spread := 1.10 + d * 0.09
	var aim_x := clampf(p.x * 0.12 + (randf() - 0.5) * 2.0 * spread, -GOAL_HALF - 2.2, GOAL_HALF + 2.2)
	var sp := (20.0 + randf() * 4.0) * clampf(power, 0.6, 1.35)
	_kick(idx, Vector2(aim_x, gz), sp, 2.0 + d * 0.02)
	var t := p.team
	shots[t] += 1
	pend_shot_team = t
	pend_shot_on = absf(aim_x) <= GOAL_HALF - 0.25
	pend_shot_t = now
	shots_a = shots[A]
	shots_b = shots[B]
	events.append("shot:%d" % idx)


func do_pass(idx: int, dirx: float = 0.0, dirz: float = 0.0) -> void:
	var p: Pl = ps[idx]
	var best := pass_target(idx, dirx, dirz)
	if randf() < 0.18:
		var fwx := _furthest_forward(idx)
		if fwx >= 0 and ps[fwx].z * _dir(p.team) > 0.0:
			best = fwx
	if best < 0:
		var d0 := _dir(p.team)
		_kick(idx, Vector2(clampf(p.x + randf_range(-7.0, 7.0), -HALF_W + 2.0, HALF_W - 2.0), clampf(p.z + d0 * 18.0, -HALF_L + 2.0, HALF_L - 2.0)), 16.0, 3.0)
		return
	var q: Pl = ps[best]
	var d := _dist(p.x, p.z, q.x, q.z)
	var flight := clampf(d / 16.0, 0.1, 0.9)
	var err := 0.6 + d * 0.075
	var to := Vector2(q.x + q.vx * flight * 0.8 + randf_range(-err, err), q.z + q.vz * flight * 0.8 + randf_range(-err, err))
	var sp := clampf(d * 1.25, 10.0, 22.0)
	_kick(idx, to, sp, 0.7)
	var t := p.team
	passes[t] += 1
	passes_a = passes[A]
	passes_b = passes[B]
	pass_to = best
	pass_t = now
	pass_from = idx
	_os_flag(idx, best)
	events.append("pass:%d" % idx)


# ---------------------------------------------------------------- offside
func _defender_line(def_team: int, dir: float) -> float:
	# z of the second-last defender of def_team, measured along the attacking direction
	var zs: Array = []
	for i in range(11):
		var q: Pl = ps[def_team * 11 + i]
		if q.off:
			continue
		zs.append(q.z * dir)
	if zs.size() < 2:
		return -HALF_L * dir
	zs.sort()
	# the deepest defender is normally the keeper; the second deepest is the line
	return float(zs[zs.size() - 2])


func _os_flag(from_i: int, to_i: int) -> void:
	var p: Pl = ps[from_i]
	var q: Pl = ps[to_i]
	var t := p.team
	var dir := _dir(t)
	if q.z * dir <= 0.0:
		return
	if (q.z - p.z) * dir <= 0.0:
		return
	var line := _defender_line(1 - t, dir)
	if q.z * dir > line + 0.25:
		os_flags += 1
		os_recv = to_i
		os_team = t
		os_spot = Vector2(q.x, q.z)


func _os_clear() -> void:
	os_recv = -1
	os_team = -1


# ---------------------------------------------------------------- restarts
func _set_banner(s: String) -> void:
	banner = s
	banner_t = 2.4


func _out(kind: String, team: int, spot: Vector2) -> void:
	phase = kind
	dead_team = team
	dead_spot = spot
	dead_t = 1.3
	owner = -1
	_os_clear()
	bx = clampf(spot.x, -HALF_W + 0.4, HALF_W - 0.4)
	bz = clampf(spot.y, -HALF_L + 0.4, HALF_L - 0.4)
	by = BALL_R
	bvx = 0.0
	bvz = 0.0
	bvy = 0.0
	events.append(kind)
	if kind == "throwin":
		_set_banner("تماس")
	elif kind == "corner":
		_set_banner("ركنية")
	elif kind == "goalkick":
		_set_banner("ركلة مرمى")
	elif kind == "freekick":
		_set_banner("ركلة حرة")
	elif kind == "penalty":
		_set_banner("ضربة جزاء")


func _take_restart() -> void:
	var spot := dead_spot
	var team := dead_team
	var taker := -1
	if phase == "goalkick":
		taker = team * 11
	elif phase == "penalty":
		taker = _nearest_in_team(team, spot)
	else:
		taker = _nearest_in_team(team, spot)
	bx = spot.x
	bz = spot.y
	by = BALL_R
	bvx = 0.0
	bvz = 0.0
	bvy = 0.0
	owner = -1
	if taker >= 0:
		var p: Pl = ps[taker]
		var side := -0.6 * _dir(team)
		p.x = clampf(spot.x + side, -HALF_W + 0.6, HALF_W - 0.6)
		p.z = clampf(spot.y, -HALF_L + 0.6, HALF_L - 0.6)
		p.px = p.x
		p.pz = p.z
		p.vx = 0.0
		p.vz = 0.0
		var to := Vector2.ZERO
		var sp := 16.0
		var loft := 0.8
		if phase == "kickoff":
			to = Vector2(randf_range(-5.0, 5.0), p.z - _dir(team) * 9.0)
			sp = 13.0
		elif phase == "throwin":
			to = _open_teammate(taker, 16.0)
			sp = 12.0
			loft = 2.2
		elif phase == "corner":
			to = Vector2(randf_range(-1.5, 1.5), goal_z(team) * 0.84)
			sp = 17.0
			loft = 4.2
		elif phase == "penalty":
			var pk_goal := goal_z(team)
			var aim := clampf(randf_range(-1.0, 1.0) * GOAL_HALF * 0.75, -GOAL_HALF + 0.5, GOAL_HALF - 0.5)
			_kick(taker, Vector2(aim, pk_goal), 26.0, 1.2)
			shots[team] += 1
			on_target[team] += 1
			shots_a = shots[A]
			shots_b = shots[B]
			events.append("shot:%d" % taker)
			events.append("penalty_taken")
			phase = "play"
			lock_t = now + 0.15
			return
		elif phase == "freekick":
			var dg := _dist(p.x, p.z, 0.0, goal_z(team))
			if dg < 30.0 and absf(p.x) < 22.0:
				var aim2 := clampf(p.x * 0.25 + randf_range(-1.2, 1.2), -GOAL_HALF + 0.4, GOAL_HALF - 0.4)
				_kick(taker, Vector2(aim2, goal_z(team)), 23.0, 5.2)
				shots[team] += 1
				on_target[team] += 1
				shots_a = shots[A]
				shots_b = shots[B]
				events.append("shot:%d" % taker)
				events.append("freekick_shot")
			else:
				_kick(taker, _open_teammate(taker, 28.0), 18.0, 2.6)
		else:
			_kick(taker, _open_teammate(taker, 34.0), 24.0, 5.0)
		events.append("restart:" + phase)
	phase = "play"
	lock_t = now + 0.15
	if team == A:
		sel = nearest_outfield(A)
		ctrl = sel
	_maybe_subs()


func _nearest_in_team(team: int, spot: Vector2) -> int:
	var best := -1
	var bd := 1.0e9
	for i in range(1, 11):
		var p: Pl = ps[team * 11 + i]
		if p.off:
			continue
		var d := _dist(p.x, p.z, spot.x, spot.y)
		if d < bd:
			bd = d
			best = team * 11 + i
	return best


func _open_teammate(idx: int, maxd: float) -> Vector2:
	var p: Pl = ps[idx]
	var dir := _dir(p.team)
	var best := Vector2(p.x, p.z + dir * maxd)
	var bs := -1.0e9
	for i in range(11):
		var j := p.team * 11 + i
		if j == idx:
			continue
		var q: Pl = ps[j]
		if q.role == GK or q.off:
			continue
		var d := _dist(p.x, p.z, q.x, q.z)
		if d > maxd * 1.6:
			continue
		var open := _nearest_opp_dist(q.x, q.z, p.team)
		var score := open + (q.z - p.z) * dir * 0.2
		if score > bs:
			bs = score
			best = Vector2(q.x, q.z)
	return best


# ---------------------------------------------------------------- subs & cards
func _maybe_subs() -> void:
	for t in range(2):
		if subs_left[t] <= 0:
			continue
		if minute() < 55:
			continue
		var worst := -1
		var worst_stam := 0.62
		for i in range(1, 11):
			var p: Pl = ps[t * 11 + i]
			if p.off:
				continue
			if p.stam < worst_stam:
				worst_stam = p.stam
				worst = i
		if worst < 0 or bench[t].is_empty():
			continue
		var slot_role: int = ROLE_OF[worst]
		var pick := -1
		for k in range(bench[t].size()):
			var b: Pl = bench[t][k]
			if b.role == slot_role:
				pick = k
				break
		if pick < 0:
			for k in range(bench[t].size()):
				var b2: Pl = bench[t][k]
				if b2.role != GK:
					pick = k
					break
		if pick < 0:
			continue
		var idx := t * 11 + worst
		var old: Pl = ps[idx]
		var newp: Pl = bench[t][pick]
		bench[t].remove_at(pick)
		newp.x = old.x
		newp.z = old.z
		newp.px = old.x
		newp.pz = old.z
		newp.fx = old.fx
		newp.fz = old.fz
		newp.stam = 1.0
		ps[idx] = newp
		subs_left[t] -= 1
		events.append("sub:%d" % t)
		_set_banner("تبديل")


func _book(t: int, red: bool) -> void:
	if red:
		reds[t] += 1
		events.append("red")
		_set_banner("كارت أحمر")
	else:
		yellows[t] += 1
		events.append("yellow")
		_set_banner("كارت أصفر")


func _foul(tackler: int, victim: int) -> void:
	var t: int = ps[tackler].team
	var opp: int = 1 - t
	fouls[t] += 1
	stoppage += 12.0
	var spot := Vector2(ps[victim].x, ps[victim].z)
	var gz := own_goal_z(t)
	var in_box := absf(spot.x) < 20.0 and absf(spot.y - gz) < 16.5
	var danger := _dist(spot.x, spot.y, 0.0, goal_z(opp)) < 26.0
	if danger and randf() < 0.30:
		if randf() < 0.05:
			_book(t, true)
			ps[tackler].off = true
			ps[tackler].x = HALF_W + 4.0
			ps[tackler].z = -HALF_L + float(tackler % 11) * 4.0
		else:
			_book(t, false)
	if in_box and randf() < 0.06:
		_out("penalty", opp, Vector2(0.0, gz + (1.0 if t == A else -1.0) * 11.0))
	else:
		_out("freekick", opp, spot)


# ---------------------------------------------------------------- clock
func step(dt: float) -> void:
	if finished:
		return
	if dt > 0.05:
		dt = 0.05
	if dt <= 0.0:
		return
	now += dt
	if banner_t > 0.0:
		banner_t -= dt
		if banner_t <= 0.0:
			banner = ""
	if phase == "halftime":
		dead_t -= dt
		_move_players(dt)
		if dead_t <= 0.0:
			half = 2
			clock = 0.0
			added_time = 0.0
			stoppage = 0.0
			reset_positions(B)
			_set_banner("الشوط التاني")
		return
	if phase != "play":
		dead_t -= dt
		_update_control(dt)
		_dead_targets()
		_move_players(dt)
		if dead_t <= 0.0:
			_take_restart()
		return

	clock += dt
	added_time = clampf(stoppage * 0.30, 0.0, 300.0)
	if clock >= half_seconds + added_time:
		if half == 1:
			phase = "halftime"
			dead_t = 3.0
			events.append("whistle")
			_set_banner("نهاية الشوط الأول")
		else:
			finished = true
			events.append("whistle")
			_set_banner("نهاية الماتش")
		return
	if owner >= 0:
		poss[ps[owner].team] += dt
	elif last_touch >= 0:
		poss[ps[last_touch].team] += dt

	_update_control(dt)
	_user_actions(dt)
	_ai_carrier(dt)
	_update_targets()
	_move_players(dt)
	_physics(dt)
	_blocks(dt)
	_keeper_save()
	_laws()
	_pickup(dt)
	_keeper_dive(dt)
	_duels(dt)
	_danger_call()


func _update_control(dt: float) -> void:
	sel_t += dt
	if owner >= 0 and ps[owner].team == A and not ai_team[A]:
		sel = owner
		ctrl = sel
		sel_t = 0.0
		return
	if sel < 0 or sel >= ps.size() or ps[sel].team != A or ps[sel].role == GK or ps[sel].off:
		sel = nearest_outfield(A)
	if switch_pressed:
		switch_pressed = false
		var c := switch_candidate()
		if c >= 0:
			sel = c
		sel_t = 0.0
	ctrl = sel


func _user_actions(dt: float) -> void:
	pass_buf = maxf(0.0, pass_buf - dt)
	shoot_buf = maxf(0.0, shoot_buf - dt)
	if ai_team[A]:
		shoot_pressed = false
		pass_pressed = false
		tackle_pressed = false
		pass_buf = 0.0
		shoot_buf = 0.0
		return
	if sel < 0:
		return
	# a press is remembered for 0.22s so it still fires if the ball arrives a moment later
	if shoot_pressed:
		shoot_pressed = false
		shoot_buf = 0.22
	if pass_pressed:
		pass_pressed = false
		pass_buf = 0.22
	if owner == sel:
		if shoot_buf > 0.0:
			shoot_buf = 0.0
			shoot(sel, shoot_power)
		elif pass_buf > 0.0:
			pass_buf = 0.0
			do_pass(sel, in_x, in_z)


func _ai_carrier(dt: float) -> void:
	if owner < 0:
		return
	var i := owner
	var p: Pl = ps[i]
	if not ai_team[p.team]:
		return
	p.cool -= dt
	var gz := goal_z(p.team)
	var dir := _dir(p.team)
	var dgoal := _dist(p.x, p.z, 0.0, gz)
	var press := _nearest_opp_dist(p.x, p.z, p.team)
	if p.cool > 0.0:
		var tgt0 := Vector2(p.x, p.z + dir * 6.0)
		if absf(p.x) > 18.0 and dgoal < 32.0:
			tgt0 = Vector2(p.x * 0.85, p.z + dir * 5.0)
		p.tx = clampf(tgt0.x, -HALF_W + 1.2, HALF_W - 1.2)
		p.tz = clampf(tgt0.y, -HALF_L + 1.2, HALF_L - 1.2)
		return
	var shoot_score := 0.0
	# A shot from 17 m used to be worth 0.29 and the gate asked for 0.62, so the AI only shot inside
	# about 9 m of the goal: a whole match produced one or two shots and 0.67 goals (three-match run,
	# 22 Dec). The range is the range a player actually shoots from.
	if dgoal < 22.0 and absf(p.x) < 15.0:
		shoot_score = 1.0 - dgoal / 26.0
		if press < 2.4:
			shoot_score += 0.10
	if randf() > 0.09:
		shoot_score = 0.0
	if now < team_shot_cool[p.team]:
		shoot_score = 0.0
	if shoot_score > 0.35:
		shoot(i, clampf(0.75 + (24.0 - dgoal) / 24.0 * 0.5, 0.7, 1.25))
		team_shot_cool[p.team] = now + 6.0
		p.cool = 1.6
		return
	if press > 2.2 and randf() < 0.09:
		var fw := _furthest_forward(i)
		if fw >= 0:
			var f: Pl = ps[fw]
			var aim_z := f.z + dir * 9.0
			var lim := goal_z(p.team) - dir * 6.0
			if dir > 0.0:
				aim_z = minf(aim_z, lim)
			else:
				aim_z = maxf(aim_z, lim)
			var ahead := Vector2(clampf(f.x * 0.6, -HALF_W + 3.0, HALF_W - 3.0), clampf(aim_z, -HALF_L + 2.0, HALF_L - 2.0))
			_os_flag(i, fw)
			_kick(i, ahead, 18.0, 1.6)
			pass_to = fw
			pass_t = now
			pass_from = i
			passes[p.team] += 1
			passes_a = passes[A]
			passes_b = passes[B]
			events.append("through")
			p.cool = 2.2
			return
	var best := pass_target(i)
	if best >= 0:
		var q: Pl = ps[best]
		var gain := (q.z - p.z) * dir
		var lane := _lane_clear(p.x, p.z, q.x, q.z, p.team)
		var want := 0.0
		if press < 2.8:
			want += 0.6
		if gain > 7.0 and lane > 0.5:
			want += 0.5
		if lane > 0.85 and gain > 3.0:
			want += 0.25
		if randf() < want * 0.55:
			do_pass(i)
			p.cool = 2.6 + randf() * 1.2
			return
	var near := _nearest_opponent(i)
	var tgt := Vector2(p.x, p.z + dir * 6.0)
	if near >= 0:
		var o: Pl = ps[near]
		var d := _dist(p.x, p.z, o.x, o.z)
		if d < 7.0:
			var away := 1.0 if p.x >= o.x else -1.0
			tgt = Vector2(p.x + away * 4.0, p.z + dir * 5.0)
	if absf(p.x) > 18.0 and dgoal < 32.0:
		tgt = Vector2(p.x * 0.85, p.z + dir * 5.0)
	p.tx = clampf(tgt.x, -HALF_W + 1.2, HALF_W - 1.2)
	p.tz = clampf(tgt.y, -HALF_L + 1.2, HALF_L - 1.2)
	p.cool = 0.35


func _furthest_forward(i: int) -> int:
	var p: Pl = ps[i]
	var dir := _dir(p.team)
	var best := -1
	var bz2 := -1.0e9
	for k in range(1, 11):
		var j := p.team * 11 + k
		var q: Pl = ps[j]
		if q.off or q.role != FW:
			continue
		var z2 := q.z * dir
		if z2 > bz2 and _nearest_opp_dist(q.x, q.z, p.team) > 1.5:
			bz2 = z2
			best = j
	return best


func _update_targets() -> void:
	var has_a: bool = owner >= 0 and ps[owner].team == A
	var has_b: bool = owner >= 0 and ps[owner].team == B
	for t in range(2):
		var dir := _dir(t)
		var has: bool = has_a if t == A else has_b
		var order := nearest_n(t, 4)
		var presser: int = order[0] if order.size() > 0 else -1
		var cover: int = order[1] if order.size() > 1 else -1
		for k in range(11):
			var i: int = t * 11 + k
			var p: Pl = ps[i]
			if p.off:
				continue
			var s := slot_pos(i)
			if p.role == GK:
				var gz := own_goal_z(t)
				p.tx = clampf(bx * 0.5, -GOAL_HALF - 2.2, GOAL_HALF + 2.2)
				p.tz = gz + dir * 1.4
				var in_box := absf(bx) < 19.0 and (bz - gz) * dir > 0.0 and (bz - gz) * dir < 16.0
				if in_box and not (owner >= 0 and ps[owner].team == t) and _dist(p.x, p.z, bx, bz) < 8.0:
					p.tx = bx
					p.tz = bz
				continue
			if i == owner:
				if not ai_team[p.team]:
					p.tx = p.x
					p.tz = p.z
				continue
			if i == pass_to and owner < 0:
				p.tx = bx
				p.tz = bz
				continue
			if has:
				if p.role == FW:
					var wide := 1.0 if s.x > 0.0 else -1.0
					var deep := bz + dir * 12.0
					if absf(bz - goal_z(t)) < 30.0:
						deep = bz + dir * 7.0
						p.tx = clampf(bx * 0.35 + wide * 6.0, -GOAL_HALF - 6.0, GOAL_HALF + 6.0)
						p.tz = clampf(goal_z(t) - dir * 8.0, -HALF_L + 2.0, HALF_L - 2.0)
					else:
						p.tx = clampf(s.x * HALF_W * 0.9, -HALF_W + 2.0, HALF_W - 2.0)
						p.tz = clampf(deep, -HALF_L + 4.0, HALF_L - 4.0)
					var fline := _defender_line(1 - t, dir) + 0.6
					if randf() > 0.55 and p.tz * dir > fline:
						p.tz = fline * dir
				elif p.role == MF:
					var side := 1.0 if s.x >= 0.0 else -1.0
					if owner >= 0:
						side = 1.0 if bx >= 0.0 else -1.0
					p.tx = clampf(bx + side * 9.0, -HALF_W + 2.5, HALF_W - 2.5)
					p.tz = clampf(bz - dir * 5.0, -HALF_L + 3.0, HALF_L - 3.0)
				else:
					p.tx = clampf(s.x * HALF_W * 0.85, -HALF_W + 3.0, HALF_W - 3.0)
					p.tz = clampf(bz - dir * 16.0, -HALF_L + 3.0, HALF_L - 3.0)
			else:
				if i == presser:
					var lead := 0.25
					p.tx = clampf(bx + bvx * lead, -HALF_W + 0.8, HALF_W - 0.8)
					p.tz = clampf(bz + bvz * lead, -HALF_L + 0.8, HALF_L - 0.8)
				elif i == cover:
					var gz2 := own_goal_z(t)
					p.tx = clampf(bx * 0.65, -HALF_W + 2.0, HALF_W - 2.0)
					p.tz = clampf((bz + gz2) * 0.5, -HALF_L + 2.0, HALF_L - 2.0)
				else:
					var m := _find_mark(i)
					if m >= 0:
						var q: Pl = ps[m]
						var gz3 := own_goal_z(t)
						var dxm := 0.0 - q.x
						var dzm := gz3 - q.z
						var dl := maxf(sqrt(dxm * dxm + dzm * dzm), 0.01)
						p.tx = clampf(q.x + dxm / dl * 1.1, -HALF_W + 1.0, HALF_W - 1.0)
						p.tz = clampf(q.z + dzm / dl * 1.1, -HALF_L + 1.0, HALF_L - 1.0)
					else:
						p.tx = clampf(s.x * 0.9 + bx * 0.22, -HALF_W + 2.0, HALF_W - 2.0)
						p.tz = clampf(s.y + (bz * dir) * 0.22 * dir, -HALF_L + 2.0, HALF_L - 2.0)


func _find_mark(i: int) -> int:
	var p: Pl = ps[i]
	var best := -1
	var bd := 1.0e9
	for k in range(1, 11):
		var j := (1 - p.team) * 11 + k
		var q: Pl = ps[j]
		if q.off:
			continue
		var d := _dist(p.x, p.z, q.x, q.z)
		if d < 12.0 and d < bd:
			bd = d
			best = j
	return best


func _dead_targets() -> void:
	for i in range(ps.size()):
		var p: Pl = ps[i]
		if p.off:
			continue
		var s := slot_pos(i)
		if p.team == dead_team:
			p.tx = clampf(s.x * 1.02, -HALF_W + 2.0, HALF_W - 2.0)
			p.tz = clampf(s.y * 1.02, -HALF_L + 2.0, HALF_L - 2.0)
		else:
			p.tx = clampf(s.x * 0.9, -HALF_W + 2.0, HALF_W - 2.0)
			p.tz = clampf(s.y * 0.9, -HALF_L + 2.0, HALF_L - 2.0)


func _move_players(dt: float) -> void:
	for i in range(ps.size()):
		var p: Pl = ps[i]
		if p.off:
			continue
		p.px = p.x
		p.pz = p.z
		if p.cool > 0.0:
			p.cool -= dt
		if p.stumble > 0.0:
			p.stumble -= dt
			p.vx = 0.0
			p.vz = 0.0
			continue
		var stamina := 0.74 + 0.26 * p.stam
		if i == sel and p.team == A and not ai_team[A] and phase == "play":
			var m := Vector2(in_x, in_z)
			var ml := m.length()
			var mult := 0.94
			if owner == sel:
				mult = 1.30 if sprint else 0.94
			elif sprint:
				mult = 1.30
			var sp0 := p.speed * mult * stamina
			var want := Vector2.ZERO
			if ml > 0.05:
				want = m / ml * minf(ml, 1.0) * sp0
			# weight: accelerate toward the wanted velocity instead of snapping to it
			var accel := 26.0 if want.length() > 0.1 else 34.0
			uvel = uvel.move_toward(want, accel * dt)
			if uvel.length() > 0.02:
				p.x = clampf(p.x + uvel.x * dt, -HALF_W + 0.6, HALF_W - 0.6)
				p.z = clampf(p.z + uvel.y * dt, -HALF_L + 0.6, HALF_L - 0.6)
				var fl := uvel.length()
				p.fx = uvel.x / fl
				p.fz = uvel.y / fl
		else:
			var dx := p.tx - p.x
			var dz := p.tz - p.z
			var d := sqrt(dx * dx + dz * dz)
			if d > 0.12:
				var sp := p.speed * stamina
				if i == owner:
					sp *= 0.94
				sp = minf(sp, d / dt)
				p.x = clampf(p.x + dx / d * sp * dt, -HALF_W + 0.5, HALF_W - 0.5)
				p.z = clampf(p.z + dz / d * sp * dt, -HALF_L + 0.5, HALF_L - 0.5)
				p.fx = dx / d
				p.fz = dz / d
		p.vx = (p.x - p.px) / dt
		p.vz = (p.z - p.pz) / dt
		var moved := sqrt(p.vx * p.vx + p.vz * p.vz) * dt
		p.stam = maxf(0.0, p.stam - moved * 0.00006)


func _physics(dt: float) -> void:
	if owner >= 0:
		var p: Pl = ps[owner]
		bx = p.x + p.fx * 0.55
		bz = p.z + p.fz * 0.55
		by = BALL_R
		bvx = 0.0
		bvz = 0.0
		bvy = 0.0
		return
	bx += bvx * dt
	bz += bvz * dt
	by += bvy * dt
	bvy -= 17.0 * dt
	if by < BALL_R:
		by = BALL_R
		bvy = -bvy * 0.42 if absf(bvy) > 1.2 else 0.0
	var fr := exp(-0.12 * dt)
	bvx *= fr
	bvz *= fr
	if absf(bvx) < 0.06:
		bvx = 0.0
	if absf(bvz) < 0.06:
		bvz = 0.0


func _blocks(dt: float) -> void:
	if owner >= 0:
		return
	var speed := sqrt(bvx * bvx + bvz * bvz)
	if speed < 7.0:
		return
	var lt: int = last_touch
	if lt < 0:
		return
	var atk: int = ps[lt].team
	for i in range(ps.size()):
		var q: Pl = ps[i]
		if q.off or q.team == atk or q.role == GK:
			continue
		var d := _dist(q.x, q.z, bx, bz)
		if d > 0.9:
			continue
		var facing := 0.0
		if speed > 0.1:
			facing = (bvx * (bx - q.x) + bvz * (bz - q.z)) / (speed * maxf(d, 0.01))
		if facing <= 0.35 or block_tried.has(i):
			continue
		block_tried[i] = true
		if randf() < 0.22:
			var nx := (bx - q.x) / maxf(d, 0.01)
			var nz := (bz - q.z) / maxf(d, 0.01)
			var dot := bvx * nx + bvz * nz
			bvx = (bvx - 2.0 * dot * nx) * 0.55 + randf_range(-2.0, 2.0)
			bvz = (bvz - 2.0 * dot * nz) * 0.55 + randf_range(-2.0, 2.0)
			bvy = maxf(bvy, 2.0 + randf() * 3.0)
			last_touch = i
			events.append("block")
			var own_gz := own_goal_z(q.team)
			var in_area := absf(q.x) < 20.0 and absf(q.z - own_gz) < 16.5
			if in_area and randf() < 0.35:
				var atk3: int = 1 - q.team
				var cx3 := (HALF_W - 0.7) * (1.0 if randf() < 0.5 else -1.0)
				corners[atk3] += 1
				_out("corner", atk3, Vector2(cx3, own_gz - signf(own_gz) * 0.6))
			return


func _keeper_save() -> void:
	if owner >= 0 or last_touch < 0:
		return
	if keeper_tried:
		return
	var sp := sqrt(bvx * bvx + bvz * bvz)
	if sp < 9.0:
		return
	for t in range(2):
		var gk: Pl = ps[t * 11]
		if gk.off:
			continue
		var gz := own_goal_z(t)
		var toward := (gz - bz) * bvz > 0.0
		if not toward:
			continue
		var tgoal := (gz - bz) / bvz
		if tgoal < 0.0 or tgoal > 2.0:
			continue
		var proj := bx + bvx * tgoal
		if absf(proj) > GOAL_HALF:
			continue
		var proj_y := by + bvy * tgoal - 8.5 * tgoal * tgoal
		if proj_y > GOAL_H:
			continue
		var lateral := absf(proj - gk.x)
		var reach_speed := 10.6 if kdive_t[t] > 0.0 else 7.9
		if lateral > reach_speed * tgoal + 1.0:
			continue
		var diff := lateral / GOAL_HALF
		var p_save := 0.78 - 0.30 * diff
		if proj_y > 1.7:
			p_save -= 0.15
		var real_shot: bool = pend_shot_team >= 0 and pend_shot_team != t and now - pend_shot_t < 6.0
		if not real_shot:
			continue
		# one roll per shot, and the keeper gets it once: a failed roll means he is beaten,
		# not that he tries again on the next frame until he wins (that saved every shot)
		keeper_tried = true
		if randf() >= p_save:
			continue
		on_target[pend_shot_team] += 1
		pend_shot_team = -1
		events.append("save")
		if randf() < 0.50:
			var atk2: int = 1 - t
			var gz2 := own_goal_z(t)
			var cx2 := (HALF_W - 0.7) * (1.0 if randf() < 0.5 else -1.0)
			corners[atk2] += 1
			_out("corner", atk2, Vector2(cx2, gz2 - signf(gz2) * 0.6))
			return
		if randf() < 0.45:
			bvx = randf_range(-8.0, 8.0)
			bvz = bvz * 0.45
			bvy = 3.0
			lock_t = now + 0.45
			last_touch = t * 11
			owner = -1
		else:
			owner = t * 11
			last_touch = t * 11
			bvx = 0.0
			bvz = 0.0
			bvy = 0.0
			by = BALL_R
		return


func _pickup(_dt: float) -> void:
	if owner >= 0:
		return
	if now < lock_t:
		return
	var speed := sqrt(bvx * bvx + bvz * bvz)
	var best := -1
	var bd := 1.0e9
	for i in range(ps.size()):
		var p: Pl = ps[i]
		if p.off:
			continue
		var r := 1.8 if p.role == GK else 1.05
		if p.role == GK and kdive_t[p.team] > 0.0:
			r = 2.1
		var d := _dist(p.x, p.z, bx, bz)
		if d > r:
			continue
		# A keeper catching a live shot is a save, and a save needs the same one roll as a dive:
		# without this the keeper's reach alone made every on-target shot a save.
		if p.role == GK and pend_shot_team >= 0 and pend_shot_team != p.team and now - pend_shot_t < 6.0:
			if keeper_tried:
				continue
			keeper_tried = true
			var lateral := absf(bx - p.x)
			var diff2 := clampf(lateral / GOAL_HALF, 0.0, 1.0)
			if randf() >= (0.78 - 0.30 * diff2):
				continue
		if d < bd:
			bd = d
			best = i
	if best < 0:
		return
	var q: Pl = ps[best]
	if os_recv == best:
		var ot := os_team
		var osp := os_spot
		_os_clear()
		if ot >= 0:
			offsides[ot] += 1
		stoppage += 10.0
		events.append("offside")
		_set_banner("تسلل")
		_out("freekick", 1 - q.team, osp)
		return
	if pass_from >= 0 and ps[pass_from].team == q.team and now - pass_t < 5.0:
		passes_ok[q.team] += 1
		pass_from = -1
	owner = best
	last_touch = best
	bvx = 0.0
	bvz = 0.0
	bvy = 0.0
	by = BALL_R
	q.cool = maxf(q.cool, 1.00 + randf() * 0.80)
	if q.role == GK and kdive_t[q.team] > 0.0:
		events.append("save")
	if q.team == A:
		sel = best
		ctrl = sel


func _duels(dt: float) -> void:
	if owner < 0:
		return
	var p: Pl = ps[owner]
	if tackle_pressed:
		tackle_pressed = false
		if sel >= 0 and sel < ps.size() and ps[sel].team != p.team:
			var u: Pl = ps[sel]
			if _dist(u.x, u.z, p.x, p.z) < 2.0:
				_try_tackle(sel, 0.55)
	for i in range(ps.size()):
		var q: Pl = ps[i]
		if q.off or q.team == p.team or q.cool > 0.0:
			continue
		if _dist(q.x, q.z, p.x, p.z) < 1.05:
			q.cool = 1.60
			_try_tackle(i, 0.34)
	dt += 0.0


func _try_tackle(tackler: int, chance: float) -> void:
	var r := randf()
	if r < chance:
		owner = tackler
		ps[tackler].cool = 0.5
		events.append("tackle")
		if ps[tackler].team == A:
			sel = tackler
			ctrl = sel
	elif r < chance + 0.006:
		ps[tackler].stumble = 0.45
		_foul(tackler, owner)
	else:
		ps[tackler].stumble = 0.45
		events.append("missed")


func _laws() -> void:
	if last_touch < 0:
		return
	var last_team: int = ps[last_touch].team
	if absf(bz) > HALF_L - BALL_R:
		var attacking := A if bz > 0.0 else B
		var gz := HALF_L if bz > 0.0 else -HALF_L
		if absf(bx) < GOAL_HALF and by < GOAL_H:
			if attacking == A:
				score_a += 1
				goals[A] += 1
				events.append("goal_a")
			else:
				score_b += 1
				goals[B] += 1
				events.append("goal_b")
			if pend_shot_team == attacking and now - pend_shot_t < 6.0:
				on_target[attacking] += 1
				pend_shot_team = -1
			stoppage += 20.0
			_set_banner("هدف!")
			_os_clear()
			reset_positions(1 - attacking)
			return
		if last_team == attacking:
			_out("goalkick", 1 - attacking, Vector2(clampf(bx * 0.6, -6.0, 6.0), gz - signf(gz) * 5.5))
		else:
			var cx := (HALF_W - 0.7) * (1.0 if bx >= 0.0 else -1.0)
			corners[attacking] += 1
			_out("corner", attacking, Vector2(cx, gz - signf(gz) * 0.6))
		return
	if absf(bx) > HALF_W - BALL_R:
		var team: int = 1 - last_team
		_out("throwin", team, Vector2(clampf(bx, -HALF_W + 0.5, HALF_W - 0.5), clampf(bz, -HALF_L + 2.0, HALF_L - 2.0)))


func _danger_call() -> void:
	if bz > HALF_L - 16.0 and now - last_danger > 14.0:
		last_danger = now
		events.append("danger")


func _keeper_dive(dt: float) -> void:
	for t in range(2):
		if kdive_t[t] > 0.0:
			kdive_t[t] -= dt
	if owner >= 0 or last_touch < 0:
		return
	var sp := sqrt(bvx * bvx + bvz * bvz)
	if sp < 12.0:
		return
	for t in range(2):
		var gk: Pl = ps[t * 11]
		if gk.off:
			continue
		var gz := own_goal_z(t)
		var toward := (gz - bz) * bvz > 0.0
		if toward and absf(bz - gz) < 19.0 and kdive_t[t] <= 0.0:
			kdive_t[t] = KDIVE_T
			kdive_dir[t] = signf(bvx)
			kdive_x[t] = bx
			events.append("dive")


func stats() -> Dictionary:
	var tot_poss: float = poss[0] + poss[1]
	var poss_pct := [50.0, 50.0]
	if tot_poss > 1.0:
		poss_pct[0] = poss[0] / tot_poss * 100.0
		poss_pct[1] = 100.0 - poss_pct[0]
	return {
		"goals": goals.duplicate(),
		"shots": shots.duplicate(),
		"on_target": on_target.duplicate(),
		"corners": corners.duplicate(),
		"offsides": offsides.duplicate(),
		"fouls": fouls.duplicate(),
		"yellow": yellows.duplicate(),
		"red": reds.duplicate(),
		"passes": passes.duplicate(),
		"passes_ok": passes_ok.duplicate(),
		"os_flags": os_flags,
		"poss": poss_pct,
	}
