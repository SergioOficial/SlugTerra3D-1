extends Control

var page: VBoxContainer
var status_label: Label
var lan_ip_input: LineEdit
var shirt_options := ["Azul", "Rojo", "Verde", "Morado", "Negro", "Dorado"]
var shirt_colors := ["#2876B9", "#B83242", "#278653", "#743DB0", "#252B35", "#D89A25"]
var pants_options := ["Azul oscuro", "Negro", "Marrón", "Verde"]
var pants_colors := ["#243D65", "#252525", "#80512F", "#47734B"]
var face_options := ["Sonriente", "Serio", "Aventurero", "Sorprendido"]
var hair_options := ["Clásico", "Castaño", "Negro", "Sin pelo"]

func _ready() -> void:
	_build()

func _build() -> void:
	for child in get_children():
		child.queue_free()

	var bg := ColorRect.new()
	bg.color = Color("#091d2b")
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)

	var glow := ColorRect.new()
	glow.color = Color("#123b42")
	glow.anchor_left = 0.0
	glow.anchor_right = 1.0
	glow.anchor_top = 0.0
	glow.anchor_bottom = 0.42
	glow.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(glow)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(center)

	page = VBoxContainer.new()
	page.custom_minimum_size = Vector2(380, 0)
	page.add_theme_constant_override("separation", 12)
	page.mouse_filter = Control.MOUSE_FILTER_PASS
	center.add_child(page)

	var title := Label.new()
	title.text = "SLUGTERRA"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 38)
	title.add_theme_color_override("font_color", Color("#7DF4D5"))
	page.add_child(title)

	var subtitle := Label.new()
	subtitle.text = "LA AVENTURA BAJO TIERRA"
	subtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	page.add_child(subtitle)

	_button(page, "CONTINUAR AVENTURA", _start, true)
	_button(page, "MODO LAN • JUGAR CON AMIGOS", _lan_menu)
	_button(page, "PERSONALIZAR EXPLORADOR", _customize)
	_button(page, "NUEVA PARTIDA", _new_game)

	status_label = Label.new()
	status_label.text = "Primera persona • Offline • Mundo abierto"
	status_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	status_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	page.add_child(status_label)

func _button(parent: Control, text_value: String, action: Callable, primary := false) -> void:
	var button := Button.new()
	button.text = text_value
	button.custom_minimum_size = Vector2(0, 52)
	button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	button.focus_mode = Control.FOCUS_ALL
	button.pressed.connect(action)

	var normal := StyleBoxFlat.new()
	normal.bg_color = Color("#176B68") if primary else Color("#17384B")
	normal.border_color = Color("#67E8D1")
	normal.set_border_width_all(2)
	normal.set_corner_radius_all(12)
	var hover := normal.duplicate()
	hover.bg_color = Color("#21877D") if primary else Color("#24566B")
	button.add_theme_stylebox_override("normal", normal)
	button.add_theme_stylebox_override("hover", hover)
	button.add_theme_stylebox_override("pressed", hover)
	parent.add_child(button)

func _clear_page() -> void:
	for child in page.get_children():
		child.queue_free()

func _lan_menu() -> void:
	_clear_page()
	var title := Label.new()
	title.text = "MULTIJUGADOR LAN"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 26)
	page.add_child(title)

	var info := Label.new()
	info.text = "Todos deben estar conectados a la misma red Wi-Fi. El anfitrión crea la sala y comparte su IP local."
	info.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	info.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	page.add_child(info)

	lan_ip_input = LineEdit.new()
	lan_ip_input.placeholder_text = "IP del anfitrión (ej. 192.168.1.20)"
	lan_ip_input.custom_minimum_size.y = 48
	lan_ip_input.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	page.add_child(lan_ip_input)

	_button(page, "CREAR SALA (ANFITRIÓN)", _start_lan_host, true)
	_button(page, "UNIRSE A LA SALA", _join_lan)
	_button(page, "VOLVER", _build)
	status_label = Label.new()
	status_label.text = "Puerto UDP: 24567"
	status_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	status_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	page.add_child(status_label)

func _start_lan_host() -> void:
	var error := LanManager.host_game()
	if error != OK:
		_show_error("No se pudo crear la sala LAN. Código: " + str(error))
		return
	var addresses := _get_local_ipv4_addresses()
	if addresses.is_empty():
		status_label.text = "Sala creada. No detecté IPv4; revisa la conexión Wi-Fi. Puerto UDP: 24567"
	else:
		status_label.text = "SALA CREADA\nComparte esta IP: " + ", ".join(addresses) + "\nPuerto UDP: 24567"
	print("[LAN] IP para compartir: ", ", ".join(addresses), " | Puerto UDP: 24567")
	_button(page, "COPIAR IP", _copy_lan_ip)
	_button(page, "ENTRAR AL MUNDO", _open_world, true)

