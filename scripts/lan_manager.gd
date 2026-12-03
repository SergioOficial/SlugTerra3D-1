extends Node

const PORT: int = 24567
const MAX_CLIENTS: int = 8

signal connection_succeeded
signal connection_failed

var peer: ENetMultiplayerPeer
var remote_players: Dictionary = {}

func host_game() -> Error:
	leave_game()
	peer = ENetMultiplayerPeer.new()
	var error: Error = peer.create_server(PORT, MAX_CLIENTS)
	if error != OK:
		peer = null
		return error
	multiplayer.multiplayer_peer = peer
	if not multiplayer.peer_disconnected.is_connected(_on_peer_disconnected):
		multiplayer.peer_disconnected.connect(_on_peer_disconnected)
	print("[LAN] Sala creada. Puerto UDP: ", PORT)
	for address in IP.get_local_addresses():
		if address.contains(".") and not address.begins_with("127.") and not address.begins_with("169.254."):
			print("[LAN] IP para compartir: ", address)
	return OK

func join_game(address: String) -> Error:
	leave_game()
	var clean_address := address.strip_edges()
	if clean_address.is_empty():
		return ERR_INVALID_PARAMETER
	peer = ENetMultiplayerPeer.new()
	var error: Error = peer.create_client(clean_address, PORT)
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
	print("[LAN] Conectando con ", clean_address, ":", PORT)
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
	print("[LAN] Conexión fallida o servidor desconectado.")
	connection_failed.emit()

func publish_player_state(position: Vector3, yaw: float, pitch: float) -> void:
	if multiplayer.multiplayer_peer == null:
		return
	var own_id := multiplayer.get_unique_id()
	if multiplayer.is_server():
		# El anfitrión envía su estado a todos los clientes.
		rpc("receive_player_state", own_id, position, yaw, pitch)
	else:
		# El cliente envía su estado al anfitrión; el anfitrión lo retransmite.
		rpc_id(1, "receive_player_state", own_id, position, yaw, pitch)

@rpc("any_peer", "call_remote", "unreliable")
func receive_player_state(player_id: int, position: Vector3, yaw: float, pitch: float) -> void:
	if multiplayer.multiplayer_peer == null:
		return
	var sender_id := multiplayer.get_remote_sender_id()
	if multiplayer.is_server():
		# Solo se acepta que un cliente anuncie su propio ID.
		if sender_id != 0 and sender_id != player_id:
			return
		if sender_id != 0:
			_relay_player_state(sender_id, player_id, position, yaw, pitch)
	else:
		# Los clientes solo aceptan estados enviados por el servidor.
		if sender_id != 1:
			return
	if player_id == multiplayer.get_unique_id():
		return
	var avatar: Node3D = remote_players.get(player_id)
	if not is_instance_valid(avatar):
		avatar = _create_remote_player(player_id)
		remote_players[player_id] = avatar
	avatar.position = position
	avatar.rotation.y = yaw
	avatar.set_meta("look_pitch", pitch)

func _relay_player_state(sender_id: int, player_id: int, position: Vector3, yaw: float, pitch: float) -> void:
	for peer_id in multiplayer.get_peers():
		if peer_id != sender_id:
			rpc_id(peer_id, "receive_player_state", player_id, position, yaw, pitch)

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
	rpc("remove_remote_player", player_id)

@rpc("authority", "call_remote", "reliable")
func remove_remote_player(player_id: int) -> void:
	_remove_remote_player(player_id)

func _remove_remote_player(player_id: int) -> void:
	var avatar: Node = remote_players.get(player_id)
	if is_instance_valid(avatar):
		avatar.queue_free()
	remote_players.erase(player_id)
