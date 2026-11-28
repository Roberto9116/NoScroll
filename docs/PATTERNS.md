# Pattern detector Shorts

File principale: `app/src/main/java/com/noscroll/app/service/ShortsDetector.kt`.

## ID forti

Presenza + visibilità + altezza ≥ 55% dello schermo.

| ID | Ruolo |
|---|---|
| `reel_watch_fragment_root` | root del fragment Shorts |
| `reel_recycler` | pager verticale |
| `reel_watch_player` | player Shorts |
| `reel_player_page_container` | pagina corrente |
| `reel_player_page` | alias legacy |

## ID medi

Servono solo come conferma strutturale. `reel_a11y_controls` o `reel_player_overlay_root` devono essere a schermo quasi pieno.

| ID | Ruolo |
|---|---|
| `reel_a11y_controls` | controlli accessibilità Shorts |
| `reel_next_reel_button` | pulsante Short successivo |
| `reel_play_pause_button` | play/pausa Shorts |
| `reel_player_overlay_root` | overlay player |
| `reel_player_footer_container` | footer player |
| `reel_player_underlay` | sotto-player |
| `reel_watch_refresher` | refresh del pager |
| `reel_scrim_shorts_while_top` | scrim superiore Shorts |
| `reel_scrim_shorts_while_bottom_gradient` | scrim inferiore Shorts |

## Esclusioni obbligatorie

| ID | Motivo |
|---|---|
| `watch_player` | video lungo |
| `watch_list` | watch page |
| `reel_time_bar` | esiste anche nel player normale: mai da solo |
| `shorts_shelf` | scaffale nel feed |
| `reel_shelf` | scaffale nel feed |
| `shorts_grid` | griglia canale |
| `shorts_video_cell` | cella griglia |
| `inline_shorts` | anteprima inline |

## Fallback strutturale

- `RecyclerView` / `ViewPager2` verticale ≥ 65% schermo.
- `SurfaceView` / `TextureView` ≥ 55% schermo.
- Almeno 2 segnali medi, oppure 1 segnale medio + pager + surface.
- Un ID forte `reel_*` a schermo pieno vince sul veto `watch_player`.
- Veto `watch_player` / `watch_list` solo se il nodo è a schermo pieno (≥ 55%). Un miniplayer non basta.
- Se è visibile solo uno scaffale, non blocca.

## Uscita

`LeaveController.kt`:

1. Back.
2. 700 ms: se ancora Shorts, Back.
3. 700 ms: click prima tab cliccabile nella `pivot_bar`, saltando quelle con label “Shorts”.
4. 700 ms: `GLOBAL_ACTION_HOME`.
5. Guardia: debounce 1,2 s; nessuna pausa cieca di 30 s. Se il root è nullo o è l’overlay NoScroll, non dichiarare l’uscita riuscita: riprova.

## Conteggio video

Il contatore Video non dipende solo da `TYPE_VIEW_SCROLLED`: YouTube Shorts spesso non emette quell'evento.

- **Ingresso**: ogni nuova sessione Shorts conta 1 video.
- **YouTube**: `reel_recycler` → figlio visibile con `collectionItemInfo` e altezza ≥ 55% schermo; si usa `rowIndex` (o `columnIndex`). Il cambio indice conta 1 video. Verificato su YouTube 21.46.522: ingresso 1 + 3 swipe = 4.
- **Altre app**: fallback generico su `collectionItemInfo`; se non c'è, resta il fallback `TYPE_VIEW_SCROLLED`.
- **Deduplica**: un cambio pagina e un evento scroll della stessa gesture contano una volta sola (`SWIPE_COUNT_DEDUPE_MS = 700`). Dopo un blocco, i conteggi sono soppressi per `BLOCK_SUPPRESS_MS = 1600`.
- **Limite Video**: il limite viene valutato prima dell'incremento, poi il video viene sempre conteggiato. Quindi il limite consente esattamente `dailyVideos` video; il tentativo bloccato viene conteggiato (può mostrare 6/5). In Rigido ogni tentativo bloccato viene conteggiato.

## Social Beta

| App | Segnali forti | Esclusioni / note |
|---|---|---|
| TikTok | `long_press_layout` full-screen | pager `ViewPager` full-screen; profilo senza overlay |
| Instagram | `clips_viewer_view_pager`, `clips_media_component`, `clips_video_container`, `clips_single_media_component` | Stories: esclusione `reel_viewer`, `story_viewer`, `stories_viewer` |
| Facebook | nessun ID stabile | ViewPager + RecyclerView full-screen + SeekBar in basso |
| X | `ImmersiveVideo` | solo player full-screen, non la timeline |

Per i Beta il detector usa un fallback strutturale:

- video `SurfaceView`/`TextureView` a schermo pieno (≥ 80%);
- pager/lista verticale a schermo pieno;
- SeekBar/ProgressBar in basso per Facebook;
- nessun testo localizzato.

Il badge Beta indica che gli ID possono cambiare. Usa `adb logcat -s NoScrollService` per vedere target e ultimo match.

## Quando YouTube cambia

1. Apri NoScroll e riproduci il problema; controlla `adb logcat -s NoScrollService`.
2. Confronta `lastMatch` con gli ID qui sopra.
3. Cattura un dump: `adb shell uiautomator dump`.
4. Aggiungi l’ID nuovo a `STRONG_IDS` o `MEDIUM_IDS`.
5. Aggiorna questo file e ricompila.

Non usare testo visibile (“Shorts”) per il detector: è localizzato.
