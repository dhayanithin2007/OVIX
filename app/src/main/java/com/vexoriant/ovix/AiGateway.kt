package com.vexoriant.ovix

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OvixSettings(context: Context) {
    private val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    private val prefs = EncryptedSharedPreferences.create(context, "ovix_secure", key,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    var baseUrl: String get() = prefs.getString("base_url", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
        set(v) { prefs.edit().putString("base_url", v.trim().trimEnd('/')).apply() }
    var model: String get() = prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini"
        set(v) { prefs.edit().putString("model", v.trim()).apply() }
    var apiKey: String get() = prefs.getString("api_key", "") ?: ""
        set(v) { prefs.edit().putString("api_key", v).apply() }
}

class AiGateway(private val settings: OvixSettings) {
    private val http = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
    suspend fun ask(prompt: String): String = withContext(Dispatchers.IO) {
        require(settings.apiKey.isNotBlank()) { "Add your AI API key in OVIX settings to enable cloud AI." }
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", "You are OVIX, a concise, helpful Android assistant. Never claim to have performed a device action unless the app confirms it."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val body = JSONObject().put("model", settings.model).put("messages", messages).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(settings.baseUrl.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer ${settings.apiKey}").post(body).build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("AI service error ${response.code}: ${raw.take(300)}")
            JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }
}
