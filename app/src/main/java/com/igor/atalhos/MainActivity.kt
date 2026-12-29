package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)
    private var showSettings by mutableStateOf(false)
    private var signInMessage by mutableStateOf<String?>(null)
    private var notifBadgesEnabled by mutableStateOf(true)
    private var notifListenerGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GreetingAlarms.schedule(this)
        YearAlarms.schedule(this)
        notifBadgesEnabled = NotificationBadges.isEnabled(this)
        notifListenerGranted = NotificationBadges.isListenerEnabled(this)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                notifBadgesEnabled = NotificationBadges.isEnabled(this@MainActivity)
                notifListenerGranted = NotificationBadges.isListenerEnabled(this@MainActivity)
                tick++
            }
        }

        setContent {
            val t = tick
            val mode by produceState(ThemeMode.SISTEMA, t) { value = Store.theme(this@MainActivity) }
            val tip by produceState(true, t) { value = Store.tipVisible(this@MainActivity) }
            val account = Auth.current()
            val photo by produceState<ImageBitmap?>(null, account?.photoUrl) {
                value = account?.photoUrl?.let { loadPhoto(it) }
            }
            BackHandler(enabled = showSettings) { showSettings = false }
            AtalhosTheme(mode) {
                if (showSettings) {
                    SettingsScreen(
                        onBack = { showSettings = false },
                        notifBadgesEnabled = notifBadgesEnabled,
                        notifListenerGranted = notifListenerGranted,
                        onToggleNotifBadges = { enabled ->
                            notifBadgesEnabled = enabled
                            NotificationBadges.setEnabled(this@MainActivity, enabled)
                            lifecycleScope.launch {
                                Widgets.updateShortcuts(this@MainActivity)
                                tick++
                            }
                        },
                        onOpenNotificationAccess = { openNotificationAccess() },
                        theme = mode,
                        onTheme = { m ->
                            lifecycleScope.launch {
                                Store.setTheme(this@MainActivity, m)
                                Widgets.updateAll(this@MainActivity)
                                tick++
                            }
                        },
                        account = account,
                        accountPhoto = photo,
                        onSignIn = {
                            lifecycleScope.launch {
                                signInMessage = Auth.signIn(this@MainActivity)
                                tick++
                            }
                        },
                        onSignOut = {
                            Auth.signOut()
                            signInMessage = null
                            tick++
                        },
                        signInMessage = signInMessage,
                    )
                } else {
                    val rows by produceState(emptyList<WidgetRow>(), t, mode, notifBadgesEnabled) { value = loadRows(mode) }
                    MainContent(
                        rows = rows,
                        theme = mode,
                        onTheme = {},
                        onChange = { id ->
                            startActivity(Intent(this, PickerActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        },
                        onChangeIcon = { id ->
                            startActivity(Intent(this, IconPickerActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        },
                        onEditFrase = { id ->
                            startActivity(Intent(this, FraseActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        },
                        onMono = { id, mono ->
                            lifecycleScope.launch {
                                val cur = Store.get(this@MainActivity, id) ?: return@launch
                                val cfg = cur.copy(mono = mono)
                                Store.set(this@MainActivity, id, cfg)
                                Widgets.update(this@MainActivity, id, cfg)
                                tick++
                            }
                        },
                        onLockSettings = {
                            try {
                                startActivity(Intent("android.settings.LOCK_SCREEN_SETTINGS"))
                            } catch (_: Exception) {
                                startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        },
                        onPinHome = {
                            val mgr = AppWidgetManager.getInstance(this)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(ComponentName(this, HomeShortcut1x1::class.java), null, null)
                            }
                        },
                        showTip = tip,
                        onDismissTip = {
                            lifecycleScope.launch {
                                Store.setTipVisible(this@MainActivity, false)
                                tick++
                            }
                        },
                        onOpenSettings = { showSettings = true },
                    )
                }
            }
        }
    }

    private fun openNotificationAccess() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private suspend fun loadRows(mode: ThemeMode): List<WidgetRow> = withContext(Dispatchers.Default) {
        val src = Apps.source(this@MainActivity)
        val theme = mode.resolve(isNight(this@MainActivity))
        val greet = Store.greetingState(this@MainActivity)
        Widgets.placed(this@MainActivity).map { (id, kind) ->
            val cfg = Store.get(this@MainActivity, id)
            val label = cfg?.pkg?.let { src.label(it) }
            val notifCount = if (kind.isShortcut) NotificationBadges.badgeCount(this@MainActivity, cfg?.pkg) else 0
            val rawIcon = cfg?.let { WidgetRenderer.iconBitmap(this@MainActivity, it, theme, 96, kind.home) }
            val icon = rawIcon?.let { NotificationBadgeRenderer.overlay(it, notifCount, kind.home) }?.asImageBitmap()
            WidgetRow(
                id = id,
                kind = kind.title,
                label = label,
                icon = icon,
                mono = cfg?.mono ?: false,
                isFrase = kind.frase,
                frase = cfg?.frase,
                isSaudacao = kind.saudacao,
                greeting = if (kind.saudacao) greet.text else null,
                isYear = kind.year,
                yearText = if (kind.year) yearProgress(When.now().toLocalDate()).lockText else null,
                isLock = !kind.home,
                notifCount = notifCount,
            )
        }
    }

    private suspend fun loadPhoto(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            URL(url).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: Exception) { null }
    }
}
