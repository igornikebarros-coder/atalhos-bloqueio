package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)
    private var signInMessage by mutableStateOf<String?>(null)
    private var healthSnapshot by mutableStateOf(HealthSnapshot())
    private var healthSyncing by mutableStateOf(false)

    private val requestHealthPermissions = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        syncHealthNow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GreetingAlarms.schedule(this)
        HealthSyncScheduler.schedulePeriodic(this)
        healthSnapshot = HealthPrefs.loadSnapshot(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                tick++
                syncHealthNow()
            }
        }
        setContent {
            val t = tick
            val mode by produceState(ThemeMode.SISTEMA, t) { value = Store.theme(this@MainActivity) }
            val source by produceState(NameSource.GOOGLE, t) { value = Store.nameSource(this@MainActivity) }
            val custom by produceState("", t) { value = Store.customName(this@MainActivity) }
            val tip by produceState(true, t) { value = Store.tipVisible(this@MainActivity) }
            val iconPack by produceState(IconPacks.ORIGINAL, t) { value = Store.iconPack(this@MainActivity) }
            val packs by produceState(emptyList<IconPacks.Pack>(), t) {
                value = withContext(Dispatchers.Default) { try { IconPacks.source(this@MainActivity).packs() } catch (_: Exception) { emptyList() } }
            }
            val account = Auth.current()
            val photo by produceState<ImageBitmap?>(null, account?.photoUrl) {
                value = account?.photoUrl?.let { loadPhoto(it) }
            }
            AtalhosTheme(mode) {
                val rows by produceState(emptyList<WidgetRow>(), t, mode, healthSnapshot) { value = loadRows(mode) }
                MainContent(
                    rows = rows,
                    theme = mode,
                    onTheme = { m ->
                        lifecycleScope.launch {
                            Store.setTheme(this@MainActivity, m)
                            Widgets.updateAll(this@MainActivity)
                            tick++
                        }
                    },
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
                    nameSource = source,
                    customName = custom,
                    onNameSource = { src ->
                        lifecycleScope.launch {
                            Store.setNameSource(this@MainActivity, src)
                            Widgets.updateAll(this@MainActivity)
                            tick++
                        }
                    },
                    showTip = tip,
                    onDismissTip = {
                        lifecycleScope.launch {
                            Store.setTipVisible(this@MainActivity, false)
                            tick++
                        }
                    },
                    iconPacks = packs,
                    iconPack = iconPack,
                    onIconPack = { pk ->
                        lifecycleScope.launch {
                            Store.setIconPack(this@MainActivity, pk)
                            IconPacks.clearCache()
                            Widgets.updateAll(this@MainActivity)
                            tick++
                        }
                    },
                    onCustomName = { name ->
                        lifecycleScope.launch {
                            Store.setCustomName(this@MainActivity, name)
                            Widgets.updateAll(this@MainActivity)
                            tick++
                        }
                    },
                    healthSnapshot = healthSnapshot,
                    healthSyncing = healthSyncing,
                    onHealthConnect = { connectHealth() },
                    onHealthRefresh = { syncHealthNow() },
                    onOpenSamsungHealth = { openSamsungHealth() },
                    onOpenHealthConnect = { openHealthConnect() },
                    onHealthSaveGoals = { stepGoal, waterGoal ->
                        HealthPrefs.setStepGoal(this, stepGoal)
                        HealthPrefs.setHydrationGoalMl(this, waterGoal)
                        healthSnapshot = HealthPrefs.loadSnapshot(this)
                        Widgets.updateAllHealth(this)
                        tick++
                    },
                )
            }
        }
    }

    private fun connectHealth() {
        val avail = HealthRepository.sdkAvailability(this)
        when (avail) {
            HealthSdkAvailability.AVAILABLE -> {
                try {
                    requestHealthPermissions.launch(HealthRepository.permissionsToRequest(this))
                } catch (_: Exception) {
                    openHealthConnect()
                }
            }
            HealthSdkAvailability.UPDATE_REQUIRED -> {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${HealthRepository.HEALTH_CONNECT_PKG}")))
                } catch (_: Exception) {
                    openHealthConnect()
                }
            }
            HealthSdkAvailability.UNAVAILABLE -> openHealthConnect()
        }
    }

    private fun syncHealthNow() {
        if (healthSyncing) return
        healthSyncing = true
        lifecycleScope.launch {
            try {
                val snap = withContext(Dispatchers.IO) { HealthRepository.syncNow(this@MainActivity) }
                healthSnapshot = snap
                withContext(Dispatchers.Default) { Widgets.updateAllHealth(this@MainActivity) }
            } catch (_: Throwable) {
                // Mantém último snapshot salvo em cache.
            } finally {
                healthSyncing = false
            }
        }
    }

    private fun openSamsungHealth() {
        val launch = packageManager.getLaunchIntentForPackage(HealthRepository.SAMSUNG_HEALTH_PKG)
        if (launch != null) {
            startActivity(launch)
        } else {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${HealthRepository.SAMSUNG_HEALTH_PKG}")))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun openHealthConnect() {
        try {
            startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
        } catch (_: Exception) {
            val launch = packageManager.getLaunchIntentForPackage(HealthRepository.HEALTH_CONNECT_PKG)
            if (launch != null) startActivity(launch)
            else startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private suspend fun loadRows(mode: ThemeMode): List<WidgetRow> = withContext(Dispatchers.Default) {
        val src = Apps.source(this@MainActivity)
        val theme = mode.resolve(isNight(this@MainActivity))
        val greet = Store.greetingState(this@MainActivity)
        val snap = healthSnapshot
        Widgets.placed(this@MainActivity).map { (id, kind) ->
            val hType = kind.healthType
            if (hType != null) {
                WidgetRow(
                    id = id,
                    kind = kind.title,
                    label = null,
                    icon = null,
                    mono = false,
                    isLock = true,
                    isHealth = true,
                    healthText = HealthWidgetRenderer.summaryLineFor(hType, snap),
                )
            } else {
                val cfg = Store.get(this@MainActivity, id)
                val label = cfg?.pkg?.let { src.label(it) }
                val icon = cfg?.let { WidgetRenderer.iconBitmap(this@MainActivity, it, theme, 96, kind.home) }?.asImageBitmap()
                WidgetRow(id, kind.title, label, icon, cfg?.mono ?: false, kind.frase, cfg?.frase, kind.saudacao, if (kind.saudacao) greet.text else null, kind.year, if (kind.year) yearProgress(When.now().toLocalDate()).lockText else null, isLock = !kind.home)
            }
        }
    }

    private suspend fun loadPhoto(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            URL(url).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: Exception) { null }
    }
}
