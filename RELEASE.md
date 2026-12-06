# Pubblicazione su Google Play

Il codice è pronto. Qui c'è quello che va fatto **a mano**, fuori dal repo: account, chiavi,
campi da compilare in Play Console.

## 1. Firma e chiave

La CI firma con il keystore dei secret `MIOTRENO_*` (vedi README, Creare una release): lo
stesso che firma gli APK su GitHub Releases.

**Scelta fatta (6 dicembre 2026):** su Play la chiave di firma dell'app la genera e la custodisce
Google, con firma post-quantistica (beta). Il keystore dei secret è solo la **chiave di
caricamento** (se si perde, da Play Console si chiede la reimpostazione). Conseguenza: APK di
GitHub e versione Play hanno firme diverse e non si aggiornano a vicenda; chi passa dall'uno
all'altro deve disinstallare (e perde storico e preferenze).

Il keystore e le password vanno conservati fuori dal repo, in un password manager.

## 2. Cosa carichi

L'Android App Bundle (`.aab`), non l'APK: Play lo richiede per le app nuove. Un tag `v*` lo
produce in CI e lo allega alla GitHub Release accanto all'APK (`MioTreno-vX.Y.Z.aab`).
`versionCode` è il numero di run della CI, quindi cresce sempre da solo.

In locale, con le variabili `MIOTRENO_*` esportate:

```sh
./gradlew bundleRelease -PversionName=1.2.0 -PversionCode=NN
# app/build/outputs/bundle/release/app-release.aab
```

`versionCode` deve superare quello di ogni bundle già caricato, anche quelli dalla CI.

## 3. Informativa privacy

URL: **https://axpico.github.io/MioTreno/privacy** (sorgente `docs/privacy.md`, servita da
GitHub Pages dal branch `master`, cartella `/docs`). Va incollato nel campo "Informativa sulla
privacy" di Play Console.

Se cambi qualcosa che tocca i dati trattati, aggiorna `docs/privacy.md` **e** la data in cima.

## 4. Scheda Play Store: testi e grafica

Testi e grafica in `fastlane/metadata/android/it-IT/`, nel formato di `fastlane supply`: la CI
li carica su Play da sola (sezione 6). Solo italiano, come l'app.

| Campo Play Console | File | Limite |
|---|---|---|
| Nome app | `title.txt` | 30 |
| Descrizione breve | `short_description.txt` | 80 |
| Descrizione completa | `full_description.txt` | 4000 |
| Note di rilascio | `changelogs/default.txt` | 500 |

**Categoria**: Viaggi e info locali. **Tag**: trasporti pubblici, treni.

Grafica (telefono collegato via adb):

```sh
python3 scripts/store_screenshots.py      # catture reali in build/store-screenshots/
python3 scripts/store_grafiche.py         # schermate 1080×1920 e feature graphic 1024×500
```

Le schermate finiscono in `images/phoneScreenshots/`, il banner in `images/featureGraphic.png`.
L'icona dello store, `images/icon.png` (512×512), **non** segue da sola il launcher icon: se cambi
`ic_launcher`, riesportala da Android Studio (Image Asset) e sovrascrivila. Niente marchi o
loghi FS/Trenitalia nella grafica: è il modo più rapido per farsi rimuovere.

## 5. Dichiarazioni obbligatorie in Play Console

Vanno dichiarate come sono davvero: una data safety sbagliata è motivo di rimozione, non
un dettaglio burocratico. Risposte pronte, sezione per sezione:

**Accesso all'app** — Tutte le funzionalità sono disponibili senza restrizioni (niente login).

**Annunci** — No, l'app non contiene annunci.

**Classificazione dei contenuti (IARC)** — Categoria "Utilità, produttività, comunicazione o
altro". Rispondi **No** a violenza, sesso, linguaggio, sostanze, gioco d'azzardo; **No** a
interazione tra utenti, condivisione di posizione con altri utenti, acquisti digitali.
Esito atteso: PEGI 3 / Everyone.

**Pubblico di destinazione** — 13+. Non rivolta ai minori: evita gli obblighi della policy
Famiglie.

