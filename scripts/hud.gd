extends CanvasLayer

var player: CharacterBody3D
var root: Control
var center := Vector2.ZERO
var radius := 64.0
var active_touch := -1
var inventory_panel: PanelContainer
var inventory_text: Label
var quest_text: Label
var joystick_knob: Panel
var joystick_base: Panel

func _ready() -> void:
	add_to_group("game_hud")
	root = Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(root)
	_build_hud()

func _panel(pos: Vector2, size: Vector2, color: Color) -> Panel:
	var panel := Panel.new()
	panel.position = pos
	panel.size = size
	var style := StyleBoxFlat.new()
	style.bg_color = color
	style.border_color = Color("#6CEBD8")
	style.set_border_width_all(2)
	style.set_corner_radius_all(18)
	panel.add_theme_stylebox_override("panel", style)
	return panel

func _button(label: String, pos: Vector2, callback: Callable, size := Vector2(112, 52)) -> void:
	var button := Button.new()
	button.text = label
	button.position = pos
	button.size = size
	button.add_theme_font_size_override("font_size", 15)
	button.pressed.connect(callback)
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#123B49", 0.94)
	style.border_color = Color("#6CEBD8")
	style.set_border_width_all(2)
	style.set_corner_radius_all(15)
	button.add_theme_stylebox_override("normal", style)
	button.add_theme_stylebox_override("pressed", style)
	root.add_child(button)

func _build_hud() -> void:
	var size := get_viewport().get_visible_rect().size
	quest_text = Label.new()
	quest_text.position = Vector2(16, 18)
	quest_text.size = Vector2(size.x - 32, 55)
	quest_text.text = "MISIÓN: " + GameData.current_quest()
	quest_text.add_theme_color_override("font_color", Color("#B8FFE9"))
	quest_text.add_theme_font_size_override("font_size", 17)
	quest_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	root.add_child(quest_text)

	center = Vector2(100, size.y - 125)
	joystick_base = _panel(center - Vector2(70, 70), Vector2(140, 140), Color(0.02, 0.12, 0.16, 0.68))
	root.add_child(joystick_base)
	joystick_knob = _panel(center - Vector2(27, 27), Vector2(54, 54), Color("#48BFB5"))
	root.add_child(joystick_knob)

	_button("SALTAR", Vector2(size.x - 125, size.y - 190), func(): player.jump())
	_button("DISPARAR", Vector2(size.x - 125, size.y - 125), func(): player.fire_slug())
	_button("CAPTURAR", Vector2(size.x - 125, size.y - 60), func(): player.interact())
	_button("MOCHILA", Vector2(size.x - 125, 20), _toggle_inventory)
	_build_inventory()

func _build_inventory() -> void:
	inventory_panel = PanelContainer.new()
	inventory_panel.position = Vector2(35, 150)
	inventory_panel.size = Vector2(get_viewport().get_visible_rect().size.x - 70, 420)
	inventory_panel.visible = false
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#0B202B", 0.97)
	style.border_color = Color("#6CEBD8")
	style.set_border_width_all(3)
	style.set_corner_radius_all(16)
	inventory_panel.add_theme_stylebox_override("panel", style)
	root.add_child(inventory_panel)

	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", 10)
	inventory_panel.add_child(col)
	var title := Label.new()
	title.text = "MOCHILA Y BABOSAS"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 22)
	col.add_child(title)
	inventory_text = Label.new()
	inventory_text.size_flags_vertical = Control.SIZE_EXPAND_FILL
	col.add_child(inventory_text)
	var equip := OptionButton.new()
	equip.add_item("Fuego")
	equip.add_item("Agua")
	equip.add_item("Energía")
	equip.item_selected.connect(func(i: int):
		GameData.equipped_slug = ["Fuego", "Agua", "Energía"][i]
		GameData.save_game()
	)
	col.add_child(equip)
	var close := Button.new()
	close.text = "CERRAR"
	close.pressed.connect(_toggle_inventory)
	col.add_child(close)
	_refresh_inventory()

func _refresh_inventory() -> void:
	if not is_instance_valid(inventory_text):
		return
	var lines := PackedStringArray()
	for key in GameData.inventory:
		lines.append(str(key) + ": " + str(GameData.inventory[key]))
	lines.append("")
	lines.append("Babosas capturadas: " + str(GameData.captured_slugs.size()))
	lines.append("Equipada: " + GameData.equipped_slug)
	inventory_text.text = "\n".join(lines)

func _toggle_inventory() -> void:
	inventory_panel.visible = not inventory_panel.visible
	_refresh_inventory()

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed and active_touch == -1:
			var distance: float = event.position.distance_to(center)
			if distance <= radius + 38.0:
				active_touch = event.index
				_move_joystick(event.position)
		elif not event.pressed and event.index == active_touch:
			active_touch = -1
			player.set_move(Vector2.ZERO)
			joystick_knob.position = center - Vector2(27, 27)
	elif event is InputEventScreenDrag and event.index == active_touch:
		_move_joystick(event.position)

func _move_joystick(pos: Vector2) -> void:
	var value := (pos - center).limit_length(radius) / radius
	player.set_move(value)
	joystick_knob.position = center + value * radius - Vector2(27, 27)

func _process(_delta: float) -> void:
	quest_text.text = "MISIÓN: " + GameData.current_quest()
	if inventory_panel.visible:
		_refresh_inventory()
