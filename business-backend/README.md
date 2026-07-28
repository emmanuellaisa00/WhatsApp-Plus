# WhatsApp Business Cloud API backend starter

This is an optional, server-side mode for a **WhatsApp Business Platform** account. It is separate from the app's Personal Web Companion mode.

| Mode | Account | Link method | Chat surface |
|---|---|---|---|
| Personal Web Companion | Existing personal WhatsApp account | Official QR / phone-number device link | Unmodified official WhatsApp Web surface in the app |
| Business Inbox | WhatsApp Business Account (WABA) | Meta Business/Cloud API setup | Native Android inbox backed by this server |

## What this server does

- Validates Meta webhook verification requests.
- Validates `X-Hub-Signature-256` on incoming webhooks using the Meta app secret.
- Stores normalized inbound business messages in an AES-256-GCM encrypted local data file.
- Sends business text messages through the official Cloud API.
- Exposes authenticated native-inbox endpoints for a future Android Business Inbox client.
- Never accepts or handles a personal WhatsApp QR code, linked-device cookie, or personal chat session.

## Required Meta setup

You must create these yourself before Business mode can communicate with WhatsApp:

1. A Meta Business portfolio and WhatsApp Business Account.
2. A Meta developer app with the WhatsApp product.
3. A registered business phone number and its `WHATSAPP_PHONE_NUMBER_ID`.
4. A production/system-user access token with the required WhatsApp permissions.
5. A publicly reachable HTTPS endpoint for `/webhooks/whatsapp`.
6. A webhook verification token and Meta app secret.

These assets cannot be generated from an Android APK and must never be stored in the APK, source repository, or client-side preferences.

## Run locally

```bash
cd business-backend
cp .env.example .env
# Fill every placeholder with real, private values.
docker compose up --build
curl http://127.0.0.1:8080/health
```

For Meta webhook verification, expose the service through a trusted HTTPS reverse proxy or managed container host. Do not expose port 8080 directly to the public internet.

## Native API contract

All native endpoints require `Authorization: Bearer <MOBILE_API_TOKEN>`:

- `GET /health` — configuration health only; does not reveal secrets.
- `GET /v1/conversations` — returns normalized encrypted-at-rest inbound records.
- `POST /v1/messages` — accepts `{ "to": "countrycodenumber", "text": "..." }` and forwards it to Cloud API.

`MOBILE_API_TOKEN` is a development bridge only. Before shipping a Business Inbox, replace it with user/device authentication such as an OIDC identity provider, short-lived server-issued tokens, and authorization rules per business user.

## Data retention and privacy

The starter retains at most 2,000 normalized business message records in encrypted local storage. Configure host-level encrypted volumes, backups, access control, monitoring, and a deletion policy before production. It intentionally does not persist media payloads, WhatsApp credentials, or personal linked-device data.

## Security checks

```bash
npm run check
```

No third-party Node packages are used. Keep Node patched and place all values from `.env` in your deployment platform's secret manager instead of committing them.
