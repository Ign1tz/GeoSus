# React + TypeScript + Vite

This template provides a minimal setup to get React working in Vite with HMR and some Oxlint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the Oxlint configuration

If you are developing a production application, we recommend enabling type-aware lint rules by installing `tsrs` and editing `.oxlintrc.json`:

```json
{
  "$schema": "./node_modules/oxlint/configuration_schema.json",
  "plugins": ["react", "typescript", "oxc"],
  "options": {
    "typeAware": true
  },
  "rules": {
    "react/rules-of-hooks": "error",
    "react/only-export-components": ["warn", { "allowConstantExport": true }]
  }
}
```

See the [Oxlint rules documentation](https://oxc.rs/docs/guide/usage/linter/rules) for the full list of rules and categories.

## Lobby voice and TURN

Configure TURN in the **backend process environment** or in the Git-ignored
`backend/turn.local.properties` file, then restart the backend.
The frontend gets its WebRTC settings after the backend checks lobby or match
membership. Players still use the game lobby code and click **Join voice chat**.

- Set `TURN_HOST` to the server hostname for UDP and TCP on port 3478, or
  set `TURN_URLS` to a comma-separated list of full `turn:` or `turns:` URLs.
- For coturn in shared-secret mode, set `TURN_SHARED_SECRET` to the same value
  as coturn's `static-auth-secret`. GeoSus issues one-hour credentials to
  authorized clients and keeps the shared secret on the backend.
- For an existing TURN server configured with a fixed account, set
  `TURN_USERNAME` and `TURN_PASSWORD` instead. Browsers receive those
  credentials to authenticate to TURN.

If migrating from the original setup, map the old `VITE_TURN_HOST`,
`VITE_TURN_USERNAME`, and `VITE_TURN_PASSWORD` to the corresponding backend
variables without the `VITE_` prefix. With TURN configured, voice uses
relay-only ICE. With no TURN configuration, voice uses STUN for direct
peer connections.
