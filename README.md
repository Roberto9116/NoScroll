# NoScroll

Blocca i video brevi e lo scroll infinito su YouTube, TikTok, Instagram, Facebook e X, lasciando funzionare il resto.

- **Android 8+**
- **Nessun root richiesto** per il blocco: usa il servizio Accessibilità.
- **Multi-social**: YouTube, TikTok, Instagram Reels, Facebook Reels e X.
- **Tutto locale**: nessun server, nessun dato inviato. L'unica connessione è il controllo aggiornamenti su GitHub, avviato solo quando lo tocchi.

## Stato test

Verificato su **Xiaomi 2406APNFAG, Android 16 (HyperOS), YouTube 21.46.522**:

- YouTube: blocco rigido, limite tempo e limite video OK;
- YouTube, conteggio video: ingresso + cambio pagina del pager (`reel_recycler` → `collectionItemInfo.rowIndex`), con fallback su `TYPE_VIEW_SCROLLED`; verificato 1 ingresso + 3 swipe = 4 video e limite Video 5 con blocco del 6° tentativo;
- TikTok: riconoscimento feed con `long_press_layout`, limite tempo OK; conteggio video non verificato su questa build (TikTok non installata sul device di test);
- Instagram: riconoscimento Reels con `clips_viewer_view_pager`, blocco rigido OK;
- Facebook: riconoscimento Reels best-effort, blocco rigido OK;
- X: riconoscimento player full-screen `ImmersiveVideo`, blocco rigido OK;
- statistiche per social, contatori indipendenti, reset: OK;
- limite video modificabile a mano (campo numerico): OK;
- servizio Accessibilità ancora attivo dopo riavvio: OK;
- auto-ripristino Accessibilità: OK (job forzato e riapertura app);
- background: OK con task rimosso dai recenti (guardia foreground); dopo force stop l’apertura di NoScroll ripristina il servizio senza force stop di YouTube;
- condivisione APK/ZIP: OK (chooser + WhatsApp ZIP);
- tema chiaro/scuro: OK.

Verificato anche su **Samsung SM-A366E (Galaxy A36), Android 16 / One UI 8, YouTube 21.44.534**:

- Accessibilità: il toggle Samsung resta attivo solo dopo **Consenti** nella finestra “controllo totale”; con **Nega** il servizio non parte;
- blocco Shorts: `reel_watch_fragment_root` riconosciuto, Back + Home OK;
- auto-ripristino: OK con `WRITE_SECURE_SETTINGS` (servizio disattivato a mano e riattivato all’apertura dell’app);
- notifica foreground e guardia: OK.

## Screenshot

![Home dark](screenshots/home-dark.png)
![Shorts bloccati](screenshots/blocked.png)
![Accessibilità disattivata](screenshots/accessibility-off.png)
![Guida Accessibilità](screenshots/accessibility-guide.png)
![Condividi su WhatsApp](screenshots/share-whatsapp.png)
![Statistiche](screenshots/stats.png)

## Condividi NoScroll

Impostazioni → **Condividi NoScroll**:

- **WhatsApp (ZIP)**: manda uno ZIP con l’APK. WhatsApp spesso blocca gli APK; lo ZIP passa.
- **Altre app (APK)**: condivide direttamente l’APK.
- **Solo messaggio**: istruzioni testuali, senza file.

Chi riceve lo ZIP deve estrarlo e installare `NoScroll.apk`. Poi:
1. apre NoScroll;
2. attiva l’Accessibilità;
3. su Android 13+ concede “Consenti impostazioni limitate” se richiesto.

Per l’auto-ripristino completo anche il destinatario può eseguire una volta:

```powershell
adb shell pm grant com.noscroll.app android.permission.WRITE_SECURE_SETTINGS
```

Senza questo permesso l’app funziona comunque; dopo un aggiornamento l’Accessibilità va riattivata a mano.

## Aggiornamenti

Impostazioni → **Aggiornamenti** → **Verifica**: legge l’ultima release pubblica di `Roberto9116/NoScroll` e, se la versione è più recente, mostra **Aggiorna**. Il pulsante scarica l’APK e apre l’installer di Android. Al primo uso Android chiede di consentire a NoScroll l’installazione di app; dopo il consenso, tocca di nuovo **Aggiorna**.

Ultima release: <https://github.com/Roberto9116/NoScroll/releases/latest>.

Se Google Play Protect blocca l’installazione, verifica che l’APK provenga da questa release. Per le app installate fuori dal Play Store la scansione può generare falsi positivi: disattiva temporaneamente la scansione di Play Protect, installa l’aggiornamento e riattivala subito dopo.

Per pubblicare un aggiornamento:

