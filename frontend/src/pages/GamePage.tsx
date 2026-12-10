import { useState } from 'react'
import type { FormEvent } from 'react'
import type { Match } from '../api'

type Props = {
  match: Match | null
  playerId: string
  busy: boolean
  onGuess: (guess: string) => Promise<boolean>
}

export default function GamePage({ match, playerId, busy, onGuess }: Props) {
  const [guess, setGuess] = useState('')

  if (!match) return <p role="status">Loading match…</p>

  const { state, me } = match
  const currentPlayer = state.players.find((player) => player.id === state.currentPlayerId)

  async function submitGuess(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (await onGuess(guess)) setGuess('')
  }

  return (
    <section aria-labelledby="game-heading">
      <h2 id="game-heading">Round {state.currentRound} of {state.maxRounds}</h2>
      <p>Your role is {me.role.toLowerCase()}.</p>
      {/^(https?:\/\/|\/)/.test(me.imageUrl) && <img src={me.imageUrl} alt="Location clue" />}
      {state.status === 'GUESSING' ? (
        state.currentPlayerId === playerId ? (
          <form onSubmit={submitGuess}>
            <label>Your guess <input required maxLength={50} value={guess} onChange={(event) => setGuess(event.target.value)} /></label>
            <button disabled={busy || !guess.trim()}>Submit guess</button>
          </form>
        ) : <p>Waiting for {currentPlayer?.name}.</p>
      ) : <p>{state.status === 'VOTING' ? 'Guessing is complete. Voting phase.' : 'Match finished.'}</p>}
      {state.guesses.length > 0 && (
        <ul>
          {state.guesses.map((entry) => (
            <li key={entry.playerId + '-' + entry.round}>{entry.playerName} ({entry.round}) — {entry.text}</li>
          ))}
        </ul>
      )}
    </section>
  )
}
