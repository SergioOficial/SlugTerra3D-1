extends Area3D

var direction:=Vector3.FORWARD
var speed:=19.0
var life:=2.2

func _ready() -> void:
    var mesh:=MeshInstance3D.new()
    var sphere:=SphereMesh.new()
    sphere.radius=0.16
    sphere.height=0.32
    mesh.mesh=sphere
    var mat:=StandardMaterial3D.new()
    mat.albedo_color=Color("#FF8B4C")
    mat.emission_enabled=true
    mat.emission=Color("#FF542E")
    mat.emission_energy_multiplier=2.0
    mesh.material_override=mat
    add_child(mesh)
    var shape:=CollisionShape3D.new()
    var collision:=SphereShape3D.new()
    collision.radius=0.2
    shape.shape=collision
    add_child(shape)
    body_entered.connect(_on_body_entered)
    area_entered.connect(_on_area_entered)

func _physics_process(delta:float) -> void:
    global_position+=direction.normalized()*speed*delta
    life-=delta
    if life<=0: queue_free()

func _on_body_entered(body:Node3D) -> void:
    var target:Node=body
    while target and not target.has_method("hit_by_projectile"):
        target=target.get_parent()
    if target: target.hit_by_projectile()
    queue_free()

func _on_area_entered(area:Area3D) -> void:
    var target:Node=area
    while target and not target.has_method("hit_by_projectile"):
        target=target.get_parent()
    if target: target.hit_by_projectile()
    queue_free()
