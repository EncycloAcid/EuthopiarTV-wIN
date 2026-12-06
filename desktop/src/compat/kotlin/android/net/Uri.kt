package android.net

import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/** Minimal android.net.Uri on top of java.net.URI-style parsing (kept lenient like Android's). */
abstract class Uri : Comparable<Uri> {
    abstract val scheme: String?
    abstract val host: String?
    abstract val port: Int
    abstract val path: String?
    abstract val query: String?
    abstract val fragment: String?
    abstract val authority: String?
    abstract override fun toString(): String

    val encodedPath: String? get() = path?.let { p -> p.split('/').joinToString("/") { encode(it) } }
    val encodedQuery: String? get() = rawQuery
    val encodedFragment: String? get() = fragment
    val encodedAuthority: String? get() = authority
    val schemeSpecificPart: String get() = toString().substringAfter(':')
    val isAbsolute: Boolean get() = scheme != null
    val isRelative: Boolean get() = scheme == null
    val isHierarchical: Boolean get() = scheme == null || toString().substringAfter(':').startsWith("/")
    val isOpaque: Boolean get() = !isHierarchical
    val userInfo: String? get() = authority?.takeIf { it.contains('@') }?.substringBefore('@')
    val pathSegments: List<String> get() = path?.split('/')?.filter { it.isNotEmpty() } ?: emptyList()
    val lastPathSegment: String? get() = pathSegments.lastOrNull()
    internal abstract val rawQuery: String?

    val queryParameterNames: Set<String>
        get() = rawQuery?.split('&')?.filter { it.isNotEmpty() }?.map { decode(it.substringBefore('=')) }?.toCollection(LinkedHashSet()) ?: emptySet()
    fun getQueryParameter(key: String): String? = getQueryParameters(key).firstOrNull()
    fun getQueryParameters(key: String): List<String> = rawQuery?.split('&')?.filter { it.isNotEmpty() }
        ?.filter { decode(it.substringBefore('=')) == key }?.map { if (it.contains('=')) decode(it.substringAfter('=')) else "" } ?: emptyList()
    fun getBooleanQueryParameter(key: String, def: Boolean): Boolean = getQueryParameter(key)?.let { it != "false" && it != "0" } ?: def

    fun buildUpon(): Builder = Builder().also { b ->
        b.scheme(scheme); b.encodedAuthority(authority); b.path(path); b.encodedQuery(rawQuery); b.fragment(fragment)
    }
    fun normalizeScheme(): Uri = scheme?.let { if (it != it.lowercase()) parse(it.lowercase() + ":" + schemeSpecificPart) else this } ?: this

    override fun equals(other: Any?) = other is Uri && other.toString() == toString()
    override fun hashCode() = toString().hashCode()
    override fun compareTo(other: Uri) = toString().compareTo(other.toString())

    internal fun toLocalFile(): File? = when (scheme) {
        "file" -> path?.let { File(it) }
        null -> path?.let { File(it) }
        else -> if (scheme!!.length == 1) File(toString()) else null // C:\...
    }

