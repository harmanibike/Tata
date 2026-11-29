package com.harmanibike.voiceo3

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.text.Html
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class NetworkHelper(context: Context, private val knowledgeStore: KnowledgeStore) {
    private val appContext = context.applicationContext

    private data class NewsItem(
        val title: String,
        val description: String,
        val link: String,
        val source: String,
        val publishedAt: Date
    )

    fun hasInternetConnection(): Boolean {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }


    /**
     * Pencarian web tanpa API AI atau API key.
     * Google News RSS menjadi jalur utama/cadangan ringan; DuckDuckGo HTML
     * digunakan untuk hasil web umum jika RSS tidak memberikan hasil.
     * Kegagalan jaringan selalu dikembalikan sebagai pesan yang terlihat,
     * bukan null yang membuat pertanyaan masuk lagi ke dialog belum terjawab.
     */
    suspend fun searchWeb(
        query: String,
        maxResults: Int = 5,
        newsSearch: Boolean = false,
        dateWindowDays: Int? = null
    ): String? = withContext(Dispatchers.IO) {
        val resultLimit = maxResults.coerceIn(1, 10)
        val cleanQuery = query.trim().take(300)
        if (cleanQuery.isBlank() && !newsSearch) return@withContext "Tulis kata kunci yang ingin dicari."
        if (!runCatching { hasInternetConnection() }.getOrDefault(false)) {
            return@withContext "Internet belum terhubung atau belum tervalidasi. Periksa Wi-Fi/data seluler lalu coba lagi."
        }

        // RSS berita hanya dipakai untuk permintaan berita. Pencarian layanan,
        // produk, dan web umum langsung menuju mesin pencari web.
        val cutoff = dateWindowDays?.let { days ->
            Date(System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L)
        }
        val rssResults = if (newsSearch) {
            val enabledFeeds = knowledgeStore.getEnabledNewsSources()
                .filter { (name, url) -> name.isNotBlank() && (url.startsWith("https://") || url.startsWith("http://")) }
            val customItems = enabledFeeds.flatMap { (source, url) ->
                runCatching { readFeed(url, feedDisplayName(source, url)) }.getOrDefault(emptyList())
            }
            val googleUrl = if (cleanQuery.isBlank()) {
                "https://news.google.com/rss?hl=id&gl=ID&ceid=ID:id"
            } else {
                "https://news.google.com/rss/search?q=" +
                    android.net.Uri.encode(cleanQuery) + "&hl=id&gl=ID&ceid=ID:id"
            }
            val googleItems = runCatching { readFeed(googleUrl, "Google News") }
                .getOrDefault(emptyList())
                .sortedByDescending { it.publishedAt }
                .take(5)
                .map { normalizeGoogleNewsItem(it) }
            val candidates = (customItems + googleItems)
                .distinctBy { newsDeduplicationKey(it) }
                .filter { NewsTopicMatcher.matches(cleanQuery, it.title, it.description) }
                .filter { cutoff == null || !it.publishedAt.before(cutoff) }
                .sortedByDescending { it.publishedAt }
            distributeBySource(candidates, resultLimit)
        } else emptyList()

        if (rssResults.isNotEmpty()) {
            return@withContext buildNewsResearchSummary(rssResults, cleanQuery).take(5000)
        }

        if (newsSearch && cleanQuery.isBlank()) {
            return@withContext "Belum ada berita yang dapat diambil dari sumber berita saat ini."
        }

        // Rentang waktu hanya dapat dijamin dari feed berita yang menyediakan tanggal.
        // Jangan mengganti hasil kosong dengan halaman web tanpa tanggal terverifikasi.
        if (newsSearch && dateWindowDays != null) {
            return@withContext "Tidak ditemukan berita yang cocok dengan topik “$cleanQuery” dalam $dateWindowDays hari terakhir. Tata tidak menggantinya dengan hasil tanpa tanggal yang jelas."
        }

        // Pencarian web umum dan layanan.
        try {
            val browserAgent = "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
            // Collect each provider independently. A failure from one host does not stop others.
            val duckAttempt = runCatching {
                val doc = Jsoup.connect("https://html.duckduckgo.com/html/").data("q", cleanQuery)
                    .userAgent(browserAgent).timeout(12_000).maxBodySize(1_500_000).get()
                doc.select("a.result__a").mapNotNull { link ->
                    val title = link.text().trim()
                    val href = link.absUrl("href").ifBlank { link.attr("href") }
                    val url = resolveSearchUrl(href)
                    val snippet = link.parent()?.parent()?.selectFirst(".result__snippet")?.text()?.trim().orEmpty()
                    if (title.isBlank() || !url.startsWith("https://") || !NewsTopicMatcher.matches(cleanQuery, title, snippet)) null
                    else WebResult(title, url, snippet, searchProvider = "DuckDuckGo")
                }
            }
            val duckResults = duckAttempt.getOrDefault(emptyList())

            val bingAttempt = runCatching {
                val doc = Jsoup.connect("https://www.bing.com/search").data("q", cleanQuery)
                    .userAgent(browserAgent).timeout(12_000).maxBodySize(1_500_000).get()
                doc.select("li.b_algo").mapNotNull { result ->
                    val link = result.selectFirst("h2 a") ?: return@mapNotNull null
                    val title = link.text().trim()
                    val url = link.absUrl("href")
                    val snippet = result.selectFirst(".b_caption p, p")?.text()?.trim().orEmpty()
                    if (title.isBlank() || !url.startsWith("https://") || !NewsTopicMatcher.matches(cleanQuery, title, snippet)) null
                    else WebResult(title, url, snippet, searchProvider = "Bing")
                }
            }
            val bingResults = bingAttempt.getOrDefault(emptyList())

            val googleAttempt = runCatching {
                val doc = Jsoup.connect("https://www.google.com/search").data("q", cleanQuery)
                    .userAgent(browserAgent).header("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
                    .timeout(12_000).maxBodySize(1_500_000).get()
                doc.select("a:has(h3)").mapNotNull { link ->
                    val title = link.selectFirst("h3")?.text()?.trim().orEmpty()
                    val href = link.absUrl("href")
                    val parsed = runCatching { android.net.Uri.parse(href) }.getOrNull()
                    val url = if (parsed?.host?.endsWith("google.com") == true) {
                        parsed.getQueryParameter("q") ?: parsed.getQueryParameter("url") ?: ""
                    } else href
                    val snippet = link.parent()?.parent()?.text()?.trim().orEmpty()
                    if (title.isBlank() || !url.startsWith("https://") || url.contains("google.com/search") ||
                        !NewsTopicMatcher.matches(cleanQuery, title, snippet)) null
                    else WebResult(title, url, snippet, searchProvider = "Google")
                }
            }
            val googleResults = googleAttempt.getOrDefault(emptyList())

            // Wikipedia HTML search is an additional public, no-key source for
            // general knowledge. It is deliberately not used as a current-news feed.
            val wikipediaAttempt = runCatching { searchWikipedia(cleanQuery, browserAgent) }
            val wikipediaResults = wikipediaAttempt.getOrDefault(emptyList())

            // Public Google News RSS is a lightweight fallback when search-page HTML
            // is blocked or its markup changes. It does not require an API key.
            val rssFallbackAttempt = runCatching {
                val rssUrl = "https://news.google.com/rss/search?q=" +
                    android.net.Uri.encode(cleanQuery) + "&hl=id&gl=ID&ceid=ID:id"
                readFeed(rssUrl, "Google News RSS")
                    .filter { NewsTopicMatcher.matches(cleanQuery, it.title, it.description) }
                    .sortedByDescending { it.publishedAt }
                    .take(resultLimit)
                    .map { item ->
                        val normalized = normalizeGoogleNewsItem(item)
                        WebResult(normalized.title, normalized.link, normalized.description, searchProvider = "Google News RSS")
                    }
            }
            val rssFallbackResults = rssFallbackAttempt.getOrDefault(emptyList())

            // Report transport errors separately from successful requests whose HTML
            // no longer matches our parser. An empty parsed list is not proof of an outage.
            fun providerStatus(name: String, attempt: Result<*>, count: Int): String {
                val error = attempt.exceptionOrNull()
                return when {
                    error != null -> "$name: ${describeSearchFailure(error)}"
                    count == 0 -> "$name: respons diterima, tetapi hasil tidak terbaca atau kosong"
                    else -> "$name: $count hasil terbaca"
                }
            }
            val providerDiagnostics = listOf(
                providerStatus("DuckDuckGo", duckAttempt, duckResults.size),
                providerStatus("Bing", bingAttempt, bingResults.size),
                providerStatus("Google", googleAttempt, googleResults.size),
                providerStatus("Wikipedia", wikipediaAttempt, wikipediaResults.size),
                providerStatus("Google News RSS", rssFallbackAttempt, rssFallbackResults.size)
            )

            val providerCount = listOf(duckResults, bingResults, googleResults, wikipediaResults, rssFallbackResults).count { it.isNotEmpty() }
            val results = (duckResults + bingResults + googleResults + wikipediaResults + rssFallbackResults)
                .groupBy { it.url.substringBefore("#").trimEnd('/') }
                .map { (_, matches) ->
                    val first = matches.first()
                    first.copy(
                        snippet = matches.map { it.snippet }.filter { it.isNotBlank() }.distinct().joinToString(" "),
                        searchProvider = matches.map { it.searchProvider }.distinct().joinToString(", ")
                    )
                }
                .sortedWith(compareByDescending<WebResult> { ResearchEvidenceAnalyzer.authorityScore(it.url) }
                    .thenByDescending { it.snippet.length })
                .take(resultLimit)
            if (providerCount == 0) {
                return@withContext buildString {
                    append("Belum ada hasil pencarian yang berhasil dibaca Tata. ")
                    append("Pemeriksaan jalur: ")
                    append(providerDiagnostics.joinToString("; "))
                    append(". Koneksi internet HP terdeteksi, tetapi itu belum memastikan mesin pencari dapat diakses. ")
                    append("Verifikasi SSL tetap aktif; coba lagi atau ganti jaringan jika masalah berlanjut.")
                }.take(1100)
            }

            if (results.isEmpty()) {
                return@withContext "Tidak ditemukan hasil yang cukup relevan dengan topik “$cleanQuery”. Tata tidak menggantinya dengan berita umum agar tidak menyesatkan. Coba kata kunci yang lebih spesifik."
            }

            // Satu host/penerbit hanya dihitung sekali agar beberapa artikel Wikipedia
            // tidak disajikan seolah-olah merupakan sumber independen.
            val independentResults = results.distinctBy { sourceHost(it.url) }.take(4)
            val pages = independentResults.map { result ->
                val body = runCatching { readWebPage(result.url) }.getOrDefault("")
                result.copy(content = body)
            }
            val usable = pages.filter { it.snippet.isNotBlank() || it.content.isNotBlank() }
            buildString {
                append(if (newsSearch) "Analisis informasi dari web" else "Hasil riset Tata")
                    .append(" untuk: ").append(cleanQuery).append("\n")
                append("Tata menggunakan hasil pencarian sebagai bahan analisis, bukan menampilkan artikel sebagai jawaban.\n\n")
                append(buildCrossSourceAnalysis(usable, cleanQuery)).append("\n\n")
                if (ResearchIntent.isHealthQuestion(cleanQuery)) {
                    val authorityCount = usable.count { ResearchEvidenceAnalyzer.authorityScore(it.url) >= 2 }
                    if (authorityCount < 2) {
                        append("Peringatan kesehatan: Tata belum menemukan sedikitnya dua sumber pemerintah/otoritas kesehatan yang dapat dikenali. Jangan jadikan hasil ini dasar diagnosis atau keputusan obat; konfirmasikan kepada tenaga kesehatan.\n\n")
                    } else {
                        append("Catatan kesehatan: sumber pemerintah/otoritas yang dikenali diprioritaskan, tetapi isi tetap perlu diperiksa dan jawaban ini bukan diagnosis atau resep.\n\n")
                    }
                }
                append("Rujukan yang diperiksa:\n")
                val display = if (usable.isNotEmpty()) usable else results
                display.forEachIndexed { i, item ->
                    val untrustedWarning = UntrustedContentGuard.displayWarning(item.title + "\n" + item.snippet + "\n" + item.content)
                    if (untrustedWarning != null) append(untrustedWarning).append("\n")
                    append(i + 1).append(". ").append(item.title).append("\n")
                    append("Mesin pencari: ").append(item.searchProvider).append("\n")
                    append("Jenis sumber: ").append(ResearchEvidenceAnalyzer.sourceLabel(item.url)).append("\n")
                    append("Tautan: ").append(item.url)
                    if (i != display.lastIndex) append("\n\n")
                }
            }.take(6000)
        } catch (error: Exception) {
            val sslFailure = generateSequence(error as Throwable?) { it.cause }
                .any { it is javax.net.ssl.SSLPeerUnverifiedException || it is javax.net.ssl.SSLHandshakeException }
            if (sslFailure) {
                "Tata belum dapat memverifikasi sambungan aman ke mesin pencari. Periksa tanggal dan waktu HP, koneksi, atau pengaturan jaringan, lalu coba lagi. Verifikasi keamanan tidak dimatikan."
            } else {
                "Pencarian internet belum berhasil. Periksa koneksi lalu coba lagi beberapa saat."
            }
        }
    }

    /**
     * Extracts query-relevant statements and counts distinct publisher hosts,
     * not the number of URLs or repeated keywords. This is evidence extraction,
     * not generative reasoning or automatic fact verification.
     */
    private fun sourceHost(value: String): String =
        runCatching {
            URL(value).host.lowercase(Locale.ROOT).removePrefix("www.")
        }.getOrDefault(value.substringBefore('/').lowercase(Locale.ROOT))

    private fun buildCrossSourceAnalysis(items: List<WebResult>, query: String): String {
        if (items.isEmpty()) return "Tata belum berhasil membaca isi sumber yang cukup relevan untuk menjawab pertanyaan ini."

        val ignored = setOf(
            "yang", "dan", "atau", "untuk", "dengan", "dari", "pada", "dalam", "adalah",
            "akan", "bisa", "dapat", "tidak", "juga", "lebih", "saat", "oleh", "karena",
            "apa", "bagaimana", "mengapa", "kenapa", "tentang", "the", "and", "for",
            "with", "from", "this", "that", "are", "was", "were", "have", "has"
        )
        val queryTokens = Regex("[\\p{L}\\p{N}]{3,}")
            .findAll(query.lowercase(Locale.ROOT))
            .map { it.value }
            .filterNot { it in ignored }
            .toSet()

        val distinctSources = items.distinctBy { sourceHost(it.url) }
        val findings = distinctSources.mapNotNull { item ->
            val text = listOf(item.title, item.snippet, item.content)
                .filter { it.isNotBlank() }
                .joinToString(". ")
            val candidates = Regex("(?<=[.!?])\\s+|\\n+")
                .split(text)
                .map { it.replace(Regex("\\s+"), " ").trim() }
                .filter { it.length in 45..420 }
                .distinct()
                .map { sentence ->
                    val tokens = Regex("[\\p{L}\\p{N}]{3,}")
                        .findAll(sentence.lowercase(Locale.ROOT))
                        .map { it.value }
                        .filterNot { it in ignored }
                        .toSet()
                    sentence to tokens.intersect(queryTokens).size
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .take(2)
                .map { it.first }
            if (candidates.isEmpty()) null else item to candidates
        }

        return buildString {
            append("Ringkasan berdasarkan isi halaman yang berhasil dibaca: ")
            append(findings.size).append(" dari ").append(distinctSources.size)
                .append(" penerbit memuat kalimat yang cocok dengan kata kunci pertanyaan.")
            if (distinctSources.size < 2) {
                append("\\n\\nCatatan: baru ada satu penerbit independen yang dapat diperiksa. ")
                append("Karena itu Tata belum dapat membandingkan atau mengonfirmasi klaim lintas sumber.")
            }
            if (findings.isEmpty()) {
                append("\\n\\nTata belum menemukan kalimat yang cukup relevan untuk dirangkum. ")
                append("Judul atau kemiripan kata saja tidak cukup untuk menyusun jawaban.")
            } else {
                append("\\n\\nTemuan yang relevan:")
                findings.forEach { (item, sentences) ->
                    append("\\n\\n• ").append(item.title)
                    sentences.forEach { sentence ->
                        append("\\n  ").append(sentence)
                    }
                    append("\\n  Penerbit: ").append(sourceHost(item.url))
                }
            }
            append("\\n\\nBatasan: ini ekstraksi informasi dari halaman, bukan verifikasi otomatis bahwa setiap klaim benar.")
        }
    }

    private fun describeSearchFailure(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }.toList()
        return when {
            chain.firstOrNull { it is javax.net.ssl.SSLPeerUnverifiedException || it is javax.net.ssl.SSLHandshakeException } != null -> {
                val sslError = chain.first { it is javax.net.ssl.SSLPeerUnverifiedException || it is javax.net.ssl.SSLHandshakeException }
                "SSL/sertifikat: ${(sslError.message ?: "verifikasi host gagal").replace(Regex("\\s+"), " ").take(100)}"
            }
            chain.any { it is java.net.SocketTimeoutException } -> "timeout"
            chain.any { it is java.net.UnknownHostException } -> "DNS/tidak dapat menemukan host"
            chain.any { it is java.net.ConnectException } -> "koneksi ditolak/terputus"
            chain.filterIsInstance<org.jsoup.HttpStatusException>().firstOrNull()?.let { it.statusCode } == 429 ->
                "HTTP 429: Wikipedia membatasi permintaan sementara; tunggu beberapa saat atau gunakan sumber lain"
            chain.filterIsInstance<org.jsoup.HttpStatusException>().firstOrNull() != null -> {
                val httpError = chain.filterIsInstance<org.jsoup.HttpStatusException>().first()
                "HTTP ${httpError.statusCode}: server menolak permintaan"
            }
            else -> (error.javaClass.simpleName + (error.message?.let { ": " + it } ?: "")).take(120)
        }
    }

    private data class WebResult(
        val title: String,
        val url: String,
        val snippet: String,
        val content: String = "",
        val searchProvider: String = "Tidak diketahui"
    )

    /**
     * Reads Indonesian Wikipedia's public HTML search page; no API key or
     * MediaWiki API endpoint is used. Search snippets are treated as leads,
     * and article pages are fetched separately for the research summary.
     */
    private fun searchWikipedia(query: String, browserAgent: String): List<WebResult> {
        val searchUrl = "https://id.wikipedia.org/w/index.php?search=" +
            android.net.Uri.encode(query)
        val doc = Jsoup.connect(searchUrl)
            // Identify the app honestly; Wikipedia may throttle generic scraper/browser agents.
            .userAgent("TataAI/2.4.1 (Android; https://github.com/harmanibike/Tata)")
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "id-ID,id;q=0.9,en;q=0.5")
            .header("Cache-Control", "no-cache")
            .timeout(15_000)
            .maxBodySize(1_500_000)
            .followRedirects(true)
            .get()

        val results = doc.select("li.mw-search-result, .mw-search-result").mapNotNull { item ->
            val link = item.selectFirst(".mw-search-result-heading a, a[href^=/wiki/]")
                ?: return@mapNotNull null
            val title = link.text().trim()
            val url = link.absUrl("href")
            val snippet = item.selectFirst(".searchresult")?.text()?.trim().orEmpty()
            if (title.isBlank() || !url.startsWith("https://id.wikipedia.org/wiki/") ||
                title.contains(":") || url.contains("/wiki/Special:")) null
            else WebResult(title, url, snippet, searchProvider = "Wikipedia Bahasa Indonesia")
        }.distinctBy { it.url }.take(5)

        if (results.isNotEmpty()) return results

        // Wikipedia may redirect a one-result search directly to its article.
        val articleBody = doc.selectFirst("#mw-content-text .mw-parser-output")
        val heading = doc.selectFirst("#firstHeading")?.text()?.trim().orEmpty()
        val canonical = doc.selectFirst("link[rel=canonical]")?.attr("href").orEmpty()
        return if (articleBody != null && heading.isNotBlank() &&
            canonical.startsWith("https://id.wikipedia.org/wiki/") && !heading.contains(":")) {
            listOf(WebResult(
                heading,
                canonical,
                articleBody.text().replace(Regex("\\s+"), " ").trim().take(500),
                searchProvider = "Wikipedia Bahasa Indonesia"
            ))
        } else emptyList()
    }

    private fun resolveSearchUrl(href: String): String {
        if (href.startsWith("https://") && !href.contains("duckduckgo.com/l/")) return href
        val query = runCatching { android.net.Uri.parse(href).getQueryParameter("uddg") }.getOrNull()
        return query.orEmpty()
    }

    private fun readWebPage(pageUrl: String): String {
        val doc: Document = Jsoup.connect(pageUrl)
            .userAgent("Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            .timeout(10_000)
            .maxBodySize(1_000_000)
            .followRedirects(true)
            .get()
        doc.select("script, style, nav, footer, header, aside, form, noscript, iframe, svg").remove()
        val main = doc.selectFirst("article, main, [role=main]") ?: doc.body()
        return main?.text()?.replace(Regex("\\s+"), " ")?.trim()?.take(1800).orEmpty()
    }

    suspend fun getTodayNews(): String = withContext(Dispatchers.IO) {
        if (!hasInternetConnection()) return@withContext "Internet tidak tersedia. Hubungkan HP ke internet untuk mengambil berita hari ini."

        val feeds = knowledgeStore.getEnabledNewsSources()
            .filter { (name, feedUrl) ->
                name.isNotBlank() && (feedUrl.startsWith("https://") || feedUrl.startsWith("http://"))
            }
        if (feeds.isEmpty()) {
            return@withContext "Belum ada sumber berita aktif di database Tata. Aktifkan sumber berita terlebih dahulu."
        }
        val jakartaZone = TimeZone.getTimeZone("Asia/Jakarta")
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            timeZone = jakartaZone
        }.format(Date())
        val allNews = mutableListOf<NewsItem>()
        val errors = mutableListOf<String>()

        feeds.forEach { (source, feedUrl) ->
            try {
                allNews += readFeed(feedUrl, feedDisplayName(source, feedUrl)).filter { item ->
                    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
                        timeZone = jakartaZone
                    }.format(item.publishedAt) == today
                }
            } catch (error: Exception) {
                errors += source
            }
        }

        val latest = distributeBySource(
            allNews.distinctBy { newsDeduplicationKey(it) }.sortedByDescending { it.publishedAt },
            5
        )
        if (latest.isEmpty()) {
            return@withContext if (errors.size == feeds.size) {
                "Maaf, semua sumber berita sedang tidak dapat diakses. Coba lagi beberapa saat."
            } else {
                "Belum ditemukan berita bertanggal hari ini dari sumber yang tersedia. Coba perbarui beberapa saat lagi."
            }
        }

        val timeFormat = SimpleDateFormat("HH:mm", Locale("id", "ID")).apply {
            timeZone = jakartaZone
        }
        buildString {
            append("Berita hari ini, ")
            append(SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date()))
            append(". Ditemukan ")
            append(latest.size)
            append(" berita terbaru.\n\n")
            append(formatNewsGroups(latest, timeFormat))
        }
    }

    /** News research reads available publisher pages and extracts query-relevant evidence. */
    private fun buildNewsResearchSummary(items: List<NewsItem>, query: String): String {
        val ignored = setOf("yang", "dan", "atau", "untuk", "dengan", "dari", "pada", "dalam", "adalah", "akan", "bisa", "dapat", "tidak", "juga", "lebih", "saat", "oleh", "karena", "tentang")
        val publishers = items.map { it.source }.distinct()
        // Read only a few original pages; retain RSS snippets when publishers block page access.
        val evidence = items.take(3).map { item ->
            val body = runCatching { readWebPage(item.link) }.getOrDefault("")
            WebResult(item.title, item.link, item.description, body, item.source)
        }
        val queryTokens = Regex("[\\p{L}]{3,}").findAll(query.lowercase(Locale.ROOT))
            .map { it.value }.filterNot { it in ignored }.toSet()
        fun keySentences(item: WebResult): List<String> {
            val text = listOf(item.content, item.snippet).filter { it.isNotBlank() }.joinToString(" ")
            return Regex("(?<=[.!?])\\s+|\\n+").split(text)
                .map { it.trim() }
                .filter { it.length in 65..420 }
                .distinct()
                .map { sentence ->
                    val tokens = Regex("[\\p{L}]{3,}").findAll(sentence.lowercase(Locale.ROOT))
                        .map { it.value }.toSet()
                    val overlap = tokens.intersect(queryTokens).size
                    val hasData = Regex("\\d").containsMatchIn(sentence)
                    sentence to (overlap * 2 + if (hasData) 1 else 0)
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
                .distinct()
                .take(2)
        }
        val readableCount = evidence.count { it.content.isNotBlank() }
        val points = evidence.map { it to keySentences(it) }
        val sourceTexts = evidence.map { "${it.title}. ${it.snippet} ${it.content}" }
        val recurring = evidence.map { item ->
            Regex("[\\p{L}]{4,}").findAll("${item.title} ${item.snippet} ${item.content}".lowercase(Locale.ROOT))
                .map { it.value }.filterNot { it in ignored }.toSet()
        }.flatten().groupingBy { it }.eachCount()
            .filter { it.value >= 2 }.keys.sortedByDescending { it.length }.take(6)
        val numbers = ResearchEvidenceAnalyzer.extractNumericStatements(sourceTexts)
        return buildString {
            append("Hasil riset Tata")
            if (query.isNotBlank()) append(" tentang ").append(query)
            append("\n\nTata menemukan ").append(items.size).append(" hasil berita dari ")
                .append(publishers.size).append(" penerbit. Isi halaman yang berhasil dibaca: ")
                .append(readableCount).append(" dari ").append(evidence.size).append(".")
            append("\n\nTemuan utama dari isi sumber:")
            var pointNumber = 0
            points.forEach { (item, sentences) ->
                append("\n\n").append(item.searchProvider).append(" — ").append(item.title)
                if (sentences.isNotEmpty()) {
                    sentences.forEach { sentence ->
                        pointNumber++
                        append("\n").append(pointNumber).append(". ").append(sentence)
                    }
                } else if (item.content.isBlank()) {
                    append("\nHalaman asli tidak berhasil dibaca; bagian ini hanya didukung judul dan cuplikan RSS.")
                } else {
                    append("\nIsi terbaca, tetapi belum ada kalimat yang cukup relevan dengan kata kunci untuk diringkas.")
                }
            }
            append("\n\nPerbandingan sementara:")
            if (recurring.isNotEmpty()) {
                append("\nPokok bahasan yang muncul di lebih dari satu sumber: ")
                    .append(recurring.joinToString(", "))
                    .append(". Ini menunjukkan irisan topik, bukan otomatis kesepakatan fakta.")
            } else append("\nBelum ada pokok bahasan yang dapat dipastikan berulang di beberapa sumber.")
            if (numbers.isNotEmpty()) {
                append("\nData angka/tanggal yang ditemukan (perlu cek konteks):")
                numbers.take(4).forEach { append("\n- ").append(it) }
            } else append("\nBelum ditemukan data angka dengan konteks/satuan yang dapat dikenali.")
            append("\n\nKesimpulan Tata: temuan di atas diambil dari teks sumber yang berhasil dibaca. Jika halaman tidak dapat diakses, Tata menandainya dan tidak mengarang isi. Ringkasan ini belum merupakan verifikasi independen atas setiap klaim.")
            append("\n\nReferensi:")
            items.forEachIndexed { index, item ->
                append("\n").append(index + 1).append(". ").append(item.title)
                append("\n   Penerbit: ").append(item.source)
                append("\n   Tautan: ").append(item.link)
            }
        }.take(5000)
    }

    /** Feeds from the same publisher stay under one heading, even when they cover different sections. */
    private fun feedDisplayName(name: String, feedUrl: String): String =
        canonicalPublisher(name, feedUrl).ifBlank { name.trim() }

    private fun normalizeGoogleNewsItem(item: NewsItem): NewsItem {
        // Google News appends the publisher after the final " - " in most RSS headlines.
        val suffix = Regex("""\s+-\s+([^-]{2,100})$""").find(item.title)
        val publisher = suffix?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val cleanTitle = if (publisher.isNotBlank()) item.title.substring(0, suffix!!.range.first).trim() else item.title
        val source = canonicalPublisher(publisher).ifBlank { item.source }
        val resolvedLink = resolveGoogleNewsArticleLink(item.link)
        return item.copy(title = cleanTitle.ifBlank { item.title }, source = source, link = resolvedLink)
    }

    private fun canonicalPublisher(value: String, feedUrl: String = ""): String {
        val normalized = value.trim()
        val lower = normalized.lowercase(Locale.ROOT)
        val host = runCatching { URL(feedUrl).host.lowercase(Locale.ROOT) }.getOrDefault("")
        return when {
            lower.contains("antara") || host.contains("antaranews.com") -> "ANTARA"
            lower.contains("cnn") || host.contains("cnnindonesia.com") -> "CNN Indonesia"
            lower.contains("cna") || host.contains("cna.id") -> "CNA Indonesia"
            else -> normalized
        }
    }

    /** Prefer the publisher's original URL; keep the Google News URL if it cannot be resolved safely. */
    private fun resolveGoogleNewsArticleLink(link: String): String {
        if (!link.startsWith("https://news.google.com/")) return link
        return runCatching {
            val connection = (URL(link).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                requestMethod = "GET"
                connectTimeout = 2_000
                readTimeout = 2_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                setRequestProperty("Range", "bytes=0-0")
            }
            try {
                connection.responseCode
                val destination = connection.url.toString()
                val host = URL(destination).host.lowercase(Locale.ROOT)
                if (host != "news.google.com" && !host.endsWith(".google.com")) destination else link
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(link)
    }

    private fun newsDeduplicationKey(item: NewsItem): String {
        val titleKey = item.title.lowercase(Locale.ROOT)
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .trim()
        if (titleKey.isNotBlank()) return "title:$titleKey"
        return "url:${item.link.substringBefore('?').trimEnd('/')}"
    }

    /** Selects newest items while rotating between publishers to avoid one feed dominating. */
    private fun distributeBySource(items: List<NewsItem>, limit: Int): List<NewsItem> {
        val queues = items.groupBy { it.source }.mapValues { (_, values) ->
            values.sortedByDescending { it.publishedAt }
        }
        val sources = queues.keys.sorted()
        val result = mutableListOf<NewsItem>()
        var round = 0
        while (result.size < limit) {
            var added = false
            sources.forEach { source ->
                val item = queues[source]?.getOrNull(round)
                if (item != null && result.size < limit) {
                    result += item
                    added = true
                }
            }
            if (!added) break
            round++
        }
        return result
    }

    /** Keeps publisher feeds visually separate instead of mixing all articles into one list. */
    private fun formatNewsGroups(
        items: List<NewsItem>,
        timeFormat: SimpleDateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    ): String = buildString {
        timeFormat.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        var number = 1
        items.groupBy { it.source }.forEach { (source, articles) ->
            append("【").append(source).append("】\n")
            articles.sortedByDescending { it.publishedAt }.forEach { item ->
                val warning = UntrustedContentGuard.displayWarning(item.title + "\n" + item.description)
                if (warning != null) append(warning).append("\n")
                append(number++).append(". ").append(item.title).append("\n")
                val description = item.description.trim()
                val sameAsTitle = description.equals(item.title.trim(), ignoreCase = true) ||
                    description.startsWith(item.title.trim(), ignoreCase = true)
                if (description.isNotBlank() && !sameAsTitle) append(description.take(260)).append("\n")
                append("Tanggal: ").append(timeFormat.format(item.publishedAt)).append(" WIB\n")
                append("Tautan: ").append(item.link).append("\n\n")
            }
        }
    }.trim()

    private fun readFeed(feedUrl: String, source: String): List<NewsItem> {
        val connection = (URL(feedUrl).openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 12_000
            connection.setRequestProperty("User-Agent", "TataAI/2.0 (Android news reader)")
            connection.setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            val status = connection.responseCode
            if (status !in 200..299) error("RSS HTTP $status")
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            return connection.inputStream.use { input ->
                parser.setInput(input, null)
                val result = mutableListOf<NewsItem>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG &&
                        (parser.name.equals("item", true) || parser.name.equals("entry", true))
                    ) {
                        parseItem(parser, source, parser.name)?.let(result::add)
                    }
                    event = parser.next()
                }
                result
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseItem(parser: XmlPullParser, source: String, itemTag: String): NewsItem? {
        var title = ""
        var description = ""
        var link = ""
        var published = ""
        val depth = parser.depth
        while (true) {
            val event = parser.next()
            if (event == XmlPullParser.END_TAG && parser.depth == depth && parser.name.equals(itemTag, true)) break
            if (event == XmlPullParser.START_TAG) {
                when (parser.name.lowercase(Locale.ROOT)) {
                    "title" -> title = parser.nextText().trim()
                    "link" -> {
                        val href = parser.getAttributeValue(null, "href").orEmpty().trim()
                        if (href.isNotBlank()) {
                            link = href
                        } else {
                            val textValue = runCatching { parser.nextText().trim() }.getOrDefault("")
                            if (textValue.isNotBlank()) link = textValue
                        }
                    }
                    "description", "summary", "content" -> {
                        val textValue = runCatching { parser.nextText().trim() }.getOrDefault("")
                        if (textValue.isNotBlank()) description = textValue
                    }
                    "pubdate", "published", "updated" -> if (published.isBlank()) published = parser.nextText().trim()
                }
            }
        }
        val date = parsePublishedDate(published) ?: return null
        val cleanDescription = Html.fromHtml(description, Html.FROM_HTML_MODE_COMPACT)
            .toString().replace(Regex("\\s+"), " ").trim()
        if (title.isBlank() || link.isBlank()) return null
        return NewsItem(title, cleanDescription, link, source, date)
    }

    private fun parsePublishedDate(value: String): Date? {
        if (value.isBlank()) return null
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss z",
            "EEE, d MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        return patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = true
                    timeZone = TimeZone.getTimeZone("GMT")
                }.parse(value)
            }.getOrNull()
        }
    }
}
