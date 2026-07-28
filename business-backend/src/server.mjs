import { createServer } from 'node:http';
import { createHmac, randomBytes, timingSafeEqual, createCipheriv, createDecipheriv } from 'node:crypto';
import { mkdir, readFile, rename, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';

const config = {
  port: integerEnv('PORT', 8080),
  graphVersion: process.env.META_GRAPH_API_VERSION || 'v24.0',
  verifyToken: process.env.WEBHOOK_VERIFY_TOKEN || '',
  appSecret: process.env.META_APP_SECRET || '',
  accessToken: process.env.WHATSAPP_ACCESS_TOKEN || '',
  phoneNumberId: process.env.WHATSAPP_PHONE_NUMBER_ID || '',
  mobileApiToken: process.env.MOBILE_API_TOKEN || '',
  dataFile: resolve(process.env.DATA_FILE || './data/messages.enc'),
  encryptionKey: decodeKey(process.env.DATA_ENCRYPTION_KEY_BASE64 || '')
};

if (config.encryptionKey.length !== 32) {
  throw new Error('DATA_ENCRYPTION_KEY_BASE64 must decode to exactly 32 bytes. Refusing to store business data unencrypted.');
}

await mkdir(dirname(config.dataFile), { recursive: true });

const server = createServer(async (request, response) => {
  try {
    setSecurityHeaders(response);
    const url = new URL(request.url, `http://${request.headers.host || 'localhost'}`);

    if (request.method === 'GET' && url.pathname === '/health') {
      return json(response, 200, {
        service: 'wacompanion-business-backend',
        status: 'ok',
        configured: Boolean(config.verifyToken && config.appSecret && config.accessToken && config.phoneNumberId && config.mobileApiToken)
      });
    }

    if (request.method === 'GET' && url.pathname === '/webhooks/whatsapp') {
      return verifyWebhook(url, response);
    }

    if (request.method === 'POST' && url.pathname === '/webhooks/whatsapp') {
      return receiveWebhook(request, response);
    }

    if (request.method === 'GET' && url.pathname === '/v1/conversations') {
      requireMobileAuthorization(request);
      const messages = await loadMessages();
      // The Android app receives only data needed for its native business inbox.
      return json(response, 200, { messages });
    }

    if (request.method === 'POST' && url.pathname === '/v1/messages') {
      requireMobileAuthorization(request);
      return sendBusinessMessage(request, response);
    }

    return json(response, 404, { error: 'not_found' });
  } catch (error) {
    const status = error instanceof HttpError ? error.status : 500;
    if (status === 500) console.error('Request failed:', error);
    return json(response, status, { error: status === 500 ? 'internal_error' : error.message });
  }
});

server.listen(config.port, '0.0.0.0', () => {
  console.info(`Business backend listening on port ${config.port}`);
});

function verifyWebhook(url, response) {
  if (!config.verifyToken) throw new HttpError(503, 'webhook_not_configured');
  const mode = url.searchParams.get('hub.mode');
  const token = url.searchParams.get('hub.verify_token');
  const challenge = url.searchParams.get('hub.challenge');
  if (mode === 'subscribe' && token && timingSafeStringEqual(token, config.verifyToken) && challenge) {
    response.writeHead(200, { 'content-type': 'text/plain; charset=utf-8' });
    response.end(challenge);
    return;
  }
  throw new HttpError(403, 'webhook_verification_failed');
}

async function receiveWebhook(request, response) {
  if (!config.appSecret) throw new HttpError(503, 'webhook_not_configured');
  const body = await readBody(request);
  const signature = request.headers['x-hub-signature-256'];
  const expected = `sha256=${createHmac('sha256', config.appSecret).update(body).digest('hex')}`;
  if (typeof signature !== 'string' || !timingSafeStringEqual(signature, expected)) {
    throw new HttpError(401, 'invalid_webhook_signature');
  }

  const payload = JSON.parse(body.toString('utf8'));
  const incoming = normalizeIncomingMessages(payload);
  if (incoming.length) await appendMessages(incoming);
  return json(response, 200, { received: true });
}

async function sendBusinessMessage(request, response) {
  requireBusinessApiConfiguration();
  const body = JSON.parse((await readBody(request)).toString('utf8'));
  const to = typeof body.to === 'string' ? body.to.replace(/[^0-9]/g, '') : '';
  const text = typeof body.text === 'string' ? body.text.trim() : '';
  if (!/^\d{7,15}$/.test(to) || !text || text.length > 4096) throw new HttpError(400, 'invalid_message');

  const graphResponse = await fetch(
    `https://graph.facebook.com/${config.graphVersion}/${encodeURIComponent(config.phoneNumberId)}/messages`,
    {
      method: 'POST',
      headers: {
        authorization: `Bearer ${config.accessToken}`,
        'content-type': 'application/json'
      },
      body: JSON.stringify({ messaging_product: 'whatsapp', recipient_type: 'individual', to, type: 'text', text: { body: text } })
    }
  );
  const result = await graphResponse.json().catch(() => ({}));
  if (!graphResponse.ok) {
    console.error('Cloud API rejected outgoing message:', graphResponse.status, result?.error?.code);
    throw new HttpError(502, 'cloud_api_request_failed');
  }
  return json(response, 200, { messageId: result?.messages?.[0]?.id || null });
}

function requireMobileAuthorization(request) {
  if (!config.mobileApiToken) throw new HttpError(503, 'mobile_api_not_configured');
  const value = request.headers.authorization;
  if (typeof value !== 'string' || !value.startsWith('Bearer ') || !timingSafeStringEqual(value.slice(7), config.mobileApiToken)) {
    throw new HttpError(401, 'unauthorized');
  }
}

function requireBusinessApiConfiguration() {
  if (!config.accessToken || !config.phoneNumberId) throw new HttpError(503, 'business_api_not_configured');
}

function normalizeIncomingMessages(payload) {
  const output = [];
  for (const entry of Array.isArray(payload?.entry) ? payload.entry : []) {
    for (const change of Array.isArray(entry?.changes) ? entry.changes : []) {
      const value = change?.value;
      for (const message of Array.isArray(value?.messages) ? value.messages : []) {
        const text = typeof message?.text?.body === 'string' ? message.text.body : null;
        output.push({
          id: String(message?.id || ''),
          from: String(message?.from || ''),
          timestamp: Number(message?.timestamp || Math.floor(Date.now() / 1000)),
          type: String(message?.type || 'unknown'),
          text,
          receivedAt: new Date().toISOString()
        });
      }
    }
  }
  return output.filter((item) => item.id && item.from);
}

async function appendMessages(incoming) {
  const current = await loadMessages();
  const known = new Set(current.map((message) => message.id));
  const combined = [...current, ...incoming.filter((message) => !known.has(message.id))].slice(-2000);
  await saveMessages(combined);
}

async function loadMessages() {
  try {
    const encrypted = await readFile(config.dataFile, 'utf8');
    return decryptJson(encrypted);
  } catch (error) {
    if (error?.code === 'ENOENT') return [];
    throw error;
  }
}

async function saveMessages(messages) {
  const temporary = `${config.dataFile}.tmp`;
  await writeFile(temporary, encryptJson(messages), { mode: 0o600 });
  await rename(temporary, config.dataFile);
}

function encryptJson(value) {
  const iv = randomBytes(12);
  const cipher = createCipheriv('aes-256-gcm', config.encryptionKey, iv);
  const encrypted = Buffer.concat([cipher.update(JSON.stringify(value), 'utf8'), cipher.final()]);
  return JSON.stringify({ version: 1, iv: iv.toString('base64'), tag: cipher.getAuthTag().toString('base64'), ciphertext: encrypted.toString('base64') });
}

function decryptJson(serialized) {
  const payload = JSON.parse(serialized);
  if (payload?.version !== 1) throw new Error('Unsupported encrypted data version');
  const decipher = createDecipheriv('aes-256-gcm', config.encryptionKey, Buffer.from(payload.iv, 'base64'));
  decipher.setAuthTag(Buffer.from(payload.tag, 'base64'));
  return JSON.parse(Buffer.concat([decipher.update(Buffer.from(payload.ciphertext, 'base64')), decipher.final()]).toString('utf8'));
}

function readBody(request, maxBytes = 1_048_576) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let size = 0;
    request.on('data', (chunk) => {
      size += chunk.length;
      if (size > maxBytes) {
        request.destroy();
        reject(new HttpError(413, 'payload_too_large'));
      } else chunks.push(chunk);
    });
    request.on('end', () => resolve(Buffer.concat(chunks)));
    request.on('error', reject);
  });
}

function decodeKey(value) {
  try { return Buffer.from(value, 'base64'); } catch { return Buffer.alloc(0); }
}

function timingSafeStringEqual(left, right) {
  const a = Buffer.from(left);
  const b = Buffer.from(right);
  return a.length === b.length && timingSafeEqual(a, b);
}

function json(response, status, payload) {
  response.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' });
  response.end(JSON.stringify(payload));
}

function setSecurityHeaders(response) {
  response.setHeader('x-content-type-options', 'nosniff');
  response.setHeader('referrer-policy', 'no-referrer');
  response.setHeader('cache-control', 'no-store');
}

function integerEnv(name, fallback) {
  const value = Number.parseInt(process.env[name] || '', 10);
  return Number.isSafeInteger(value) && value > 0 ? value : fallback;
}

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}
