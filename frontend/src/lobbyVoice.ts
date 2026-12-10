type Signal =
  | { type: 'ready'; peers: string[] }
  | { type: 'left'; from: string }
  | { type: 'description'; from: string; payload: RTCSessionDescriptionInit }
  | { type: 'candidate'; from: string; payload: RTCIceCandidateInit }

type Peer = {
  connection: RTCPeerConnection
  pendingCandidates: RTCIceCandidateInit[]
}

function iceConfiguration(): RTCConfiguration {
  const host = import.meta.env.VITE_TURN_HOST
  const username = import.meta.env.VITE_TURN_USERNAME
  const credential = import.meta.env.VITE_TURN_PASSWORD
  if (host && username && credential) {
    return {
      iceServers: [{
        urls: ['turn:' + host + ':3478?transport=udp', 'turn:' + host + ':3478?transport=tcp'],
        username,
        credential,
      }],
      iceTransportPolicy: 'relay',
    }
  }

  return { iceServers: [{ urls: 'stun:stun.l.google.com:19302' }] }
}

export function connectLobbyVoice(
  token: string,
  stream: MediaStream,
  callbacks: {
    ready: () => void
    audio: (peerId: string, stream: MediaStream | null) => void
    failed: (message: string) => void
  },
) {
  const url = new URL('/api/voice', window.location.href)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  const socket = new WebSocket(url)
  const peers = new Map<string, Peer>()
  let closed = false
  let signals = Promise.resolve()
  const configuration = iceConfiguration()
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

    const connection = new RTCPeerConnection(configuration)
    const peer = { connection, pendingCandidates: [] }
    peers.set(id, peer)
    for (const track of stream.getAudioTracks()) connection.addTrack(track, stream)

    connection.onicecandidate = ({ candidate }) => {
      if (candidate) send('candidate', id, candidate.toJSON())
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
      window.clearTimeout(startupTimeout)
      callbacks.ready()
      await Promise.all(signal.peers.map((id) => sendDescription(id, peerFor(id).connection)))
      return
    }
    if (signal.type === 'left') {
      peers.get(signal.from)?.connection.close()
      peers.delete(signal.from)
      callbacks.audio(signal.from, null)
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
