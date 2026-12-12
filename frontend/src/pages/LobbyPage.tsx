import type {GameMode, Lobby} from '../api'

const GAME_MODES: { id: GameMode; name: string; description: string }[] = [
  {
    id: 'HIDDEN_ROLES',
    name: 'Hidden roles',
    description: 'Nobody knows their role. One player sees a different place — find out who.',
  },
  {
    id: 'BLIND_IMPOSTER',
    name: 'Blind imposter',
    description: 'Everyone knows their role. The imposter sees no image and has to bluff along.',
  },
  {
    id: 'BLURRED',
    name: 'Blurry',
    description: 'Everyone knows their role and sees the same place. Only the imposter sees it blurred.',
  },
]

type Props = {
  lobby: Lobby
  playerId: string
  busy: boolean
  onStart: () => void
  onLeave: () => void
  onChangeMode: (gameMode: GameMode) => void
}

export default function LobbyPage({ lobby, playerId, busy, onStart, onLeave, onChangeMode }: Props) {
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
      {isHost ? (
        <fieldset className="vote-options mode-options" disabled={busy}>
          <legend>Game mode</legend>
          {GAME_MODES.map((mode) => (
            <label key={mode.id} className="vote-option">
              <span>
                <strong>{mode.name}</strong>
                <small>{mode.description}</small>
              </span>
              <input
                type="radio"
                name="game-mode"
                value={mode.id}
                checked={lobby.gameMode === mode.id}
                onChange={() => onChangeMode(mode.id)}
              />
            </label>
          ))}
        </fieldset>
      ) : (
        <div className="vote-options mode-options">
          <p className="mode-heading">Game mode <small>(chosen by the host)</small></p>
          {GAME_MODES.filter((mode) => mode.id === lobby.gameMode).map((mode) => (
            <div key={mode.id} className="mode-display">
              <strong>{mode.name}</strong>
              <small>{mode.description}</small>
            </div>
          ))}
        </div>
      )}
      <div className="actions">
        {isHost ? (
          <button disabled={busy || !canStart} onClick={onStart}>Start match</button>
        ) : <p>Waiting for the host to start.</p>}
        <button disabled={busy} onClick={onLeave}>Leave lobby</button>
      </div>
    </section>
  )
}
