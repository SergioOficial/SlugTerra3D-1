extends Node

const PORT: int = 24567
const MAX_CLIENTS: int = 8

signal connection_succeeded
signal connection_failed

var peer: ENetMultiplayerPeer
var connected_address: String = ""
var remote_players: Dictionary = {}

func host_game() -> Error:
	leave_game()
	connected_address = ""
	peer = ENetMultiplayerPeer.new()
	var error := peer.create_server(PORT, MAX_CLIENTS)
	if error != OK:
		peer = null
		return error
	multiplayer.multiplayer_peer = peer
	if not multiplayer.peer_disconnected.is_connected(_on_peer_disconnected):
		multiplayer.peer_disconnected.connect(_on_peer_disconnected)
	print("[LAN] Sala creada. Puerto UDP: ", PORT)
	for address in IP.get_local_addresses():
		if address.contains(".") and not address.begins_with("127."):
			print("[LAN] IP disponible: ", address)
	return OK

func join_game(address: String) -> Error:
	leave_game()
	if address.strip_edges().is_empty():
		return ERR_INVALID_PARAMETER
	connected_address = address.strip_edges()
	peer = ENetMultiplayerPeer.new()
	var error := peer.create_client(address.strip_edges(), PORT)
	if error != OK:
		peer = null
		return error
	multiplayer.multiplayer_peer = peer
	if not multiplayer.connected_to_server.is_connected(_on_connected_to_server):
		multiplayer.connected_to_server.connect(_on_connected_to_server)
	if not multiplayer.connection_failed.is_connected(_on_connection_failed):
		multiplayer.connection_failed.connect(_on_connection_failed)
	if not multiplayer.server_disconnected.is_connected(_on_connection_failed):
		multiplayer.server_disconnected.connect(_on_connection_failed)
	print("[LAN] Conectando con ", address, ":", PORT)
	return OK

func leave_game() -> void:
	for id in remote_players.keys():
		_remove_remote_player(int(id))
	remote_players.clear()
	if multiplayer.multiplayer_peer != null:
		multiplayer.multiplayer_peer.close()
	multiplayer.multiplayer_peer = null
	peer = null

func _on_connected_to_server() -> void:
	print("[LAN] Conexión establecida.")
	connection_succeeded.emit()

func _on_connection_failed() -> void:
	print("[LAN] Conexión perdida o rechazada.")
	connection_failed.emit()

func publish_player_state(position: Vector3, yaw: float, pitch: float) -> void:
	if multiplayer.multiplayer_peer == null:
		return
	if multiplayer.is_server():
		var host_id := multiplayer.get_unique_id()
		rpc("relay_player_state", host_id, position, yaw, pitch)
	else:
		rpc_id(1, "receive_player_state", position, yaw, pitch)

@rpc("any_peer", "call_remote", "unreliable")
func receive_player_state(position: Vector3, yaw: float, pitch: float) -> void:
	if not multiplayer.is_server():
		return
	var player_id := multiplayer.get_remote_sender_id()
	if player_id <= 1:
		return
	_apply_player_state(player_id, position, yaw, pitch)
	rpc("relay_player_state", player_id, position, yaw, pitch)

@rpc("authority", "call_remote", "unreliable")
func relay_player_state(player_id: int, position: Vector3, yaw: float, pitch: float) -> void:
	if player_id == multiplayer.get_unique_id():
		return
	_apply_player_state(player_id, position, yaw, pitch)

func _apply_player_state(player_id: int, position: Vector3, yaw: float, pitch: float) -> void:
	var avatar: Node3D = remote_players.get(player_id)
	if not is_instance_valid(avatar):
		avatar = _create_remote_player(player_id)
	remote_players[player_id] = avatar
	avatar.position = position
	avatar.rotation.y = yaw
	avatar.set_meta("look_pitch", pitch)

func _create_remote_player(player_id: int) -> Node3D:
	var avatar := Node3D.new()
	avatar.name = "LAN_Player_%s" % player_id
	var body := MeshInstance3D.new()
	var capsule := CapsuleMesh.new()
	capsule.radius = 0.38
	capsule.height = 1.8
	body.mesh = capsule
	body.position.y = 0.9
	var body_material := StandardMaterial3D.new()
	body_material.albedo_color = Color("#36B9A5")
	body_material.roughness = 0.8
	body.material_override = body_material
	avatar.add_child(body)
	var head := MeshInstance3D.new()
	var sphere := SphereMesh.new()
	sphere.radius = 0.25
	sphere.height = 0.5
	head.mesh = sphere
	head.position.y = 1.95
	var head_material := StandardMaterial3D.new()
	head_material.albedo_color = Color("#E8B98D")
	head.material_override = head_material
	avatar.add_child(head)
	var scene := get_tree().current_scene
	if scene:
		scene.add_child(avatar)
	return avatar

func _on_peer_disconnected(player_id: int) -> void:
	_remove_remote_player(player_id)
	if multiplayer.is_server():
		rpc("remove_remote_player", player_id)

@rpc("authority", "call_remote", "reliable")
func remove_remote_player(player_id: int) -> void:
	_remove_remote_player(player_id)

func _remove_remote_player(player_id: int) -> void:
	var avatar: Node = remote_players.get(player_id)
	if is_instance_valid(avatar):
		avatar.queue_free()
	remote_players.erase(player_id)

func get_local_ipv4() -> String:
	for address in IP.get_local_addresses():
		if not address.contains(".") or address.begins_with("127."):
			continue
		if address.begins_with("192.168.") or address.begins_with("10.") or address.begins_with("172."):
			return address
	for address in IP.get_local_addresses():
		if address.contains(".") and not address.begins_with("127."):
			return address
	return "IP no disponible"

func show_network_overlay() -> void:
	var scene := get_tree().current_scene
	if scene == null or scene.has_node("LANStatusOverlay"):
		return
	var layer := CanvasLayer.new()
	layer.name = "LANStatusOverlay"
	layer.layer = 20
	scene.add_child(layer)

	var panel := PanelContainer.new()
	panel.name = "Panel"
	panel.set_anchors_preset(Control.PRESET_TOP_LEFT)
	panel.position = Vector2(12, 12)
	panel.custom_minimum_size = Vector2(260, 0)
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.035, 0.10, 0.14, 0.92)
	style.border_color = Color("#67E8D1")
	style.set_border_width_all(2)
	style.set_corner_radius_all(10)
	style.content_margin_left = 12
	style.content_margin_right = 12
	style.content_margin_top = 8
	style.content_margin_bottom = 8
	panel.add_theme_stylebox_override("panel", style)
	layer.add_child(panel)

	var label := Label.new()
	if multiplayer.is_server():
		label.text = "LAN • ANFITRIÓN\\nIP: %s\\nPuerto UDP: %d" % [get_local_ipv4(), PORT]
	else:
		label.text = "LAN • CONECTADO\\nServidor: %s\\nPuerto UDP: %d" % [connected_address, PORT]
	label.add_theme_color_override("font_color", Color("#D8FFF5"))
	label.add_theme_font_size_override("font_size", 15)
	panel.add_child(label)
