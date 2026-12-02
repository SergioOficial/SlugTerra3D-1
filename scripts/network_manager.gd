extends Node

signal connection_established
signal connection_failed_signal
signal peer_joined(peer_id: int)
signal peer_left(peer_id: int)
signal remote_player_moved(peer_id: int, world_position: Vector3, yaw: float)

const PORT := 24567
const MAX_CLIENTS := 8

var last_error := ""

func _ready() -> void:
	multiplayer.peer_connected.connect(_on_peer_connected)
	multiplayer.peer_disconnected.connect(_on_peer_disconnected)
	multiplayer.connected_to_server.connect(_on_connected_to_server)
	multiplayer.connection_failed.connect(_on_connection_failed)
	multiplayer.server_disconnected.connect(_on_server_disconnected)

func host_game() -> Error:
	var peer := ENetMultiplayerPeer.new()
	var error := peer.create_server(PORT, MAX_CLIENTS)
	if error != OK:
		last_error = "No se pudo crear la sala LAN (error %s)." % error
		return error
	multiplayer.multiplayer_peer = peer
	last_error = ""
	return OK

func join_game(address: String) -> Error:
	var clean_address := address.strip_edges()
	if clean_address.is_empty():
		last_error = "Escribe la IP del anfitrión."
		return ERR_INVALID_PARAMETER
	var peer := ENetMultiplayerPeer.new()
	var error := peer.create_client(clean_address, PORT)
	if error != OK:
		last_error = "No se pudo iniciar la conexión (error %s)." % error
		return error
	multiplayer.multiplayer_peer = peer
	last_error = ""
	return OK

func leave_game() -> void:
	multiplayer.multiplayer_peer = null

func is_lan_active() -> bool:
	return multiplayer.multiplayer_peer != null

func _on_peer_connected(peer_id: int) -> void:
	peer_joined.emit(peer_id)

func _on_peer_disconnected(peer_id: int) -> void:
	peer_left.emit(peer_id)

func _on_connected_to_server() -> void:
	last_error = ""
	connection_established.emit()
	request_peer_list.rpc_id(1)

func _on_connection_failed() -> void:
	last_error = "No se pudo conectar. Comprueba que ambos móviles estén en la misma Wi-Fi y que la IP sea correcta."
	connection_failed_signal.emit()
	multiplayer.multiplayer_peer = null

func _on_server_disconnected() -> void:
	last_error = "El anfitrión cerró la partida."
	connection_failed_signal.emit()
	multiplayer.multiplayer_peer = null

@rpc("any_peer", "call_remote", "reliable")
func request_peer_list() -> void:
	if not multiplayer.is_server():
		return
	var sender := multiplayer.get_remote_sender_id()
	var ids: Array[int] = [1]
	for peer_id in multiplayer.get_peers():
		ids.append(peer_id)
	send_peer_list.rpc_id(sender, ids)

@rpc("authority", "call_remote", "reliable")
func send_peer_list(peer_ids: Array) -> void:
	for peer_id in peer_ids:
		if int(peer_id) != multiplayer.get_unique_id():
			peer_joined.emit(int(peer_id))

func send_player_state(world_position: Vector3, yaw: float) -> void:
	if not is_lan_active():
		return
	if multiplayer.is_server():
		_apply_remote_state(1, world_position, yaw)
		relay_player_state.rpc(1, world_position, yaw)
	else:
		submit_player_state.rpc_id(1, world_position, yaw)

@rpc("any_peer", "call_remote", "unreliable")
func submit_player_state(world_position: Vector3, yaw: float) -> void:
	if not multiplayer.is_server():
		return
	var sender := multiplayer.get_remote_sender_id()
	_apply_remote_state(sender, world_position, yaw)
	relay_player_state.rpc(sender, world_position, yaw)

@rpc("authority", "call_remote", "unreliable")
func relay_player_state(peer_id: int, world_position: Vector3, yaw: float) -> void:
	_apply_remote_state(peer_id, world_position, yaw)

func _apply_remote_state(peer_id: int, world_position: Vector3, yaw: float) -> void:
	remote_player_moved.emit(peer_id, world_position, yaw)


func get_local_ipv4() -> String:
	for address in IP.get_local_addresses():
		if address.count(".") == 3 and not address.begins_with("127."):
			return address
	return "No disponible";
