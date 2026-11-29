# Security Policy

## Project status

This repository is a **course / demonstration project**. It is not a production-hardened e-commerce system and has not been penetration-tested, load-tested or operated at scale. Treat it as learning material, not as a ready-to-deploy product.

## Reporting a vulnerability

Please do **not** open a public issue for a security problem. Use GitHub's private vulnerability reporting:

1. Open the repository's **Security** tab.
2. Choose **Report a vulnerability**.
3. Include the affected version/commit, reproduction steps and impact.

If private reporting is not enabled, contact the maintainer through the GitHub profile listed on the repository. Avoid sending real user data or credentials.

## Supported versions

Only the `main` branch is maintained. Older commits, forks and demo deployments are not supported.

## Known limitations and security debt

These are known before publication and are documented instead of hidden:

1. **End-of-life runtime stack.** The backend targets Java 8 / Spring Boot 2.7, and the frontend targets Node 18. The dependency audit left 43 advisories (3 Critical, 9 High) that require a Spring Boot 3 / JDK 17 upgrade to fully resolve.
2. **Development defaults.** `application.yml` contains a development JWT secret, CORS allows broad origins, MyBatis SQL is printed to stdout, and the default upload path is Windows-specific (`D:/farm/upload/`). All of these must be changed before any public deployment.
3. **Demo accounts.** The SQL demo data creates accounts with the password `123456`. Remove or reset them in any non-local environment.
4. **AI integration.** `AI_API_KEY` must be supplied through an environment variable or an ignored local config file. The built-in rate limiter is in-memory and per-instance; content safety is a lightweight filter, not a guarantee.
5. **File uploads.** Uploaded files are stored on local disk and are validated mainly by size/type. There is no antivirus scanning, image re-encoding or object-storage isolation.
6. **No automated security tests.** CI only builds the backend and frontend; it does not run dependency scanning, DAST or end-to-end tests.

## Production checklist

Before exposing an instance publicly:

- [ ] Generate a strong random `JWT_SECRET`; never use the repository default.
- [ ] Restrict CORS to the real frontend origin.
- [ ] Disable MyBatis stdout SQL logging.
- [ ] Set `UPLOAD_PATH` to a dedicated, backed-up directory or object storage.
- [ ] Remove/reset all demo accounts and demo orders.
- [ ] Put the API behind HTTPS and a reverse proxy with rate limiting.
- [ ] Add authentication throttling and audit logging.
- [ ] Upgrade to a supported Spring Boot / JDK / Node.js line and re-run dependency and vulnerability scans.
- [ ] Add database backups and a restore drill.
- [ ] Review the AI provider's data-processing terms before sending user content.

## Disclosure

Please allow a reasonable window for a fix before public disclosure. This project does not offer a bug bounty.
