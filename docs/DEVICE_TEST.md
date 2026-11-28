# Device test checklist

## Prima installazione

- [ ] `adb devices` mostra il telefono.
- [ ] `scripts\install.ps1` installa l’APK.
- [ ] L’app si apre senza crash.
- [ ] Android 13+: “Consenti impostazioni limitate” è attivo.
- [ ] Accessibilità NoScroll attiva.
- [ ] Esenzione batteria attiva.

## Blocco rigido

- [ ] Home YouTube: nessun blocco.
- [ ] Video lungo: nessun blocco.
- [ ] Ricerca: nessun blocco.
- [ ] Tap tab Shorts → torna alla Home YouTube + overlay “Shorts bloccati”.
- [ ] Tap Shorts da scaffale Home → blocco.
- [ ] Tap Shorts da ricerca → blocco.
- [ ] Link `youtube.com/shorts/...` → blocco (Accessibilità).
- [ ] Commenti aperti su uno Shorts → blocco.
- [ ] Dopo 10 tentativi consecutivi: nessun loop di Back, nessuna uscita anomala.

## Limite tempo

- [ ] Imposta 1 minuto.
- [ ] Guarda Shorts per ~60 s → blocco automatico.
- [ ] Rientra → blocco immediato.
- [ ] Domani (o reset contatori) → riparte.

## Limite video

- [ ] Imposta 3 video.
- [ ] Guarda 3 Shorts → il 4° viene bloccato.
- [ ] Contatore Video: 4 (il tentativo bloccato viene conteggiato).
- [ ] Su YouTube, swipe tra i video senza scroll event: il contatore sale a ogni cambio pagina.
- [ ] Rientra → blocco immediato.
- [ ] Reset contatori → riparte.

## Condivisione

- [ ] Home → icona Condividi → chooser.
- [ ] Settings → Condividi NoScroll → WhatsApp (ZIP) apre WhatsApp con ZIP allegato.
- [ ] Altre app (APK) apre chooser con APK.
- [ ] Solo messaggio apre chooser testo.
- [ ] Un secondo telefono installa lo ZIP/APK e attiva l’Accessibilità.

## Multi-social

- [ ] YouTube abilitato, gli altri disabilitati: comportamento invariato.
- [ ] Abilita TikTok e imposta Video 2: terzo video bloccato.
- [ ] Imposta TikTok Tempo 1 minuto: blocco automatico.
- [ ] Instagram: Reels bloccati, feed e Stories non bloccati.
- [ ] Facebook: Reels bloccati, feed non bloccato.
- [ ] X: player full-screen bloccato, timeline non bloccata.
- [ ] Ogni social ha contatori indipendenti in Attività.
- [ ] Campo numerico: tap, scrittura manuale, Done, clamp 1–500 / 1–240.
- [ ] Badge Beta visibile su TikTok/Instagram/Facebook/X.

## Background e ripristino

- [ ] Apri NoScroll, poi toglilo dai recenti: YouTube Shorts resta bloccato.
- [ ] Con NoScroll chiuso, apri Shorts: blocco entro 2 secondi.
- [ ] Force stop NoScroll → riapri NoScroll con Shorts già aperti: blocco ripristinato entro 2 secondi, senza force stop di YouTube.
- [ ] Notifica “NoScroll attivo” visibile e persistente.
- [ ] Schermo off/on con Shorts aperti: blocco ancora attivo.
- [ ] 10 aperture consecutive degli Shorts: nessuna pausa di 30 secondi, blocco ogni volta.
- [ ] HyperOS: Autostart on, batteria “Nessuna restrizione”, app bloccata nei recenti.

## Affidabilità

- [x] Riavvio telefono → blocco ancora attivo.
- [ ] YouTube aggiornato → verifica blocco.
- [ ] App in background per 1 ora → blocco ancora attivo.
- [x] Log: ultimo match popolato, contatori coerenti.
- [x] Nessun crash in `adb logcat -s NoScrollService NoScrollLeave AndroidRuntime`.

## Esito test 21/11/2026

Device: Xiaomi 2406APNFAG, Android 16, YouTube 21.46.522.

- [x] Blocco rigido: tab Shorts → Home + overlay.
- [x] Limite tempo 1 minuto: blocco automatico.
- [x] Limite video 2: 2 Shorts consentiti, terzo swipe bloccato.
- [x] Statistiche e reset contatori.
- [x] Ritorno Home anche dopo link `/shorts/` aperto da watch page.
- [x] Servizio attivo dopo riavvio.
- [x] Auto-ripristino dopo disattivazione: job forzato e riapertura app.

## Esito test contatori 23/11/2026

Device: Xiaomi 2406APNFAG, Android 16, YouTube 21.46.522.

- [x] YouTube Rigido: ingresso Shorts → `video start: 1` + blocco.
- [x] YouTube Video 5: ingresso + 3 swipe → Video 4.
- [x] YouTube Video 5: 5 Shorts consentiti, 6° bloccato e conteggiato (6/5).
- [x] YouTube: cambio pagina letto da `reel_recycler`/`collectionItemInfo`, senza `TYPE_VIEW_SCROLLED`.
- [x] Reset contatori e ripristino Rigido.
- [ ] TikTok: conteggio video non verificato (app non installata sul device di test).

