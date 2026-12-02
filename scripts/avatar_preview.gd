extends Control

func _draw() -> void:
    var x := size.x * 0.5
    var skin := Color(GameData.outfit.skin)
    var shirt := Color(GameData.outfit.shirt)
    var pants := Color(GameData.outfit.pants)
    draw_rect(Rect2(x - 34, 86, 68, 45), pants)
    draw_rect(Rect2(x - 42, 42, 84, 52), shirt)
    draw_rect(Rect2(x - 29, 4, 58, 48), skin)
    var hair := int(GameData.outfit.hair)
    if hair != 3:
        var hair_color: Color = [Color("#6A3C22"), Color("#8B542E"), Color("#202027")][mini(hair, 2)]
        draw_rect(Rect2(x - 31, 1, 62, 13), hair_color)
    draw_circle(Vector2(x - 12, 25), 3, Color("#18222B"))
    draw_circle(Vector2(x + 12, 25), 3, Color("#18222B"))
    match int(GameData.outfit.face):
        1:
            draw_line(Vector2(x - 10, 39), Vector2(x + 10, 39), Color("#7B3925"), 2)
        2:
            draw_line(Vector2(x - 10, 39), Vector2(x, 44), Color("#7B3925"), 2)
            draw_line(Vector2(x, 44), Vector2(x + 10, 39), Color("#7B3925"), 2)
        3:
            draw_circle(Vector2(x, 40), 5, Color("#7B3925"))
        _:
            draw_arc(Vector2(x, 34), 12, 0.25, 2.9, 18, Color("#7B3925"), 2)
