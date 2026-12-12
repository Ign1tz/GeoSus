import {useEffect, useState} from 'react'
import {type Match, request} from '../api'
import GuessChat from '../components/GuessChat'
import LocationPicker from '../components/LocationPicker'
import ZoomableImage from '../components/ZoomableImage'

type Props = {
  match: Match | null
  playerId: string
  busy: boolean
  onGuess: (guess: string) => Promise<boolean>
  onVote: (targetPlayerId: string) => Promise<boolean>
  onImposterGuess: (location: string) => Promise<boolean>
  onBackToLobby: () => void
  onBackToMenu: () => void
}

export default function GamePage({ match, playerId, busy, onGuess, onVote, onImposterGuess, onBackToLobby, onBackToMenu }: Props) {
  const [locations, setLocations] = useState<string[] | null>(null)
  const [selectedPlayerId, setSelectedPlayerId] = useState<string | null>(null) // for voting
  const isImposterGuess = match?.state.status === 'IMPOSTER_GUESS'

  useEffect(() => {
    if (!isImposterGuess || locations !== null) return
    request<string[]>('/locations').then(setLocations).catch(() => setLocations([]))
  }, [isImposterGuess, locations])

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

  const IMPOSTER_BLUR_PX = 14
  const blur = state.gameMode === 'BLURRED' && me.role === 'IMPOSTER' && state.status !== 'FINISHED'
      ? IMPOSTER_BLUR_PX
      : 0

  const caught = result !== null && result.eliminatedPlayerId === result.imposterPlayerId
  const resultReason = !result ? ''
      : caught && result.imposterGuessedLocation ? 'The imposter was caught — but guessed the location!'
      : caught ? 'The imposter was caught and could not guess the location.'
      : eliminatedPlayer ? `${eliminatedPlayer.name} was innocent — the imposter escaped.`
      : 'The vote was a tie — the imposter escaped.'

  const backButtons = (
      <div className="actions">
        <button type="button" disabled={busy} onClick={onBackToLobby}>Back to lobby</button>
        <button type="button" className="secondary" disabled={busy} onClick={onBackToMenu}>Back to menu</button>
      </div>
  )

  return (
    <section aria-labelledby="game-heading">
      <h2 id="game-heading">
        {state.status === 'FINISHED' ? 'Game over' : `Round ${state.currentRound} of ${state.maxRounds}`}
      </h2>
      <div className={'role-banner role-' + (me.role ?? 'secret').toLowerCase()}>
        <span className="role-label">Your role</span>
        <strong className="role-name">
          {me.role === null ? 'Secret' : me.role === 'IMPOSTER' ? 'Imposter' : 'Crewmate'}
        </strong>
        <p>
          {me.role === null
            ? 'One of you sees a different place than everyone else. Find out who — it might be you.'
            : me.role === 'IMPOSTER'
              ? me.imageUrl === null
                ? "You see no image. Listen to the others' guesses and blend in."
                : state.gameMode === 'BLURRED'
                  ? 'You see the same place as everyone else — but blurred. Blend in.'
                  : 'Your image shows a different place. Blend in.'
              : 'Find the imposter.'}
        </p>
      </div>
      <div className="game-layout">
      <div className="game-main">
      {me.imageUrl === null ? (
        <div className="no-image" aria-label="No image for you">?</div>
      ) : /^(https?:\/\/|\/)/.test(me.imageUrl) && <ZoomableImage src={me.imageUrl} alt="Location clue" blur={blur} />}
      {state.status === 'GUESSING' ? (
        <p role="status" className="turn-status">
          {state.currentPlayerId === playerId ? 'Your turn — send your guess in the chat.' : `Waiting for ${currentPlayer?.name}…`}
        </p>
      ) : state.status === 'VOTING' ? (
          <fieldset className="vote-options" disabled={busy || me.hasVoted}>
            <legend>Who is the imposter?</legend>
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
      ) : state.status === 'IMPOSTER_GUESS' ? (
          me.role === 'IMPOSTER' ? (
              <LocationPicker locations={locations} busy={busy} onSubmit={(location) => void onImposterGuess(location)} />
          ) : <p role="status" className="waiting">The imposter is guessing your location…</p>
      ) : result ? (
          <section aria-labelledby="vote-result-heading" className={'result result-' + result.winner.toLowerCase()}>
            <div className="result-banner">
              <div>
                <h3 id="vote-result-heading">{result.winner === 'CREWMATE' ? 'Crew wins!' : 'Imposter wins!'}</h3>
                <p>{resultReason}</p>
              </div>
              {me.role && (
                <span className={'result-you ' + (me.role === result.winner ? 'won' : 'lost')}>
                  {me.role === result.winner ? 'You won' : 'You lost'}
                </span>
              )}
            </div>

            <dl className="result-facts">
              <div>
                <dt>The location</dt>
                <dd className="result-location">{result.crewmateLocation}</dd>
              </div>
              <div>
                <dt>Imposter's guess</dt>
                <dd>
                  {result.imposterLocationGuess ?? '—'}{' '}
                  <span className={'badge ' + (result.imposterGuessedLocation ? 'good' : 'bad')}>
                    {result.imposterGuessedLocation ? 'correct' : 'wrong'}
                  </span>
                </dd>
              </div>
              <div>
                <dt>Imposter</dt>
                <dd>{imposter?.name ?? '—'}{imposter?.id === playerId && <span className="badge">you</span>}</dd>
              </div>
              <div>
                <dt>Voted out</dt>
                <dd>
                  {eliminatedPlayer ? eliminatedPlayer.name : 'Nobody (tie)'}{' '}
                  {eliminatedPlayer && (
                    <span className={'badge ' + (caught ? 'good' : 'bad')}>{caught ? 'imposter' : 'innocent'}</span>
                  )}
                </dd>
              </div>
            </dl>

            {backButtons}
          </section>
      ) : (
          <>
            <p>Match finished.</p>
            {backButtons}
          </>
      )}
      </div>
      <GuessChat
          guesses={state.guesses}
          players={state.players}
          playerId={playerId}
          currentPlayerId={state.currentPlayerId}
          guessing={state.status === 'GUESSING'}
          busy={busy}
          onGuess={onGuess}
      />
      </div>
    </section>
  )
}