func _get_local_ipv4_addresses() -> PackedStringArray:
	var result := PackedStringArray()
	for address in IP.get_local_addresses():
		if address.contains(".") and not address.begins_with("127.") and not address.begins_with("169.254."):
			result.append(address)
	return result

func _copy_lan_ip() -> void:
	var addresses := _get_local_ipv4_addresses()
	if not addresses.is_empty():
		DisplayServer.clipboard_set(addresses[0])
		status_label.text = "IP copiada: " + addresses[0] + " | Puerto UDP: 24567"

func _join_lan() -> void:
	var address := lan_ip_input.text.strip_edges()
	if address.is_empty():
		_show_error("Escribe la IP local del anfitrión.")
		return
	if not LanManager.connection_succeeded.is_connected(_on_lan_connected):
		LanManager.connection_succeeded.connect(_on_lan_connected, CONNECT_ONE_SHOT)
	if not LanManager.connection_failed.is_connected(_on_lan_failed):
		LanManager.connection_failed.connect(_on_lan_failed, CONNECT_ONE_SHOT)
	var error := LanManager.join_game(address)
	if error != OK:
		LanManager.connection_succeeded.disconnect(_on_lan_connected)
		LanManager.connection_failed.disconnect(_on_lan_failed)
		_show_error("No se pudo iniciar la conexión. Código: " + str(error))
		return
	status_label.text = "Conectando con " + address + "..."

func _on_lan_connected() -> void:
	_open_world()

func _on_lan_failed() -> void:
	_show_error("Conexión fallida. Revisa la IP, el Wi-Fi y que el anfitrión siga en la sala.")
	LanManager.leave_game()

func _open_world() -> void:
	GameData.save_game()
	var error := get_tree().change_scene_to_file("res://scenes/main.tscn")
	if error != OK:
		_show_error("No se pudo abrir el mundo. Código: " + str(error))
		push_error("[MENU] Error al cargar main.tscn: " + str(error))
	elif multiplayer.multiplayer_peer != null:
		LanManager.call_deferred("show_network_overlay")

func _customize() -> void:
	_clear_page()
	var title := Label.new()
	title.text = "TU EXPLORADOR"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 26)
	page.add_child(title)

	var avatar_preview := Control.new()
	avatar_preview.set_script(load("res://scripts/avatar_preview.gd"))
	avatar_preview.custom_minimum_size = Vector2(0, 140)
	page.add_child(avatar_preview)

	_selector("CAMISETA", shirt_options, func(i: int):
		GameData.outfit.shirt = shirt_colors[i]
		avatar_preview.queue_redraw()
	)
	_selector("PANTALONES", pants_options, func(i: int):
		GameData.outfit.pants = pants_colors[i]
		avatar_preview.queue_redraw()
	)
	_selector("CARA", face_options, func(i: int):
		GameData.outfit.face = i
		avatar_preview.queue_redraw()
	)
	_selector("PEINADO", hair_options, func(i: int):
		GameData.outfit.hair = i
		avatar_preview.queue_redraw()
	)
	_selector("TONO DE PIEL", ["Amarillo", "Claro", "Moreno"], func(i: int):
		GameData.outfit.skin = ["#F4C542", "#F0C49B", "#A96843"][i]
		avatar_preview.queue_redraw()
	)
	_button(page, "GUARDAR APARIENCIA", _save_outfit, true)
	_button(page, "VOLVER", _build)

func _save_outfit() -> void:
	GameData.save_game()
	_build()

func _selector(label_text: String, options: Array, callback: Callable) -> void:
	var row := VBoxContainer.new()
	var label := Label.new()
	label.text = label_text
	row.add_child(label)
	var select := OptionButton.new()
	for option in options:
		select.add_item(str(option))
	select.item_selected.connect(callback)
	row.add_child(select)
	page.add_child(row)

func _new_game() -> void:
	GameData.story_stage = 0
	GameData.inventory = {"Fuego": 2, "Agua": 1, "Energía": 0, "Cristal": 0, "Mineral": 0, "Comida": 2}
	GameData.captured_slugs.clear()
	GameData.total_captured = 0
	GameData.health = 100
	GameData.save_game()
	_start()

func _start() -> void:
	LanManager.leave_game()
	print("[MENU] Botón de iniciar pulsado.")
	if not ResourceLoader.exists("res://scenes/main.tscn"):
		_show_error("No encuentro scenes/main.tscn. Revisa la carpeta scenes.")
		push_error("[MENU] No existe res://scenes/main.tscn")
		return
	var error: Error = get_tree().change_scene_to_file("res://scenes/main.tscn")
	if error != OK:
		_show_error("No se pudo abrir el mundo (error " + str(error) + "). Revisa la consola de Godot.")
		push_error("[MENU] change_scene_to_file falló: " + str(error))

func _show_error(message: String) -> void:
	if is_instance_valid(status_label):
		status_label.text = message
		status_label.add_theme_color_override("font_color", Color("#FF8A8A"))
	else:
		push_error(message)
