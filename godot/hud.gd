extends Control
## Touch HUD: scoreboard, clock, commentary, banner, virtual joystick, action buttons.
## Layout is driven by this Control's own size (the real drawable area on the device),
## inset by the OS safe area, so it lands inside the screen on any aspect ratio.

var game: RefCounted = null
var commentary := ""
var shoot_id := -1
var shoot_press_ms := 0

var font_reg: Font = null
var font_bold: Font = null

const MARGIN := 22.0
var JOY_R := 120.0
var joy_c := Vector2(180, 540)
var knob := Vector2.ZERO
var joy_id := -1
var pass_rect := Rect2()
var shoot_rect := Rect2()
var restart_rect := Rect2()

var _last_size := Vector2.ZERO
var _logged := false

var sb_pass: StyleBoxFlat
var sb_shoot: StyleBoxFlat
var sb_base: StyleBoxFlat
var sb_knob: StyleBoxFlat
var sb_panel: StyleBoxFlat
var sb_pill_dark: StyleBoxFlat
var sb_ring: StyleBoxFlat


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	set_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	if not resized.is_connected(_on_resized):
		resized.connect(_on_resized)
	if ResourceLoader.exists("res://Tajawal-Regular.ttf"):
		font_reg = load("res://Tajawal-Regular.ttf")
	if ResourceLoader.exists("res://Tajawal-Bold.ttf"):
		font_bold = load("res://Tajawal-Bold.ttf")
	if font_reg == null:
		font_reg = ThemeDB.fallback_font
	if font_bold == null:
		font_bold = font_reg

	sb_pass = _pill(Color(0.55, 0.30, 0.95, 0.95), 34)
	sb_shoot = _pill(Color(0.98, 0.78, 0.20, 0.97), 34)
	sb_base = _pill(Color(0.16, 0.10, 0.28, 0.55), 120)
	sb_knob = _pill(Color(0.88, 0.82, 1.0, 0.90), 60)
	sb_panel = _pill(Color(0.07, 0.04, 0.14, 0.80), 18)
	sb_pill_dark = _pill(Color(0.06, 0.03, 0.12, 0.94), 21)
	sb_ring = _pill(Color(0.05, 0.02, 0.10, 0.45), 40)
	_layout()


func _on_resized() -> void:
	_layout()
	queue_redraw()


func _pill(c: Color, r: int) -> StyleBoxFlat:
	var sb := StyleBoxFlat.new()
	sb.bg_color = c
	sb.corner_radius_top_left = r
	sb.corner_radius_top_right = r
	sb.corner_radius_bottom_left = r
	sb.corner_radius_bottom_right = r
	return sb


## The real drawing area in this Control's coordinates.
func _view_size() -> Vector2:
	var s := size
	if s.x < 10.0 or s.y < 10.0:
		s = get_viewport_rect().size
	return s


## Screen rect inside notches / gesture bars, converted to this Control's coordinates.
func _safe_rect(s: Vector2) -> Rect2:
	var win := Vector2(DisplayServer.window_get_size())
	if win.x <= 0.0 or win.y <= 0.0:
		return Rect2(Vector2.ZERO, s)
	var sa := DisplayServer.get_display_safe_area()
	if sa.size.x <= 0 or sa.size.y <= 0:
		return Rect2(Vector2.ZERO, s)
	var sx := s.x / win.x
	var sy := s.y / win.y
	var px := clampf(float(sa.position.x) * sx, 0.0, s.x * 0.15)
	var py := clampf(float(sa.position.y) * sy, 0.0, s.y * 0.15)
	var w := clampf(float(sa.size.x) * sx, s.x * 0.6, s.x - px)
	var h := clampf(float(sa.size.y) * sy, s.y * 0.6, s.y - py)
	return Rect2(Vector2(px, py), Vector2(w, h))


func _layout() -> void:
	var s := _view_size()
	if s.x < 10.0:
		return
	var sa := _safe_rect(s)
	var left := sa.position.x + MARGIN
	var right := sa.position.x + sa.size.x - MARGIN
	var top := sa.position.y + MARGIN
	var bottom := sa.position.y + sa.size.y - MARGIN
	var short := minf(s.x, s.y)
	JOY_R = clampf(short * 0.155, 78.0, 128.0)
	joy_c = Vector2(left + JOY_R + 8.0, bottom - JOY_R - 8.0)
	var btn := clampf(short * 0.20, 110.0, 175.0)
	shoot_rect = Rect2(right - btn, bottom - btn, btn, btn)
	pass_rect = Rect2(right - btn - btn * 0.92, bottom - btn * 1.45, btn * 0.88, btn * 0.88)
	_last_size = s
	if not _logged:
		_logged = true
		print("[hud] size=", s, " control=", size, " window=", DisplayServer.window_get_size(),
			" viewport_rect=", get_viewport_rect().size, " safe=", DisplayServer.get_display_safe_area(),
			" joy=", joy_c, " shoot=", shoot_rect, " pass=", pass_rect)


