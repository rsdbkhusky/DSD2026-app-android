package com.dsd.m1.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dsd.m1.api.PayloadConverter
import com.dsd.m1.api.V2ApiClient
import com.dsd.s1.ble.SensorService
import com.dsd.s1.model.SensorConfig
import com.dsd.s1.model.SensorSample
import com.dsd.s1.model.ServiceConfig
import com.dsd.s2.S1RealModule
import com.dsd.s2.S2Module
import com.dsd.s2.model.*
import com.dsd.s2.sim.SimulatedS1Module
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "MainViewModel"

class MainViewModel(app: Application) : AndroidViewModel(app) {

    val apiClient = V2ApiClient()

    // Auth state
    val authToken = MutableLiveData<String?>()
    val userId = MutableLiveData<Int?>()
    val userName = MutableLiveData<String?>()

    // Session state
    val currentSessionId = MutableLiveData<Int?>()
    val isSessionActive = MutableLiveData(false)
    val sessionStatusText = MutableLiveData("No active session")

    // Data counters
    val totalSamples = MutableLiveData(0)
    val totalAngles = MutableLiveData(0)
    val totalErrors = MutableLiveData(0)

    // Latest data for UI
    val latestSamples = MutableLiveData<List<SensorSample>>(emptyList())
    val latestAngles = MutableLiveData<List<TargetAngle>>(emptyList())
    val latestErrors = MutableLiveData<List<ErrorEvent>>(emptyList())

    // Angle history for chart: jointName -> list of (elapsedSec, angle)
    val angleHistory = mutableMapOf<String, MutableList<Pair<Float, Float>>>()
    val angleHistoryUpdated = MutableLiveData(0) // increment to notify observers

    // Current angle per joint (for cards)
    val currentAngles = MutableLiveData<Map<String, Double>>(emptyMap())

    // Log
    val logMessages = MutableLiveData<MutableList<String>>(mutableListOf())

    // S2 module
    lateinit var s2Module: S2Module
        private set

    // Mode
    val useSimulator = MutableLiveData(true)
    val realAvailable = MutableLiveData(false)

    private var pollJob: Job? = null
    private var uploadJob: Job? = null
    private var sessionStartTimeMs: Long = 0L

    init {
        val s1Sim = SimulatedS1Module()
        s2Module = S2Module(s1RealModule = null, s1SimModule = s1Sim, context = app)
        addLog("Application initialized")
    }

    fun addLog(msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val list = logMessages.value ?: mutableListOf()
        list.add("[$ts] $msg")
        logMessages.postValue(list)
    }

    // ── Auth ─────────────────────────────────────────────────

