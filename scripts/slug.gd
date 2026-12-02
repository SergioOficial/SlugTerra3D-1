extends Node3D

var slug_kind: String = "Fuego"
var captured := false
var pulse := 0.0
var body_mesh: MeshInstance3D
var label: Label3D
var eye_nodes: Array[MeshInstance3D] = []

func _ready() -> void:
	_build_body()
	_build_face()
	_build_details()
	_build_collision()
	label = Label3D.new()
	label.text = slug_kind
	label.position.y = 1.02
	label.font_size = 22
	label.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	label.modulate = Color("#E8FFF8")
	add_child(label)

func _mat(color: Color, glow: bool = false, roughness: float = 0.45) -> StandardMaterial3D:
	var material := StandardMaterial3D.new()
	material.albedo_color = color
	material.roughness = roughness
	if glow:
		material.emission_enabled = true
		material.emission = color
		material.emission_energy_multiplier = 1.25
	return material

func _color() -> Color:
	match slug_kind:
		"Agua":
			return Color("#43DDF4")
		"Energía":
			return Color("#B77AFF")
		_:
			return Color("#FF8057")

func _sphere(parent: Node3D, radius: float, pos: Vector3, material: Material, height: float = -1.0) -> MeshInstance3D:
	var node := MeshInstance3D.new()
	var mesh := SphereMesh.new()
	mesh.radius = radius
	mesh.height = height if height > 0.0 else radius * 2.0
	mesh.radial_segments = 24
	mesh.rings = 16
	node.mesh = mesh
	node.position = pos
	node.material_override = material
	parent.add_child(node)
	return node

func _build_body() -> void:
	body_mesh = _sphere(self, 0.39, Vector3(0.0, 0.30, 0.0), _mat(_color(), true), 0.58)
	body_mesh.scale = Vector3(1.12, 0.92, 1.0)
	# Brillo suave en la parte superior.
	_sphere(self, 0.19, Vector3(0.0, 0.57, -0.025), _mat(_color().lightened(0.30), true), 0.12)

func _build_face() -> void:
	var white := _mat(Color("#FFFFFF"))
	var pupil := _mat(Color("#172536"))
	var shine := _mat(Color("#FFFFFF"))
	var cheek := _mat(Color("#FF9BAA"))
	for x in [-0.145, 0.145]:
		var eye := _sphere(self, 0.095, Vector3(x, 0.48, -0.315), white, 0.16)
		eye_nodes.append(eye)
		_sphere(self, 0.043, Vector3(x, 0.475, -0.395), pupil, 0.075)
		_sphere(self, 0.016, Vector3(x - 0.014, 0.50, -0.431), shine, 0.025)
		_sphere(self, 0.055, Vector3(x * 1.9, 0.29, -0.315), cheek, 0.045)
	# Sonrisa pequeña, formada por una curva tubular.
	var smile := MeshInstance3D.new()
	var curve := Curve3D.new()
	curve.add_point(Vector3(-0.075, 0.0, 0.0))
	curve.add_point(Vector3(0.0, -0.035, -0.004))
	curve.add_point(Vector3(0.075, 0.0, 0.0))
	var tube := TubeTrailMesh.new()
	tube.curve = curve
	tube.radius = 0.012
	tube.radial_steps = 5
	tube.sections = 8
	smile.mesh = tube
	smile.position = Vector3(0.0, 0.285, -0.386)
	smile.material_override = _mat(Color("#633B48"))
	add_child(smile)

func _build_details() -> void:
	var accent := _mat(_color().lightened(0.42), true)
	for side in [-1, 1]:
		var fin := _sphere(self, 0.105, Vector3(side * 0.34, 0.25, 0.02), accent, 0.10)
		fin.rotation.z = side * -0.35
		var antenna := MeshInstance3D.new()
		var rod := CylinderMesh.new()
		rod.top_radius = 0.018
		rod.bottom_radius = 0.026
		rod.height = 0.19
		antenna.mesh = rod
		antenna.position = Vector3(side * 0.13, 0.72, -0.02)
		antenna.rotation.z = side * -0.35
		antenna.material_override = accent
		add_child(antenna)
		_sphere(self, 0.055, Vector3(side * 0.16, 0.82, -0.02), accent)

func _build_collision() -> void:
	var area := Area3D.new()
	var collision := CollisionShape3D.new()
	var sphere := SphereShape3D.new()
	sphere.radius = 0.68
	collision.shape = sphere
	area.add_child(collision)
	add_child(area)

func interact(_player: Node) -> void:
	if captured:
		return
	captured = true
	AudioEffects.play_transformation(get_tree().current_scene)
	GameData.capture_slug(slug_kind)
	queue_free()

func hit_by_projectile() -> void:
	interact(null)

func _process(delta: float) -> void:
	pulse += delta
	body_mesh.scale = Vector3(1.12, 0.92, 1.0) * (1.0 + sin(pulse * 3.0) * 0.045)
	rotation.y = sin(pulse * 1.2) * 0.10
	for i in range(eye_nodes.size()):
		eye_nodes[i].scale.y = 1.0 - maxf(0.0, sin(pulse * 1.7 + i) - 0.92) * 4.0
