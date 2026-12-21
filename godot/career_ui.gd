extends Control
## The career screen: the league table, the next fixture, and a button that plays the round.
## Built in code so it can be instantiated headlessly in a test without a .tscn to keep in sync.

const C := preload("res://career.gd")
const M := preload("res://match.gd")

var career
var save_path := "user://career_save.json"
## The test turns this off: a real match through the engine takes seconds, which a unit test cannot wait for.
var use_engine := true
var busy := false

var rows_box: VBoxContainer
var next_label: Label
var title_label: Label
var status_label: Label
var play_btn: Button

func _ready() -> void:
	career = C.new()
	if not career.load_from(save_path):
		career.rng.randomize()
	_build()
	_refresh()

func _build() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	var bg := ColorRect.new()
	bg.color = Color(0.043, 0.031, 0.094)
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(bg)

	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	margin.add_theme_constant_override("margin_left", 24)
	margin.add_theme_constant_override("margin_right", 24)
	margin.add_theme_constant_override("margin_top", 18)
	margin.add_theme_constant_override("margin_bottom", 18)
	add_child(margin)

	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", 10)
	margin.add_child(col)

	title_label = Label.new()
	title_label.text = "الدوري"
	title_label.add_theme_font_size_override("font_size", 28)
	col.add_child(title_label)

	var head := Label.new()
	head.text = "الفريق                         لعب    نقاط    الفرق"
	head.add_theme_font_size_override("font_size", 13)
	head.modulate = Color(0.75, 0.7, 0.85)
	col.add_child(head)

	rows_box = VBoxContainer.new()
	rows_box.add_theme_constant_override("separation", 4)
	col.add_child(rows_box)

	next_label = Label.new()
	next_label.add_theme_font_size_override("font_size", 16)
	col.add_child(next_label)

	status_label = Label.new()
	status_label.add_theme_font_size_override("font_size", 14)
	status_label.modulate = Color(0.8, 0.75, 0.9)
	col.add_child(status_label)

	play_btn = Button.new()
	play_btn.text = "العب الجولة"
	play_btn.custom_minimum_size = Vector2(0, 56)
	play_btn.pressed.connect(_on_play)
	col.add_child(play_btn)

## The rows as the screen shows them: position, name, played, points, goal difference.
func rows() -> Array:
	var out: Array = []
	var t: Array = career.table()
	for i in range(t.size()):
		var r: Dictionary = t[i]
		out.append("%d. %s   %d   %d   %+d" % [i + 1, r["name"], int(r["played"]), int(r["pts"]), int(r["gd"])])
	return out

func next_fixture_text() -> String:
	if career.is_season_over():
		return "الموسم خلص — البطل: %s" % career.teams[career.champion()]
	var f: Dictionary = career.player_fixture(career.round)
	if f.is_empty():
		return "الجولة %d" % career.round
	var home: int = int(f["a"])
	var away: int = int(f["b"])
	return "الجولة %d: %s × %s" % [career.round, career.teams[home], career.teams[away]]

func _refresh() -> void:
	if rows_box == null:
		return
	for c in rows_box.get_children():
		c.queue_free()
	for line in rows():
		var l := Label.new()
		l.text = line
		l.add_theme_font_size_override("font_size", 16)
		rows_box.add_child(l)
	next_label.text = next_fixture_text()
	play_btn.disabled = career.is_season_over() or busy

func _on_play() -> void:
	if busy or career.is_season_over():
		return
	busy = true
	play_btn.disabled = true
	status_label.text = "بتلعب…"
	var res := play_player_match()
	career.play_round(int(res[0]), int(res[1]))
	career.save_to(save_path)
	status_label.text = "النتيجة: %d - %d" % [int(res[0]), int(res[1])]
	busy = false
	_refresh()

## The player's own match. With the engine it is a real simulated match; the test uses the quick model.
func play_player_match() -> Array:
	if not use_engine:
		var f: Dictionary = career.player_fixture(career.round)
		return career.simulate_fixture(f)
	var g = M.new()
	var t := 0.0
	var dt := 1.0 / 30.0
	while not g.finished and t < 20000.0:
		var c = g.ps[g.ctrl]
		var dx: float = g.bx - c.x
		var dz: float = g.bz - c.z
		var d: float = sqrt(dx * dx + dz * dz)
		if d < 1.0:
			var gx: float = 0.0 - c.x
			var gz: float = g.goal_z(0) - c.z
			var gd: float = max(0.001, sqrt(gx * gx + gz * gz))
			g.in_x = gx / gd
			g.in_z = gz / gd
			if gd < 26.0:
				g.shoot_pressed = true
		else:
			g.in_x = clampf(dx / 5.0, -1.0, 1.0)
			g.in_z = clampf(dz / 5.0, -1.0, 1.0)
		g.step(dt)
		t += dt
	return [int(g.score_a), int(g.score_b)]
