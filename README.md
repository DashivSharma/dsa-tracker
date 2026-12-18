# DSA tracker

A 365-day, one-question-a-day DSA plan. Every Sunday is revision. Solve in Java.

- `backend/`: Spring Boot 3, Java 21, JWT, JPA. H2 locally, Postgres in production. See `backend/BACKEND_GUIDE.md`.
- `frontend/`: React and Vite. See `frontend/README.md`.
- `backend/QUESTIONS.md`: how the 312 questions were chosen.

## Run it locally

```bash
# terminal 1
cd backend && mvn spring-boot:run        # http://localhost:8080, H2 file database

# terminal 2
cd frontend && npm install && npm run dev  # http://localhost:5173
```

To run against Neon instead of H2, use `backend/scripts/run-neon.sh`.

## Continue on a new machine

1. Install Git, JDK 21, Maven and Node 20 or newer.
2. `git clone https://github.com/DashivSharma/dsa-tracker.git`, then run it as in "Run it locally" above. Locally it uses an H2 file, so no database setup is needed. Your real data lives in Neon, not on any laptop.
3. To work against your Neon data, copy the **direct** connection string from the Neon console into a file named `.env.local` in the repo root as `DATABASE_URL_UNPOOLED=...`, then run `backend/scripts/run-neon.sh`. `.env.local` is git-ignored, so never commit it.
4. Push changes with `git push`. Render and Vercel redeploy automatically.

Nothing secret is stored in this repo. The live values are in the Render environment tab (`DATABASE_URL`, `JWT_SECRET`, `FRONTEND_URL`) and the Vercel environment settings (`VITE_API_URL`). The Neon console can show the connection string again at any time.

## Deploy

The three parts deploy separately: the database on Neon, the API on Render (or Railway), and the site on Vercel (or Netlify). Deploy in that order, because each step needs a value from the one before.

### 1. Database: Neon

1. In the Neon console, open your project and branch, then click **Connect**.
2. Copy the connection string. Turn off **Connection pooling** to get the direct one. It looks like `postgresql://user:password@ep-xxxx.region.aws.neon.tech/neondb?sslmode=require`.
3. Keep it for step 2. Tables are created on first start (`ddl-auto: update`), so there is nothing to run.

### 2. API: Render

The backend ships as a Docker image (`backend/Dockerfile`), so Render needs no build command.

1. Push the repo to GitHub.
2. In Render, choose **New → Web Service** and connect the repo.
3. Set **Root directory** to `backend` and **Language** to `Docker`.
4. Add these environment variables:

   | Variable | Value |
   | --- | --- |
   | `DATABASE_URL` | The Neon string from step 1. `postgres://` and `postgresql://` both work. |
   | `JWT_SECRET` | A random string of at least 32 characters. Generate one with `openssl rand -base64 48`. The app refuses to start without it. |
   | `FRONTEND_URL` | Your site's URL from step 3. Use a placeholder now and update it after step 3. Separate several origins with commas. No trailing slash. |

   `PORT` is set by Render and the app reads it.
5. Deploy. When the logs show `Started DsaTrackerApplication`, open `https://<your-service>.onrender.com/api/roadmap?today=2026-12-16`. A `401` response means the API is up.

Free Render services sleep after inactivity, so the first request after a break takes about a minute.

Railway works the same way: create a service from the repo, set the root directory to `backend`, and add the same three variables.

### 3. Site: Vercel

1. In Vercel, choose **Add New → Project** and import the repo.
2. Set **Root directory** to `frontend`. Vercel detects Vite. The build command is `npm run build` and the output is `dist`.
3. Add one environment variable:

   | Variable | Value |
   | --- | --- |
   | `VITE_API_URL` | Your Render URL, for example `https://your-service.onrender.com`. No trailing slash. |

4. Deploy. `frontend/vercel.json` already sends every path to `index.html`, so page refreshes work.
5. Copy the site URL, go back to Render, set `FRONTEND_URL` to it, and redeploy the API. Until you do, the browser blocks every API call (CORS).

**Netlify** is the same: base directory `frontend`, build command `npm run build`, publish directory `dist`, and the same `VITE_API_URL`. `frontend/public/_redirects` handles page refreshes.

`VITE_API_URL` is baked in at build time. If you change it, redeploy the site.

### Check it works

Register an account on the live site, mark a day done, then refresh. If the day is still done, the whole chain (site, API, database) is working.

## Troubleshooting

- **Every request fails with a CORS error:** `FRONTEND_URL` on the API doesn't match the site's exact origin (scheme and host, no trailing slash).
- **API crashes on start with "JWT_SECRET":** the variable is missing or under 32 characters.
- **Site loads but shows a network error:** `VITE_API_URL` is missing or wrong. Redeploy the site after fixing it.
- **Vercel or Netlify install fails with a registry error:** `frontend/package-lock.json` must point at `registry.npmjs.org`. If you ran `npm install` on the Autodesk network, it may have rewritten the URLs to Artifactory. Replace `https://npm.autodesk.com/artifactory/api/npm/autodesk-npm-virtual/` with `https://registry.npmjs.org/` in the lockfile and commit it.
- **Swagger UI returns 404 in production:** it is turned off in `application-prod.yml`.

## Before you push

`.env.local` (Neon secrets) is git-ignored. Check that `git status` doesn't list it, `.env`, `target/` or `node_modules/` before committing.
