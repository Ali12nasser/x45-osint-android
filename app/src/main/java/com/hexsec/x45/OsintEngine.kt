package com.hexsec.x45

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random

object OsintEngine {

    val USER_AGENTS = listOf(
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 13_5) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.6 Safari/605.1.15",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0 Mobile Safari/537.36",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.4 Mobile/15E148 Safari/604.1",
        "Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:123.0) Gecko/20100101 Firefox/123.0"
    )

    fun randUa(): String = USER_AGENTS[Random.nextInt(USER_AGENTS.size)]

    enum class CheckStatus { FOUND, NOT_FOUND, UNCERTAIN, ERROR }

    data class PlatformConfig(
        val name: String,
        val urlTemplate: String,
        val missing: List<String>,
        val present: List<String>
    )

    data class SocialResult(
        val platform: String,
        val status: CheckStatus,
        val url: String,
        val reason: String
    )

    val PLATFORMS = listOf(
        PlatformConfig(
            "Instagram",
            "https://www.instagram.com/{u}/",
            listOf("page not found", "sorry, this page isn't available", "the link you followed may be broken"),
            listOf("\"username\"", "instagram.com/")
        ),
        PlatformConfig(
            "Twitter/X",
            "https://x.com/{u}",
            listOf("this account doesn't exist", "account suspended"),
            listOf("@", "profile")
        ),
        PlatformConfig(
            "TikTok",
            "https://www.tiktok.com/@{u}",
            listOf("couldn't find this account", "page not found"),
            listOf("follower")
        ),
        PlatformConfig(
            "Facebook",
            "https://www.facebook.com/{u}",
            listOf("page isn't available", "content isn't available"),
            listOf("facebook")
        ),
        PlatformConfig(
            "GitHub",
            "https://github.com/{u}",
            listOf("not found"),
            listOf("repositories", "followers")
        ),
        PlatformConfig(
            "Telegram",
            "https://t.me/{u}",
            listOf("if you have telegram, you can contact", "page not found"),
            listOf("send message", "view in telegram")
        ),
        PlatformConfig(
            "Reddit",
            "https://www.reddit.com/user/{u}",
            listOf("user not found", "page not found", "sorry, nobody on reddit goes by that name"),
            listOf("karma", "posts")
        ),
        PlatformConfig(
            "YouTube",
            "https://www.youtube.com/@{u}",
            listOf("this page isn't available", "404"),
            listOf("subscribers", "videos")
        ),
        PlatformConfig(
            "LinkedIn",
            "https://www.linkedin.com/in/{u}",
            listOf("page not found", "profile not found"),
            listOf("linkedin")
        ),
        PlatformConfig(
            "Pinterest",
            "https://www.pinterest.com/{u}",
            listOf("page not found", "sorry! we couldn't find"),
            listOf("followers", "boards")
        ),
        PlatformConfig(
            "Twitch",
            "https://www.twitch.tv/{u}",
            listOf("page not found", "sorry. unless you've got a time machine"),
            listOf("followers")
        ),
        PlatformConfig(
            "Medium",
            "https://medium.com/@{u}",
            listOf("page not found", "out of nothing"),
            listOf("followers", "stories")
        ),
        PlatformConfig(
            "Steam",
            "https://steamcommunity.com/id/{u}",
            listOf("the specified profile could not be found", "page not found"),
            listOf("steam")
        ),
        PlatformConfig(
            "GitLab",
            "https://gitlab.com/{u}",
            listOf("page not found", "404"),
            listOf("projects")
        ),
        PlatformConfig(
            "VK",
            "https://vk.com/{u}",
            listOf("page not found", "404"),
            listOf("vk")
        )
    )

    val USERNAME_REGEX = Regex("^[A-Za-z0-9._-]{1,40}$")
    val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    val DISPOSABLE_DOMAINS = setOf(
        "mailinator.com", "tempmail.com", "10minutemail.com", "guerrillamail.com",
        "throwawaymail.com", "yopmail.com", "trashmail.com", "sharklasers.com",
        "getnada.com", "maildrop.cc", "mytemp.email", "temp-mail.org"
    )

    val COMMON_PROVIDERS = setOf(
        "gmail.com", "outlook.com", "hotmail.com", "yahoo.com",
        "protonmail.com", "proton.me", "icloud.com", "live.com"
    )

    val PHONE_REGEX = Regex(
        "(?:(?:\\+|00)\\d{1,3}[\\s.-]?)?" +
            "(?:\\(?\\d{2,4}\\)?[\\s.-]?)" +
            "\\d{3,4}[\\s.-]?\\d{3,4}"
    )

    val STOP_WORDS = setOf(
        "the", "a", "an", "and", "or", "but", "if", "then", "so", "of", "to", "in", "on",
        "for", "with", "at", "by", "from", "as", "is", "are", "was", "were", "be", "been",
        "being", "it", "its", "this", "that", "these", "those", "i", "you", "he", "she",
        "we", "they", "them", "his", "her", "their", "my", "your", "our", "not", "no",
        "do", "does", "did", "have", "has", "had", "will", "would", "can", "could", "should"
    )

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun checkPlatform(cfg: PlatformConfig, username: String, userAgent: String = randUa()): SocialResult {
        val url = cfg.urlTemplate.replace("{u}", username)
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Connection", "keep-alive")
            .header("Upgrade-Insecure-Requests", "1")
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val sc = response.code
                val text = response.body?.string()?.lowercase(Locale.ROOT) ?: ""

                if (cfg.missing.any { text.contains(it) }) {
                    return SocialResult(cfg.name, CheckStatus.NOT_FOUND, url, "missing-indicator")
                }
                if (sc == 404) {
                    return SocialResult(cfg.name, CheckStatus.NOT_FOUND, url, "HTTP 404")
                }
                if (sc == 429 || sc == 403) {
                    return SocialResult(cfg.name, CheckStatus.UNCERTAIN, url, "HTTP $sc (blocked)")
                }
                if (sc >= 500) {
                    return SocialResult(cfg.name, CheckStatus.ERROR, url, "HTTP $sc")
                }
                if (sc == 200 && cfg.present.any { text.contains(it) }) {
                    return SocialResult(cfg.name, CheckStatus.FOUND, url, "200 + present-indicator")
                }
                if (sc == 200) {
                    return SocialResult(cfg.name, CheckStatus.UNCERTAIN, url, "200 (no clear signal)")
                }
                SocialResult(cfg.name, CheckStatus.UNCERTAIN, url, "HTTP $sc")
            }
        } catch (_: SocketTimeoutException) {
            SocialResult(cfg.name, CheckStatus.ERROR, url, "timeout")
        } catch (_: IOException) {
            SocialResult(cfg.name, CheckStatus.ERROR, url, "connection error")
        } catch (e: Exception) {
            SocialResult(cfg.name, CheckStatus.ERROR, url, e.javaClass.simpleName)
        }
    }

    fun formatSocialReport(username: String, results: List<SocialResult>): String {
        val found = results.filter { it.status == CheckStatus.FOUND }
            .map { "${it.platform}: ${it.url}  (${it.reason})" }
        val uncertain = results.filter { it.status == CheckStatus.UNCERTAIN }
            .map { "${it.platform}: ${it.url} (${it.reason})" }
        val notFound = results.filter { it.status == CheckStatus.NOT_FOUND }
            .map { it.platform }
        val errors = results.filter { it.status == CheckStatus.ERROR }
            .map { "${it.platform} (${it.reason})" }

        val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        return buildString {
            appendLine("Username: $username")
            appendLine("Checked: $ts")
            appendLine()
            appendLine("== FOUND ==")
            appendLine((found.ifEmpty { listOf("(none)") }).joinToString("\n"))
            appendLine()
            appendLine("== UNCERTAIN ==")
            appendLine((uncertain.ifEmpty { listOf("(none)") }).joinToString("\n"))
            appendLine()
            appendLine("== NOT FOUND ==")
            appendLine((notFound.ifEmpty { listOf("(none)") }).joinToString("\n"))
            appendLine()
            appendLine("== ERRORS ==")
            appendLine((errors.ifEmpty { listOf("(none)") }).joinToString("\n"))
        }
    }

    data class EmailAnalysis(
        val email: String,
        val username: String,
        val domain: String,
        val ip: String?,
        val isDisposable: Boolean,
        val isMajorProvider: Boolean,
        val mxRecords: List<String>,
        val mxLookupNote: String
    ) {
        fun toReportText(): String = buildString {
            appendLine("Email       : $email")
            appendLine("Username    : $username")
            appendLine("Domain      : $domain")
            appendLine("Domain IP   : ${ip ?: "Failed (not resolvable)"}")
            appendLine("Disposable  : ${if (isDisposable) "YES (temporary email service)" else "No"}")
            if (isMajorProvider) {
                appendLine("Provider    : Major public provider")
            }
            if (mxRecords.isNotEmpty()) {
                appendLine("MX Records  :")
                mxRecords.forEach { appendLine("  $it") }
            } else {
                appendLine("MX Records  : $mxLookupNote")
            }
        }
    }

    fun analyzeEmail(rawEmail: String): EmailAnalysis {
        val email = rawEmail.trim().lowercase(Locale.ROOT)
        val parts = email.split("@")
        val username = parts[0]
        val domain = parts[1]

        val ip = try {
            InetAddress.getByName(domain).hostAddress
        } catch (_: Exception) {
            null
        }

        val isDisposable = domain in DISPOSABLE_DOMAINS
        val isMajorProvider = domain in COMMON_PROVIDERS
        val (mxRecords, mxNote) = lookupMxRecords(domain)

        return EmailAnalysis(
            email = email,
            username = username,
            domain = domain,
            ip = ip,
            isDisposable = isDisposable,
            isMajorProvider = isMajorProvider,
            mxRecords = mxRecords,
            mxLookupNote = mxNote
        )
    }

    private fun lookupMxRecords(domain: String): Pair<List<String>, String> {
        val encoded = URLEncoder.encode(domain, "UTF-8")
        val endpoints = listOf(
            "https://dns.google/resolve?name=$encoded&type=MX",
            "https://cloudflare-dns.com/dns-query?name=$encoded&type=MX"
        )
        for (url in endpoints) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .header("User-Agent", randUa())
                    .build()
                val resultPair = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        null
                    } else {
                        val body = resp.body?.string()
                        if (body.isNullOrBlank()) {
                            null
                        } else {
                            val json = JSONObject(body)
                            val answers = json.optJSONArray("Answer")
                            if (answers == null) {
                                emptyList<String>() to "none"
                            } else {
                                val records = mutableListOf<String>()
                                for (i in 0 until answers.length()) {
                                    val obj = answers.optJSONObject(i) ?: continue
                                    if (obj.optInt("type") == 15) {
                                        val data = obj.optString("data", "").trim()
                                        if (data.isNotEmpty()) records.add(data)
                                    }
                                }
                                if (records.isNotEmpty()) {
                                    records.sorted() to "ok"
                                } else {
                                    emptyList<String>() to "none"
                                }
                            }
                        }
                    }
                }
                if (resultPair != null) return resultPair
            } catch (_: Exception) {
                // try fallback endpoint
            }
        }
        return emptyList<String>() to "unavailable (no DoH response)"
    }

    data class PhoneCandidate(
        val raw: String,
        val digits: String,
        val hint: String
    )

    fun analyzePhones(text: String): List<PhoneCandidate> {
        val seen = linkedSetOf<String>()
        val results = mutableListOf<PhoneCandidate>()
        for (match in PHONE_REGEX.findAll(text)) {
            val raw = match.value.trim()
            val digits = raw.replace(Regex("\\D"), "")
            if (digits.length in 8..15 && seen.add(digits)) {
                val hint = when {
                    raw.startsWith("+") -> "international format"
                    digits.length == 10 -> "10-digit, possibly local"
                    else -> ""
                }
                results.add(PhoneCandidate(raw, digits, hint))
            }
        }
        return results
    }

    fun formatPhoneReport(candidates: List<PhoneCandidate>): String = buildString {
        appendLine("Found ${candidates.size} unique candidate number(s):")
        for (c in candidates) {
            val hintStr = if (c.hint.isNotEmpty()) "  [${c.hint}]" else ""
            appendLine("  ${c.raw}  →  digits=${c.digits}$hintStr")
        }
    }

    data class TextAnalysis(
        val characters: Int,
        val totalWords: Int,
        val uniqueWords: Int,
        val lexicalDensity: Double,
        val sentences: Int,
        val avgWordsPerSentence: Double,
        val avgWordLength: Double,
        val topAll: List<Pair<String, Int>>,
        val topContent: List<Pair<String, Int>>
    ) {
        fun toReportText(): String = buildString {
            appendLine("Characters      : $characters")
            appendLine("Words           : $totalWords")
            appendLine("Unique words    : $uniqueWords")
            appendLine(String.format(Locale.US, "Lexical density : %.1f%%", lexicalDensity))
            appendLine("Sentences       : $sentences")
            appendLine(String.format(Locale.US, "Avg words/sent  : %.1f", avgWordsPerSentence))
            appendLine(String.format(Locale.US, "Avg word length : %.1f", avgWordLength))
            appendLine()
            appendLine("Top 10 words (all):")
            topAll.forEach { (w, c) -> appendLine(String.format(Locale.US, "  %-15s %d", w, c)) }
            appendLine()
            appendLine("Top 10 content words:")
            topContent.forEach { (w, c) -> appendLine(String.format(Locale.US, "  %-15s %d", w, c)) }
        }
    }

    fun analyzeText(rawText: String): TextAnalysis {
        val text = rawText.trim()
        val wordRegex = Regex("[\\p{L}\\p{N}_']+")
        val words = wordRegex.findAll(text.lowercase(Locale.ROOT)).map { it.value }.toList()
        val total = words.size
        val unique = words.toSet().size
        val allCounts = words.groupingBy { it }.eachCount()
        val topAll = allCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(10)
            .map { it.key to it.value }

        val contentCounts = words.filter { it !in STOP_WORDS }.groupingBy { it }.eachCount()
        val topContent = contentCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(10)
            .map { it.key to it.value }

        val sentences = text.split(Regex("[.!?؟]+")).count { it.isNotBlank() }
        val avgSentLen = if (sentences > 0) total.toDouble() / sentences else 0.0
        val avgWordLen = if (total > 0) words.sumOf { it.length }.toDouble() / total else 0.0
        val density = if (total > 0) unique.toDouble() / total * 100.0 else 0.0

        return TextAnalysis(
            characters = text.length,
            totalWords = total,
            uniqueWords = unique,
            lexicalDensity = density,
            sentences = sentences,
            avgWordsPerSentence = avgSentLen,
            avgWordLength = avgWordLen,
            topAll = topAll,
            topContent = topContent
        )
    }
}
