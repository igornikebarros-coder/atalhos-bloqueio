package com.igor.atalhos

import android.content.Context
import android.content.SharedPreferences
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthSdkAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE,
}

data class HealthSnapshot(
    val steps: Long = 0L,
    val stepGoal: Int = DEFAULT_STEP_GOAL,
    val heartRateBpm: Int? = null,
    val heartRateTimeMs: Long? = null,
    val activeCaloriesKcal: Int = 0,
    val totalCaloriesKcal: Int = 0,
    val distanceKm: Double = 0.0,
    val sleepTotalMinutes: Int? = null,
    val sleepLightMinutes: Int = 0,
    val sleepDeepMinutes: Int = 0,
    val sleepRemMinutes: Int = 0,
    val hydrationMl: Int = 0,
    val hydrationGoalMl: Int = DEFAULT_HYDRATION_GOAL_ML,
    val spo2Percent: Int? = null,
    val respiratoryRate: Int? = null,
    val bpSystolic: Int? = null,
    val bpDiastolic: Int? = null,
    val bodyTempC: Double? = null,
    val lastSyncedMs: Long = 0L,
    val hasAnyPermission: Boolean = false,
    val hasBackgroundPermission: Boolean = false,
    val grantedCount: Int = 0,
    val totalCount: Int = HealthRepository.CORE_READ_PERMISSIONS.size,
    val sdkAvailability: HealthSdkAvailability = HealthSdkAvailability.UNAVAILABLE,
) {
    /** Calorias exibidas: prioriza ativas se > 0, senão totais. */
    val displayCaloriesKcal: Int
        get() = if (activeCaloriesKcal > 0) activeCaloriesKcal else totalCaloriesKcal

    val stepProgress: Float
        get() = if (stepGoal <= 0) 0f else (steps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)

    val hydrationProgress: Float
        get() = if (hydrationGoalMl <= 0) 0f else (hydrationMl.toFloat() / hydrationGoalMl.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_STEP_GOAL = 8000
        const val DEFAULT_HYDRATION_GOAL_ML = 2000
    }
}

object HealthPrefs {
    private const val PREF_NAME = "atalhos_health_cache"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun stepGoal(ctx: Context): Int =
        prefs(ctx).getInt("step_goal", HealthSnapshot.DEFAULT_STEP_GOAL).coerceIn(1000, 100000)

    fun setStepGoal(ctx: Context, goal: Int) {
        prefs(ctx).edit().putInt("step_goal", goal.coerceIn(1000, 100000)).apply()
    }

    fun hydrationGoalMl(ctx: Context): Int =
        prefs(ctx).getInt("hydration_goal_ml", HealthSnapshot.DEFAULT_HYDRATION_GOAL_ML).coerceIn(250, 10000)

    fun setHydrationGoalMl(ctx: Context, goalMl: Int) {
        prefs(ctx).edit().putInt("hydration_goal_ml", goalMl.coerceIn(250, 10000)).apply()
    }

    fun liveSyncEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean("live_sync_enabled", true)

