package com.example.data.importer

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.model.ContentType
import com.example.data.model.ParsedImportDraft
import com.example.data.model.SocialPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class SocialDataImporter {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun readUriText(context: Context, uri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val contentResolver = context.contentResolver
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "imported_export"
                val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to open selected file")
                fileName to text
            }
        }

    suspend fun fetchUrlAndParse(
        url: String,
        platformHint: SocialPlatform
    ): Result<List<ParsedImportDraft>> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = url.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "PulsePressImporter/1.0 (Android)")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: Could not fetch feed from URL")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) error("Response from URL was empty")
                parseRawText(body, platformHint)
            }
        }
    }

    fun parseRawText(
        rawText: String,
        platformHint: SocialPlatform
    ): List<ParsedImportDraft> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Strip Twitter/X JS export wrapper: window.YTD.tweets.part0 = [...]
        val cleanedJsonCandidate = trimmed
            .replace(Regex("^window\\.YTD\\.[a-zA-Z0-9_.]+\\s*=\\s*"), "")
            .trim()
            .trimEnd(';')

        return when {
            cleanedJsonCandidate.startsWith("{") || cleanedJsonCandidate.startsWith("[") ->
                parseJsonExport(cleanedJsonCandidate, platformHint)
            trimmed.startsWith("<") && (trimmed.contains("<rss", true) || trimmed.contains("<feed", true) || trimmed.contains("<item", true) || trimmed.contains("<entry", true)) ->
                parseRssOrAtom(trimmed, platformHint)
            trimmed.startsWith("<") ->
                parseHtmlArticle(trimmed, platformHint)
            looksLikeCsv(trimmed) ->
                parseCsvExport(trimmed, platformHint)
            else ->
                parseMarkdownOrTextBlocks(trimmed, platformHint)
        }.take(50)
    }

    private fun parseJsonExport(jsonText: String, platformHint: SocialPlatform): List<ParsedImportDraft> {
        val results = mutableListOf<ParsedImportDraft>()
        val itemsArray: JSONArray? = if (jsonText.startsWith("[")) {
            JSONArray(jsonText)
        } else {
            val root = JSONObject(jsonText)
            extractFirstArray(root)
        }

        if (itemsArray != null) {
            for (i in 0 until itemsArray.length()) {
                val elem = itemsArray.opt(i)
                val obj = when (elem) {
                    is JSONObject -> elem.optJSONObject("tweet") ?: elem.optJSONObject("node") ?: elem
                    else -> null
                } ?: continue

                parseSingleJsonItem(obj, platformHint)?.let { results.add(it) }
            }
        } else if (jsonText.startsWith("{")) {
            parseSingleJsonItem(JSONObject(jsonText), platformHint)?.let { results.add(it) }
        }
        return results
    }

    private fun extractFirstArray(root: JSONObject): JSONArray? {
        // Common export containers across Instagram, TikTok, JSON Feed, WordPress, Mastodon
        val knownPaths = listOf(
            listOf("items"),
            listOf("posts"),
            listOf("data"),
            listOf("entries"),
            listOf("organic_insights_posts"),
            listOf("ig_reels_media"),
            listOf("Video", "Videos", "VideoList"),
            listOf("Activity", "Like List", "ItemFavoriteList"),
            listOf("Post", "Posts", "PostList"),
        )
        for (path in knownPaths) {
            var current: Any? = root
            for (segment in path) {
                current = (current as? JSONObject)?.opt(segment)
            }
            if (current is JSONArray) return current
        }
        val keys = root.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = root.opt(k)
            if (v is JSONArray && v.length() > 0) return v
        }
        return null
    }

    private fun parseSingleJsonItem(obj: JSONObject, platformHint: SocialPlatform): ParsedImportDraft? {
        // Instagram media array item support
        val mediaArr = obj.optJSONArray("media")
        val firstMedia = mediaArr?.optJSONObject(0)

        val rawTitle = listOfNotNull(
            obj.optString("title").takeIf { it.isNotBlank() },
            obj.optString("headline").takeIf { it.isNotBlank() },
            obj.optString("name").takeIf { it.isNotBlank() },
            firstMedia?.optString("title")?.takeIf { it.isNotBlank() },
        ).firstOrNull()

        val rawBody = listOfNotNull(
            obj.optString("content_text").takeIf { it.isNotBlank() },
            obj.optString("body").takeIf { it.isNotBlank() },
            obj.optString("content").takeIf { it.isNotBlank() },
            obj.optString("full_text").takeIf { it.isNotBlank() },
            obj.optString("text").takeIf { it.isNotBlank() },
            obj.optString("caption").takeIf { it.isNotBlank() },
            obj.optString("description").takeIf { it.isNotBlank() },
            obj.optString("summary").takeIf { it.isNotBlank() },
            obj.optString("content_html").takeIf { it.isNotBlank() }?.let { stripHtml(it) },
            firstMedia?.optString("title")?.takeIf { it.isNotBlank() },
        ).firstOrNull() ?: ""

        val cleanTitle = (rawTitle ?: rawBody.lineSequence().firstOrNull()?.take(72) ?: "Imported Post")
            .trim()
            .take(120)
        val cleanBody = rawBody.ifBlank { cleanTitle }.trim().take(11500)
        if (cleanTitle.isBlank() && cleanBody.isBlank()) return null

        val likes = listOf("likes", "likeCount", "like_count", "favorite_count", "Likes", "score")
            .firstNotNullOfOrNull { key ->
                obj.opt(key)?.toString()?.replace(",", "")?.toLongOrNull()
            } ?: 0L

        val dateLabel = formatTimestampOrLabel(
            obj.opt("creation_timestamp")
                ?: obj.opt("created_at")
                ?: obj.opt("date_published")
                ?: obj.opt("Date")
                ?: obj.opt("publishedAt")
                ?: firstMedia?.opt("creation_timestamp")
        )

        val tags = extractTags(obj, cleanTitle, cleanBody, platformHint)
        val isVideoHint = platformHint == SocialPlatform.TIKTOK ||
            platformHint == SocialPlatform.YOUTUBE ||
            obj.optString("type").contains("video", true) ||
            obj.optString("media_type").contains("video", true) ||
            obj.optString("Link").contains("tiktok", true) ||
            obj.optString("uri").endsWith(".mp4", true) ||
            firstMedia?.optString("uri")?.endsWith(".mp4", true) == true

        return ParsedImportDraft(
            title = cleanTitle,
            body = cleanBody,
            mediaType = if (isVideoHint) ContentType.VIDEO else ContentType.BLOG,
            tags = tags,
            originalLikes = likes.coerceAtLeast(0L),
            originalDateLabel = dateLabel,
            sourcePlatform = platformHint
        )
    }

    private fun parseRssOrAtom(xmlText: String, platformHint: SocialPlatform): List<ParsedImportDraft> {
        val items = mutableListOf<ParsedImportDraft>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlText))

        var insideItem = false
        var currentTag = ""
        var title = ""
        var body = ""
        var pubDate = ""
        val tags = mutableListOf<String>()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.lowercase(Locale.US)
                    if (currentTag == "item" || currentTag == "entry") {
                        insideItem = true
                        title = ""
                        body = ""
                        pubDate = ""
                        tags.clear()
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideItem) {
                        val text = parser.text ?: ""
                        when (currentTag) {
                            "title" -> title += text
                            "description", "summary", "content", "content:encoded", "media:description" -> body += text
                            "pubdate", "published", "updated" -> pubDate += text
                            "category" -> if (text.isNotBlank() && tags.size < 6) tags.add(text.trim().take(24))
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endName = parser.name.lowercase(Locale.US)
                    if ((endName == "item" || endName == "entry") && insideItem) {
                        insideItem = false
                        val cleanTitle = stripHtml(title).trim().take(120)
                        val cleanBody = stripHtml(body).trim().take(11500)
                        if (cleanTitle.isNotBlank()) {
                            val isVideo = platformHint == SocialPlatform.YOUTUBE ||
                                xmlText.contains("youtube.com", true)
                            items.add(
                                ParsedImportDraft(
                                    title = cleanTitle,
                                    body = cleanBody.ifBlank { cleanTitle },
                                    mediaType = if (isVideo) ContentType.VIDEO else ContentType.BLOG,
                                    tags = tags.ifEmpty { listOf(platformHint.displayName.take(20)) },
                                    originalLikes = 0L,
                                    originalDateLabel = pubDate.trim().take(32),
                                    sourcePlatform = platformHint
                                )
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return items
    }

    private fun parseHtmlArticle(html: String, platformHint: SocialPlatform): List<ParsedImportDraft> {
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
        val h1Match = Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
        val paragraphs = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(html)
            .map { stripHtml(it.groupValues[1]).trim() }
            .filter { it.isNotBlank() }
            .toList()

        val title = stripHtml(h1Match ?: titleMatch ?: "Imported Article").trim().take(120)
        val body = paragraphs.joinToString("\n\n").ifBlank { stripHtml(html) }.trim().take(11500)
        if (title.isBlank() && body.isBlank()) return emptyList()

        return listOf(
            ParsedImportDraft(
                title = title.ifBlank { "Imported Article" },
                body = body,
                mediaType = ContentType.BLOG,
                tags = extractHashtags(body).ifEmpty { listOf("Article", "Imported") },
                originalLikes = 0L,
                originalDateLabel = currentDateLabel(),
                sourcePlatform = platformHint
            )
        )
    }

    private fun looksLikeCsv(text: String): Boolean {
        val lines = text.lines().filter { it.isNotBlank() }
        return lines.size >= 2 && lines.first().contains(",")
    }

    private fun parseCsvExport(csvText: String, platformHint: SocialPlatform): List<ParsedImportDraft> {
        val lines = csvText.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        val headers = splitCsvLine(lines.first()).map { it.lowercase(Locale.US).trim() }

        val titleIdx = headers.indexOfFirst { it.contains("title") || it.contains("headline") || it.contains("name") }
        val bodyIdx = headers.indexOfFirst { it.contains("description") || it.contains("body") || it.contains("text") || it.contains("caption") || it.contains("content") }
        val dateIdx = headers.indexOfFirst { it.contains("date") || it.contains("time") || it.contains("published") }
        val likesIdx = headers.indexOfFirst { it.contains("like") || it.contains("view") || it.contains("score") }

        return lines.drop(1).mapNotNull { row ->
            val cols = splitCsvLine(row)
            if (cols.isEmpty()) return@mapNotNull null
            val rawTitle = cols.getOrNull(titleIdx)?.trim().orEmpty()
            val rawBody = cols.getOrNull(bodyIdx)?.trim().orEmpty()
            val title = rawTitle.ifBlank { rawBody.take(72) }.ifBlank { cols.first().take(72) }.take(120)
            val body = rawBody.ifBlank { cols.joinToString(" • ") }.take(11500)
            if (title.isBlank()) return@mapNotNull null

            val likes = cols.getOrNull(likesIdx)?.replace(",", "")?.toLongOrNull() ?: 0L
            val dateLabel = cols.getOrNull(dateIdx)?.trim()?.take(32) ?: ""
            val isVideo = platformHint == SocialPlatform.YOUTUBE || platformHint == SocialPlatform.TIKTOK

            ParsedImportDraft(
                title = title,
                body = body,
                mediaType = if (isVideo) ContentType.VIDEO else ContentType.BLOG,
                tags = extractHashtags("$title $body").ifEmpty { listOf(platformHint.displayName.take(20)) },
                originalLikes = likes.coerceAtLeast(0L),
                originalDateLabel = dateLabel,
                sourcePlatform = platformHint
            )
        }
    }

    private fun parseMarkdownOrTextBlocks(text: String, platformHint: SocialPlatform): List<ParsedImportDraft> {
        val sections = text.split(Regex("\n---+\n|\n\n\n+")).map { it.trim() }.filter { it.isNotBlank() }
        return sections.map { block ->
            val lines = block.lines()
            val firstLine = lines.first().removePrefix("#").trim().take(120)
            val rest = lines.drop(1).joinToString("\n").trim().ifBlank { block }.take(11500)
            val isVideo = platformHint == SocialPlatform.TIKTOK || platformHint == SocialPlatform.YOUTUBE
            ParsedImportDraft(
                title = firstLine.ifBlank { "Imported Note" },
                body = rest,
                mediaType = if (isVideo) ContentType.VIDEO else ContentType.BLOG,
                tags = extractHashtags(block).ifEmpty { listOf("Imported") },
                originalLikes = 0L,
                originalDateLabel = currentDateLabel(),
                sourcePlatform = platformHint
            )
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    private fun extractTags(
        obj: JSONObject,
        title: String,
        body: String,
        platformHint: SocialPlatform
    ): List<String> {
        val list = mutableListOf<String>()
        val arr = obj.optJSONArray("tags") ?: obj.optJSONArray("hashtags")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val t = arr.optString(i).removePrefix("#").trim().take(24)
                if (t.isNotBlank() && list.size < 6) list.add(t)
            }
        }
        if (list.isEmpty()) {
            list.addAll(extractHashtags("$title $body"))
        }
        if (list.isEmpty()) {
            list.add(platformHint.displayName.take(20))
        }
        return list.distinct().take(6)
    }

    private fun extractHashtags(text: String): List<String> =
        Regex("#([A-Za-z0-9_]{2,24})")
            .findAll(text)
            .map { it.groupValues[1] }
            .distinct()
            .take(6)
            .toList()

    private fun stripHtml(html: String): String =
        html.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")

    private fun formatTimestampOrLabel(raw: Any?): String {
        if (raw == null) return ""
        val asLong = raw.toString().toLongOrNull()
        if (asLong != null && asLong > 1_000_000_000L) {
            val millis = if (asLong < 10_000_000_000L) asLong * 1000L else asLong
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
        }
        return raw.toString().take(32)
    }

    private fun currentDateLabel(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
