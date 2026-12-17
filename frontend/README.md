# DSA tracker frontend

React + Vite, plain CSS. Talks to the Spring Boot API in `../backend`.

## Run it

```bash
npm install          # once
npm run dev          # http://localhost:5173
```

The backend must be running (`mvn spring-boot:run` in `../backend`). The API address comes from `VITE_API_URL`
in `.env` (default `http://localhost:8080`). The backend only allows requests from the origin in its `FRONTEND_URL`
variable, which defaults to `http://localhost:5173`, so open the app at `localhost`, not `127.0.0.1`.

## Build

```bash
npm run build        # outputs ./dist
npm run preview      # serves the build locally
```

## Where things are

| Path | What |
|---|---|
| `src/api.js` | `fetch` wrapper: base URL, Bearer token, error messages |
| `src/auth.jsx` | Sign in state, token in `localStorage` |
| `src/plan.jsx` | Loads roadmap, today and stats; reloads after each save; knows the local date |
| `src/pages/` | Today, Roadmap, Progress, Settings, Login |
| `src/components/` | Wall (the 365-day grid), ItemEditor, Drawer, small pieces |
| `src/links.js` | The LeetCode and GeeksforGeeks links |
| `src/styles/` | `base.css` (tokens, shell), `components.css`, `pages.css` |
