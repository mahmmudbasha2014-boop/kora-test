extends Control
## Touch HUD: score, clock, banner, virtual joystick and two action buttons.

var game: RefCounted = null

var font_reg: Font = null
var font_bold: Font = null

const JOY_R := 120.0
var joy_c := Vector2(180, 540)
var knob := Vector2.ZERO
var joy_id := -1
var pass_rect := Rect2()
var shoot_rect := Rect2()

var sb_pass: StyleBoxFlat
var sb_shoot: StyleBoxFlat
var sb_base: StyleBoxFlat
var sb_knob: StyleBoxFlat


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	if ResourceLoader.exists("res://Tajawal-Regular.ttf"):
		font_reg = load("res://Tajawal-Regular.ttf")
	if ResourceLoader.exists("res://Tajawal-Bold.ttf"):
		font_bold = load("res://Tajawal-Bold.ttf")
	if font_reg == null:
		font_reg = ThemeDB.fallback_font
	if font_bold == null:
		font_bold = font_reg

	sb_pass = _pill(Color(0.55, 0.30, 0.95, 0.92), 34)
	sb_shoot = _pill(Color(0.98, 0.78, 0.20, 0.95), 34)
	sb_base = _pill(Color(0.16, 0.10, 0.28, 0.55), 120)
	sb_knob = _pill(Color(0.85, 0.78, 1.0, 0.85), 60)
	_layout()


func _pill(c: Color, r: int) -> StyleBoxFlat:
	var sb := StyleBoxFlat.new()
	sb.bg_color = c
	sb.corner_radius_top_left = r
	sb.corner_radius_top_right = r
	sb.corner_radius_bottom_left = r
	sb.corner_radius_bottom_right = r
	return sb


func _layout() -> void:
	var s := get_viewport_rect().size
	joy_c = Vector2(180.0, s.y - 180.0)
	pass_rect = Rect2(s.x - 470.0, s.y - 260.0, 190.0, 170.0)
	shoot_rect = Rect2(s.x - 260.0, s.y - 175.0, 220.0, 175.0)


func refresh() -> void:
	queue_redraw()


func _draw() -> void:
	var s := get_viewport_rect().size
	if s.x < 10.0:
		return
	if joy_c.y < s.y * 0.5:
		_layout()

	# joystick
	draw_style_box(sb_base, Rect2(joy_c - Vector2(JOY_R, JOY_R), Vector2(JOY_R * 2.0, JOY_R * 2.0)))
	var kp := joy_c + knob * JOY_R
	draw_style_box(sb_knob, Rect2(kp - Vector2(48, 48), Vector2(96, 96)))

	# action buttons
	draw_style_box(sb_pass, pass_rect)
	draw_style_box(sb_shoot, shoot_rect)
	_text_center("باص", pass_rect, 40, Color(1, 1, 1, 0.95), font_bold)
	_text_center("شوت", shoot_rect, 44, Color(0.15, 0.06, 0.02, 0.95), font_bold)

	if game == null:
		return

	# score
	var score := "%s - %s" % [_ar(game.score_a), _ar(game.score_b)]
	_text_at(score, Vector2(s.x * 0.5 - 220.0, 78.0), 440.0, 56, Color(1, 1, 1, 0.97), font_bold)

	# clock
	var half_name := "الشوط الأول" if game.half == 1 else "الشوط التاني"
	var mm := int(game.clock) / 60
	var ss := int(game.clock) % 60
	var tstr := "%02d:%02d" % [mm, ss]
	_text_at("%s  %s" % [half_name, _ar(tstr)], Vector2(s.x - 420.0, 62.0), 400.0, 30, Color(0.92, 0.88, 1.0, 0.95), font_reg)

	# hint
	_text_at("حرّك اللاعب بالجويستيك، وباص وشوت بالأزرار", Vector2(30.0, 52.0), 900.0, 26, Color(0.88, 0.84, 0.98, 0.75), font_reg)

	# banner
	if game.banner != "":
		_text_at(game.banner, Vector2(s.x * 0.5 - 400.0, s.y * 0.42), 800.0, 90, Color(1.0, 0.92, 0.35, 1.0), font_bold)


func _text_at(txt: String, pos: Vector2, w: float, size: int, col: Color, f: Font) -> void:
	draw_string(f, pos, txt, HORIZONTAL_ALIGNMENT_CENTER, w, size, col)


func _text_center(txt: String, r: Rect2, size: int, col: Color, f: Font) -> void:
	var y := r.position.y + r.size.y * 0.5 + size * 0.36
	draw_string(f, Vector2(r.position.x, y), txt, HORIZONTAL_ALIGNMENT_CENTER, r.size.x, size, col)


func _ar(v) -> String:
	var s := str(v)
	var out := ""
	for i in range(s.length()):
		var ch := s[i]
		var idx := "0123456789".find(ch)
		if idx >= 0:
			out += "٠١٢٣٤٥٦٧٨٩"[idx]
		else:
			out += ch
	return out


func _gui_input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed:
			_press(event.position, event.index)
		else:
			_release(event.index)
	elif event is InputEventScreenDrag:
		if event.index == joy_id:
			_set_joy(event.position)
	elif event is InputEventMouseButton:
		if event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed:
				_press(event.position, 0)
			else:
				_release(0)
	elif event is InputEventMouseMotion:
		if joy_id == 0:
			_set_joy(event.position)


func _press(pos: Vector2, id: int) -> void:
	if pos.distance_to(joy_c) < JOY_R * 1.4:
		joy_id = id
		_set_joy(pos)
	elif pass_rect.has_point(pos):
		if game != null:
			game.pass_pressed = true
	elif shoot_rect.has_point(pos):
		if game != null:
			game.shoot_pressed = true


func _release(id: int) -> void:
	if id == joy_id:
		joy_id = -1
		knob = Vector2.ZERO
		if game != null:
			game.in_x = 0.0
			game.in_z = 0.0
		queue_redraw()


func _set_joy(pos: Vector2) -> void:
	var v := (pos - joy_c) / JOY_R
	if v.length() > 1.0:
		v = v.normalized()
	knob = v
	if game != null:
		game.in_x = v.x
		game.in_z = -v.y
	queue_redraw()
