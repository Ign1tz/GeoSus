import type {FormEvent} from 'react'
import {Fragment, useEffect, useRef, useState} from 'react'

type Guess = { playerId: string; playerName: string; round: number; text: string }
type Player = { id: string; name: string }

type Props = {
  guesses: Guess[]
  players: Player[]
  playerId: string
  currentPlayerId: string | null
  guessing: boolean
  busy: boolean
  onGuess: (text: string) => Promise<boolean>
}

// Namensfarben wie in einem WhatsApp-Gruppenchat
const NAME_COLORS = ['#7fd4ff', '#ffb37f', '#d9a3ff', '#ffe07f', '#ff8fa3']

export default function GuessChat({ guesses, players, playerId, currentPlayerId, guessing, busy, onGuess }: Props) {
  const [text, setText] = useState('')
  const listRef = useRef<HTMLOListElement>(null)
  const myTurn = guessing && currentPlayerId === playerId
  const currentPlayer = players.find((player) => player.id === currentPlayerId)

  useEffect(() => {
    const list = listRef.current
    if (list) list.scrollTop = list.scrollHeight
  }, [guesses.length])

  function colorOf(id: string) {
    const index = players.findIndex((player) => player.id === id)
    return NAME_COLORS[Math.max(index, 0) % NAME_COLORS.length]
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (await onGuess(text)) setText('')
  }

  return (
    <aside className="chat" aria-label="Guesses">
      <header className="chat-header">
        <strong>Guesses</strong>
        <small>{players.map((player) => player.name).join(', ')}</small>
      </header>

      <ol className="chat-messages" ref={listRef}>
        {guesses.length === 0 && <li className="chat-system">No guesses yet.</li>}
        {guesses.map((entry, index) => {
          const own = entry.playerId === playerId
          const newRound = index === 0 || guesses[index - 1].round !== entry.round
          return (
            <Fragment key={entry.playerId + '-' + entry.round}>
              {newRound && <li className="chat-system">Round {entry.round}</li>}
              <li className={'chat-bubble' + (own ? ' own' : '')}>
                {!own && <span className="chat-name" style={{ color: colorOf(entry.playerId) }}>{entry.playerName}</span>}
                <span>{entry.text}</span>
              </li>
            </Fragment>
          )
        })}
      </ol>

      <form className="chat-composer" onSubmit={submit}>
        <input
          aria-label="Your guess"
          maxLength={50}
          value={text}
          disabled={!myTurn || busy}
          placeholder={
            !guessing ? 'Guessing is over'
              : myTurn ? 'Your turn — type a guess…'
              : `Waiting for ${currentPlayer?.name ?? '…'}`
          }
          onChange={(event) => setText(event.target.value)}
        />
        <button disabled={!myTurn || busy || !text.trim()}>Send</button>
      </form>
    </aside>
  )
}
