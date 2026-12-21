extends RefCounted
## League career: eight teams, one round-robin, a table, and a save between matches.
## Pure logic on purpose: no scene, no rendering, so a headless test can play a whole season in a second.

const TEAM_NAMES := [
	"الأهلي", "الزمالك", "بيراميدز", "الإسماعيلي",
	"المصري", "سيراميكا", "إنبي", "طلائع الجيش",
]

var teams: Array = []
var fixtures: Array = []          # {round, a, b, ga, gb, played}
var player_team := 0
var round := 1
var rounds := 7
## Relative strength per team, used only for the fixtures the player is not playing.
var strength: Array = [1.0, 0.95, 0.9, 0.75, 0.7, 0.65, 0.55, 0.45]
var rng := RandomNumberGenerator.new()

func _init(names: Array = TEAM_NAMES) -> void:
	teams = names.duplicate()
	_build_fixtures()

## Single round-robin by the circle method: every team plays every other team once.
func _build_fixtures() -> void:
	fixtures.clear()
	var n := teams.size()
	if n < 2:
		rounds = 0
		return
	rounds = n - 1
	var idx: Array = []
	for i in range(n):
		idx.append(i)
	var fixed: int = idx.pop_front()
	for r in range(rounds):
		var line: Array = [fixed]
		line.append_array(idx)
		for i in range(n / 2):
			var a: int = line[i]
			var b: int = line[n - 1 - i]
			# alternate home and away so no team is always at home
			var home: int = a if (r + i) % 2 == 0 else b
			var away: int = b if (r + i) % 2 == 0 else a
			fixtures.append({"round": r + 1, "a": home, "b": away, "ga": 0, "gb": 0, "played": false})
		# rotate every team except the fixed one
		var last = idx.pop_back()
		idx.insert(0, last)

func fixtures_for_round(r: int) -> Array:
	var out: Array = []
	for f in fixtures:
		if int(f["round"]) == r:
			out.append(f)
	return out

## The player's own match in a round, or {} when their team has no match that round.
func player_fixture(r: int) -> Dictionary:
	for f in fixtures_for_round(r):
		if int(f["a"]) == player_team or int(f["b"]) == player_team:
			return f
	return {}

func record(f: Dictionary, ga: int, gb: int) -> void:
	f["ga"] = ga
	f["gb"] = gb
	f["played"] = true

## Play the player's match with a real result, and settle the rest of the round from a simulated
## result supplied by the caller. Keeping the simulation out of here is what makes this testable.
func record_round(results: Array) -> void:
	var list := fixtures_for_round(round)
	for i in range(min(list.size(), results.size())):
		var r = results[i]
		record(list[i], int(r[0]), int(r[1]))

func advance() -> void:
	if round < rounds:
		round += 1

func is_season_over() -> bool:
	for f in fixtures:
		if not bool(f["played"]):
			return false
	return true

## The table: three points for a win, one for a draw, ordered by points then goal difference then goals.
func table() -> Array:
	var rows: Array = []
	for t in range(teams.size()):
		rows.append({"team": t, "name": teams[t], "played": 0, "won": 0, "drawn": 0,
			"lost": 0, "gf": 0, "ga": 0, "gd": 0, "pts": 0})
	for f in fixtures:
		if not bool(f["played"]):
			continue
		var a: int = int(f["a"])
		var b: int = int(f["b"])
		var ga: int = int(f["ga"])
		var gb: int = int(f["gb"])
		rows[a]["played"] += 1
		rows[b]["played"] += 1
		rows[a]["gf"] += ga
		rows[a]["ga"] += gb
		rows[b]["gf"] += gb
		rows[b]["ga"] += ga
		if ga > gb:
			rows[a]["won"] += 1
			rows[a]["pts"] += 3
			rows[b]["lost"] += 1
		elif ga < gb:
			rows[b]["won"] += 1
			rows[b]["pts"] += 3
			rows[a]["lost"] += 1
		else:
			rows[a]["drawn"] += 1
			rows[b]["drawn"] += 1
			rows[a]["pts"] += 1
			rows[b]["pts"] += 1
	for r in rows:
		r["gd"] = int(r["gf"]) - int(r["ga"])
	rows.sort_custom(func(x, y):
		if int(x["pts"]) != int(y["pts"]):
			return int(x["pts"]) > int(y["pts"])
		if int(x["gd"]) != int(y["gd"]):
			return int(x["gd"]) > int(y["gd"])
		if int(x["gf"]) != int(y["gf"]):
			return int(x["gf"]) > int(y["gf"])
		return int(x["team"]) < int(y["team"]))
	return rows

func champion() -> int:
	if not is_season_over():
		return -1
	return int(table()[0]["team"])

# ---------- the other fixtures ----------

## A quick, honest result for a match the player is not playing: goals drawn around the strength gap.
## The full engine takes about half a minute per match, so simulating seven rounds with it is not
## something a career screen can wait for.
func simulate_fixture(f: Dictionary) -> Array:
	var a: int = int(f["a"])
	var b: int = int(f["b"])
	var sa: float = float(strength[a]) if a < strength.size() else 0.7
	var sb: float = float(strength[b]) if b < strength.size() else 0.7
	var home_edge := 0.15
	var lam_a: float = clampf(1.35 * (sa / max(0.2, sb)) + home_edge, 0.25, 3.5)
	var lam_b: float = clampf(1.15 * (sb / max(0.2, sa)), 0.2, 3.5)
	return [_poisson(lam_a), _poisson(lam_b)]

func _poisson(lam: float) -> int:
	# Knuth's method: small lambdas, no tables, good enough for a scoreline
	var l: float = exp(-lam)
	var k := 0
	var p := 1.0
	while true:
		k += 1
		p *= rng.randf()
		if p <= l:
			return k - 1
	return 0

## Settles a whole round: the player's own match comes from the caller, the rest are simulated.
func play_round(player_goals: int, opponent_goals: int) -> void:
	var list := fixtures_for_round(round)
	for f in list:
		var is_player: bool = int(f["a"]) == player_team or int(f["b"]) == player_team
		if is_player:
			if int(f["a"]) == player_team:
				record(f, player_goals, opponent_goals)
			else:
				record(f, opponent_goals, player_goals)
		else:
			var r := simulate_fixture(f)
			record(f, int(r[0]), int(r[1]))
	advance()

# ---------- saving between matches ----------

func to_dict() -> Dictionary:
	return {"teams": teams, "fixtures": fixtures, "player_team": player_team, "round": round}

func from_dict(d: Dictionary) -> void:
	teams = d.get("teams", TEAM_NAMES).duplicate()
	fixtures = d.get("fixtures", [])
	player_team = int(d.get("player_team", 0))
	round = int(d.get("round", 1))
	rounds = max(1, teams.size() - 1)

func save_to(path: String) -> bool:
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(JSON.stringify(to_dict()))
	f.close()
	return true

func load_from(path: String) -> bool:
	if not FileAccess.file_exists(path):
		return false
	var f := FileAccess.open(path, FileAccess.READ)
	if f == null:
		return false
	var text := f.get_as_text()
	f.close()
	var parsed = JSON.parse_string(text)
	if typeof(parsed) != TYPE_DICTIONARY:
		return false
	from_dict(parsed)
	return true
