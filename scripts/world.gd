extends Node3D

const PLAYER := preload("res://scripts/player.gd")
const HUD := preload("res://scripts/hud.gd")
const SLUG := preload("res://scripts/slug.gd")
var remote_players: Dictionary = {}

func _ready() -> void:
    seed(45291)
    _environment()
    _floor_and_cave()
    _forest()
    _spawn_collectibles()
    _spawn_slugs()
    _spawn_river_trigger()
    var player:=CharacterBody3D.new()
    player.set_script(PLAYER)
    player.name="Explorer"
    player.position=Vector3(0,1,7)
    add_child(player)
    var hud:=CanvasLayer.new()
    hud.set_script(HUD)
    hud.player=player
    add_child(hud)

func _environment() -> void:
    var we:=WorldEnvironment.new()
    var env:=Environment.new()
    env.background_mode=Environment.BG_COLOR
    env.background_color=Color("#07151D")
    env.ambient_light_source=Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color=Color("#76B8A5")
    env.ambient_light_energy=0.75
    env.fog_enabled=true
    env.fog_light_color=Color("#173B3A")
    env.fog_density=0.009
    we.environment=env
    add_child(we)
    var light:=DirectionalLight3D.new()
    light.rotation_degrees=Vector3(-55,-25,0)
    light.light_energy=0.35
    add_child(light)

func _mat(color:Color,glow:=false)->StandardMaterial3D:
    var m:=StandardMaterial3D.new()
    m.albedo_color=color
    m.roughness=0.85
    if glow:
        m.emission_enabled=true
        m.emission=color
        m.emission_energy_multiplier=1.5
    return m

func _static_box(pos:Vector3,size:Vector3,color:Color)->void:
    var body:=StaticBody3D.new()
    body.position=pos
    var mesh:=MeshInstance3D.new()
    var bm:=BoxMesh.new()
    bm.size=size
    mesh.mesh=bm
    mesh.material_override=_mat(color)
    body.add_child(mesh)
    var col:=CollisionShape3D.new()
    var bs:=BoxShape3D.new()
    bs.size=size
    col.shape=bs
    body.add_child(col)
    add_child(body)

func _floor_and_cave()->void:
    _static_box(Vector3(0,-0.5,0),Vector3(100,1,100),Color("#304B3B"))
    _static_box(Vector3(0,22,0),Vector3(100,1,100),Color("#1B292B"))
    _static_box(Vector3(-50,10,0),Vector3(1,20,100),Color("#263D3B"))
    _static_box(Vector3(50,10,0),Vector3(1,20,100),Color("#263D3B"))
    _static_box(Vector3(0,10,-50),Vector3(100,20,1),Color("#263D3B"))
    _static_box(Vector3(0,10,50),Vector3(100,20,1),Color("#263D3B"))

func _forest()->void:
    for i in range(58):
        var x:=randf_range(-44,44)
        var z:=randf_range(-44,44)
        if Vector2(x,z).length()<9: continue
        var trunk:=MeshInstance3D.new()
        var tm:=CylinderMesh.new()
        tm.top_radius=0.35
        tm.bottom_radius=0.65
        tm.height=randf_range(5,9)
        trunk.mesh=tm
        trunk.position=Vector3(x,tm.height/2,z)
        trunk.material_override=_mat(Color("#594432"))
        add_child(trunk)
        var crown:=MeshInstance3D.new()
        var cm:=SphereMesh.new()
        cm.radius=randf_range(2,3.5)
        cm.height=cm.radius*1.5
        crown.mesh=cm
        crown.position=Vector3(x,tm.height+1,z)
        crown.material_override=_mat([Color("#28684D"),Color("#347E5C"),Color("#4C895D")].pick_random())
        add_child(crown)
    for i in range(85):
        var x:=randf_range(-46,46)
        var z:=randf_range(-46,46)
        var color:Color=[Color("#FF68B7"),Color("#58DDF5"),Color("#B77AFF"),Color("#8BFF9C")].pick_random()
        var cap:=MeshInstance3D.new()
        var cm:=SphereMesh.new()
        cm.radius=randf_range(0.25,0.55)
        cm.height=0.3
        cap.mesh=cm
        cap.position=Vector3(x,0.65,z)
        cap.material_override=_mat(color,true)
        add_child(cap)
        var lamp:=OmniLight3D.new()
        lamp.position=Vector3(x,1,z)
        lamp.light_color=color
        lamp.light_energy=0.45
        lamp.omni_range=4
        add_child(lamp)
    var river:=MeshInstance3D.new()
    var rm:=BoxMesh.new()
    rm.size=Vector3(7,0.12,65)
    river.mesh=rm
    river.position=Vector3(28,-0.28,-8)
    river.material_override=_mat(Color("#087C9C"),true)
    add_child(river)

func _spawn_collectibles()->void:
    for i in range(12):
        var item:=Area3D.new()
        item.set_script(load("res://scripts/collectible.gd"))
        item.position=Vector3(randf_range(-38,38),0.8,randf_range(-38,38))
        add_child(item)

func _spawn_slugs()->void:
    for i in range(8):
        var slug:=Node3D.new()
        slug.set_script(SLUG)
        slug.slug_kind=["Fuego","Agua","Energía"].pick_random()
        slug.position=Vector3(randf_range(-35,35),0.35,randf_range(-35,35))
        add_child(slug)

func _spawn_river_trigger()->void:
    var trigger:=Area3D.new()
    trigger.set_script(load("res://scripts/river_trigger.gd"))
    trigger.position=Vector3(28,1,0)
    add_child(trigger)


func _on_peer_joined(peer_id: int) -> void:
	if peer_id == multiplayer.get_unique_id() or remote_players.has(peer_id):
		return
	var avatar := Node3D.new()
	avatar.name = "LANPlayer_%s" % peer_id
	var body := MeshInstance3D.new()
	var capsule := CapsuleMesh.new()
	capsule.radius = 0.38
	capsule.height = 1.8
	body.mesh = capsule
	var material := StandardMaterial3D.new()
	material.albedo_color = Color.from_hsv(fmod(float(peer_id) * 0.173, 1.0), 0.72, 0.95)
	material.roughness = 0.8
	body.material_override = material
	body.position.y = 0.9
	avatar.add_child(body)
	var marker := MeshInstance3D.new()
	var head := SphereMesh.new()
	head.radius = 0.22
	head.height = 0.44
	marker.mesh = head
	marker.material_override = material
	marker.position.y = 1.95
	avatar.add_child(marker)
	add_child(avatar)
	remote_players[peer_id] = avatar

func _on_peer_left(peer_id: int) -> void:
	if remote_players.has(peer_id):
		remote_players[peer_id].queue_free()
		remote_players.erase(peer_id)

func _on_remote_player_moved(peer_id: int, world_position: Vector3, yaw: float) -> void:
	if not remote_players.has(peer_id):
		_on_peer_joined(peer_id)
	if remote_players.has(peer_id):
		var avatar: Node3D = remote_players[peer_id]
		avatar.position = avatar.position.lerp(world_position, 0.65)
		avatar.rotation.y = yaw
