# Pubblicazione su Google Play

Il codice è pronto. Qui c'è quello che va fatto **a mano**, fuori dal repo: account, chiavi,
campi da compilare in Play Console.

## 1. Firma e chiave

La CI firma con il keystore dei secret `MIOTRENO_*` (vedi README, Creare una release): lo
stesso che firma gli APK su GitHub Releases.

**Usa quella stessa chiave come chiave di firma dell'app su Play.** Alla creazione dell'app,
in Play App Signing scegli "Usa una chiave esistente" e carica il keystore con lo strumento
PEPK che la console indica. Così APK di GitHub e versione Play hanno la stessa firma e chi ha
installato da GitHub riceve gli aggiornamenti dal Play sopra la sua installazione. Se invece
lasci generare la chiave a Google, le due versioni non si aggiornano l'una sull'altra: chi
passa dall'una all'altra deve disinstallare (e perde storico e preferenze).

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

Testi in `fastlane/metadata/android/it-IT/`, nel formato di `fastlane supply`: si incollano a
mano in Play Console. Solo italiano, come l'app.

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

L'icona 512×512 si esporta da Android Studio (Image Asset) o dal launcher icon. Niente marchi o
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

Dopo il primo `.aab` caricato a mano, ogni tag `v*` carica il bundle anche su Play, nella
traccia **test interno** (lo step si salta se il secret manca). Da lì si promuove a mano.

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

## Da fare (solo tu)

- [ ] Account Google Play Console (25 USD una tantum, verifica dell'identità)
- [ ] Attivare GitHub Pages: Settings → Pages → branch `master`, cartella `/docs`
- [ ] Creare l'app in Play Console; Play App Signing con la chiave esistente (sezione 1)
- [ ] Compilare dichiarazioni e scheda (sezioni 3–5), caricare grafica
- [ ] Tag `v*` → scaricare l'`.aab` dalla GitHub Release
- [ ] Caricarlo in **test interno**, installarlo dal Play, riverificare notifiche e Live Update
- [ ] Test chiuso con 12 tester per 14 giorni, poi richiesta di produzione
