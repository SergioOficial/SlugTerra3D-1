extends CharacterBody3D

const SPEED:=5.2
const RUN_SPEED:=7.8
const JUMP_VELOCITY:=5.4
const GRAVITY:=17.0
var move_input:=Vector2.ZERO
var camera_pitch:=0.0
var look_sensitivity:=0.0035
var mobile_look_touch:=-1
var bob:=0.0
var camera:Camera3D
var camera_pivot:Node3D
var hands:Node3D
var shoot_cooldown:=0.0

func _ready()->void:
    var capsule:=CapsuleShape3D.new()
    capsule.radius=0.38
    capsule.height=1.8
    var collision:=CollisionShape3D.new()
    collision.shape=capsule
    collision.position.y=0.9
    add_child(collision)
    camera_pivot=Node3D.new()
    camera_pivot.position.y=1.58
    add_child(camera_pivot)
    camera=Camera3D.new()
    camera.current=true
    camera.fov=82
    camera_pivot.add_child(camera)
    hands=Node3D.new()
    hands.position=Vector3(0,-0.34,-0.5)
    camera_pivot.add_child(hands)
    _build_hands()
    if not OS.has_feature("mobile"):
        Input.mouse_mode=Input.MOUSE_MODE_CAPTURED

func _build_hands()->void:
    var sleeve:=_material(GameData.outfit.shirt)
    var skin:=_material(GameData.outfit.skin)
    for side in [-1,1]:
        _box(hands,Vector3(0.16,0.36,0.17),Vector3(side*0.30,-0.04,0),sleeve)
        _box(hands,Vector3(0.18,0.17,0.18),Vector3(side*0.30,-0.27,-0.04),skin)

func _box(parent:Node3D,size:Vector3,pos:Vector3,mat:Material)->void:
    var mi:=MeshInstance3D.new()
    var mesh:=BoxMesh.new()
    mesh.size=size
    mi.mesh=mesh
    mi.position=pos
    mi.material_override=mat
    parent.add_child(mi)

func _material(hex:String)->StandardMaterial3D:
    var m:=StandardMaterial3D.new()
    m.albedo_color=Color(hex)
    return m

func set_move(value:Vector2)->void:
    move_input=value.limit_length(1.0)

func add_look(relative:Vector2)->void:
    camera_pivot.rotation.y-=relative.x*look_sensitivity
    camera_pitch=clampf(camera_pitch-relative.y*look_sensitivity,deg_to_rad(-83),deg_to_rad(83))
    camera_pivot.rotation.x=camera_pitch

func jump()->void:
    if is_on_floor(): velocity.y=JUMP_VELOCITY

func fire_slug()->void:
    if shoot_cooldown>0: return
    if not GameData.consume_item(GameData.equipped_slug,1): return
    shoot_cooldown=0.45
    var projectile:=Area3D.new()
    projectile.set_script(load("res://scripts/slug_projectile.gd"))
    projectile.global_position=camera.global_position-camera.global_transform.basis.z*0.8
    projectile.direction=-camera.global_transform.basis.z
    get_tree().current_scene.add_child(projectile)

func interact()->void:
    var state:=get_world_3d().direct_space_state
    var from:=camera.global_position
    var to:=from-camera.global_transform.basis.z*4.5
    var query:=PhysicsRayQueryParameters3D.create(from,to)
    query.exclude=[get_rid()]
    query.collide_with_areas=true
    var hit:=state.intersect_ray(query)
    if hit.is_empty(): return
    var target:Node=hit.collider
    while target and not target.has_method("interact"):
        target=target.get_parent()
    if target: target.interact(self)

func _unhandled_input(event:InputEvent)->void:
    if event is InputEventMouseMotion and Input.mouse_mode==Input.MOUSE_MODE_CAPTURED:
        add_look(event.relative)
    if event is InputEventScreenTouch:
        if event.pressed and event.position.x>get_viewport().get_visible_rect().size.x*0.4:
            mobile_look_touch=event.index
        elif not event.pressed and event.index==mobile_look_touch:
            mobile_look_touch=-1
    elif event is InputEventScreenDrag and event.index==mobile_look_touch:
        add_look(event.relative)
    if event.is_action_pressed("ui_cancel"):
        Input.mouse_mode=Input.MOUSE_MODE_VISIBLE

func _physics_process(delta:float)->void:
    shoot_cooldown=maxf(0,shoot_cooldown-delta)
    if not is_on_floor(): velocity.y-=GRAVITY*delta
    elif Input.is_action_just_pressed("jump"): jump()
    var keys:=Input.get_vector("move_left","move_right","move_forward","move_back")
    var input_dir:=move_input if move_input.length()>0.05 else keys
    var forward:Vector3=-camera_pivot.global_transform.basis.z
    var right:Vector3=camera_pivot.global_transform.basis.x
    var direction:Vector3=(right*input_dir.x+forward*(-input_dir.y)).normalized()
    var speed:=RUN_SPEED if Input.is_action_pressed("run") else SPEED
    velocity.x=direction.x*speed if direction.length()>0.05 else move_toward(velocity.x,0,speed*5*delta)
    velocity.z=direction.z*speed if direction.length()>0.05 else move_toward(velocity.z,0,speed*5*delta)
    if Input.is_action_just_pressed("interact"): interact()
    if Input.is_action_just_pressed("fire"): fire_slug()
    if Input.is_action_just_pressed("inventory"):
        get_tree().call_group("game_hud","toggle_inventory")
    move_and_slide()
    if direction.length()>0.05:
        bob+=delta*10
        hands.position.y=-0.34+sin(bob*2)*0.025
