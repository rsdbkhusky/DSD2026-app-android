package com.dsd.m1.api

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * HTTP client for all M1 <-> V2 backend communication.
 * Implements IF-M1-V2 and IF-V2-M1 per IS §3.
 * Base URL: http://113.44.220.94:3000
 * Request: camelCase, Response: snake_case, Timestamps: ISO 8601.
 */
class V2ApiClient(
    private val baseUrl: String = "http://113.44.220.94:3000"
) {
    private val client = OkHttpClient()
    private val gson = Gson()
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private fun url(path: String) = "$baseUrl$path"

    private fun jsonBody(map: Map<String, Any?>): RequestBody {
        return gson.toJson(map).toRequestBody(JSON_MEDIA)
    }

    private fun parseResponse(response: Response): Map<String, Any?> {
        val body = response.body?.string() ?: "{}"
        if (!response.isSuccessful) {
            val err = try { gson.fromJson(body, JsonObject::class.java).get("error")?.asString } catch (_: Exception) { null }
            throw RuntimeException(err ?: "HTTP ${response.code}")
        }
        return gson.fromJson(body, object : TypeToken<Map<String, Any?>>() {}.type)
    }

    private fun parseListResponse(response: Response): List<Map<String, Any?>> {
        val body = response.body?.string() ?: "[]"
        if (!response.isSuccessful) {
            val err = try { gson.fromJson(body, JsonObject::class.java).get("error")?.asString } catch (_: Exception) { null }
            throw RuntimeException(err ?: "HTTP ${response.code}")
        }
        return gson.fromJson(body, object : TypeToken<List<Map<String, Any?>>>() {}.type)
    }

    // ── Authentication (IS §3.1) ─────────────────────────────

    fun register(name: String, email: String, password: String, role: String = "patient"): Map<String, Any?> {
        val req = Request.Builder().url(url("/auth/register"))
            .post(jsonBody(mapOf("name" to name, "email" to email, "password" to password, "role" to role)))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    fun login(email: String, password: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/auth/login"))
            .post(jsonBody(mapOf("email" to email, "password" to password)))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    fun getMe(token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/auth/me"))
            .header("Authorization", "Bearer $token").get().build()
        return parseResponse(client.newCall(req).execute())
    }

    // ── Sessions (IS §3.3) ───────────────────────────────────

    fun createSession(userId: Int, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/sessions"))
            .header("Authorization", "Bearer $token")
            .post(jsonBody(mapOf("userId" to userId)))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    fun getSession(sessionId: Int, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/sessions/$sessionId"))
            .header("Authorization", "Bearer $token").get().build()
        return parseResponse(client.newCall(req).execute())
    }

    fun endSession(sessionId: Int, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/sessions/$sessionId/end"))
            .header("Authorization", "Bearer $token")
            .patch("".toRequestBody(JSON_MEDIA))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    // ── Measurements (IS §3.4) — uses /measurements/raw ─────

    fun uploadMeasurement(payload: Map<String, Any>, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/measurements/raw"))
            .header("Authorization", "Bearer $token")
            .post(gson.toJson(payload).toRequestBody(JSON_MEDIA))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    fun getMeasurements(sessionId: Int, token: String): List<Map<String, Any?>> {
        val req = Request.Builder().url(url("/measurements/$sessionId"))
            .header("Authorization", "Bearer $token").get().build()
        return parseListResponse(client.newCall(req).execute())
    }

    // ── Recommendations (IS §3.5) ───────────────────────────

    fun getSessionRecommendations(sessionId: Int, token: String): List<Map<String, Any?>> {
        val req = Request.Builder().url(url("/recommendations/session/$sessionId"))
            .header("Authorization", "Bearer $token").get().build()
        return parseListResponse(client.newCall(req).execute())
    }

    fun getEngineRecommendations(userId: Int, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/recommendations/engine/$userId"))
            .header("Authorization", "Bearer $token").get().build()
        return parseResponse(client.newCall(req).execute())
    }

    // ── Schedule (IS §3.6) ──────────────────────────────────

    fun getSchedule(userId: Int, token: String): List<Map<String, Any?>> {
        val req = Request.Builder().url(url("/schedule/$userId"))
            .header("Authorization", "Bearer $token").get().build()
        return parseListResponse(client.newCall(req).execute())
    }

    fun updateSchedule(scheduleId: Int, status: String, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/schedule/$scheduleId"))
            .header("Authorization", "Bearer $token")
            .patch(jsonBody(mapOf("status" to status)))
            .build()
        return parseResponse(client.newCall(req).execute())
    }

    // ── Push Notifications (IS §3.7) ────────────────────────

    fun registerPushToken(userId: Int, deviceToken: String, platform: String, token: String): Map<String, Any?> {
        val req = Request.Builder().url(url("/push/register"))
            .header("Authorization", "Bearer $token")
            .post(jsonBody(mapOf("userId" to userId, "token" to deviceToken, "platform" to platform)))
            .build()
        return parseResponse(client.newCall(req).execute())
    }
}
