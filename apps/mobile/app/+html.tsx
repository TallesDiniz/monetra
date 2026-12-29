import { ScrollViewStyleReset } from 'expo-router/html';
import type { PropsWithChildren } from 'react';

export default function Root({ children }: PropsWithChildren) {
  return (
    <html lang="pt-BR">
      <head>
        <meta charSet="utf-8" />
        <meta httpEquiv="X-UA-Compatible" content="IE=edge" />
        <meta
          name="viewport"
          content="width=device-width, initial-scale=1, shrink-to-fit=no, viewport-fit=cover"
        />
        <title>Monetra — Finanças Pessoais</title>
        <meta
          name="description"
          content="Monetra — Controle financeiro pessoal gratuito para celular e Web."
        />
        <meta name="theme-color" content="#0A0A0A" />
        <meta name="application-name" content="Monetra" />
        <meta name="apple-mobile-web-app-capable" content="yes" />
        <meta
          name="apple-mobile-web-app-status-bar-style"
          content="black-translucent"
        />
        <meta name="apple-mobile-web-app-title" content="Monetra" />
        <link rel="manifest" href="/manifest.json" />
        <link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png" />
        <link rel="icon" type="image/png" sizes="192x192" href="/icon-192.png" />
        <ScrollViewStyleReset />
      </head>
      <body style={{ backgroundColor: '#0A0A0A' }}>{children}</body>
    </html>
  );
}
