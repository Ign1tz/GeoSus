export type VoicePeer = { id: string; name: string }

type Signal =
  | { type: 'ready'; peers: VoicePeer[]; ice: RTCConfiguration }
  | { type: 'joined'; peer: VoicePeer }
  | { type: 'left'; from: string }
  | { type: 'description'; from: string; payload: RTCSessionDescriptionInit }
  | { type: 'candidate'; from: string; payload: RTCIceCandidateInit }

type Peer = {
  connection: RTCPeerConnection
  pendingCandidates: RTCIceCandidateInit[]
}

export function connectLobbyVoice(
  token: string,
  stream: MediaStream,
  callbacks: {
    ready: (peers: VoicePeer[]) => void
    joined: (peer: VoicePeer) => void
    left: (peerId: string) => void
    audio: (peerId: string, stream: MediaStream) => void
    failed: (message: string) => void
  },
) {
  const url = new URL('/api/voice', window.location.href)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  const socket = new WebSocket(url)
  const peers = new Map<string, Peer>()
  let closed = false
  let signals = Promise.resolve()
  let configuration: RTCConfiguration | undefined
  const startupTimeout = window.setTimeout(() => fail('Voice chat did not connect. Try joining again.'), 10_000)

  function close() {
    if (closed) return
    closed = true
    window.clearTimeout(startupTimeout)
    for (const { connection } of peers.values()) connection.close()
    peers.clear()
    socket.close()
  }

  function fail(message: string) {
    if (closed) return
    close()
    callbacks.failed(message)
  }

  function send(type: 'description' | 'candidate', to: string, payload: object) {
    if (socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({ type, to, payload }))
    }
  }

  function peerFor(id: string): Peer {
    const existing = peers.get(id)
    if (existing) return existing

    if (!configuration) throw new Error('Voice chat configuration was not received.')
    const connection = new RTCPeerConnection(configuration)
    const peer = { connection, pendingCandidates: [] }
    peers.set(id, peer)
    for (const track of stream.getAudioTracks()) connection.addTrack(track, stream)

    let hasRelayCandidate = false
    connection.onicecandidate = ({ candidate }) => {
      if (candidate) {
        if (candidate.type === 'relay') hasRelayCandidate = true
        send('candidate', id, candidate.toJSON())
      } else if (configuration?.iceTransportPolicy === 'relay' && !hasRelayCandidate) {
        fail('Could not get a relay address from the TURN server.')
      }
    }
    connection.ontrack = ({ streams }) => {
      if (!closed && streams[0]) callbacks.audio(id, streams[0])
    }
    connection.onconnectionstatechange = () => {
      if (connection.connectionState === 'failed') {
        fail('Could not establish an audio connection. Try joining voice chat again.')
      }
    }
    return peer
  }

  async function sendDescription(id: string, connection: RTCPeerConnection) {
    await connection.setLocalDescription()
    if (connection.localDescription) {
      send('description', id, connection.localDescription.toJSON())
    }
  }

  async function apply(signal: Signal) {
    if (closed) return

    if (signal.type === 'ready') {
      configuration = signal.ice
      window.clearTimeout(startupTimeout)
      callbacks.ready(signal.peers)
      await Promise.all(signal.peers.map(({ id }) => sendDescription(id, peerFor(id).connection)))
      return
    }
    if (signal.type === 'joined') {
      callbacks.joined(signal.peer)
      return
    }
    if (signal.type === 'left') {
      peers.get(signal.from)?.connection.close()
      peers.delete(signal.from)
      callbacks.left(signal.from)
      return
    }

    const { connection, pendingCandidates } = peerFor(signal.from)
    if (signal.type === 'candidate') {
      if (connection.remoteDescription) {
        await connection.addIceCandidate(signal.payload)
      } else {
        pendingCandidates.push(signal.payload)
      }
      return
    }

    await connection.setRemoteDescription(signal.payload)
    for (const candidate of pendingCandidates.splice(0)) await connection.addIceCandidate(candidate)
    if (signal.payload.type === 'offer') await sendDescription(signal.from, connection)
  }

  socket.onopen = () => socket.send(JSON.stringify({ type: 'join', token }))
  socket.onmessage = ({ data }) => {
    signals = signals.then(() => apply(JSON.parse(data))).catch(() => {
      fail('Could not set up voice chat. Try joining again.')
    })
  }
  socket.onerror = () => fail('Could not connect to voice chat.')
  socket.onclose = ({ reason }) => fail(reason || 'Voice chat disconnected.')

  return close
}
