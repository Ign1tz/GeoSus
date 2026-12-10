import { useEffect, useRef, useState } from 'react'
import { connectLobbyVoice } from '../lobbyVoice'

type MicStatus = 'idle' | 'requesting' | 'connecting' | 'active' | 'muted'
type VoiceSession = { stream?: MediaStream; close?: () => void }

function stopVoice(session: VoiceSession | null) {
  session?.close?.()
  session?.stream?.getTracks().forEach((track) => track.stop())
}

function PeerAudio({ stream }: { stream: MediaStream }) {
  const audio = useRef<HTMLAudioElement>(null)
  useEffect(() => {
    const element = audio.current
    if (!element) return
    element.srcObject = stream
    return () => { element.srcObject = null }
  }, [stream])

  return <audio ref={audio} autoPlay controls aria-label="Player audio" />
}

export default function VoiceChat({ token }: { token: string }) {
  const voice = useRef<VoiceSession | null>(null)
  const [status, setStatus] = useState<MicStatus>('idle')
  const [error, setError] = useState('')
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
        ready: () => setStatus('active'),
        audio: (peerId, incoming) => {
          setAudioStreams((current) => {
            const updated = { ...current }
            if (incoming) updated[peerId] = incoming
            else delete updated[peerId]
            return updated
          })
        },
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
        {connected && (
          <button type="button" onClick={toggleMute}>
            {status === 'muted' ? 'Unmute microphone' : 'Mute microphone'}
          </button>
        )}
        {status !== 'idle' && <button type="button" onClick={leave}>Leave voice chat</button>}
      </div>
      {error && <p role="alert">{error}</p>}
      {Object.entries(audioStreams).map(([id, stream]) => <PeerAudio key={id} stream={stream} />)}
    </section>
  )
}
