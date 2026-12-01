extends Control

var page: VBoxContainer
var shirt_options := ["Azul","Rojo","Verde","Morado","Negro","Dorado"]
var shirt_colors := ["#2876B9","#B83242","#278653","#743DB0","#252B35","#D89A25"]
var pants_options := ["Azul oscuro","Negro","Marrón","Verde"]
var pants_colors := ["#243D65","#252525","#80512F","#47734B"]
var face_options := ["Sonriente","Serio","Aventurero","Sorprendido"]
var hair_options := ["Clásico","Castaño","Negro","Sin pelo"]

func _ready() -> void:
    _build()

func _build() -> void:
    var bg := ColorRect.new()
    bg.color = Color("#091d2b")
    bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    add_child(bg)
    var glow := ColorRect.new()
    glow.color = Color("#123b42")
    glow.anchor_left = 0.0
    glow.anchor_right = 1.0
    glow.anchor_top = 0.0
    glow.anchor_bottom = 0.42
    glow.mouse_filter = Control.MOUSE_FILTER_IGNORE
    add_child(glow)
    page = VBoxContainer.new()
    page.set_anchors_preset(Control.PRESET_CENTER)
    page.position = Vector2(-190,-270)
    page.size = Vector2(380,540)
    page.add_theme_constant_override("separation",12)
    add_child(page)
    var title := Label.new()
    title.text = "SLUGTERRA"
    title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    title.add_theme_font_size_override("font_size",38)
    title.add_theme_color_override("font_color",Color("#7DF4D5"))
    page.add_child(title)
    var subtitle := Label.new()
    subtitle.text = "LA AVENTURA BAJO TIERRA"
    subtitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    page.add_child(subtitle)
    _button(page,"CONTINUAR AVENTURA",_start,true)
    _button(page,"PERSONALIZAR EXPLORADOR",_customize,false)
    _button(page,"NUEVA PARTIDA",_new_game,false)
    var note := Label.new()
    note.text = "Primera persona • Offline • Mundo abierto"
    note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    note.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
    page.add_child(note)

func _button(parent: Control, text_value: String, action: Callable, primary := false) -> void:
    var b := Button.new()
    b.text = text_value
    b.custom_minimum_size.y = 48
    b.pressed.connect(action)
    var s := StyleBoxFlat.new()
    s.bg_color = Color("#176B68") if primary else Color("#17384B")
    s.border_color = Color("#67E8D1")
    s.set_border_width_all(2)
    s.set_corner_radius_all(12)
    b.add_theme_stylebox_override("normal",s)
    b.add_theme_stylebox_override("hover",s)
    parent.add_child(b)

func _clear_page() -> void:
    for child in page.get_children():
        child.queue_free()

func _customize() -> void:
    _clear_page()
    var title := Label.new()
    title.text = "TU EXPLORADOR"
    title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    title.add_theme_font_size_override("font_size",26)
    page.add_child(title)
    var avatar_preview := Control.new()
    avatar_preview.set_script(load("res://scripts/avatar_preview.gd"))
    avatar_preview.custom_minimum_size = Vector2(0, 140)
    page.add_child(avatar_preview)
    _selector("CAMISETA",shirt_options,func(i:int): GameData.outfit.shirt=shirt_colors[i]; avatar_preview.queue_redraw())
    _selector("PANTALONES",pants_options,func(i:int): GameData.outfit.pants=pants_colors[i]; avatar_preview.queue_redraw())
    _selector("CARA",face_options,func(i:int): GameData.outfit.face=i; avatar_preview.queue_redraw())
    _selector("PEINADO",hair_options,func(i:int): GameData.outfit.hair=i; avatar_preview.queue_redraw())
    _selector("TONO DE PIEL",["Amarillo","Claro","Moreno"],func(i:int): GameData.outfit.skin=["#F4C542","#F0C49B","#A96843"][i]; avatar_preview.queue_redraw())
    _button(page,"GUARDAR APARIENCIA",func(): GameData.save_game(); _build(),true)
    _button(page,"VOLVER",_build)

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
    GameData.story_stage=0
    GameData.inventory={"Fuego":2,"Agua":1,"Energía":0,"Cristal":0,"Mineral":0,"Comida":2}
    GameData.captured_slugs.clear()
    GameData.health=100
    GameData.save_game()
    _start()

func _start() -> void:
    GameData.save_game()
    get_tree().change_scene_to_file("res://scenes/main.tscn")