func refresh() -> void:
	queue_redraw()


func _draw() -> void:
	var s := _view_size()
	if s.x < 10.0:
		return
	if s != _last_size:
		_layout()

	# joystick
	draw_style_box(sb_base, Rect2(joy_c - Vector2(JOY_R, JOY_R), Vector2(JOY_R * 2.0, JOY_R * 2.0)))
	var kp := joy_c + knob * JOY_R
	draw_style_box(sb_knob, Rect2(kp - Vector2(JOY_R * 0.36, JOY_R * 0.36), Vector2(JOY_R * 0.72, JOY_R * 0.72)))

	# action buttons (dark ring first so they read against the pitch)
	draw_style_box(sb_ring, pass_rect.grow(7.0))
	draw_style_box(sb_ring, shoot_rect.grow(7.0))
	draw_style_box(sb_pass, pass_rect)
	draw_style_box(sb_shoot, shoot_rect)
	_text_center("باص", pass_rect, int(pass_rect.size.y * 0.30), Color(1, 1, 1, 0.97), font_bold)
	_text_center("شوت", shoot_rect, int(shoot_rect.size.y * 0.32), Color(0.15, 0.06, 0.02, 0.97), font_bold)

	if game == null:
		return

	# scoreboard panel
	var cx := s.x * 0.5
	var pw := clampf(s.x * 0.55, 520.0, 720.0)
	var ph := 92.0
	var top_y := _safe_rect(s).position.y + 10.0
	draw_style_box(sb_panel, Rect2(Vector2(cx - pw * 0.5, top_y), Vector2(pw, ph)))

	var name_w := pw * 0.36 - 24.0
	_text_at("فريقي", Vector2(cx + pw * 0.14, top_y + 62.0), name_w, 32, Color(0.80, 0.64, 1.0), font_bold, HORIZONTAL_ALIGNMENT_RIGHT)
	_text_at("الخصم", Vector2(cx - pw * 0.50 + 40.0, top_y + 62.0), name_w - 16.0, 32, Color(1.0, 0.58, 0.58), font_bold, HORIZONTAL_ALIGNMENT_RIGHT)
	var score := "%s  -  %s" % [_ar(game.score_a), _ar(game.score_b)]
	_text_at(score, Vector2(cx - pw * 0.16, top_y + 68.0), pw * 0.32, 48, Color(1, 1, 1, 0.98), font_bold)

	# clock under the panel
	var half_name := "الشوط الأول" if game.half == 1 else "الشوط التاني"
	var mm := int(game.clock) / 60
	var ss := int(game.clock) % 60
	var tstr := "%02d:%02d" % [mm, ss]
	# draw the half name and the clock as two separate strings so neither can be clipped
	var time_txt := tstr
	var w_name := font_reg.get_string_size(half_name, HORIZONTAL_ALIGNMENT_LEFT, -1, 24).x
	var w_time := font_reg.get_string_size(time_txt, HORIZONTAL_ALIGNMENT_LEFT, -1, 26).x
	var gap := 34.0
	var inner := w_name + gap + w_time
	var pill_w := maxf(inner + 96.0, 320.0)
	draw_style_box(sb_pill_dark, Rect2(Vector2(cx - pill_w * 0.5, top_y + ph + 6.0), Vector2(pill_w, 42.0)))
	var x_name := cx - inner * 0.5
	draw_string(font_reg, Vector2(x_name, top_y + ph + 36.0), half_name, HORIZONTAL_ALIGNMENT_LEFT, -1.0, 24, Color(0.96, 0.93, 1.0, 0.95))
	draw_string(font_bold, Vector2(x_name + w_name + gap, top_y + ph + 37.0), time_txt, HORIZONTAL_ALIGNMENT_LEFT, -1.0, 26, Color(1.0, 1.0, 1.0, 0.98))

	# hint: below the clock pill, left of the safe area, on its own dark backing
	var hint_txt := "جويستيك للحركة"
	var hint_w := font_reg.get_string_size(hint_txt, HORIZONTAL_ALIGNMENT_LEFT, -1, 20).x * 1.15
	var hint_x := _safe_rect(s).position.x + MARGIN
	var hint_y := top_y + ph + 102.0
	draw_style_box(sb_pill_dark, Rect2(Vector2(hint_x, hint_y), Vector2(hint_w + 36.0, 34.0)))
	_text_at(hint_txt, Vector2(hint_x + 18.0, hint_y + 25.0), hint_w, 20, Color(0.88, 0.84, 0.98, 0.85), font_reg, HORIZONTAL_ALIGNMENT_LEFT)

	# commentary
	if commentary != "":
		var com_w := font_bold.get_string_size(commentary, HORIZONTAL_ALIGNMENT_LEFT, -1, 26).x
		var com_pill := com_w + 56.0
		var com_y := top_y + ph + 54.0
		draw_style_box(sb_pill_dark, Rect2(Vector2(cx - com_pill * 0.5, com_y), Vector2(com_pill, 40.0)))
		draw_string(font_bold, Vector2(cx - com_w * 0.5, com_y + 28.0), commentary, HORIZONTAL_ALIGNMENT_LEFT, -1.0, 26, Color(1.0, 0.93, 0.55, 0.98))

	# banner
	if game.banner != "" and not game.finished:
		_text_at(game.banner, Vector2(s.x * 0.5 - 400.0, s.y * 0.40), 800.0, 92, Color(1.0, 0.92, 0.35, 1.0), font_bold)

	# full time result panel
	if game.finished:
		var rw := clampf(s.x * 0.6, 560.0, 700.0)
		var rh := 320.0
		var rx := s.x * 0.5 - rw * 0.5
		var ry := s.y * 0.5 - rh * 0.5
		draw_style_box(sb_panel, Rect2(Vector2(rx, ry), Vector2(rw, rh)))
		_text_at("نهاية الماتش", Vector2(rx, ry + 74.0), rw, 40, Color(1.0, 0.92, 0.55, 1.0), font_bold)
		var fs := "%s  -  %s" % [_ar(game.score_a), _ar(game.score_b)]
		_text_at(fs, Vector2(rx, ry + 168.0), rw, 76, Color(1, 1, 1, 1.0), font_bold)
		restart_rect = Rect2(rx + rw * 0.5 - 150.0, ry + rh - 92.0, 300.0, 66.0)
		draw_style_box(sb_shoot, restart_rect)
		_text_center("ماتش جديد", restart_rect, 32, Color(0.15, 0.06, 0.02, 0.95), font_bold)