    fun setLiveSyncEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("live_sync_enabled", enabled).apply()
    }

    fun loadSnapshot(ctx: Context): HealthSnapshot {
        val p = prefs(ctx)
        return HealthSnapshot(
            steps = p.getLong("steps", 0L),
            stepGoal = stepGoal(ctx),
            heartRateBpm = p.getInt("hr_bpm", -1).takeIf { it > 0 },
            heartRateTimeMs = p.getLong("hr_time", -1L).takeIf { it > 0L },
            activeCaloriesKcal = p.getInt("active_kcal", 0),
            totalCaloriesKcal = p.getInt("total_kcal", 0),
            distanceKm = Double.fromBits(p.getLong("distance_km_bits", 0.0.toRawBits())),
            sleepTotalMinutes = p.getInt("sleep_total_min", -1).takeIf { it >= 0 },
            sleepLightMinutes = p.getInt("sleep_light_min", 0),
            sleepDeepMinutes = p.getInt("sleep_deep_min", 0),
            sleepRemMinutes = p.getInt("sleep_rem_min", 0),
            hydrationMl = p.getInt("hydration_ml", 0),
            hydrationGoalMl = hydrationGoalMl(ctx),
            spo2Percent = p.getInt("spo2_pct", -1).takeIf { it > 0 },
            respiratoryRate = p.getInt("resp_rate", -1).takeIf { it > 0 },
            bpSystolic = p.getInt("bp_sys", -1).takeIf { it > 0 },
            bpDiastolic = p.getInt("bp_dia", -1).takeIf { it > 0 },
            bodyTempC = p.getLong("body_temp_bits", (-1.0).toRawBits()).let {
                val d = Double.fromBits(it)
                if (d > 20.0 && d < 50.0) d else null
            },
            lastSyncedMs = p.getLong("last_synced_ms", 0L),
            hasAnyPermission = p.getBoolean("has_any_perm", false),
            hasBackgroundPermission = p.getBoolean("has_bg_perm", false),
            grantedCount = p.getInt("granted_count", 0),
            totalCount = p.getInt("total_count", HealthRepository.CORE_READ_PERMISSIONS.size),
            sdkAvailability = runCatching {
                HealthSdkAvailability.valueOf(p.getString("sdk_avail", null) ?: HealthSdkAvailability.UNAVAILABLE.name)
            }.getOrDefault(HealthSdkAvailability.UNAVAILABLE),
        )
    }

    fun saveSnapshot(ctx: Context, s: HealthSnapshot) {
        prefs(ctx).edit()
            .putLong("steps", s.steps)
            .putInt("hr_bpm", s.heartRateBpm ?: -1)
            .putLong("hr_time", s.heartRateTimeMs ?: -1L)
            .putInt("active_kcal", s.activeCaloriesKcal)
            .putInt("total_kcal", s.totalCaloriesKcal)
            .putLong("distance_km_bits", s.distanceKm.toRawBits())
            .putInt("sleep_total_min", s.sleepTotalMinutes ?: -1)
            .putInt("sleep_light_min", s.sleepLightMinutes)
            .putInt("sleep_deep_min", s.sleepDeepMinutes)
            .putInt("sleep_rem_min", s.sleepRemMinutes)
            .putInt("hydration_ml", s.hydrationMl)
            .putInt("spo2_pct", s.spo2Percent ?: -1)
            .putInt("resp_rate", s.respiratoryRate ?: -1)
            .putInt("bp_sys", s.bpSystolic ?: -1)
            .putInt("bp_dia", s.bpDiastolic ?: -1)
            .putLong("body_temp_bits", (s.bodyTempC ?: -1.0).toRawBits())
            .putLong("last_synced_ms", s.lastSyncedMs)
            .putBoolean("has_any_perm", s.hasAnyPermission)
            .putBoolean("has_bg_perm", s.hasBackgroundPermission)
            .putInt("granted_count", s.grantedCount)
            .putInt("total_count", s.totalCount)
            .putString("sdk_avail", s.sdkAvailability.name)
            .apply()
    }
}

object HealthRepository {

    const val SAMSUNG_HEALTH_PKG = "com.sec.android.app.shealth"
    const val HEALTH_CONNECT_PKG = "com.google.android.apps.healthdata"

