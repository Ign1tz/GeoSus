type Player = { id: string; name: string }

export type GameMode = 'HIDDEN_ROLES' | 'BLIND_IMPOSTER' | 'BLURRED'

export type Session = Player & { token: string }

export type Lobby = {
  code: string | null
  hostId: string | null
  players: Player[]
  minPlayers: number
  maxPlayers: number
  matchId: string | null
  voiceRoomId: string | null
  gameMode: GameMode | null
}

export type Match = {
  state: {
    gameMode: GameMode
    status: string
    currentRound: number
    maxRounds: number
    currentPlayerId: string | null
    players: Player[]
    guesses: { playerId: string; playerName: string; round: number; text: string }[]
    votesCast: number
    voteResult: {
      eliminatedPlayerId: string | null
      imposterPlayerId: string
      winner: 'CREWMATE' | 'IMPOSTER'
      crewmateLocation: string
      imposterLocationGuess: string | null
      imposterGuessedLocation: boolean
    } | null
  }
  me: {
    role: 'CREWMATE' | 'IMPOSTER' | null // HIDDEN_ROLES -> role is null for everyone while guessing
    imageUrl: string | null // BLIND_IMPOSTER -> imageUrl is null for imposter
    hasVoted: boolean
    votedForPlayerId: string | null
  }
}

export async function request<T>(path: string, method = 'GET', token?: string, body?: object): Promise<T> {
  const headers = new Headers()
  if (token) headers.set('X-Player-Token', token)
  if (body) headers.set('Content-Type', 'application/json')

  const response = await fetch('/api' + path, { method, headers, body: JSON.stringify(body) })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    throw new Error(error?.message || 'Request failed (' + response.status + ').')
  }
  return response.json()
}
