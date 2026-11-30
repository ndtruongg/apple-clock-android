package com.appleclock.android.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.appleclock.android.ClockApplication
import com.appleclock.android.R
import io.github.d4viddf.hyperisland_kit.HyperAction
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.HyperPicture

/**
 * Dual-layer Live Activity builder targeting Xiaomi HyperOS 3 (Hyper Island):
 * 1. Android 16 Promoted Ongoing Notifications (Live Updates) with native chronometer & actions.
 * 2. Xiaomi HyperOS Focus / Hyper Island JSON payload (`miui.focus.param`) via hyperisland_kit.
 */
object HyperIslandHelper {

    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val KEY_MIUI_FOCUS_PARAM = "miui.focus.param"
    private const val PIC_KEY_TIMER = "pic_timer_icon"
    private const val PIC_KEY_STOPWATCH = "pic_stopwatch_icon"
    private const val IOS_ORANGE_INT = 0xFFFF9F0A.toInt()

    fun canPostLiveUpdates(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return runCatching { manager.canPostPromotedNotifications() }.getOrDefault(true)
    }

    fun openLiveUpdatesSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 36) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun buildTimerNotification(
        context: Context,
        title: String,
        subtitle: String,
        shortChipText: String,
        isRunning: Boolean,
        endTimeEpochMs: Long?,
        progressPercent: Int,
        contentIntent: PendingIntent,
        pauseResumeIntent: PendingIntent,
        cancelIntent: PendingIntent
    ): Notification {
        val pauseResumeLabel = if (isRunning) "Pause" else "Resume"

        val extras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
            attachHyperIslandExtras(
                context = context,
                businessKey = "apple_clock_timer",
                ticker = "$title · $shortChipText",
                title = title,
                content = subtitle,
                picKey = PIC_KEY_TIMER,
                picResId = R.drawable.ic_island_timer,
                isCountdown = true,
                isRunning = isRunning,
                referenceEpochMs = endTimeEpochMs,
                progressPercent = progressPercent,
                primaryAction = HyperAction(
                    key = "timer_toggle",
                    title = pauseResumeLabel,
                    pendingIntent = pauseResumeIntent,
                    actionIntentType = 2,
                    bgColor = if (isRunning) "#FF9F0A" else "#30D158",
                    titleColor = "#FFFFFF"
                ),
                secondaryAction = HyperAction(
                    key = "timer_cancel",
                    title = "Cancel",
                    pendingIntent = cancelIntent,
                    actionIntentType = 2,
                    bgColor = "#333333",
                    titleColor = "#FFFFFF"
                )
            )
        }

        val builder = NotificationCompat.Builder(context, ClockApplication.CHANNEL_LIVE_CLOCK)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(IOS_ORANGE_INT)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)
            .addAction(0, pauseResumeLabel, pauseResumeIntent)
            .addAction(0, "Cancel", cancelIntent)
            .addExtras(extras)

        if (isRunning && endTimeEpochMs != null) {
            builder
                .setShowWhen(true)
                .setWhen(endTimeEpochMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        val notification = builder.build()
        return applyApi36PromotedFields(
            context = context,
            fallback = notification,
            shortCriticalText = shortChipText,
            smallIconRes = R.drawable.ic_stat_timer,
            title = title,
            subtitle = subtitle,
            isRunning = isRunning,
            isCountdown = true,
            referenceEpochMs = endTimeEpochMs,
            contentIntent = contentIntent,
            action1Title = pauseResumeLabel,
            action1Intent = pauseResumeIntent,
            action2Title = "Cancel",
            action2Intent = cancelIntent,
            extras = extras
        )
    }

    fun buildStopwatchNotification(
        context: Context,
        title: String,
        subtitle: String,
        shortChipText: String,
        isRunning: Boolean,
        startEpochMs: Long,
        contentIntent: PendingIntent,
        lapOrResetIntent: PendingIntent,
        stopOrResumeIntent: PendingIntent
    ): Notification {
        val leftLabel = if (isRunning) "Lap" else "Reset"
        val rightLabel = if (isRunning) "Stop" else "Resume"

        val extras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
            attachHyperIslandExtras(
                context = context,
                businessKey = "apple_clock_stopwatch",
                ticker = "$title · $shortChipText",
                title = title,
                content = subtitle,
                picKey = PIC_KEY_STOPWATCH,
                picResId = R.drawable.ic_island_stopwatch,
                isCountdown = false,
                isRunning = isRunning,
                referenceEpochMs = startEpochMs,
                progressPercent = null,
                primaryAction = HyperAction(
                    key = "sw_toggle",
                    title = rightLabel,
                    pendingIntent = stopOrResumeIntent,
                    actionIntentType = 2,
                    bgColor = if (isRunning) "#FF453A" else "#30D158",
                    titleColor = "#FFFFFF"
                ),
                secondaryAction = HyperAction(
                    key = "sw_lap_reset",
                    title = leftLabel,
                    pendingIntent = lapOrResetIntent,
                    actionIntentType = 2,
                    bgColor = "#333333",
                    titleColor = "#FFFFFF"
                )
            )
        }

        val builder = NotificationCompat.Builder(context, ClockApplication.CHANNEL_LIVE_CLOCK)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(IOS_ORANGE_INT)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(contentIntent)
            .addAction(0, leftLabel, lapOrResetIntent)
            .addAction(0, rightLabel, stopOrResumeIntent)
            .addExtras(extras)

        if (isRunning) {
            builder
                .setShowWhen(true)
                .setWhen(startEpochMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(false)
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        val notification = builder.build()
        return applyApi36PromotedFields(
            context = context,
            fallback = notification,
            shortCriticalText = shortChipText,
            smallIconRes = R.drawable.ic_stat_timer,
            title = title,
            subtitle = subtitle,
            isRunning = isRunning,
            isCountdown = false,
            referenceEpochMs = if (isRunning) startEpochMs else null,
            contentIntent = contentIntent,
            action1Title = leftLabel,
            action1Intent = lapOrResetIntent,
            action2Title = rightLabel,
            action2Intent = stopOrResumeIntent,
            extras = extras
        )
    }

    /**
     * On Android 16 (API 36), uses platform Notification.Builder directly so `setShortCriticalText`
     * + `android.requestPromotedOngoing` + native Chronometer satisfy `hasPromotableCharacteristics()`
     * for HyperOS 3 Hyper Island & Android 16 Live Updates.
     */
    private fun applyApi36PromotedFields(
        context: Context,
        fallback: Notification,
        shortCriticalText: String,
        smallIconRes: Int,
        title: String,
        subtitle: String,
        isRunning: Boolean,
        isCountdown: Boolean,
        referenceEpochMs: Long?,
        contentIntent: PendingIntent,
        action1Title: String,
        action1Intent: PendingIntent,
        action2Title: String,
        action2Intent: PendingIntent,
        extras: Bundle
    ): Notification {
        if (Build.VERSION.SDK_INT < 36) return fallback

        return runCatching {
            val builder = Notification.Builder(context, ClockApplication.CHANNEL_LIVE_CLOCK)
                .setSmallIcon(smallIconRes)
                .setColor(IOS_ORANGE_INT)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(
                    if (isCountdown) Notification.CATEGORY_PROGRESS else Notification.CATEGORY_STOPWATCH
                )
                .setContentIntent(contentIntent)
                .addAction(Notification.Action.Builder(null, action1Title, action1Intent).build())
                .addAction(Notification.Action.Builder(null, action2Title, action2Intent).build())
                .addExtras(extras)

            if (isRunning && referenceEpochMs != null) {
                builder
                    .setShowWhen(true)
                    .setWhen(referenceEpochMs)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(isCountdown)
                    .setShortCriticalText(shortCriticalText)
            } else {
                builder
                    .setShowWhen(false)
                    .setUsesChronometer(false)
                    .setShortCriticalText(shortCriticalText)
            }

            builder.build()
        }.getOrDefault(fallback)
    }

    private fun Bundle.attachHyperIslandExtras(
        context: Context,
        businessKey: String,
        ticker: String,
        title: String,
        content: String,
        picKey: String,
        picResId: Int,
        isCountdown: Boolean,
        isRunning: Boolean,
        referenceEpochMs: Long?,
        progressPercent: Int?,
        primaryAction: HyperAction,
        secondaryAction: HyperAction
    ) {
        runCatching {
            val picture = HyperPicture(picKey, context, picResId)
            val hiBuilder = HyperIslandNotification.Builder(context, businessKey, ticker)
                .setEnableFloat(false)
                .setShowNotification(true)
                .setReopen(true)
                .setBaseInfo(
                    title = title,
                    content = content,
                    pictureKey = picKey
                )
                .addPicture(picture)
                .addAction(primaryAction)
                .addAction(secondaryAction)

            if (isCountdown && progressPercent != null) {
                hiBuilder.setSmallIslandCircularProgress(
                    picKey,
                    progressPercent.coerceIn(0, 100),
                    "#FF9F0A",
                    "#332005",
                    true
                )
            } else {
                hiBuilder.setSmallIsland(picKey)
            }

            if (isRunning && referenceEpochMs != null) {
                if (isCountdown) {
                    hiBuilder.setBigIslandCountdown(referenceEpochMs, picKey)
                } else {
                    hiBuilder.setBigIslandCountUp(referenceEpochMs, picKey)
                }
            }

            putAll(hiBuilder.buildResourceBundle())
            putString(KEY_MIUI_FOCUS_PARAM, hiBuilder.buildJsonParam())
        }
    }
}
