# Contributing

Thanks for your interest in 助农集市. This is a learning/demonstration project, but issues and pull requests are welcome.

参与本项目即表示你同意遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。

## Before you start

- Read [README.md](README.md), [docs/architecture.md](docs/architecture.md), [SECURITY.md](SECURITY.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
- For a bug, open an issue with reproduction steps, expected/actual behaviour and environment versions.
- For a security problem, follow [SECURITY.md](SECURITY.md) and do not open a public issue.

## Development setup

```bash
# Backend
cd backend
cp config/application-local.yml.example config/application-local.yml
# edit the MySQL password
mvn spring-boot:run

# Frontend
cd frontend
npm ci
npm run dev
```

The backend runs on `http://localhost:8080`, the frontend on `http://localhost:5173`.

## Branch and commit

- Branch from `main`, for example `feat/goods-search` or `fix/order-status`.
- Keep changes focused; do not mix refactors with behaviour changes.
- Use clear commit messages, for example:
  - `feat: add goods stock warning`
  - `fix: prevent duplicate order submission`
  - `docs: update local setup`
- Do not commit generated files (`target/`, `dist/`, `node_modules/`) or local configuration.

## Never commit secrets

Do not commit:

- `backend/config/application-local.yml`
- `.env.local` or any file containing `DB_PASSWORD`, `JWT_SECRET` or `AI_API_KEY`
- production database dumps, real user data or uploaded files

If you accidentally commit a secret, revoke/rotate it first, then clean the history.

## Code style

- Java: keep the existing package layout and 4-space indentation; add concise comments for non-obvious logic.
- Vue/JavaScript: follow the existing `src/api`, `src/views`, `src/layout` structure; use `<script setup>` and the `@` alias.
- Keep the existing response format (`{ code, msg, data }`) and the `token` request header contract.
- User-facing text is Chinese; keep new UI copy consistent.
- Update `公共规范/` when an API, field, status or permission rule changes.

## Pull request checklist

- [ ] The change is described clearly and linked to an issue if applicable.
- [ ] `mvn -B -DskipTests package` passes in `backend/`.
- [ ] `npm ci && npm run build` passes in `frontend/`.
- [ ] No secrets, local paths or real user data are included.
- [ ] README/docs are updated when behaviour or setup changes.
- [ ] New assets have a documented licence.

## Licence

By contributing, you agree that your code contributions are licensed under the repository's [MIT License](LICENSE). Do not add third-party assets unless their licence is compatible and documented in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
