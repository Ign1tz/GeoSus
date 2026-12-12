import {useEffect, useState} from 'react'
import type {Lobby, Match, Session} from './api'
import {request} from './api'
import VoiceChat from './components/VoiceChat'
import GamePage from './pages/GamePage'
import LobbyPage from './pages/LobbyPage'
import LoginPage from './pages/LoginPage'
import StartPage from './pages/StartPage'
import './App.css'

export default function App() {
  const [session, setSession] = useState<Session | null>(() => {
    const stored = sessionStorage.getItem('geosus-session')
    return stored ? JSON.parse(stored) : null
  })
  const [lobby, setLobby] = useState<Lobby | null>(null)
  const [match, setMatch] = useState<Match | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [refreshError, setRefreshError] = useState('')
  const matchId = lobby?.matchId

  useEffect(() => {
    if (!session || busy) return
    const token = session.token
    let cancelled = false
    let timer: ReturnType<typeof setTimeout>

    async function refresh() {
      try {
        if (matchId) {
          const updated = await request<Match>('/matches/' + matchId, 'GET', token)
          if (!cancelled) setMatch(updated)
        } else {
          const updated = await request<Lobby>('/lobbies/current', 'GET', token)
          if (!cancelled) setLobby(updated)
        }
        if (!cancelled) setRefreshError('')
      } catch (failure) {
        if (!cancelled) setRefreshError((failure as Error).message)
      } finally {
        if (!cancelled) timer = setTimeout(refresh, 1500)
      }
    }

    void refresh()
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
  }, [session, matchId, busy])

  async function act(action: () => Promise<void>) {
    setBusy(true)
    setError('')
    try {
      await action()
      return true
    } catch (failure) {
      setError((failure as Error).message)
      return false
    } finally {
      setBusy(false)
    }
  }

  function authenticate(operation: 'login' | 'register', name: string, password: string) {
    void act(async () => {
      const account = await request<Session>('/auth/' + operation, 'POST', undefined, { name, password })
      sessionStorage.setItem('geosus-session', JSON.stringify(account))
      setSession(account)
    })
  }

  function changeLobby(path: string, method = 'POST') {
    void act(async () => {
      setLobby(await request<Lobby>(path, method, session?.token))
    })
  }

  async function signOut() {
    // beim Logout auch die Lobby verlassen (Fehler ignorieren, Logout soll immer klappen)
    if (session) {
      await request<Lobby>('/lobbies/current', 'DELETE', session.token).catch(() => null)
    }
    sessionStorage.removeItem('geosus-session')
    setSession(null)
    setLobby(null)
    setMatch(null)
    setError('')
    setRefreshError('')
  }

  function renderPage() {
    if (!session) return <LoginPage busy={busy} onAuthenticate={authenticate} />

    if (matchId) {
      return (
        <GamePage
          key={matchId}
          match={match}
          playerId={session.id}
          busy={busy}
          onGuess={(text) => act(async () => {
            setMatch(await request<Match>('/matches/' + matchId + '/guesses', 'POST', session.token, { text }))
          })}
          onVote={(targetPlayerId) => act(async () => {
            setMatch(await request<Match>('/matches/' + matchId + '/votes', 'POST', session.token, { targetPlayerId },))
          })}
          onBackToLobby={() => void act(async () => {
            const updated = await request<Lobby>('/lobbies/current', 'GET', session.token)
            setMatch(null)
            setLobby(updated)
          })}
          onBackToMenu={() => void act(async () => {
            const updated = await request<Lobby>('/lobbies/current', 'DELETE', session.token)
            setMatch(null)
            setLobby(updated)
          })}
          onImposterGuess={(location) => act(async () => {
            setMatch(await request<Match>('/matches/' + matchId + '/imposter-guess', 'POST', session.token, { location }))
          })}
        />
      )
    }

    if (lobby?.code) {
      return (
        <LobbyPage
          lobby={lobby}
          playerId={session.id}
          busy={busy}
          onStart={() => changeLobby('/lobbies/current/start')}
          onLeave={() => changeLobby('/lobbies/current', 'DELETE')}
          onChangeMode={(gameMode) => void act(async () => {
            setLobby(await request<Lobby>('/lobbies/current/mode', 'PUT', session.token, { gameMode }))
          })}
        />
      )
    }

    return (
      <StartPage
        busy={busy}
        onCreateLobby={() => changeLobby('/lobbies')}
        onJoinLobby={(code) => changeLobby('/lobbies/' + encodeURIComponent(code) + '/join')}
      />
    )
  }

  return (
    <main>
      <header>
        <h1>GeoSus</h1>
        {session && <button type="button" disabled={busy} onClick={() => void signOut()}>Sign out</button>}
      </header>
      {(error || refreshError) && <p role="alert">{error || refreshError}</p>}
      {session && (lobby?.code || matchId) && (
        <VoiceChat key={lobby?.voiceRoomId ?? session.id} token={session.token} playerName={session.name} />
      )}
      {renderPage()}
    </main>
  )
}
