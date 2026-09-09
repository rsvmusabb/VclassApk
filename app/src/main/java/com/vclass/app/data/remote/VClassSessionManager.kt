package com.vclass.app.data.remote

import android.util.Log
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import org.jsoup.Jsoup
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object VClassSessionManager {

    private const val TAG = "VClassSessionManager"
    const val BASE_URL = "https://v-class.gunadarma.ac.id"
    private const val LOGIN_URL = "$BASE_URL/login/index.php"

    // In-memory cookie storage synced across OkHttp and Android WebView
    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

    val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host
            val existing = cookieStore.getOrPut(host) { mutableListOf() }
            synchronized(existing) {
                cookies.forEach { newCookie ->
                    existing.removeAll { it.name == newCookie.name }
                    existing.add(newCookie)

                    // Sync to Android system CookieManager for In-App WebView
                    try {
                        val cookieString = "${newCookie.name}=${newCookie.value}; Path=${newCookie.path}; Domain=${newCookie.domain}"
                        CookieManager.getInstance().setCookie(url.toString(), cookieString)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to sync cookie to WebView: ${e.message}")
                    }
                }
            }
            try {
                CookieManager.getInstance().flush()
            } catch (_: Exception) {}
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val host = url.host
            return cookieStore[host]?.toList() ?: emptyList()
        }
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    var sesskey: String = ""
        private set

    @Volatile
    var currentUsername: String = ""
        private set

    @Volatile
    var currentFullName: String = ""
        private set

    @Volatile
    var currentUserId: Int = 0
        private set

    val isLoggedIn: Boolean
        get() = sesskey.isNotBlank() && cookieStore["v-class.gunadarma.ac.id"]?.any { it.name == "MoodleSession" } == true

    /**
     * Melakukan login penuh via web form Moodle:
     * 1. GET /login/index.php -> Ambil logintoken & MoodleSession cookie
     * 2. POST /login/index.php -> Kirim username, password, logintoken
     * 3. Validasi hasil redirect & ekstrak sesskey
     */
    suspend fun login(username: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting VClass web login for user: $username")

            // 1. GET login page to obtain initial logintoken and session cookie
            val getRequest = Request.Builder()
                .url(LOGIN_URL)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()

            val getResponse = okHttpClient.newCall(getRequest).execute()
            val getHtml = getResponse.body?.string().orEmpty()

            if (!getResponse.isSuccessful) {
                return@withContext Result.failure(Exception("Gagal membuka halaman login V-Class (${getResponse.code})"))
            }

            // Extract logintoken
            val tokenRegex = Regex("""name=["']logintoken["']\s+value=["']([^"']+)["']""")
            val loginToken = tokenRegex.find(getHtml)?.groupValues?.get(1)
                ?: return@withContext Result.failure(Exception("Gagal mengekstrak logintoken dari halaman V-Class"))

            Log.d(TAG, "Obtained logintoken successfully")

            // 2. POST credentials
            val formBody = FormBody.Builder()
                .add("anchor", "")
                .add("logintoken", loginToken)
                .add("username", username.trim())
                .add("password", password)
                .add("rememberusername", "1")
                .build()

            val postRequest = Request.Builder()
                .url(LOGIN_URL)
                .post(formBody)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Referer", LOGIN_URL)
                .build()

            val postResponse = okHttpClient.newCall(postRequest).execute()
            val postHtml = postResponse.body?.string().orEmpty()
            val finalUrl = postResponse.request.url.toString()

            Log.d(TAG, "Login POST finished. Final URL: $finalUrl, Code: ${postResponse.code}")

            // 3. Verify success
            // If still on login page with error
            if (finalUrl.contains("login/index.php") && (postHtml.contains("loginerrors") || postHtml.contains("Invalid login"))) {
                return@withContext Result.failure(Exception("Username atau password V-Class salah."))
            }

            // Extract sesskey from response HTML
            val sesskeyRegex = Regex("""sesskey["']?\s*[:=]\s*["']([a-zA-Z0-9]+)["']""")
            val logoutRegex = Regex("""logout\.php\?sesskey=([a-zA-Z0-9]+)""")
            var extractedSesskey = sesskeyRegex.find(postHtml)?.groupValues?.get(1)

            if (extractedSesskey.isNullOrBlank()) {
                extractedSesskey = logoutRegex.find(postHtml)?.groupValues?.get(1)
            }

            if (extractedSesskey.isNullOrBlank()) {
                // If not in HTML, make a quick GET to dashboard to confirm session
                val dashReq = Request.Builder().url("$BASE_URL/my/").build()
                val dashResp = okHttpClient.newCall(dashReq).execute()
                val dashHtml = dashResp.body?.string().orEmpty()
                extractedSesskey = sesskeyRegex.find(dashHtml)?.groupValues?.get(1)
                    ?: logoutRegex.find(dashHtml)?.groupValues?.get(1)
                parseUserInfoFromHtml(dashHtml)
            } else {
                parseUserInfoFromHtml(postHtml)
            }

            if (extractedSesskey.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Login berhasil namun sesi tidak terdeteksi. Silakan coba lagi."))
            }

            sesskey = extractedSesskey
            currentUsername = username.trim()

            Log.d(TAG, "Login SUCCESS! Sesskey: $sesskey, User: $currentUsername")
            Result.success(sesskey)
        } catch (e: Exception) {
            Log.e(TAG, "Exception during login: ${e.message}", e)
            Result.failure(Exception("Gagal terhubung ke server V-Class: ${e.message}"))
        }
    }

    private fun parseUserInfoFromHtml(html: String) {
        try {
            val doc = Jsoup.parse(html)
            val userMenuText = doc.select(".usermenu .usertext, .logininfo, .userbutton .usertext").text()
            if (userMenuText.isNotBlank()) {
                currentFullName = userMenuText
            }
            // Parse user id from profile links (e.g., user/profile.php?id=80989)
            val profileLink = doc.select("a[href*='user/profile.php?id='], a[href*='user/view.php?id=']").firstOrNull()?.attr("href").orEmpty()
            val idMatch = Regex("""id=(\d+)""").find(profileLink)
            if (idMatch != null) {
                currentUserId = idMatch.groupValues[1].toIntOrNull() ?: 0
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not parse user info: ${e.message}")
        }
    }

    fun logout() {
        sesskey = ""
        currentUsername = ""
        currentFullName = ""
        currentUserId = 0
        cookieStore.clear()
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {}
    }

    suspend fun getHtml(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .build()
        val response = okHttpClient.newCall(request).execute()
        response.body?.string().orEmpty()
    }
}