1. Il repository GitHub deve essere **pubblico**.
2. Aumenta `versionCode` e `versionName` in `app/build.gradle.kts`.
3. Compila l’APK release con la stessa chiave delle versioni precedenti.
4. Crea una release con tag `vX.Y.Z` (es. `v1.0.2`) e allega l’APK come asset (nome che termina in `.apk`).
5. L’app confronta il tag con la versione installata: se è maggiore, propone l’aggiornamento.

Se il repository è privato o non esiste una release, la sezione mostra **Nessuna release**. L’API GitHub senza token è limitata a 60 richieste all’ora per IP.

## Attivazione su Samsung / One UI

Percorso esatto:

1. Impostazioni → **Accessibilità**.
2. Scorri e tocca **Applicazioni installate** (su alcune versioni: **Servizi installati** o **Downloaded apps**).
3. Tocca **NoScroll — blocco video social**.
4. Attiva l’interruttore.
5. Samsung mostra **“Vuoi consentire a NoScroll … il controllo totale?”**: tocca **Consenti**. Se tocchi **Nega** o chiudi la finestra, il toggle torna su **Disattivato**.

Se il toggle è bloccato:

1. Impostazioni → **App** → **NoScroll**.
2. Menu ⋮ in alto a destra → **Consenti impostazioni limitate**.
3. Se l’opzione non c’è: Impostazioni → **Sicurezza e privacy** → **Blocco automatico** → disattivalo, poi riprova.
4. Torna in Accessibilità → Applicazioni installate → NoScroll → attiva e tocca **Consenti**.

Da PC, per evitare del tutto i passaggi manuali su Android 13+:

```powershell
adb shell appops set com.noscroll.app ACCESS_RESTRICTED_SETTINGS allow
adb shell pm grant com.noscroll.app android.permission.WRITE_SECURE_SETTINGS
```

Con questi permessi NoScroll attiva e riattiva da sola il servizio. L’app prova ad aprire direttamente la scheda del servizio; se Samsung apre la pagina Accessibilità generica, mostra una guida con questi passaggi.

## Compatibilità

- **Android 8.0+**, app social supportate installate e aggiornate.
- Testata su Xiaomi Android 16 / HyperOS con YouTube 21.46.522, TikTok 12.44, Instagram, Facebook e X.
- **TikTok / Instagram / Facebook / X**: rilevamento Beta, basato sulla struttura delle schermate. Può richiedere aggiornamenti quando cambiano le app.
- Funziona in genere su Pixel, Samsung, OnePlus, Oppo, Realme, Motorola, Nothing, Sony, LG e Android stock.
- **Xiaomi/HyperOS, Huawei, Honor, Oppo, Vivo**: possono disattivare l’Accessibilità o limitare l’avvio automatico. La guardia foreground e l’auto-ripristino aiutano; whitelist batteria, autostart e blocco nei recenti restano consigliati.
- **Notifica persistente**: necessaria per il foreground service. Se la blocchi, HyperOS può fermare la protezione più facilmente.
- **YouTube aggiornato**: se cambiano gli ID delle view, il detector può richiedere un aggiornamento. I log mostrano l’ultimo ID matchato.
- **iOS**: non supportato; iOS non permette di leggere la UI di altre app.
- **YouTube nel browser**: non coperto; l’app blocca l’app YouTube ufficiale.
- **Tablet/foldable/split screen**: layout diversi possono richiedere calibrazione.

## Cosa fa

- **Rigido**: ogni video breve del social viene chiuso subito.
- **Tempo**: budget di minuti al giorno, indipendente per social.
- **Video**: numero massimo di video al giorno, indipendente per social; limite modificabile anche scrivendolo.
- **Social**: YouTube, TikTok, Instagram, Facebook e X si abilitano singolarmente.
- **Avviso**: overlay con il nome del social e il motivo.
- **Background**: notifica persistente “NoScroll attivo” e guardia foreground; se HyperOS ferma il servizio Accessibilità, NoScroll lo riaggancia da solo.
- **Statistiche**: blocchi, tempo, video, dettaglio per social e ultimi 7 giorni.

## Installazione APK

APK firmato: `dist/NoScroll-1.0.2.apk`.

```powershell
adb install -r "D:\NoScroll\dist\NoScroll-1.0.2.apk"
adb shell pm grant com.noscroll.app android.permission.WRITE_SECURE_SETTINGS
```

Il secondo comando abilita l’**auto-ripristino** dell’Accessibilità: se Android/HyperOS la disattiva dopo un aggiornamento o un riavvio, NoScroll prova a riattivarla da sola. Senza questo permesso resta il ripristino manuale con l’avviso rosso nell’app.

Oppure copia l’APK sul telefono e aprilo.

> Se hai installato una build **debug** o una versione precedente con firma diversa, disinstallala prima: Android non aggiorna APK con firme diverse.

### Android 13+

