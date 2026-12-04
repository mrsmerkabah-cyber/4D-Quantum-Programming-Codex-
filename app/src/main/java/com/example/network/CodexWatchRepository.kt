package com.example.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class HitTier {
    ON_TOPIC,
    LOOSE,
}

enum class WatchSourceStatus {
    OK,
    ERROR,
}

data class WatchHit(
    val title: String,
    val url: String,
    val meta: String,
    val tier: HitTier,
)

data class WatchSourceResult(
    val id: String,
    val label: String,
    val blurb: String,
    val status: WatchSourceStatus,
    val hits: List<WatchHit>,
    val note: String,
)

data class WatchScan(
    val scannedAtMillis: Long,
    val terms: List<String>,
    val tags: List<String>,
    val results: List<WatchSourceResult>,
) {
    val totalSourcesResponding: Int get() = results.count { it.status == WatchSourceStatus.OK }
    val totalRawHits: Int get() = results.sumOf { it.hits.size }
    val totalOnTopicHits: Int get() = results.sumOf { src -> src.hits.count { it.tier == HitTier.ON_TOPIC } }
}

class CodexWatchRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    fun loadCachedScan(): WatchScan? {
        val raw = prefs.getString(CACHE_KEY, null) ?: return null
        return runCatching { decodeCache(raw) }.getOrNull()
    }

    fun isStale(scan: WatchScan?): Boolean =
        scan == null || (System.currentTimeMillis() - scan.scannedAtMillis) > STALE_MS

    suspend fun scanPublicSources(
        onProgress: (String) -> Unit = {},
    ): WatchScan = withContext(Dispatchers.IO) {
        val sources = listOf(
            SourceSpec("github", "github", "repositories matching the codex phrases", ::scanGithub),
            SourceSpec("gitlab", "gitlab", "projects matching the codex phrases", ::scanGitlab),
            SourceSpec("hn", "hacker news", "stories and comments", ::scanHackerNews),
            SourceSpec("openalex", "openalex", "indexed scholarly works", ::scanOpenAlex),
            SourceSpec("crossref", "crossref", "published literature", ::scanCrossref),
            SourceSpec("wikipedia", "wikipedia", "encyclopedia articles", ::scanWikipedia),
            SourceSpec("perchance", "perchance registry", "other generators carrying kindred tags", ::scanPerchance),
        )

        val results = sources.map { src ->
            withContext(Dispatchers.Main) { onProgress(src.label) }
            try {
                val (rawHits, note) = src.run()
                val sorted = rawHits
                    .map { it.copy(tier = classify(it)) }
                    .sortedBy { if (it.tier == HitTier.ON_TOPIC) 0 else 1 }
                WatchSourceResult(
                    id = src.id,
                    label = src.label,
                    blurb = src.blurb,
                    status = WatchSourceStatus.OK,
                    hits = sorted,
                    note = note,
                )
            } catch (e: Exception) {
                WatchSourceResult(
                    id = src.id,
                    label = src.label,
                    blurb = src.blurb,
                    status = WatchSourceStatus.ERROR,
                    hits = emptyList(),
                    note = e.message ?: "network error",
                )
            }
        }

        val scan = WatchScan(
            scannedAtMillis = System.currentTimeMillis(),
            terms = WATCH_TERMS,
            tags = WATCH_TAGS,
            results = results,
        )
        saveCache(scan)
        scan
    }

    private fun getJsonString(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MetatronHypercube-Android/1.0")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string() ?: error("empty response")
        }
    }

    private fun scanGithub(): Pair<List<WatchHit>, String> {
        val query = WATCH_TERMS.joinToString(" OR ") { "\"$it\"" }
        val url = "https://api.github.com/search/repositories?q=${enc(query)}&per_page=25&sort=updated"
        val json = JSONObject(getJsonString(url))
        val items = json.optJSONArray("items") ?: JSONArray()
        val hits = (0 until items.length()).map { i ->
            val repo = items.getJSONObject(i)
            val lang = repo.optString("language").ifEmpty { "—" }
            val stars = repo.optInt("stargazers_count", 0)
            val updated = day(repo.optString("updated_at"))
            val desc = repo.optString("description")
            val meta = buildString {
                append("$lang · $stars★ · updated $updated")
                if (desc.isNotBlank() && desc != "null") append(" · $desc")
            }
            WatchHit(
                title = repo.optString("full_name"),
                url = repo.optString("html_url"),
                meta = meta,
                tier = HitTier.LOOSE,
            )
        }
        val total = json.optInt("total_count", hits.size)
        return hits to "$total repository match(es)"
    }

    private fun scanGitlab(): Pair<List<WatchHit>, String> {
        val seen = linkedMapOf<String, JSONObject>()
        for (term in WATCH_TERMS) {
            val url = "https://gitlab.com/api/v4/projects?search=${enc(term)}&per_page=15&order_by=last_activity_at"
            val arr = JSONArray(getJsonString(url))
            for (i in 0 until arr.length()) {
                val proj = arr.getJSONObject(i)
                val path = proj.optString("path_with_namespace")
                if (path.isNotEmpty() && !seen.containsKey(path)) seen[path] = proj
            }
        }
        val hits = seen.values.map { proj ->
            val updated = day(proj.optString("last_activity_at"))
            val desc = stripHtml(proj.optString("description"))
            val meta = if (desc.isNotBlank() && desc != "null") "updated $updated · $desc" else "updated $updated"
            WatchHit(
                title = proj.optString("path_with_namespace"),
                url = proj.optString("web_url"),
                meta = meta,
                tier = HitTier.LOOSE,
            )
        }
        return hits to "${hits.size} project match(es)"
    }

    private fun scanHackerNews(): Pair<List<WatchHit>, String> {
        val seen = linkedMapOf<String, JSONObject>()
        for (term in WATCH_TERMS) {
            val url = "https://hn.algolia.com/api/v1/search?query=${enc("\"$term\"")}&hitsPerPage=10"
            val json = JSONObject(getJsonString(url))
            val arr = json.optJSONArray("hits") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val hit = arr.getJSONObject(i)
                val id = hit.optString("objectID")
                if (id.isNotEmpty() && !seen.containsKey(id)) seen[id] = hit
            }
        }
        val hits = seen.values.map { hit ->
            val objectId = hit.optString("objectID")
            val rawTitle = hit.optString("title")
                .ifEmpty { stripHtml(hit.optString("story_title")) }
                .ifEmpty { stripHtml(hit.optString("comment_text")) }
                .ifEmpty { "(untitled)" }
            val url = hit.optString("url")
                .takeIf { it.isNotBlank() && it != "null" }
                ?: "https://news.ycombinator.com/item?id=$objectId"
            val points = hit.optInt("points", 0)
            val created = day(hit.optString("created_at"))
            val comments = hit.optInt("num_comments", 0)
            WatchHit(
                title = rawTitle,
                url = url,
                meta = "$points points · $created · $comments comments",
                tier = HitTier.LOOSE,
            )
        }
        return hits to "${hits.size} story/comment match(es)"
    }

    private fun scanOpenAlex(): Pair<List<WatchHit>, String> {
        val url = "https://api.openalex.org/works?search=${enc("\"metatron hypercube\"")}&per-page=15"
        val json = JSONObject(getJsonString(url))
        val results = json.optJSONArray("results") ?: JSONArray()
        val hits = (0 until results.length()).map { i ->
            val work = results.getJSONObject(i)
            val primaryLoc = work.optJSONObject("primary_location")
            val landing = primaryLoc?.optString("landing_page_url")?.takeIf { it.isNotBlank() && it != "null" }
            val doi = work.optString("doi").takeIf { it.isNotBlank() && it != "null" }
            val idUrl = work.optString("id")
            val year = work.optInt("publication_year", 0).let { if (it > 0) it.toString() else "—" }
            val venue = work.optJSONObject("host_venue")?.optString("display_name")?.ifBlank { "no venue" } ?: "no venue"
            val cited = work.optInt("cited_by_count", 0)
            WatchHit(
                title = work.optString("display_name", "(untitled)"),
                url = landing ?: doi ?: idUrl,
                meta = "$year · $venue · cited ${cited}×",
                tier = HitTier.LOOSE,
            )
        }
        val total = json.optJSONObject("meta")?.optInt("count", hits.size) ?: hits.size
        return hits to "$total indexed work(s)"
    }

    private fun scanCrossref(): Pair<List<WatchHit>, String> {
        val url = "https://api.crossref.org/works?query.bibliographic=${enc("\"metatron hypercube\"")}&rows=20&select=title,DOI,issued,container-title"
        val json = JSONObject(getJsonString(url))
        val items = json.optJSONObject("message")?.optJSONArray("items") ?: JSONArray()
        val hits = mutableListOf<WatchHit>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val title = item.optJSONArray("title")?.optString(0).orEmpty()
            if (!Regex("hypercube|codex|tesseract", RegexOption.IGNORE_CASE).containsMatchIn(title)) continue
            val doi = item.optString("DOI")
            val year = item.optJSONObject("issued")?.optJSONArray("date-parts")?.optJSONArray(0)?.optInt(0)?.toString() ?: "—"
            val venue = item.optJSONArray("container-title")?.optString(0).orEmpty().ifBlank { "no venue" }
            hits.add(
                WatchHit(
                    title = title.ifBlank { "(untitled)" },
                    url = "https://doi.org/$doi",
                    meta = "$year · $venue",
                    tier = HitTier.LOOSE,
                )
            )
        }
        return hits to "${hits.size} relevant of ${items.length()} fuzzy match(es)"
    }

    private fun scanWikipedia(): Pair<List<WatchHit>, String> {
        val url = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${enc("\"metatron hypercube\"")}&srlimit=10&format=json&origin=*"
        val json = JSONObject(getJsonString(url))
        val queryObj = json.optJSONObject("query")
        val search = queryObj?.optJSONArray("search") ?: JSONArray()
        val hits = (0 until search.length()).map { i ->
            val page = search.getJSONObject(i)
            val title = page.optString("title")
            WatchHit(
                title = title,
                url = "https://en.wikipedia.org/wiki/${enc(title.replace(' ', '_'))}",
                meta = stripHtml(page.optString("snippet")),
                tier = HitTier.LOOSE,
            )
        }
        val total = queryObj?.optJSONObject("searchinfo")?.optInt("totalhits", 0) ?: 0
        return hits to "$total article hit(s)"
    }

    private fun scanPerchance(): Pair<List<WatchHit>, String> {
        val seen = linkedMapOf<String, Pair<String, JSONObject>>()
        for (tag in WATCH_TAGS) {
            val url = "https://perchance.org/api/getGeneratorList?tags=${enc(tag)}&max=30"
            val json = JSONObject(getJsonString(url))
            val generators = json.optJSONArray("generators") ?: JSONArray()
            for (i in 0 until generators.length()) {
                val gen = generators.getJSONObject(i)
                val name = gen.optString("name")
                if (name.isNotEmpty() && !seen.containsKey(name)) seen[name] = tag to gen
            }
        }
        val hits = seen.values.map { (tag, gen) ->
            val name = gen.optString("name")
            val metaData = gen.optJSONObject("metaData")
            val customTitle = metaData?.optString("title").orEmpty()
            val tagsArr = metaData?.optJSONArray("tags")
            val tagList = if (tagsArr != null && tagsArr.length() > 0) {
                (0 until tagsArr.length()).map { tagsArr.optString(it) }.joinToString(", ")
            } else {
                "no tags"
            }
            WatchHit(
                title = if (customTitle.isNotBlank() && customTitle != "null") "$name — $customTitle" else name,
                url = "https://perchance.org/$name",
                meta = "“$tag” · ${gen.optInt("views", 0)} views · $tagList",
                tier = HitTier.LOOSE,
            )
        }
        return hits to "${hits.size} hit(s) across ${WATCH_TAGS.size} kindred tags"
    }

    private fun saveCache(scan: WatchScan) {
        val root = JSONObject().apply {
            put("scannedAt", scan.scannedAtMillis)
            put("results", JSONArray().apply {
                for (src in scan.results) {
                    put(JSONObject().apply {
                        put("id", src.id)
                        put("label", src.label)
                        put("blurb", src.blurb)
                        put("status", src.status.name)
                        put("note", src.note)
                        put("hits", JSONArray().apply {
                            for (hit in src.hits) {
                                put(JSONObject().apply {
                                    put("title", hit.title)
                                    put("url", hit.url)
                                    put("meta", hit.meta)
                                    put("tier", hit.tier.name)
                                })
                            }
                        })
                    })
                }
            })
        }
        prefs.edit().putString(CACHE_KEY, root.toString()).apply()
    }

    private fun decodeCache(raw: String): WatchScan {
        val root = JSONObject(raw)
        val arr = root.getJSONArray("results")
        val results = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val hitsArr = obj.getJSONArray("hits")
            val hits = (0 until hitsArr.length()).map { j ->
                val h = hitsArr.getJSONObject(j)
                WatchHit(
                    title = h.getString("title"),
                    url = h.getString("url"),
                    meta = h.getString("meta"),
                    tier = HitTier.valueOf(h.getString("tier")),
                )
            }
            WatchSourceResult(
                id = obj.getString("id"),
                label = obj.getString("label"),
                blurb = obj.getString("blurb"),
                status = WatchSourceStatus.valueOf(obj.getString("status")),
                hits = hits,
                note = obj.getString("note"),
            )
        }
        return WatchScan(
            scannedAtMillis = root.getLong("scannedAt"),
            terms = WATCH_TERMS,
            tags = WATCH_TAGS,
            results = results,
        )
    }

    private data class SourceSpec(
        val id: String,
        val label: String,
        val blurb: String,
        val run: () -> Pair<List<WatchHit>, String>,
    )

    companion object {
        private const val PREFS_NAME = "metatron_watch_prefs"
        private const val CACHE_KEY = "metatron.codexWatch.v1"
        private const val STALE_MS = 1000L * 60L * 60L * 24L

        val WATCH_TERMS = listOf(
            "metatron hypercube",
            "hypercube codex",
            "metatron codex",
            "tesseract codex",
        )

        val WATCH_TAGS = listOf(
            "metatron",
            "hypercube",
            "tesseract",
            "codex",
            "morse",
            "quantum",
        )

        fun classify(hit: WatchHit): HitTier {
            val text = "${hit.title} ${hit.meta}".lowercase()
            return if (text.contains("metatron") && Regex("(hypercube|codex|tesseract)").containsMatchIn(text)) {
                HitTier.ON_TOPIC
            } else {
                HitTier.LOOSE
            }
        }

        private fun stripHtml(text: String): String =
            text.replace(Regex("<[^>]*>"), "").replace(Regex("\\s+"), " ").trim()

        private fun day(stamp: String?): String =
            if (!stamp.isNullOrBlank() && stamp != "null") stamp.take(10) else "—"

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}
