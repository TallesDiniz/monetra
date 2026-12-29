const fs = require('node:fs');
const path = require('node:path');

const distHtmlPath = path.resolve(__dirname, '..', 'dist', 'index.html');

if (!fs.existsSync(distHtmlPath)) {
  console.error(`[inject-pwa] Arquivo não encontrado: ${distHtmlPath}`);
  process.exit(1);
}

let html = fs.readFileSync(distHtmlPath, 'utf8');

html = html.replace('<html lang="en">', '<html lang="pt-BR">');
html = html.replace(
  '<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no" />',
  '<meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no, viewport-fit=cover" />'
);

const pwaHeadTags = `
  <meta name="application-name" content="Monetra" />
  <meta name="mobile-web-app-capable" content="yes" />
  <meta name="apple-mobile-web-app-capable" content="yes" />
  <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
  <meta name="apple-mobile-web-app-title" content="Monetra" />
  <link rel="manifest" href="/manifest.json" />
  <link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png" />
  <link rel="icon" type="image/png" sizes="192x192" href="/icon-192.png" />`;

if (!html.includes('rel="manifest"')) {
  html = html.replace('</head>', `${pwaHeadTags}\n</head>`);
}

const swRegistrationScript = `
  <script>
    if ('serviceWorker' in navigator) {
      window.addEventListener('load', function () {
        navigator.serviceWorker.register('/sw.js').catch(function () {});
      });
    }
  </script>`;

if (!html.includes('serviceWorker.register')) {
  html = html.replace('</body>', `${swRegistrationScript}\n</body>`);
}

fs.writeFileSync(distHtmlPath, html, 'utf8');
console.log('[inject-pwa] Tags PWA e Service Worker injetados em dist/index.html.');