    fun login(email: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = apiClient.login(email, password)
                val token = result["token"] as String
                @Suppress("UNCHECKED_CAST")
                val user = result["user"] as Map<String, Any?>
                authToken.postValue(token)
                userId.postValue((user["id"] as Number).toInt())
                userName.postValue(user["name"] as String)
                addLog("Login successful: ${user["name"]}")
            } catch (e: Exception) {
                addLog("Login failed: ${e.message}")
            }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = apiClient.register(name, email, password)
                val token = result["token"] as String
                @Suppress("UNCHECKED_CAST")
                val user = result["user"] as Map<String, Any?>
                authToken.postValue(token)
                userId.postValue((user["id"] as Number).toInt())
                userName.postValue(user["name"] as String)
                addLog("Registration successful: ${user["name"]}")
            } catch (e: Exception) {
                addLog("Registration failed: ${e.message}")
            }
        }
    }

    // ── Mode ─────────────────────────────────────────────────

    fun setMode(sim: Boolean) {
        try {
            s2Module.session.setMode(sim)
            useSimulator.postValue(sim)
            addLog("Data source mode: ${if (sim) "Simulator" else "Real BLE"}")
        } catch (e: Exception) {
            addLog("Mode switch failed: ${e.message}")
        }
    }

    fun configureSensors(addresses: List<String>) {
        val ctx: Context = getApplication()
        try {
            val configs = addresses.map { addr ->
                val config = SensorConfig(addr.trim().uppercase(), "0000ffe4-0000-1000-8000-00805f9a34fb")
                config
            }
            val sensorService = SensorService(ctx)
            sensorService.initialize(configs, ServiceConfig())
            val s1Real = S1RealModule(sensorService)
            s2Module.session.setRealS1(s1Real)
            realAvailable.postValue(true)
            addLog("Configured ${configs.size} BLE sensor(s)")
        } catch (e: Exception) {
            addLog("Sensor config failed: ${e.message}")
        }
    }

    // ── Session ──────────────────────────────────────────────

    fun startSession(sensorJointMapping: Map<String, String>, payloadStatus: String) {
        val token = authToken.value ?: run { addLog("Not logged in"); return }
        val uid = userId.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Create session on V2
                val v2Session = apiClient.createSession(uid, token)
                val sessionId = (v2Session["id"] as Number).toInt()
                currentSessionId.postValue(sessionId)
                addLog("V2 session created: ID=$sessionId")

                // 2. Start S2 acquisition
                val startResult = s2Module.session.start(
                    sessionId = sessionId,
                    userId = uid,
                    sensorJointMapping = sensorJointMapping,
                    payloadStatus = payloadStatus
                )

                if (!startResult.success) {
                    addLog("Start failed: ${startResult.errorMessage}")
                    sessionStatusText.postValue("Start failed: ${startResult.errorMessage}")
                    return@launch
                }

                isSessionActive.postValue(true)
                sessionStatusText.postValue("Session $sessionId active")
                totalSamples.postValue(0)
                totalAngles.postValue(0)
                totalErrors.postValue(0)
                angleHistory.clear()
                sessionStartTimeMs = System.currentTimeMillis()

                // 3. Start polling
                startPolling()

                // 4. Start auto-upload
                startAutoUpload(sessionId, token)

                addLog("Session started: ID=$sessionId")
            } catch (e: Exception) {
                addLog("Session start failed: ${e.message}")
                sessionStatusText.postValue("Start failed: ${e.message}")
            }
        }
    }

    fun stopSession() {
        val token = authToken.value
        val sessionId = currentSessionId.value

        viewModelScope.launch(Dispatchers.IO) {
            try {
                stopAutoUpload()
                stopPolling()

                val summary = s2Module.session.stop()

                // End on V2
                if (token != null && sessionId != null) {
                    try { apiClient.endSession(sessionId, token) } catch (e: Exception) {
                        Log.w(TAG, "Failed to end V2 session: ${e.message}")
                    }
                }

                isSessionActive.postValue(false)
                sessionStatusText.postValue(
                    "Session ended. Samples: ${summary.sampleCount}, Errors: ${summary.errorCount}"
                )
                currentSessionId.postValue(null)
                addLog("Session stopped: ${summary.sampleCount} samples, ${summary.errorCount} errors")
            } catch (e: Exception) {
                addLog("Session stop failed: ${e.message}")
            }
        }
    }

    // ── Polling ──────────────────────────────────────────────

    private fun startPolling() {
        pollJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                try { pollData() } catch (_: CancellationException) { break } catch (e: Exception) { Log.e(TAG, "Poll error", e) }
                delay(500)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun pollData() {
        val data = s2Module.data.read()

        totalSamples.postValue((totalSamples.value ?: 0) + data.sensorData.size)
        totalAngles.postValue((totalAngles.value ?: 0) + data.targetAngles.size)
        totalErrors.postValue((totalErrors.value ?: 0) + data.errors.size)

        if (data.sensorData.isNotEmpty()) latestSamples.postValue(data.sensorData)
        if (data.targetAngles.isNotEmpty()) {
            latestAngles.postValue(data.targetAngles)

            // Update angle history for chart
            val currentMap = mutableMapOf<String, Double>()
            for (a in data.targetAngles) {
                val elapsed = (a.timestamp - sessionStartTimeMs) / 1000f
                angleHistory.getOrPut(a.angleID) { mutableListOf() }.add(elapsed to a.angle.toFloat())
                currentMap[a.angleID] = a.angle
            }
            currentAngles.postValue(currentMap)
            angleHistoryUpdated.postValue((angleHistoryUpdated.value ?: 0) + 1)
        }
        if (data.errors.isNotEmpty()) latestErrors.postValue(data.errors)
    }

    // ── Auto-upload ──────────────────────────────────────────

    private fun startAutoUpload(sessionId: Int, token: String) {
        uploadJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    val buf = s2Module.session.buffer ?: break
                    if (!s2Module.session.isActive) break
                    val data = buf.drain("auto_upload")
                    if (data.sensorData.isNotEmpty() || data.targetAngles.isNotEmpty()) {
                        val payload = PayloadConverter.formatDataToPayload(data)
                        apiClient.uploadMeasurement(payload, token)
                    }
                } catch (_: CancellationException) { break } catch (e: Exception) {
                    Log.e(TAG, "Auto-upload error", e)
                }
                delay(2000)
            }
        }
    }

    private fun stopAutoUpload() {
        uploadJob?.cancel()
        uploadJob = null
    }
}