Le app installate fuori dal Play Store hanno le “restricted settings”. Per attivare l’Accessibilità:

1. Impostazioni → App → NoScroll → menu ⋮ → **Consenti impostazioni limitate**.
2. Impostazioni → Accessibilità → **NoScroll — blocco Shorts** → attiva.

## Attivazione

1. Apri NoScroll.
2. Tocca **Attiva Accessibilità**.
3. Attiva il servizio.
4. Concedi l’esenzione batteria (consigliata).
5. Apri YouTube e prova la tab Shorts: dovresti tornare alla Home con l’avviso.

## Come riconosce i video

Vedi `docs/PATTERNS.md`. In sintesi:

- YouTube: ID forti `reel_watch_fragment_root`, `reel_recycler`, `reel_watch_player`, `reel_player_page_container`, `reel_player_page`; esclusione video normali `watch_player`, `watch_list`.
- TikTok: `long_press_layout` a schermo pieno + pager verticale.
- Instagram Reels: `clips_viewer_view_pager`, `clips_media_component`, `clips_video_container`, `clips_single_media_component`.
- X: player full-screen `ImmersiveVideo`.
- Facebook: rilevamento strutturale Beta: ViewPager/RecyclerView a schermo pieno + SeekBar in basso; le view ID sono spesso offuscate.
- Stories Instagram/Facebook: superfici escluse quando riconoscibili; rilevamento Beta da calibrare.
- Soglia altezza: almeno 55% dello schermo; fallback Beta 80%.
- Fail open: nel dubbio non blocca.

## Build

Toolchain installata su D:

- JDK 21: `D:\Android\jdk-21\jdk-21.0.13.1+2`
- Android SDK: `D:\Android\sdk`
- Gradle cache: `D:\Android\gradle-home`

```powershell
$env:JAVA_HOME='D:\Android\jdk-21\jdk-21.0.13.1+2'
$env:ANDROID_HOME='D:\Android\sdk'
$env:GRADLE_USER_HOME='D:\Android\gradle-home'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

APK:

- debug: `app/build/outputs/apk/debug/app-debug.apk`
- release: `app/build/outputs/apk/release/app-release.apk`
- distribuzione: `dist/NoScroll-1.0.2.apk`

La firma release usa `keystore/noscroll-release.jks` e `keystore.properties`. Non condividere la keystore: serve per aggiornare l’app senza disinstallarla.

## Calibrazione su device

Con USB debugging:

```powershell
adb devices
adb shell dumpsys package com.google.android.youtube | Select-String versionName
adb shell uiautomator dump /sdcard/window.xml
adb pull /sdcard/window.xml
```

Schermate da catturare: Home, Shorts player, video lungo, ricerca, canale, transizione.

Per vedere l’ultimo ID matchato e i blocchi, usa:

```powershell
adb logcat -s NoScrollService NoScrollLeave
```

Riproduci un video e controlla i log di detection.

## Limiti noti

- **iOS**: non è possibile leggere la UI di altre app. Solo blocco totale di YouTube o web.
- **Scaffali Shorts**: restano visibili; aprirli porta al blocco.
- **Conteggio video**: ingresso + cambio pagina del pager (`collectionItemInfo.rowIndex`/`columnIndex`); per le app che emettono `TYPE_VIEW_SCROLLED` c'è il fallback con deduplica di 700 ms. Se un'app cambia struttura o non espone indici di pagina, il conteggio può richiedere calibrazione. In modalità Rigido e col limite Video il tentativo bloccato viene conteggiato (può mostrare 6/5).
- **Update delle app**: possono cambiare gli ID. I log mostrano ultimo target e ultimo match; `docs/PATTERNS.md` elenca i segnali noti.
- **Beta**: TikTok/Instagram/Facebook/X possono richiedere calibrazioni. Stories, live e feed possono comportarsi diversamente.
- **Rigido non è anti-manomissione**: l’utente può sempre disattivare l’Accessibilità dalle impostazioni Android.
- **Play Store**: le app che usano Accessibilità per bloccare altre app possono essere rifiutate. Questo progetto è pensato per sideload.

## Privacy

NoScroll dichiara `INTERNET` solo per il controllo aggiornamenti: contatta `api.github.com` e scarica l’APK della release, su richiesta. Non invia dati personali. L’Accessibilità è limitata ai package dei social supportati. Legge solo struttura delle view (ID, dimensioni, visibilità), non titoli, commenti o contenuti. Le statistiche restano in `SharedPreferences` locali.

## Crediti

- Design system: progetto **MyCar** (`D:\Manutenzione Auto`), token e componenti portati in Compose.
- Font **Geist** (SIL Open Font License).
- Icone **Material Symbols/Icons** (Apache 2.0).
- Pattern di detection verificati su catture pubbliche/community di YouTube 21.x e Android 17.
