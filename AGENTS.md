# AGENTS.md

Istruzioni per agenti (Claude Code, Codex, Copilot…) che lavorano su MioTreno. Dettagli completi
in `RELEASE.md` e `README.md`.

## Cosa arriva su Google Play, e quando

| Cosa cambi | Cosa fai | Risultato |
|---|---|---|
| Codice, icona dell'app, risorse | `git tag v1.3.0 && git push origin v1.3.0` | Il nuovo `.aab` va nel **test chiuso (Alpha)**, insieme a testi, immagini e `changelogs/default.txt` (`.github/workflows/ci.yml`) |
| Testi o immagini della scheda | push su master in `fastlane/metadata/` | Si aggiorna solo la scheda, senza una nuova versione dell'app (`.github/workflows/play-store.yml`) |
| Codice, con un push senza tag | – | **Non** viene pubblicato: la versione la decide il tag |

- Ogni modifica passa dalla revisione di Google prima di essere visibile.
- La produzione è sempre un passaggio manuale in Play Console: la CI non ha il permesso.
- Finché Google non approva la prima revisione l'app è "bozza": la CI carica la release come
  draft e avvisa; va avviata a mano in Play Console (Test chiusi - Alpha).
- `versionName` viene dal tag (`v1.3.0` → `1.3.0`), `versionCode` dal numero di run della CI.
  Non toccarli in `build.gradle.kts`.

## Prima di un tag

1. Aggiorna `fastlane/metadata/android/it-IT/changelogs/default.txt` (max 500 caratteri,
   italiano): sono le note che vedono i tester.
2. Se l'app cambia aspetto, rigenera la grafica con il telefono collegato via adb:
   `python3 scripts/store_screenshots.py && python3 scripts/store_grafiche.py`
   (scrive in `fastlane/metadata/android/it-IT/images/`).
3. Se cambi `ic_launcher`, riesporta a mano `images/icon.png` (512×512): non si aggiorna da sola.
4. Se cambiano i dati trattati, aggiorna `docs/privacy.md` (e la data in cima) e la Data safety
   in Play Console.

## Limiti dei file della scheda (`fastlane/metadata/android/it-IT/`)

`title.txt` 30 caratteri, `short_description.txt` 80, `full_description.txt` 4000,
`changelogs/default.txt` 500. Niente marchi o loghi FS/Trenitalia nella grafica.

## Segreti

- Secret del repo: `MIOTRENO_KEYSTORE_*` (chiave di upload) e `PLAY_SERVICE_ACCOUNT_JSON`
  (service account `github-play@miotreno-play.iam.gserviceaccount.com`).
- Non leggerne né stamparne il valore. Nei workflow li vede solo lo step che li usa.
- Sul Play l'app è firmata dalla chiave di Google (post-quantistica): l'APK della GitHub Release
  non si installa sopra la versione del Play, e viceversa.
