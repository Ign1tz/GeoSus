import type { FormEvent } from 'react'

type Props = {
  busy: boolean
  onAuthenticate: (operation: 'login' | 'register', name: string, password: string) => void
}

export default function LoginPage({ busy, onAuthenticate }: Props) {
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const submitter = (event.nativeEvent as SubmitEvent).submitter
    const operation = submitter?.getAttribute('value') === 'register' ? 'register' : 'login'
    onAuthenticate(operation, String(form.get('name')), String(form.get('password')))
  }

  return (
    <section aria-labelledby="login-heading">
      <h2 id="login-heading">Sign in to play</h2>
      <form onSubmit={submit}>
        <label>Player name <input name="name" autoComplete="username" required maxLength={30} /></label>
        <label>Password <input name="password" type="password" required minLength={4} /></label>
        <div className="actions">
          <button disabled={busy} value="login">Sign in</button>
          <button disabled={busy} value="register">Register</button>
        </div>
      </form>
    </section>
  )
}