**Sicurezza dei dati (Data safety)**
- Raccolta o condivisione di dati utente: **No** — la posizione è trattata solo sul
  dispositivo e non lascia il telefono.
- Crittografia in transito: le richieste a ViaggiaTreno sono HTTP perché l'API non
  offre HTTPS, ma non trasportano dati personali.
- Possibilità di chiedere la cancellazione: **Non applicabile** (nessun account, nessun dato
  sui server dello sviluppatore; si cancella tutto disinstallando).
- **Posizione approssimativa** — trattata solo sul dispositivo (spunta "elaborati
  temporaneamente" se la console chiede comunque di dichiararla), **non condivisa**,
  **facoltativa**, scopo: Funzionalità dell'app.
- Nessun'altra categoria: niente nome, email, contatti, foto, messaggi, dati finanziari o
  sanitari.

**Informativa privacy** — https://axpico.github.io/MioTreno/privacy

**App governativa / notizie / sanitaria / finanziaria** — No a tutte.

**Contatto sviluppatore** — ale@picone.it (la stessa dell'informativa).

**App non ufficiale** — il disclaimer "non affiliata a Trenitalia/RFI/FS" è nell'app
(Impostazioni), nel README, nell'informativa e in fondo a `full_description.txt`.


**Foreground service** — l'app dichiara `FOREGROUND_SERVICE_DATA_SYNC` (il tracciamento della
corsa seguita, tramite WorkManager). Play Console chiede di giustificarlo in "Contenuti
dell'app → Autorizzazioni per i servizi in primo piano": scopo "aggiornare la posizione del
treno seguito e le fermate mancanti nella notifica", con un breve video della funzione.

## 6. Aggiornamenti automatici su Play

Con il secret `PLAY_SERVICE_ACCOUNT_JSON` (sotto) la CI carica su Play da sola:

| Cosa cambi | Cosa serve | Cosa succede |
|---|---|---|
| Codice, icona dell'app, risorse | tag `v*` (`git tag v1.3.0 && git push --tags`) | `.aab` nel **test chiuso (Alpha)**, con scheda e `changelogs/default.txt` (`ci.yml`) |
| Testi o grafica della scheda | push su master in `fastlane/metadata/` | solo la scheda (`play-store.yml`) |

Un push su master senza tag **non** pubblica l'app: la versione la decide il tag. Ogni modifica
passa comunque dalla revisione di Google prima di essere visibile. Per la produzione si promuove
a mano da Play Console (dopo il test chiuso, vedi sotto). Aggiorna `changelogs/default.txt`
prima del tag: sono le note che vedono i tester.

Una volta sola:

1. Google Cloud Console, progetto qualsiasi: abilita "Google Play Android Developer API",
   crea un service account e una chiave JSON.
2. Play Console → Utenti e autorizzazioni → Invita utente: l'email del service account, con
   accesso all'app MioTreno e il permesso "Rilascia app nei canali di test".
3. Nei secret del repo: `PLAY_SERVICE_ACCOUNT_JSON` con il contenuto del JSON
   (`gh secret set PLAY_SERVICE_ACCOUNT_JSON < chiave.json`), poi cancella il file.

## Account sviluppatore personale: test chiuso obbligatorio

Gli account personali creati dopo novembre 2023 non possono andare subito in produzione: serve
un **test chiuso con almeno 12 tester iscritti per 14 giorni di fila**, poi si chiede l'accesso
alla produzione. Conviene iniziare subito a raccogliere i tester (email Google).

## Stato (6 dicembre 2026)

- [x] Account Play Console, GitHub Pages, app creata, firma di Google (PQ)
- [x] Dichiarazioni, classificazione PEGI 3, scheda e grafica
- [x] 1.2.0 approvata e attiva in test chiuso (Alpha, solo Italia): iscrizione tester su https://play.google.com/apps/testing/it.picone.miotreno
- [x] Secret `PLAY_SERVICE_ACCOUNT_JSON` (service account `github-play@miotreno-play`, progetto Cloud `miotreno-play`)
- [ ] 12 tester nella lista "MioTreno" per 14 giorni, poi richiesta di produzione