func _text_at(txt: String, pos: Vector2, w: float, size: int, col: Color, f: Font, align := HORIZONTAL_ALIGNMENT_CENTER) -> void:
	draw_string(f, pos, txt, align, w, size, col)


func _text_center(txt: String, r: Rect2, size: int, col: Color, f: Font) -> void:
	var y := r.position.y + r.size.y * 0.5 + size * 0.36
	draw_string(f, Vector2(r.position.x, y), txt, HORIZONTAL_ALIGNMENT_CENTER, r.size.x, size, col)


func _ar(v) -> String:
	# Latin digits on purpose: the Tajawal bold face has no Arabic-Indic glyphs,
	# so they rendered as empty diamonds on device.
	return str(v)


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
	if game != null and game.finished:
		if restart_rect.has_point(pos):
			game.new_match()
			commentary = ""
			queue_redraw()
		return
	if pos.distance_to(joy_c) < JOY_R * 1.6:
		joy_id = id
		_set_joy(pos)
	elif pass_rect.has_point(pos):
		if game != null:
			game.pass_pressed = true
	elif shoot_rect.has_point(pos):
		if game != null:
			shoot_id = id
			shoot_press_ms = Time.get_ticks_msec()


func _release(id: int) -> void:
	if id == shoot_id:
		shoot_id = -1
		if game != null:
			# 0.62 for a tap, up to 1.35 for a full 0.55s hold
			var held := float(Time.get_ticks_msec() - shoot_press_ms) / 1000.0
			game.shoot_power = clampf(0.62 + 0.73 * clampf(held / 0.55, 0.0, 1.0), 0.62, 1.35)
			game.shoot_pressed = true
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
		game.sprint = v.length() > 0.92
	queue_redraw()
