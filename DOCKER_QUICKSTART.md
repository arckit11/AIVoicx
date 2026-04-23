# Docker Quickstart

## What changed

This repo is now set up so `docker compose up --build` can build the backend services directly from source.

- PostgreSQL is included in the main compose file.
- Backend services build themselves with multi-stage Dockerfiles.
- Spring reads database credentials and keys from environment variables.
- Frontend build-time API URLs are wired through compose args.

## First-time setup

1. Install Docker Desktop.
2. Start Docker Desktop and wait for it to say Docker is running.
3. In the repo root, create a local env file from the example:

```powershell
Copy-Item .env.example .env
```

4. Open `.env` and fill in any real secrets you want to use.

## Start everything

Run this from the repo root:

```powershell
docker compose -f infra/docker-compose.yml up --build
```

## URLs

- Frontend: `http://localhost:5173`
- Core platform: `http://localhost:8080`
- AI platform: `http://localhost:8082`
- Execution layer: `http://localhost:8083`
- Postgres: `localhost:5432`

## Stop everything

```powershell
docker compose -f infra/docker-compose.yml down
```

To also remove the Postgres volume:

```powershell
docker compose -f infra/docker-compose.yml down -v
```

## Useful checks

```powershell
docker compose -f infra/docker-compose.yml ps
docker compose -f infra/docker-compose.yml logs -f core-platform
docker compose -f infra/docker-compose.yml logs -f ai-platform
docker compose -f infra/docker-compose.yml logs -f execution-layer
docker compose -f infra/docker-compose.yml logs -f frontend
```
