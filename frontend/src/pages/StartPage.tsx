import { useState } from 'react'

type Props = {
  busy: boolean
  onCreateLobby: () => void
  onJoinLobby: (code: string) => void
}

export default function StartPage({ busy, onCreateLobby, onJoinLobby }: Props) {
  const [code, setCode] = useState('')

  return (
    <section aria-labelledby="start-heading">
      <h2 id="start-heading">Play with friends</h2>
      <button disabled={busy} onClick={onCreateLobby}>Create lobby</button>
      <form onSubmit={(event) => {
        event.preventDefault()
        if (code.trim()) onJoinLobby(code.trim())
      }}>
        <label>Lobby code <input required value={code} onChange={(event) => setCode(event.target.value.toUpperCase())} /></label>
        <button disabled={busy || !code.trim()}>Join lobby</button>
      </form>
    </section>
  )
}
