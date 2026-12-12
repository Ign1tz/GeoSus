type Player = { id: string; name: string }

export type Session = Player & { token: string }

export type Lobby = {
  code: string | null
  hostId: string | null
  players: Player[]
  minPlayers: number
  maxPlayers: number
  matchId: string | null
  voiceRoomId: string | null
}

export type Match = {
  state: {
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
    } | null
  }
  me: {
    role: string; imageUrl: string, hasVoted: boolean, votedForPlayerId: string | null}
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
