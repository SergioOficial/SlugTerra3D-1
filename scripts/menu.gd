extends Control

var page: VBoxContainer
var status_label: Label
var lan_join_pending := false
var shirt_options := ["Azul", "Rojo", "Verde", "Morado", "Negro", "Dorado"]
var shirt_colors := ["#2876B9", "#B83242", "#278653", "#743DB0", "#252B35", "#D89A25"]
var pants_options := ["Azul oscuro", "Negro", "Marrón", "Verde"]
var pants_colors := ["#243D65", "#252525", "#80512F", "#47734B"]
var face_options := ["Sonriente", "Serio", "Aventurero", "Sorprendido"]
var hair_options := ["Clásico", "Castaño", "Negro", "Sin pelo"]

func _ready() -> void:
    NetworkManager.connection_established.connect(_on_lan_connected)
    NetworkManager.connection_failed_signal.connect(_on_lan_failed)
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
    _button(page, "PERSONALIZAR EXPLORADOR", _customize)
    _button(page, "NUEVA PARTIDA", _new_game)
    _button(page, "MULTIJUGADOR LAN", _lan_menu)

    status_label = Label.new()
    status_label.text = "Primera persona • Offline y LAN • Mundo abierto"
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
    _button(page, "GUARDAR APARIENCIA", func():
        GameData.save_game()
        _build()
    , true)
    _button(page, "VOLVER", _build)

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
    status_label.text = "Creando una partida nueva..."
    GameData.story_stage = 0
    GameData.inventory = {"Fuego": 2, "Agua": 1, "Energía": 0, "Cristal": 0, "Mineral": 0, "Comida": 2}
    GameData.captured_slugs.clear()
    GameData.total_captured = 0
    GameData.health = 100
    GameData.save_game()
    _start()

func _start() -> void:
    print("[MENU] Botón de iniciar pulsado.")
    if not ResourceLoader.exists("res://scenes/main.tscn"):
        _show_error("No encuentro scenes/main.tscn. Revisa la carpeta scenes.")
        push_error("[MENU] No existe res://scenes/main.tscn")
        return

    var error: Error = get_tree().change_scene_to_file("res://scenes/main.tscn")
    if error != OK:
        _show_error("No se pudo abrir el mundo (error " + str(error) + "). Revisa la consola de Godot.")
        push_error("[MENU] change_scene_to_file falló: " + str(error))
    else:
        print("[MENU] Cargando partida...")

func _show_error(message: String) -> void:
    if is_instance_valid(status_label):
        status_label.text = message
        status_label.add_theme_color_override("font_color", Color("#FF8A8A"))


func _lan_menu() -> void:
	_clear_page()
	var title := Label.new()
	title.text = "MULTIJUGADOR LAN"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 26)
	page.add_child(title)

	var info := Label.new()
	info.text = "Crea una sala o únete con la IP del anfitrión. Todos deben usar la misma Wi-Fi."
	info.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	info.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	page.add_child(info)

	var ip_input := LineEdit.new()
	ip_input.placeholder_text = "IP del anfitrión (ej. 192.168.1.20)"
	ip_input.text = "192.168.1.20"
	ip_input.custom_minimum_size = Vector2(0, 48)
	page.add_child(ip_input)

	_button(page, "CREAR SALA", _host_lan, true)

	_button(page, "UNIRSE A SALA", func():
		var error := NetworkManager.join_game(ip_input.text)
		if error == OK:
			lan_join_pending = true
			status_label.text = "Conectando a " + ip_input.text + "..."
		else:
			_show_error(NetworkManager.last_error)
	)

	_button(page, "VOLVER", _build)
	status_label = Label.new()
	status_label.text = "Puerto LAN: 24567 • Hasta 8 jugadores"
	status_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	status_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	page.add_child(status_label)


func _on_lan_connected() -> void:
	if lan_join_pending:
		lan_join_pending = false
		_start()

func _on_lan_failed() -> void:
	lan_join_pending = false
	_show_error(NetworkManager.last_error)


func _host_lan() -> void:
	var error := NetworkManager.host_game()
	if error != OK:
		_show_error(NetworkManager.last_error)
		return
	status_label.text = "SALA CREADA\nIP: " + NetworkManager.get_local_ipv4() + "\nPuerto: 24567\nComparte estos datos y luego entra a la partida."
	_button(page, "ENTRAR A LA PARTIDA", _start, true)
