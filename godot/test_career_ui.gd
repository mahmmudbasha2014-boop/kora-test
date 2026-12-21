extends SceneTree
## Headless check of the career screen: it builds, it shows eight rows, a round can be played from it,
## and the save it writes is the one it reads back. The engine is turned off so this stays a fast test.

const UI := preload("res://career_ui.gd")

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
	var ui = UI.new()
	ui.use_engine = false
	ui.save_path = "user://test_career_ui_save.json"
	if FileAccess.file_exists(ui.save_path):
		DirAccess.remove_absolute(ProjectSettings.globalize_path(ui.save_path))
	root.add_child(ui)
	await process_frame

	ok(ui.career != null, "the screen builds its career")
	ok(ui.rows().size() == 8, "eight rows on the table, got %d" % ui.rows().size())
	ok(ui.rows()[0].begins_with("1."), "the first row is numbered 1: %s" % ui.rows()[0])
	ok(ui.next_fixture_text().begins_with("الجولة 1"), "the first fixture is round one: %s" % ui.next_fixture_text())

	# play one round from the screen itself
	var before: int = ui.career.round
	ui._on_play()
	ok(ui.career.round == before + 1, "playing a round moves to the next round")
	var played := 0
	for f in ui.career.fixtures:
		if bool(f["played"]):
			played += 1
	ok(played == 4, "a round settles four fixtures, got %d" % played)
	ok(FileAccess.file_exists(ui.save_path), "the screen saves after the round")

	# a fresh screen picks the season up where it stopped
	var ui2 = UI.new()
	ui2.use_engine = false
	ui2.save_path = ui.save_path
	root.add_child(ui2)
	await process_frame
	ok(ui2.career.round == ui.career.round, "a new screen resumes at round %d" % ui2.career.round)

	# play the rest of the season from the screen
	var guard := 0
	while not ui2.career.is_season_over() and guard < 12:
		ui2._on_play()
		guard += 1
	ok(ui2.career.is_season_over(), "the season finishes from the screen")
	ok(ui2.career.champion() >= 0, "a champion is named: %s" % ui2.career.teams[ui2.career.champion()])
	ok(ui2.next_fixture_text().contains("البطل"), "the screen says the season is over: %s" % ui2.next_fixture_text())

	DirAccess.remove_absolute(ProjectSettings.globalize_path(ui.save_path))
	print("SUMMARY checks=%d fails=%d" % [checks, fails])
	quit(1 if fails > 0 else 0)
