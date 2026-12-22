# GeoSus

GeoSus is a social deduction game for the browser, a mix of GeoGuessr and Among Us. 3 to 5 players see a street-level photo from a European capital, except the imposter. Players take turns giving short clues, then vote on who is bluffing. The crew wins only if it votes out the imposter and the imposter fails to guess the city.

## Game modes

| Mode | Players know their own role? | What the imposter sees |
| --- | --- | --- |
| Hidden roles (default) | no | an image of a different place |
| Blind imposter | yes | no image |
| Blurry | yes | the same image, but blurred |

## Getting started

You need JDK 25, Node.js 22.12 or later (or 20.19+) and a [Mapillary](https://www.mapillary.com/developer) access token.

### Backend

```bash
cd backend
export MAPAPI_KEY=<mapillary-token>
sh mvnw spring-boot:run
```

Runs on <http://localhost:8080>.

### Frontend

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. To test alone, use three browser tabs; each tab has its own login.

### Voice chat

You need NetBird access to use voice chat. Moritz can set you up, so just get in touch with him.

To use a TURN server, create `backend/turn.local.properties` (ignored by Git):

```properties
TURN_HOST=turn.example.com
TURN_SHARED_SECRET=<secret>
```

### Configuration

**Environment variables**

| Variable | Used by | Purpose |
| --- | --- | --- |
| `MAPAPI_KEY` | Backend | Mapillary access token, required to play |
| `SPRING_PROFILES_ACTIVE` | Backend | Active Spring profile, optional |
| `TURN_HOST` or `TURN_URLS` | Backend | TURN server host, or full `turn:`/`turns:` URLs (comma-separated) |
| `TURN_SHARED_SECRET` | Backend | TURN login with a shared secret |
| `TURN_USERNAME`, `TURN_PASSWORD` | Backend | TURN login with a fixed account, instead of the shared secret |
| `GEOSUS_API_TARGET` | Frontend | Backend URL for the dev proxy (default: `http://localhost:8080`) |

**Backend profiles and config files** (in `backend/src/main/resources/`)

- `application.yaml`: default configuration, no profile needed
- `application-api.yaml`: loaded with `SPRING_PROFILES_ACTIVE=api`; only sets the Mapillary key, which the default configuration already does
