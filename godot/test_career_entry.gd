extends SceneTree
## The way in: does the match screen really open the league, and does it close again?
## Instantiates the real main.tscn headless, not the script in isolation, so a missing button or a
## screen that never gets added is caught here instead of on the phone.
## Like the other screen test, it waits one frame after adding to the tree: a node added to root
## inside _init() is not in the tree yet, so its _ready has not run and everything reads as null.

var checks := 0
var fails := 0

func ok(what: String, cond: bool, detail: String = "") -> void:
	checks += 1
	var line := what + (" — " + detail if detail != "" else "")
	if cond:
		print("PASS ", line)
	else:
		fails += 1
		print("FAIL ", line)

func _init() -> void:
	var scene: Node = load("res://main.tscn").instantiate()
	root.add_child(scene)
	await process_frame

	var hud: Node = scene.get("hud")
	ok("the match screen builds a hud", hud != null)
	var btn: Node = hud.get_node_or_null("CareerButton") if hud != null else null
	ok("the hud has a league button", btn != null, "missing" if btn == null else String(btn.get("text")))
	ok("the league button says الدوري", btn != null and String(btn.get("text")) == "الدوري")
	ok("no league screen is open at launch", scene.get_node_or_null("CareerScreen") == null)

	scene.call("_open_career")
	await process_frame
	var screen: Node = scene.get_node_or_null("CareerScreen")
	ok("pressing the league button opens the screen", screen != null)
	if screen != null:
		ok("the screen built its career", screen.get("career") != null)
		ok("the screen shows eight rows", screen.call("rows").size() == 8, str(screen.call("rows").size()))
		var nf := String(screen.call("next_fixture_text"))
		ok("the screen names the next fixture", nf.begins_with("الجولة 1"), nf)
		ok("the screen has a way back", screen.get_node_or_null("CareerBack") != null)

	scene.call("_open_career")
	await process_frame
	var count := 0
	for c in scene.get_children():
		if c.name == "CareerScreen":
			count += 1
	ok("pressing it twice does not stack two screens", count == 1, str(count))

	scene.call("_close_career")
	await process_frame
	await process_frame
	ok("closing takes the screen away", scene.get_node_or_null("CareerScreen") == null)

	print("SUMMARY checks=%d fails=%d" % [checks, fails])
	quit(1 if fails > 0 else 0)
