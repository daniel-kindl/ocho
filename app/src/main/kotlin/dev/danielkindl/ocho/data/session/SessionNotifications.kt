package dev.danielkindl.ocho.data.session

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.danielkindl.ocho.MainActivity
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatCountdown
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionSnapshot
import dev.danielkindl.ocho.domain.model.SessionStatus
import javax.inject.Inject
import javax.inject.Singleton

/** Notification channel carrying the ongoing session. */
const val SESSION_CHANNEL_ID = "session"

/** Notification id for the ongoing session. Constant: only one session runs at a time. */
const val SESSION_NOTIFICATION_ID = 1

/**
 * Builds the ongoing session notification.
 *
 * This is the workout's face when the app is not on screen, so it has to answer the
 * same question the session screen does: what am I doing, and for how much longer.
 * It carries transport controls too, because reaching them should not require
 * unlocking and reopening the app mid-set.
 */
@Singleton
class SessionNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * Registers the channel. Safe to call repeatedly.
     *
     * Importance is LOW deliberately: the app already owns audio and haptics, and a
     * channel that made its own sound would double every cue.
     */
    fun ensureChannel() {
        val channel = NotificationChannel(
            SESSION_CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** Builds the notification for [snapshot], or a neutral placeholder if none is running. */
    fun build(snapshot: SessionSnapshot?): Notification {
        val builder = NotificationCompat.Builder(context, SESSION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            // Visible on the lock screen: mid-workout the phone is usually locked,
            // and that is exactly when the remaining time is worth reading.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)

        if (snapshot == null) {
            return builder.setContentTitle(context.getString(R.string.app_name)).build()
        }

        val paused = snapshot.status == SessionStatus.Paused
        builder.setContentTitle(title(snapshot, paused))
        builder.setContentText(remainingMillis(snapshot).formatCountdown())

        if (snapshot.isActive) {
            builder.addAction(
                if (paused) R.drawable.ic_play else R.drawable.ic_pause,
                context.getString(
                    if (paused) R.string.notification_action_resume
                    else R.string.notification_action_pause,
                ),
                servicePendingIntent(
                    if (paused) SessionService.ACTION_RESUME else SessionService.ACTION_PAUSE
                ),
            )
            builder.addAction(
                R.drawable.ic_square,
                context.getString(R.string.notification_action_stop),
                servicePendingIntent(SessionService.ACTION_STOP),
            )
        }

        return builder.build()
    }

    /** The count-in runs before the engine, so it reports its time in a field of its own. */
    private fun remainingMillis(snapshot: SessionSnapshot): Long =
        if (snapshot.status == SessionStatus.CountingDown) {
            snapshot.countdownSecondsRemaining * MILLIS_PER_SECOND
        } else {
            snapshot.remainingInPhaseMillis
        }

    private fun title(snapshot: SessionSnapshot, paused: Boolean): String {
        val phase = context.getString(snapshot.phase.labelRes())
        val round = if (snapshot.totalRounds > 0) {
            context.getString(
                R.string.notification_round_progress,
                snapshot.currentRound,
                snapshot.totalRounds,
            )
        } else {
            null
        }
        return when {
            paused && round != null -> context.getString(
                R.string.notification_phase_paused_with_round,
                phase,
                round,
            )
            paused -> context.getString(R.string.notification_phase_paused, phase)
            round != null -> context.getString(R.string.notification_phase_with_round, phase, round)
            else -> phase
        }
    }

    private fun Phase.labelRes(): Int = when (this) {
        Phase.PREPARE -> R.string.phase_prepare
        Phase.WORK -> R.string.phase_work
        Phase.REST -> R.string.phase_rest
        Phase.COMPLETE -> R.string.phase_complete
    }

    // Both factories set the destination with setClass rather than the two-argument
    // Intent(Context, Class) constructor. The two are the same assignment — the
    // constructor's whole body is the ComponentName setClass builds — but only the
    // setter form is legible to CodeQL, whose explicit-intent check matches the
    // setClass/setClassName/setComponent/setPackage names directly and otherwise
    // looks for a Java class literal it does not find in Kotlin's `X::class.java`.
    // Written the obvious way, these read as component-less intents wrapped in a
    // PendingIntent and handed to whoever receives the notification, which is a real
    // vulnerability and is why the query is worth keeping quiet honestly.
    //
    // FLAG_IMMUTABLE is passed alone. FLAG_UPDATE_CURRENT was dropped as a no-op:
    // it refreshes the extras of a matching PendingIntent, these carry none, and
    // PendingIntent matching ignores extras regardless.
    private fun openAppIntent(): PendingIntent {
        val intent = Intent()
        intent.setClass(context, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun servicePendingIntent(action: String): PendingIntent {
        val intent = Intent()
        intent.setClass(context, SessionService::class.java)
        intent.action = action
        return PendingIntent.getService(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
