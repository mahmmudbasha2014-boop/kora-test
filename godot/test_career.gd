extends SceneTree
## Headless tests for the career league. No engine, no scene: fixtures, table, saving, a whole season.

const C := preload("res://career.gd")

var fails := 0
var checks := 0

func ok(cond: bool, what: String) -> void:
	checks += 1
	if cond:
		print("PASS ", what)
	else:
		fails += 1
		print("FAIL ", what)

func _init() -> void:
	var c = C.new()
	ok(c.teams.size() == 8, "eight teams")
	ok(c.fixtures.size() == 28, "28 fixtures in a single round-robin, got %d" % c.fixtures.size())
	ok(c.rounds == 7, "seven rounds, got %d" % c.rounds)

	# every team plays exactly seven matches, once against each other team
	var per_team: Array = []
	per_team.resize(8)
	per_team.fill(0)
	var pairs := {}
	for f in c.fixtures:
		per_team[int(f["a"])] += 1
		per_team[int(f["b"])] += 1
		var key := "%d-%d" % [min(int(f["a"]), int(f["b"])), max(int(f["a"]), int(f["b"]))]
		pairs[key] = int(pairs.get(key, 0)) + 1
	var all_seven := true
	for n in per_team:
		if n != 7:
			all_seven = false
	ok(all_seven, "every team plays seven matches: %s" % str(per_team))
	var all_once := true
	for k in pairs.keys():
		if int(pairs[k]) != 1:
			all_once = false
	ok(pairs.size() == 28 and all_once, "each pair meets exactly once (%d pairs)" % pairs.size())

	# an empty table is all zeros
	var t0: Array = c.table()
	ok(int(t0[0]["pts"]) == 0 and int(t0[0]["played"]) == 0, "the table starts empty")

	# record one round with known results and check the points
	var r1 := c.fixtures_for_round(1)
	c.record(r1[0], 2, 0)
	c.record(r1[1], 1, 1)
	c.record(r1[2], 0, 3)
	c.record(r1[3], 2, 2)
	var t1: Array = c.table()
	var by_team := {}
	for row in t1:
		by_team[int(row["team"])] = row
	ok(int(by_team[int(r1[0]["a"])]["pts"]) == 3, "a win is three points")
	ok(int(by_team[int(r1[1]["a"])]["pts"]) == 1 and int(by_team[int(r1[1]["b"])]["pts"]) == 1, "a draw is one point each")
	ok(int(by_team[int(r1[2]["b"])]["pts"]) == 3, "the away win counts for the away team")
	ok(int(by_team[int(r1[2]["b"])]["gd"]) == 3, "goal difference is counted, got %d" % int(by_team[int(r1[2]["b"])]["gd"]))
	ok(int(t1[0]["pts"]) == 3, "the table is sorted by points first")

	# a whole season: fill every round with 1-0 to the home side and check the champion and totals
	var c2 = C.new()
	for r in range(1, c2.rounds + 1):
		for f in c2.fixtures_for_round(r):
			c2.record(f, 1, 0)
	ok(c2.is_season_over(), "the season is over once every fixture is played")
	var champ: int = c2.champion()
	ok(champ >= 0 and champ < 8, "a champion is named: %s" % c2.teams[champ])
	var total_played := 0
	for row in c2.table():
		total_played += int(row["played"])
	ok(total_played == 56, "every team's played count adds to 56, got %d" % total_played)

	# saving and loading between matches keeps the table
	var path := "user://test_career_save.json"
	var c3 = C.new()
	c3.player_team = 3
	c3.record(c3.fixtures_for_round(1)[0], 4, 1)
	ok(c3.save_to(path), "the career saves to disk")
	var c4 = C.new()
	ok(c4.load_from(path), "the career loads back")
	ok(c4.player_team == 3, "the player's team survived the save")
	ok(c4.fixtures.size() == 28, "all fixtures survived the save")
	var same := true
	var ta: Array = c3.table()
	var tb: Array = c4.table()
	for i in range(ta.size()):
		if int(ta[i]["pts"]) != int(tb[i]["pts"]) or int(ta[i]["team"]) != int(tb[i]["team"]):
			same = false
	ok(same, "the table is identical after a save and a load")
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))


	# a whole season through play_round: the player's results come from the caller, the rest simulated
	var c5 = C.new()
	c5.player_team = 0
	c5.rng.seed = 12345
	for r in range(1, c5.rounds + 1):
		c5.play_round(2, 1)
	ok(c5.is_season_over(), "play_round settles every fixture in every round")
	var t5: Array = c5.table()
	var played5 := 0
	var goals5 := 0
	for row in t5:
		played5 += int(row["played"])
		goals5 += int(row["gf"])
	ok(played5 == 56, "56 team-matches played, got %d" % played5)
	var avg: float = float(goals5) / 28.0
	ok(avg > 1.0 and avg < 6.0, "goals per match look like football: %.2f" % avg)
	var player_row := {}
	for row in t5:
		if int(row["team"]) == 0:
			player_row = row
	ok(int(player_row["won"]) == 7, "the player won all seven with 2-1 results, got %d" % int(player_row["won"]))
	ok(int(player_row["pts"]) == 21, "seven wins is 21 points, got %d" % int(player_row["pts"]))
	ok(c5.champion() == 0, "the team that won every match is champion")

	print("SUMMARY checks=%d fails=%d" % [checks, fails])
	quit(1 if fails > 0 else 0)
