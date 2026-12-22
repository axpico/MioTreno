package it.picone.miotreno.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import it.picone.miotreno.Deps
import it.picone.miotreno.data.rilevanteOggiODomani
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

private const val LAVORO_AVVISO = "avviso-treno"
private const val KEY_NUMERO = "numero"

/**
 * Avvisa solo per la corsa seguita: con il prossimo treno qualsiasi suonava tutto il giorno.
 *
 * Il periodico può girare solo ogni 15 minuti, che non basta per centrare "N minuti prima".
 * Quindi qui si guarda solo quando parte la corsa e si schedula un one-shot all'orario
 * calcolato. Niente allarmi esatti: non serve la precisione al secondo.
 */
class NotificaWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Deps.init(applicationContext)
        val imp = Deps.impostazioni.flow.first()
        val seguito = Deps.impostazioni.seguito.first()
        val wm = WorkManager.getInstance(applicationContext)
        val codDestinazione = imp.stazioneDestinazione
        if (!imp.notifiche || seguito == null || codDestinazione == null) {
            wm.cancelUniqueWork(LAVORO_AVVISO)
            fermaLiveUpdate(applicationContext)
            rimuoviNotificaTreno(applicationContext)
            return Result.success()
        }

        val stazione = Deps.stazione.risolvi(usaUltimaNota = true) ?: return Result.success()
        val treno = runCatching { Deps.repository.prossimiTreni(stazione.codici, codDestinazione, seguito = seguito) }
            .getOrNull()?.firstOrNull { it.numeroTreno == seguito.numeroTreno } ?: return Result.success()

        if (treno.cancellato) {
            wm.cancelUniqueWork(LAVORO_AVVISO)
            fermaLiveUpdate(applicationContext)
            mostraNotificaTreno(
                applicationContext, treno,
                minuti = treno.minutiAllaPartenza(System.currentTimeMillis()),
                stazione = stazione.nome,
                sciopero = Deps.repository.scioperiInCache().rilevanteOggiODomani()
                    .takeIf { imp.avvisiSciopero },
                destinazioneNome = Deps.repository.nomeStazione(codDestinazione) ?: "destinazione",
            )
            return Result.success()
        }

        val avvisoAlle = treno.orarioPartenzaMs + treno.ritardoMinuti * 60_000L -
            imp.anticipoMinuti * 60_000L
        val ritardoMs = avvisoAlle - System.currentTimeMillis()

        // già dentro la finestra (o in viaggio): tracking subito, senza aspettare un altro giro
        if (ritardoMs <= 0) {
            avviaLiveUpdate(applicationContext)
            return Result.success()
        }

        wm.enqueueUniqueWork(
            LAVORO_AVVISO,
            ExistingWorkPolicy.REPLACE,
            // niente setExpedited: WorkManager lancia un'eccezione se c'è anche un ritardo iniziale
            OneTimeWorkRequestBuilder<AvvisoTrenoWorker>()
                .setInitialDelay(ritardoMs, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putInt(KEY_NUMERO, treno.numeroTreno).build())
                .build(),
        )
        return Result.success()
    }
}

/** Lo scatto all'orario calcolato: i dati freschi li legge il tracking al primo giro. */
class AvvisoTrenoWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Deps.init(applicationContext)
        val seguito = Deps.impostazioni.seguito.first()?.numeroTreno
        if (Deps.impostazioni.flow.first().notifiche && seguito == inputData.getInt(KEY_NUMERO, -1)) {
            avviaLiveUpdate(applicationContext)
        }
        return Result.success()
    }
}
