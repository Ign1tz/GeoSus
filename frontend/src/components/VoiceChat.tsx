import { useEffect, useRef, useState } from 'react'
import { connectLobbyVoice } from '../lobbyVoice'
import type { VoicePeer } from '../lobbyVoice'

type MicStatus = 'idle' | 'requesting' | 'connecting' | 'active' | 'muted'
type VoiceSession = { stream?: MediaStream; close?: () => void }

function stopVoice(session: VoiceSession | null) {
  session?.close?.()
  session?.stream?.getTracks().forEach((track) => track.stop())
}

function PeerAudio({ name, stream }: { name: string; stream?: MediaStream }) {
  const audio = useRef<HTMLAudioElement>(null)
  const [muted, setMuted] = useState(false)
  const [volume, setVolume] = useState(100)

  useEffect(() => {
    const element = audio.current
    if (!element) return
    element.srcObject = stream ?? null
    return () => { element.srcObject = null }
  }, [stream])

  useEffect(() => {
    if (audio.current) audio.current.volume = volume / 100
  }, [volume])

  return (
    <li className="voice-player">
      <span>{name}</span>
      <button type="button" className="voice-mute" aria-label={'Mute ' + name} aria-pressed={muted}
        title={muted ? 'Unmute ' + name : 'Mute ' + name} onClick={() => setMuted(!muted)}>
        <span aria-hidden="true">{muted ? '🔇' : '🔊'}</span>
      </button>
      <input type="range" min={0} max={100} value={volume} aria-label={'Volume for ' + name}
        onChange={(event) => setVolume(event.currentTarget.valueAsNumber)} />
      <audio ref={audio} autoPlay muted={muted} hidden />
    </li>
  )
}

export default function VoiceChat({ token, playerName }: { token: string; playerName: string }) {
  const voice = useRef<VoiceSession | null>(null)
  const [status, setStatus] = useState<MicStatus>('idle')
  const [error, setError] = useState('')
  const [peers, setPeers] = useState<VoicePeer[]>([])
  const [audioStreams, setAudioStreams] = useState<Record<string, MediaStream>>({})
  const connected = status === 'active' || status === 'muted'

  useEffect(() => () => {
    const session = voice.current
    voice.current = null
    stopVoice(session)
  }, [])

  function leave() {
    const session = voice.current
    voice.current = null
    stopVoice(session)
    setPeers([])
    setAudioStreams({})
    setStatus('idle')
  }

  async function join() {
    if (voice.current) return
    setError('')
    if (!navigator.mediaDevices?.getUserMedia) {
      setError('Open GeoSus on localhost or HTTPS to use the microphone.')
      return
    }

    const session: VoiceSession = {}
    voice.current = session
    setStatus('requesting')
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
      if (voice.current !== session) {
        stream.getTracks().forEach((track) => track.stop())
        return
      }

      session.stream = stream
      setStatus('connecting')
      session.close = connectLobbyVoice(token, stream, {
        ready: (members) => {
          setPeers(members)
          setStatus('active')
        },
        joined: (peer) => setPeers((members) => [...members, peer]),
        left: (peerId) => {
          setPeers((members) => members.filter((peer) => peer.id !== peerId))
          setAudioStreams((current) => {
            const updated = { ...current }
            delete updated[peerId]
            return updated
          })
        },
        audio: (peerId, incoming) => setAudioStreams((current) => ({ ...current, [peerId]: incoming })),
        failed: (message) => {
          leave()
          setError(message)
        },
      })
    } catch (failure) {
      if (voice.current !== session) return
      leave()
      setError(failure instanceof DOMException && failure.name === 'NotAllowedError'
        ? 'Allow microphone access in your browser and try again.'
        : 'Could not start voice chat. Check your microphone and try again.')
    }
  }

  function toggleMute() {
    const enable = status === 'muted'
    voice.current?.stream?.getAudioTracks().forEach((track) => { track.enabled = enable })
    setStatus(enable ? 'active' : 'muted')
  }

  return (
    <section className="voice-panel" aria-label="Voice chat">
      <h2>Voice chat</h2>
      <div className="actions">
        {status === 'idle' && <button type="button" onClick={join}>Join voice chat</button>}
        {status === 'requesting' && <span role="status">Opening microphone…</span>}
        {status === 'connecting' && <span role="status">Connecting voice chat…</span>}
        {status !== 'idle' && <button type="button" onClick={leave}>Leave voice chat</button>}
      </div>
      {error && <p role="alert">{error}</p>}
      {connected && (
        <ul className="voice-roster" aria-label="Players in voice chat">
          <li className="voice-player">
            <span>{playerName} (you)</span>
            <button type="button" className="voice-mute" onClick={toggleMute}
              aria-label={status === 'muted' ? 'Unmute microphone' : 'Mute microphone'}>
              <span aria-hidden="true">{status === 'muted' ? '🔇' : '🎙'}</span>
            </button>
          </li>
          {peers.map(({ id, name }) => <PeerAudio key={id} name={name} stream={audioStreams[id]} />)}
        </ul>
      )}
    </section>
  )
}