    class Builder {
        private var scheme: String? = null
        private var authority: String? = null
        private var path: String? = null
        private val query = StringBuilder()
        private var fragment: String? = null
        fun scheme(s: String?) = apply { scheme = s }
        fun authority(a: String?) = apply { authority = a }
        fun encodedAuthority(a: String?) = apply { authority = a }
        fun path(p: String?) = apply { path = p }
        fun encodedPath(p: String?) = apply { path = p?.let { decode(it) } }
        fun appendPath(seg: String) = apply { path = (path ?: "").trimEnd('/') + "/" + seg }
        fun appendEncodedPath(seg: String) = appendPath(decode(seg))
        fun query(q: String?) = apply { query.setLength(0); q?.let { query.append(it) } }
        fun encodedQuery(q: String?) = query(q)
        fun appendQueryParameter(k: String, v: String?) = apply {
            if (query.isNotEmpty()) query.append('&')
            query.append(encode(k)).append('=').append(encode(v ?: ""))
        }
        fun clearQuery() = apply { query.setLength(0) }
        fun fragment(f: String?) = apply { fragment = f }
        fun encodedFragment(f: String?) = fragment(f)
        fun opaquePart(o: String?) = apply { path = o }
        fun build(): Uri {
            val sb = StringBuilder()
            if (scheme != null) sb.append(scheme).append(':')
            if (authority != null) sb.append("//").append(authority)
            if (path != null) {
                if (authority != null && path!!.isNotEmpty() && !path!!.startsWith("/")) sb.append('/')
                sb.append(path!!.split('/').joinToString("/") { encodePathSegment(it) })
            }
            if (query.isNotEmpty()) sb.append('?').append(query)
            if (fragment != null) sb.append('#').append(fragment)
            return parse(sb.toString())
        }
        override fun toString() = build().toString()
    }

    private class StringUri(private val raw: String) : Uri() {
        private val schemeEnd = raw.indexOf(':').takeIf { it > 0 && raw.substring(0, it).all { c -> c.isLetterOrDigit() || c in "+-." } } ?: -1
        override val scheme: String? = if (schemeEnd > 0) raw.substring(0, schemeEnd) else null
        private val ssp = if (schemeEnd > 0) raw.substring(schemeEnd + 1) else raw
        private val noFrag = ssp.substringBefore('#')
        override val fragment: String? = if (ssp.contains('#')) decode(ssp.substringAfter('#')) else null
        override val rawQuery: String? = if (noFrag.contains('?')) noFrag.substringAfter('?') else null
        override val query: String? get() = rawQuery?.let { decode(it) }
        private val hier = noFrag.substringBefore('?')
        override val authority: String? = if (hier.startsWith("//")) hier.substring(2).substringBefore('/') else null
        override val path: String? = (if (hier.startsWith("//")) hier.substring(2).let { r -> r.indexOf('/').let { if (it >= 0) r.substring(it) else "" } } else hier)
            .let { decodePath(it) }
        private val hostPort = authority?.substringAfter('@')
        override val host: String? = hostPort?.let { hp -> if (hp.startsWith("[")) hp.substringBefore(']') + "]" else hp.substringBefore(':') }?.takeIf { it.isNotEmpty() }
        override val port: Int = hostPort?.let { hp -> hp.substringAfterLast(']').substringAfter(':', "").toIntOrNull() } ?: -1
        override fun toString() = raw
    }

    companion object {
        @JvmField val EMPTY: Uri = StringUri("")
        @JvmStatic fun parse(s: String): Uri = StringUri(s)
        @JvmStatic fun fromFile(f: File): Uri = StringUri(f.toURI().toString().replaceFirst("file:/", "file:///").replace("file:////", "file:///"))
        @JvmStatic fun fromParts(scheme: String, ssp: String, fragment: String?): Uri =
            StringUri("$scheme:${encode(ssp)}" + (fragment?.let { "#$it" } ?: ""))
        @JvmStatic fun encode(s: String?): String = s?.let { URLEncoder.encode(it, "UTF-8").replace("+", "%20").replace("%7E", "~").replace("*", "%2A") } ?: ""
        @JvmStatic fun encode(s: String?, allow: String?): String {
            if (s == null) return ""
            if (allow == null) return encode(s)
            return buildString { s.forEach { c -> if (allow.indexOf(c) >= 0) append(c) else append(encode(c.toString())) } }
        }
        @JvmStatic fun decode(s: String?): String = s?.let { runCatching { URLDecoder.decode(it.replace("+", "%2B"), "UTF-8") }.getOrDefault(it) } ?: ""
        private fun decodePath(s: String) = decode(s)
        private fun encodePathSegment(s: String) = encode(s, ":@!$&'()*+,;=")
    }
}
