extends Node3D

var slug_kind: String = "Fuego"
var captured := false
var pulse := 0.0
var body_mesh:MeshInstance3D

func _ready() -> void:
    body_mesh=MeshInstance3D.new()
    var mesh:=SphereMesh.new()
    mesh.radius=0.38
    mesh.height=0.55
    body_mesh.mesh=mesh
    body_mesh.position.y=0.28
    var mat:=StandardMaterial3D.new()
    mat.albedo_color=_color()
    mat.emission_enabled=true
    mat.emission=_color()
    mat.emission_energy_multiplier=0.8
    body_mesh.material_override=mat
    add_child(body_mesh)
    var eye_mat:=StandardMaterial3D.new()
    eye_mat.albedo_color=Color.WHITE
    for x in [-0.12,0.12]:
        var eye:=MeshInstance3D.new()
        var em:=SphereMesh.new()
        em.radius=0.055
        eye.mesh=em
        eye.position=Vector3(x,0.43,-0.29)
        eye.material_override=eye_mat
        add_child(eye)
    var area:=Area3D.new()
    var cs:=CollisionShape3D.new()
    var sphere:=SphereShape3D.new()
    sphere.radius=0.65
    cs.shape=sphere
    area.add_child(cs)
    add_child(area)
    var label:=Label3D.new()
    label.text=slug_kind
    label.position.y=0.85
    label.font_size=22
    label.billboard=BaseMaterial3D.BILLBOARD_ENABLED
    add_child(label)

func _color() -> Color:
    match slug_kind:
        "Agua": return Color("#40D9F5")
        "Energía": return Color("#B77AFF")
        _: return Color("#FF7045")

func interact(_player:Node) -> void:
    if captured: return
    captured=true
    GameData.capture_slug(slug_kind)
    queue_free()

func hit_by_projectile() -> void:
    interact(null)

func _process(delta:float) -> void:
    pulse+=delta*2
    body_mesh.scale=Vector3.ONE*(1.0+sin(pulse)*0.06)
