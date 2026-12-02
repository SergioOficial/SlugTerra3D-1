extends Node
class_name AudioEffects

static func _make_tone(start_frequency: float, end_frequency: float, duration: float, volume: float, wave: String = "sine") -> AudioStreamWAV:
	var sample_rate := 22050
	var count := int(sample_rate * duration)
	var bytes := PackedByteArray()
	bytes.resize(count * 2)
	var phase := 0.0
	for i in range(count):
		var t := float(i) / float(count)
		var frequency := lerpf(start_frequency, end_frequency, t)
		phase += TAU * frequency / float(sample_rate)
		var envelope := pow(1.0 - t, 1.35) * minf(1.0, t * 18.0)
		var sample := sin(phase)
		if wave == "square":
			sample = 1.0 if sin(phase) >= 0.0 else -1.0
		elif wave == "soft":
			sample = sin(phase) * 0.72 + sin(phase * 2.0) * 0.20 + sin(phase * 3.0) * 0.08
		bytes.encode_s16(i * 2, int(clampf(sample * envelope * volume, -1.0, 1.0) * 32767.0))
	var stream := AudioStreamWAV.new()
	stream.format = AudioStreamWAV.FORMAT_16_BITS
	stream.mix_rate = sample_rate
	stream.stereo = false
	stream.data = bytes
	return stream

static func _play(parent: Node, stream: AudioStreamWAV) -> void:
	if parent == null or not is_instance_valid(parent):
		return
	var player := AudioStreamPlayer.new()
	player.stream = stream
	player.volume_db = -5.0
	parent.add_child(player)
	player.finished.connect(player.queue_free)
	player.play()

static func play_transformation(parent: Node) -> void:
	_play(parent, _make_tone(260.0, 1180.0, 0.48, 0.42, "soft"))

static func play_shot(parent: Node) -> void:
	_play(parent, _make_tone(920.0, 180.0, 0.19, 0.32, "square"))
