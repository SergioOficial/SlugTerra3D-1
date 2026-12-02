extends CharacterBody3D

const SPEED := 5.2
const RUN_SPEED := 7.8
const JUMP_VELOCITY := 5.4
const GRAVITY := 17.0
var move_input := Vector2.ZERO
var camera_pitch := 0.0
var look_sensitivity := 0.0035
var mobile_look_touch := -1
var bob := 0.0
var camera: Camera3D
var camera_pivot: Node3D
var hands: Node3D
var shoot_cooldown := 0.0
var hand_action := 0.0
var hand_sway := Vector2.ZERO
var was_on_floor := true
var network_sync_timer := 0.0

func _ready() -> void:
	var capsule := CapsuleShape3D.new()
	capsule.radius = 0.38
	capsule.height = 1.8
	var collision := CollisionShape3D.new()
	collision.shape = capsule
	collision.position.y = 0.9
	add_child(collision)

	camera_pivot = Node3D.new()
	camera_pivot.position.y = 1.58
	add_child(camera_pivot)
	camera = Camera3D.new()
	camera.current = true
	camera.fov = 82.0
	camera_pivot.add_child(camera)

	hands = Node3D.new()
	hands.position = Vector3(0.0, -0.34, -0.5)
	camera_pivot.add_child(hands)
	_build_hands()

	if not OS.has_feature("mobile"):
		Input.mouse_mode = Input.MOUSE_MODE_CAPTURED

func _build_hands() -> void:
	var sleeve := _material(GameData.outfit.shirt)
	var skin := _material(GameData.outfit.skin)
	for side in [-1, 1]:
		_box(hands, Vector3(0.17, 0.39, 0.19), Vector3(side * 0.30, -0.02, 0.0), sleeve)
		_box(hands, Vector3(0.19, 0.18, 0.19), Vector3(side * 0.30, -0.28, -0.035), skin)
		for finger in range(3):
			_box(hands, Vector3(0.045, 0.09, 0.055), Vector3(side * 0.30 + (finger - 1) * 0.052, -0.37, -0.09), skin)

func _box(parent: Node3D, size: Vector3, pos: Vector3, mat: Material) -> void:
	var mi := MeshInstance3D.new()
	var mesh := BoxMesh.new()
	mesh.size = size
	mi.mesh = mesh
	mi.position = pos
	mi.material_override = mat
	parent.add_child(mi)

func _material(hex: String) -> StandardMaterial3D:
	var material := StandardMaterial3D.new()
	material.albedo_color = Color(hex)
	material.roughness = 0.72
	return material

func set_move(value: Vector2) -> void:
	move_input = value.limit_length(1.0)
	if move_input.length() < 0.08:
		move_input = Vector2.ZERO

func add_look(relative: Vector2) -> void:
	camera_pivot.rotation.y -= relative.x * look_sensitivity
	camera_pitch = clampf(camera_pitch - relative.y * look_sensitivity, deg_to_rad(-83.0), deg_to_rad(83.0))
	camera_pivot.rotation.x = camera_pitch
	hand_sway.x = clampf(hand_sway.x - relative.x * 0.0009, -0.055, 0.055)
	hand_sway.y = clampf(hand_sway.y + relative.y * 0.0007, -0.04, 0.04)

func _animate_hands(delta: float, moving: bool, on_floor: bool) -> void:
	var target := Vector3.ZERO
	if moving and on_floor:
		target.y = sin(bob * 2.0) * 0.045
		target.x = cos(bob) * 0.025
	if not on_floor:
		target.y -= 0.075
	if hand_action > 0.0:
		target.y -= sin((1.0 - hand_action) * PI) * 0.13
		target.z += sin((1.0 - hand_action) * PI) * 0.10
		hand_action = maxf(0.0, hand_action - delta * 2.8)
	hands.position = hands.position.lerp(Vector3(0.0, -0.34, -0.5) + target + Vector3(hand_sway.x, hand_sway.y, 0.0), delta * 12.0)
	hands.rotation.z = lerpf(hands.rotation.z, -hand_sway.x * 0.65, delta * 8.0)
	hand_sway = hand_sway.lerp(Vector2.ZERO, delta * 5.0)

