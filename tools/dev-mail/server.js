const fs = require('fs');
const http = require('http');
const path = require('path');
const { randomUUID } = require('crypto');
const { SMTPServer } = require('smtp-server');

const SMTP_PORT = 1025;
const HTTP_PORT = 1080;
const inboxDir = path.join(__dirname, 'inbox');

fs.mkdirSync(inboxDir, { recursive: true });

const messages = [];

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function readHeader(rawMessage, headerName) {
  const headerPattern = new RegExp(`^${headerName}:\\s*(.+)$`, 'im');
  return rawMessage.match(headerPattern)?.[1]?.trim() || '';
}

function renderInboxPage() {
  const rows = messages.map((message) => `
      <tr>
        <td>${escapeHtml(message.receivedAt)}</td>
        <td>${escapeHtml(message.from || '(unknown)')}</td>
        <td>${escapeHtml(message.to || '(unknown)')}</td>
        <td>${escapeHtml(message.subject || '(no subject)')}</td>
        <td><a href="/messages/${encodeURIComponent(message.id)}">Open</a></td>
      </tr>
    `).join('');

  return `<!doctype html>
  <html lang="en">
    <head>
      <meta charset="utf-8" />
      <title>DRDB Dev Mail</title>
      <style>
        body { font-family: Arial, sans-serif; margin: 24px; background: #f8fafc; color: #0f172a; }
        table { width: 100%; border-collapse: collapse; background: #fff; }
        th, td { padding: 12px; border-bottom: 1px solid #e2e8f0; text-align: left; vertical-align: top; }
        th { background: #eff6ff; }
        .empty { padding: 24px; background: #fff; border: 1px solid #e2e8f0; }
      </style>
    </head>
    <body>
      <h1>DRDB Dev Mail Inbox</h1>
      <p>SMTP listens on <code>localhost:${SMTP_PORT}</code>. Captured welcome emails appear here.</p>
      ${messages.length === 0 ? '<div class="empty">No messages captured yet.</div>' : `
        <table>
          <thead>
            <tr>
              <th>Received</th>
              <th>From</th>
              <th>To</th>
              <th>Subject</th>
              <th>Message</th>
            </tr>
          </thead>
          <tbody>${rows}</tbody>
        </table>
      `}
    </body>
  </html>`;
}

function renderMessagePage(message) {
  return `<!doctype html>
  <html lang="en">
    <head>
      <meta charset="utf-8" />
      <title>${escapeHtml(message.subject || 'Message')}</title>
      <style>
        body { font-family: Arial, sans-serif; margin: 24px; background: #f8fafc; color: #0f172a; }
        pre { white-space: pre-wrap; background: #fff; padding: 16px; border: 1px solid #e2e8f0; overflow: auto; }
        a { color: #1d4ed8; }
      </style>
    </head>
    <body>
      <p><a href="/">Back to inbox</a></p>
      <h1>${escapeHtml(message.subject || '(no subject)')}</h1>
      <p><strong>From:</strong> ${escapeHtml(message.from || '(unknown)')}</p>
      <p><strong>To:</strong> ${escapeHtml(message.to || '(unknown)')}</p>
      <p><strong>Received:</strong> ${escapeHtml(message.receivedAt)}</p>
      <pre>${escapeHtml(message.raw)}</pre>
    </body>
  </html>`;
}

const smtpServer = new SMTPServer({
  disabledCommands: ['AUTH'],
  authOptional: true,
  onData(stream, session, callback) {
    let rawMessage = '';
    stream.setEncoding('utf8');
    stream.on('data', (chunk) => {
      rawMessage += chunk;
    });
    stream.on('end', () => {
      const id = randomUUID();
      const message = {
        id,
        from: readHeader(rawMessage, 'From') || session.envelope.mailFrom.address,
        to: readHeader(rawMessage, 'To') || session.envelope.rcptTo.map((entry) => entry.address).join(', '),
        subject: readHeader(rawMessage, 'Subject'),
        receivedAt: new Date().toISOString(),
        raw: rawMessage
      };

      messages.unshift(message);
      fs.writeFileSync(path.join(inboxDir, `${id}.eml`), rawMessage, 'utf8');
      console.log(`[dev-mail] Captured message for ${message.to || '(unknown recipient)'}: ${message.subject || '(no subject)'}`);
      callback();
    });
    stream.on('error', callback);
  }
});

const httpServer = http.createServer((request, response) => {
  if (!request.url || request.url === '/') {
    response.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    response.end(renderInboxPage());
    return;
  }

  if (request.url.startsWith('/messages/')) {
    const messageId = decodeURIComponent(request.url.slice('/messages/'.length));
    const message = messages.find((entry) => entry.id === messageId);

    if (!message) {
      response.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      response.end('Message not found.');
      return;
    }

    response.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    response.end(renderMessagePage(message));
    return;
  }

  response.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
  response.end('Not found.');
});

smtpServer.listen(SMTP_PORT, '127.0.0.1', () => {
  console.log(`[dev-mail] SMTP listening on smtp://127.0.0.1:${SMTP_PORT}`);
});

httpServer.listen(HTTP_PORT, '127.0.0.1', () => {
  console.log(`[dev-mail] Inbox UI available at http://127.0.0.1:${HTTP_PORT}`);
});
