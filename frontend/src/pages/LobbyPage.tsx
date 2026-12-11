import type { Lobby } from '../api'

type Props = {
  lobby: Lobby
  playerId: string
  busy: boolean
  onStart: () => void
  onLeave: () => void
}

export default function LobbyPage({ lobby, playerId, busy, onStart, onLeave }: Props) {
  const isHost = lobby.hostId === playerId
  const canStart = lobby.players.length >= lobby.minPlayers

  return (
    <section aria-labelledby="lobby-heading">
      <h2 id="lobby-heading">Lobby code <strong className="code">{lobby.code}</strong></h2>
      <p>Share this code with your friends. {lobby.players.length} of {lobby.maxPlayers} players joined.</p>
      {!canStart && <p>At least {lobby.minPlayers} players are needed to start.</p>}
      <ul>
        {lobby.players.map((player) => (
          <li key={player.id}>{player.name}{player.id === lobby.hostId && ' (host)'}</li>
        ))}
      </ul>
      <div className="actions">
        {isHost ? (
          <button disabled={busy || !canStart} onClick={onStart}>Start match</button>
        ) : <p>Waiting for the host to start.</p>}
        <button disabled={busy} onClick={onLeave}>Leave lobby</button>
      </div>
    </section>
  )
}
