extends Area3D

var taken := false

func _ready() -> void:
    var mesh:=MeshInstance3D.new()
    var prism:=PrismMesh.new()
    prism.size=Vector3(0.55,0.9,0.55)
    mesh.mesh=prism
    var mat:=StandardMaterial3D.new()
    mat.albedo_color=Color("#5DEBFF")
    mat.emission_enabled=true
    mat.emission=Color("#27BDEB")
    mat.emission_energy_multiplier=1.8
    mesh.material_override=mat
    add_child(mesh)
    var shape:=CollisionShape3D.new()
    var sphere:=SphereShape3D.new()
    sphere.radius=0.9
    shape.shape=sphere
    add_child(shape)
    body_entered.connect(_on_body_entered)

func _on_body_entered(body:Node3D) -> void:
    if taken or not body is CharacterBody3D:
        return
    taken=true
    GameData.collect_crystal()
    queue_free()