    val CORE_READ_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
        HealthPermission.getReadPermission(BodyTemperatureRecord::class),
    )

    fun permissionsToRequest(ctx: Context): Set<String> {
        val out = CORE_READ_PERMISSIONS.toMutableSet()
        try {
            if (sdkAvailability(ctx) == HealthSdkAvailability.AVAILABLE) {
                val client = HealthConnectClient.getOrCreate(ctx)
                val bgStatus = client.features.getFeatureStatus(
                    HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
                )
                if (bgStatus == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) {
                    out += HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
                }
            }
        } catch (_: Throwable) {
            // Se não suportar background read, pede apenas as permissões principais.
        }
        return out
    }

    fun sdkAvailability(ctx: Context): HealthSdkAvailability = try {
        when (HealthConnectClient.getSdkStatus(ctx)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthSdkAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthSdkAvailability.UPDATE_REQUIRED
            else -> HealthSdkAvailability.UNAVAILABLE
        }
    } catch (_: Throwable) {
        HealthSdkAvailability.UNAVAILABLE
    }

    /** Lê dados do Health Connect com segurança total (nunca lança exceção) e salva no cache local. */
    suspend fun syncNow(ctx: Context): HealthSnapshot {
        val app = ctx.applicationContext
        val previous = HealthPrefs.loadSnapshot(app)
        val avail = sdkAvailability(app)
        if (avail != HealthSdkAvailability.AVAILABLE) {
            val updated = previous.copy(
                stepGoal = HealthPrefs.stepGoal(app),
                hydrationGoalMl = HealthPrefs.hydrationGoalMl(app),
                sdkAvailability = avail,
            )
            HealthPrefs.saveSnapshot(app, updated)
            return updated
        }

        val client = try {
            HealthConnectClient.getOrCreate(app)
        } catch (_: Throwable) {
            return previous.copy(sdkAvailability = avail)
        }

        val granted: Set<String> = try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Throwable) {
            emptySet()
        }

        val coreGranted = granted.intersect(CORE_READ_PERMISSIONS)
        val hasBg = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND in granted
        val hasAny = coreGranted.isNotEmpty()

        if (!hasAny) {
            val updated = previous.copy(
                stepGoal = HealthPrefs.stepGoal(app),
                hydrationGoalMl = HealthPrefs.hydrationGoalMl(app),
                hasAnyPermission = false,
                hasBackgroundPermission = hasBg,
                grantedCount = 0,
                totalCount = CORE_READ_PERMISSIONS.size,
                sdkAvailability = avail,
            )
            HealthPrefs.saveSnapshot(app, updated)
            return updated
        }

        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val todayRange = TimeRangeFilter.between(startOfDay, now)

        var steps = previous.steps
        var hrBpm = previous.heartRateBpm
        var hrTimeMs = previous.heartRateTimeMs
        var activeKcal = previous.activeCaloriesKcal
        var totalKcal = previous.totalCaloriesKcal
        var distanceKm = previous.distanceKm
        var sleepTotalMin = previous.sleepTotalMinutes
        var sleepLightMin = previous.sleepLightMinutes
        var sleepDeepMin = previous.sleepDeepMinutes
        var sleepRemMin = previous.sleepRemMinutes
        var hydrationMl = previous.hydrationMl
        var spo2 = previous.spo2Percent
        var respRate = previous.respiratoryRate
        var bpSys = previous.bpSystolic
        var bpDia = previous.bpDiastolic
        var bodyTemp = previous.bodyTempC

        // 1. Passos de hoje
        if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            runCatching {
                val res = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), todayRange))
                steps = res[StepsRecord.COUNT_TOTAL] ?: 0L
            }
        }

        // 2. Batimentos (últimas 24h; fallback para repouso)
        if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(24)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latestSample = resp.records
                    .flatMap { it.samples }
                    .maxByOrNull { it.time }
                if (latestSample != null) {
                    hrBpm = latestSample.beatsPerMinute.toInt()
                    hrTimeMs = latestSample.time.toEpochMilli()
                }
            }
        }
        if (hrBpm == null && HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        RestingHeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(3)), now),
                        ascendingOrder = false,
                        pageSize = 5,
                    )
                )
                val latest = resp.records.maxByOrNull { it.time }
                if (latest != null) {
                    hrBpm = latest.beatsPerMinute.toInt()
                    hrTimeMs = latest.time.toEpochMilli()
                }
            }
        }

        // 3. Calorias ativas e totais de hoje
        if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val res = client.aggregate(AggregateRequest(setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), todayRange))
                activeKcal = (res[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).roundToInt()
            }
        }
        if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val res = client.aggregate(AggregateRequest(setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL), todayRange))
                totalKcal = (res[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0).roundToInt()
            }
        }

        // 4. Distância de hoje
        if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) {
            runCatching {
                val res = client.aggregate(AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), todayRange))
                distanceKm = res[DistanceRecord.DISTANCE_TOTAL]?.inKilometers ?: 0.0
            }
        }

        // 5. Sono (últimas 36h)
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(36)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latest = resp.records.maxByOrNull { it.endTime }
                if (latest != null) {
                    val totalMins = Duration.between(latest.startTime, latest.endTime).toMinutes().toInt().coerceAtLeast(0)
                    var light = 0L
                    var deep = 0L
                    var rem = 0L
                    for (st in latest.stages) {
                        val m = Duration.between(st.startTime, st.endTime).toMinutes().coerceAtLeast(0L)
                        when (st.stage) {
                            SleepSessionRecord.STAGE_TYPE_LIGHT -> light += m
                            SleepSessionRecord.STAGE_TYPE_DEEP -> deep += m
                            SleepSessionRecord.STAGE_TYPE_REM -> rem += m
                        }
                    }
                    sleepTotalMin = totalMins
                    sleepLightMin = light.toInt()
                    sleepDeepMin = deep.toInt()
                    sleepRemMin = rem.toInt()
                }
            }
        }

        // 6. Hidratação de hoje
        if (HealthPermission.getReadPermission(HydrationRecord::class) in granted) {
            runCatching {
                val res = client.aggregate(AggregateRequest(setOf(HydrationRecord.VOLUME_TOTAL), todayRange))
                hydrationMl = (res[HydrationRecord.VOLUME_TOTAL]?.inMilliliters ?: 0.0).roundToInt()
            }
        }

        // 7. SpO2 (últimas 48h)
        if (HealthPermission.getReadPermission(OxygenSaturationRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        OxygenSaturationRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(48)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latest = resp.records.maxByOrNull { it.time }
                if (latest != null) {
                    spo2 = latest.percentage.value.roundToInt().coerceIn(50, 100)
                }
            }
        }

        // 8. Frequência respiratória (últimas 48h)
        if (HealthPermission.getReadPermission(RespiratoryRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        RespiratoryRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(48)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latest = resp.records.maxByOrNull { it.time }
                if (latest != null) {
                    respRate = latest.rate.roundToInt().coerceIn(4, 80)
                }
            }
        }

        // 9. Pressão arterial (últimos 7 dias)
        if (HealthPermission.getReadPermission(BloodPressureRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        BloodPressureRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(7)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latest = resp.records.maxByOrNull { it.time }
                if (latest != null) {
                    bpSys = latest.systolic.inMillimetersOfMercury.roundToInt()
                    bpDia = latest.diastolic.inMillimetersOfMercury.roundToInt()
                }
            }
        }

        // 10. Temperatura corporal (últimos 7 dias)
        if (HealthPermission.getReadPermission(BodyTemperatureRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        BodyTemperatureRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(7)), now),
                        ascendingOrder = false,
                        pageSize = 10,
                    )
                )
                val latest = resp.records.maxByOrNull { it.time }
                if (latest != null) {
                    bodyTemp = latest.temperature.inCelsius
                }
            }
        }

        val snapshot = HealthSnapshot(
            steps = steps,
            stepGoal = HealthPrefs.stepGoal(app),
            heartRateBpm = hrBpm,
            heartRateTimeMs = hrTimeMs,
            activeCaloriesKcal = activeKcal,
            totalCaloriesKcal = totalKcal,
            distanceKm = distanceKm,
            sleepTotalMinutes = sleepTotalMin,
            sleepLightMinutes = sleepLightMin,
            sleepDeepMinutes = sleepDeepMin,
            sleepRemMinutes = sleepRemMin,
            hydrationMl = hydrationMl,
            hydrationGoalMl = HealthPrefs.hydrationGoalMl(app),
            spo2Percent = spo2,
            respiratoryRate = respRate,
            bpSystolic = bpSys,
            bpDiastolic = bpDia,
            bodyTempC = bodyTemp,
            lastSyncedMs = System.currentTimeMillis(),
            hasAnyPermission = true,
            hasBackgroundPermission = hasBg,
            grantedCount = coreGranted.size,
            totalCount = CORE_READ_PERMISSIONS.size,
            sdkAvailability = avail,
        )
        HealthPrefs.saveSnapshot(app, snapshot)
        return snapshot
    }
}
