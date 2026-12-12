import { useState } from 'react'
import type { FormEvent } from 'react'
import type { Match } from '../api'

type Props = {
  match: Match | null
  playerId: string
  busy: boolean
  onGuess: (guess: string) => Promise<boolean>
  onVote: (targetPlayerId: string) => Promise<boolean>
}

export default function GamePage({ match, playerId, busy, onGuess, onVote }: Props) {
  const [guess, setGuess] = useState('')
  const [selectedPlayerId, setSelectedPlayerId] = useState<string | null>(null) // for voting

  if (!match) return <p role="status">Loading match…</p>

  const { state, me } = match
  const result = state.voteResult
  const eliminatedPlayer = state.players.find(
      (player) => player.id === result?.eliminatedPlayerId,
  )
  const imposter = state.players.find(
      (player) => player.id === result?.imposterPlayerId,
  )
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
      ) : state.status === 'VOTING' ? (
          <fieldset className="vote-options" disabled={busy || me.hasVoted}>
            <legend>Who is the impostor?</legend>
            <p role="status">
              {me.hasVoted && 'Vote submitted. '}
              {state.votesCast} of {state.players.length} players have voted.
            </p>
            {state.players.filter((player) => player.id !== playerId).map((player) => (
                <label key={player.id} className="vote-option">
                  <span>{player.name}</span>
                  <input
                      type="radio"
                      name="vote"
                      value={player.id}
                      checked={(me.votedForPlayerId ?? selectedPlayerId) === player.id}
                      onChange={() => setSelectedPlayerId(player.id)}
                  />
                </label>
            ))}
            <button
                type="button"
                disabled={busy || selectedPlayerId === null}
                onClick={() => {
                  if (selectedPlayerId !== null) {
                    void onVote(selectedPlayerId)
                  }
                }}
            >
              Submit vote
            </button>
          </fieldset>
      ) : result ? (
          <section aria-labelledby="vote-result-heading">
            <h3 id="vote-result-heading">
              {result.winner === 'CREWMATE' ? 'Crew wins!' : 'Imposter wins!'}
            </h3>

            <p>
              {eliminatedPlayer
                  ? `${eliminatedPlayer.name} was voted out.`
                  : 'Tie. Nobody was voted out.'}
            </p>

            {imposter && <p>{imposter.name} was the imposter.</p>}
          </section>
      ) : <p>Match finished.</p>}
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