func jump() -> void:
	if is_on_floor():
		velocity.y = JUMP_VELOCITY
		hand_action = 0.8

func fire_slug() -> void:
	if shoot_cooldown > 0.0:
		return
	if not GameData.consume_item(GameData.equipped_slug, 1):
		return
	shoot_cooldown = 0.45
	hand_action = 1.0
	AudioEffects.play_shot(get_tree().current_scene)
	var projectile := Area3D.new()
	projectile.set_script(load("res://scripts/slug_projectile.gd"))
	projectile.global_position = camera.global_position - camera.global_transform.basis.z * 0.8
	projectile.direction = -camera.global_transform.basis.z
	get_tree().current_scene.add_child(projectile)

func interact() -> void:
	var state := get_world_3d().direct_space_state
	var from := camera.global_position
	var to := from - camera.global_transform.basis.z * 4.5
	var query := PhysicsRayQueryParameters3D.create(from, to)
	query.exclude = [get_rid()]
	query.collide_with_areas = true
	var hit := state.intersect_ray(query)
	if hit.is_empty():
		return
	var target: Node = hit.collider
	while target and not target.has_method("interact"):
		target = target.get_parent()
	if target:
		hand_action = 0.75
		target.interact(self)

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
		add_look(event.relative)
	if event is InputEventScreenTouch:
		if event.pressed and event.position.x > get_viewport().get_visible_rect().size.x * 0.4:
			mobile_look_touch = event.index
		elif not event.pressed and event.index == mobile_look_touch:
			mobile_look_touch = -1
	elif event is InputEventScreenDrag and event.index == mobile_look_touch:
		add_look(event.relative)
	if event.is_action_pressed("ui_cancel"):
		Input.mouse_mode = Input.MOUSE_MODE_VISIBLE

func _physics_process(delta: float) -> void:
	shoot_cooldown = maxf(0.0, shoot_cooldown - delta)
	var on_floor_before := is_on_floor()
	if not on_floor_before:
		velocity.y -= GRAVITY * delta
	elif Input.is_action_just_pressed("jump"):
		jump()

	var keys := Input.get_vector("move_left", "move_right", "move_forward", "move_back")
	var input_dir := move_input if move_input.length() > 0.05 else keys
	var forward := -camera_pivot.global_transform.basis.z
	var right := camera_pivot.global_transform.basis.x
	var direction := (right * input_dir.x + forward * -input_dir.y).normalized()
	var speed := RUN_SPEED if Input.is_action_pressed("run") else SPEED
	if direction.length() > 0.05:
		velocity.x = direction.x * speed
		velocity.z = direction.z * speed
	else:
		velocity.x = move_toward(velocity.x, 0.0, speed * 5.0 * delta)
		velocity.z = move_toward(velocity.z, 0.0, speed * 5.0 * delta)

	if Input.is_action_just_pressed("interact"):
		interact()
	if Input.is_action_just_pressed("fire"):
		fire_slug()
	if Input.is_action_just_pressed("inventory"):
		get_tree().call_group("game_hud", "toggle_inventory")

	move_and_slide()
	if direction.length() > 0.05 and is_on_floor():
		bob += delta * (14.0 if speed == RUN_SPEED else 10.0)
	_animate_hands(delta, direction.length() > 0.05, is_on_floor())
	was_on_floor = is_on_floor()
	if NetworkManager.is_lan_active():
		network_sync_timer -= delta
		if network_sync_timer <= 0.0:
			network_sync_timer = 0.05
			NetworkManager.send_player_state(global_position, camera_pivot.rotation.y)
