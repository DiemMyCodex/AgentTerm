package com.termux.state

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.UUID

class VaultRepository(private val context: Context) {

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    suspend fun loadProfiles(): Result<List<VaultProfileUi>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = prefs.getString(KEY_PROFILES, "[]") ?: "[]"
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val key = obj.optString("apiKey", "")
                    add(
                        VaultProfileUi(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            baseUrl = obj.getString("baseUrl"),
                            apiKey = key,
                            maskedKey = maskKey(key)
                        )
                    )
                }
            }
        }
    }

    suspend fun saveProfile(
        existingId: String?,
        name: String,
        baseUrl: String,
        apiKey: String
    ): Result<List<VaultProfileUi>> = withContext(Dispatchers.IO) {
        runCatching {
            val current = loadProfiles().getOrThrow().toMutableList()
            val updated = VaultProfileUi(
                id = existingId ?: UUID.randomUUID().toString(),
                name = name,
                baseUrl = baseUrl,
                apiKey = apiKey,
                maskedKey = maskKey(apiKey)
            )
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(0, updated)
            persist(current)
            current
        }
    }

    suspend fun deleteProfile(id: String): Result<List<VaultProfileUi>> = withContext(Dispatchers.IO) {
        runCatching {
            val current = loadProfiles().getOrThrow().filterNot { it.id == id }
            persist(current)
            current
        }
    }

    suspend fun testEndpoint(baseUrl: String, apiKey: String): VaultTestStatus = withContext(Dispatchers.IO) {
        val target = buildTestTarget(baseUrl)
            ?: return@withContext VaultTestStatus.Error("Invalid HTTP/HTTPS URL")
        val startNs = System.nanoTime()
        var conn: HttpURLConnection? = null
        try {
            val connection = URL(target).openConnection() as? HttpURLConnection
                ?: return@withContext VaultTestStatus.Error("Unsupported URL protocol")
            conn = connection.apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                    setRequestProperty("x-api-key", apiKey)
                }
            }
            val code = conn.responseCode
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (code in 200..299) VaultTestStatus.Ok(elapsedMs) else VaultTestStatus.HttpError(code)
        } catch (e: IOException) {
            VaultTestStatus.Error(e.message ?: "Network error")
        } catch (e: SecurityException) {
            VaultTestStatus.Error(e.message ?: "Network blocked")
        } finally {
            conn?.disconnect()
        }
    }

    private fun persist(list: List<VaultProfileUi>) {
        val arr = JSONArray()
        list.forEach { profile ->
            arr.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("baseUrl", profile.baseUrl)
                    put("apiKey", profile.apiKey)
                }
            )
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_FILE = "agentterm_vault"
        private const val KEY_PROFILES = "profiles_json"
        private const val TIMEOUT_MS = 8000

        fun isValidHttpUrl(raw: String): Boolean {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return false
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }

        fun isLocalEndpoint(raw: String): Boolean {
            if (!isValidHttpUrl(raw)) return false
            val host = runCatching { URI(raw.trim()).host?.lowercase(Locale.US) }.getOrNull()
                ?.trim('[', ']') ?: return false
            if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") {
                return true
            }
            if (host.endsWith(".local") || host.startsWith("10.") || host.startsWith("192.168.")) {
                return true
            }
            return isPrivate172(host)
        }

        private fun isPrivate172(host: String): Boolean {
            if (!host.startsWith("172.")) return false
            val second = host.removePrefix("172.").substringBefore('.').toIntOrNull() ?: return false
            return second in 16..31
        }

        fun buildTestTarget(baseUrl: String): String? {
            if (!isValidHttpUrl(baseUrl)) return null
            val cleaned = baseUrl.trim().trimEnd('/')
            return if (cleaned.endsWith("/v1")) "$cleaned/models" else "$cleaned/v1/models"
        }

        fun maskKey(key: String): String {
            if (key.isBlank()) return ""
            if (key.length <= 8) return "••••"
            val prefix = key.take(3)
            val suffix = key.takeLast(4)
            return "$prefix••••$suffix"
        }
    }
}
