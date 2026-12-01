extends Area3D

var activated:=false

func _ready()->void:
    var col:=CollisionShape3D.new()
    var shape:=BoxShape3D.new()
    shape.size=Vector3(10,4,12)
    col.shape=shape
    add_child(col)
    body_entered.connect(_on_body_entered)

func _on_body_entered(body:Node3D)->void:
    if activated or not body is CharacterBody3D: return
    activated=true
    GameData.reach_river()
