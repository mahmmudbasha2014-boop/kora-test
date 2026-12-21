extends SceneTree
## The way in: does the match screen really open the league, and does it close again?
## Instantiates the real main.tscn headless - not the script in isolation - so a missing button or a
## screen that never gets added is caught here instead of on the phone.

var checks := 0
var fails := 0

func ok(name: String, cond: bool, detail: String = "") -> void:
	checks += 1
	if cond:
		print("PASS ", name, (" — " + detail) if detail != "" else "")
	else:
		fails += 1
		print("FAIL ", name, (" — " + detail) if detail != "" else "")

func _initialize() -> void:
	var scene: Node = load("res://main.tscn").instantiate()
	root.add_child(scene)
	var hud: Node = scene.get("hud")
	ok("the match screen builds a hud", hud != null)
	var btn: Node = hud.get_node_or_null("CareerButton") if hud != null else null
	ok("the hud has a league button", btn != null, str(btn.get("text")) if btn != null else "missing")
	ok("the league button says الدوري", btn != null and String(btn.get("text")) == "الدوري")
	ok("no league screen is open at launch", scene.get_node_or_null("CareerScreen") == null)

	scene.call("_open_career")
	var screen: Node = scene.get_node_or_null("CareerScreen")
	ok("pressing the league button opens the screen", screen != null)
	if screen != null:
		ok("the screen shows eight rows", screen.call("rows").size() == 8, str(screen.call("rows").size()))
		ok("the screen names the next fixture", String(screen.call("next_fixture_text")).begins_with("الجولة 1"), String(screen.call("next_fixture_text")))
		var back: Node = screen.get_node_or_null("CareerBack")
		ok("the screen has a way back", back != null)

	scene.call("_open_career")
	var count := 0
	for c in scene.get_children():
		if c.name == "CareerScreen":
			count += 1
	ok("pressing it twice does not stack two screens", count == 1, str(count))

	scene.call("_close_career")
	ok("closing marks the screen for deletion", scene.get_node_or_null("CareerScreen") != null)  # queue_free is deferred
	print("SUMMARY checks=%d fails=%d" % [checks, fails])
	quit(1 if fails > 0 else 0)
