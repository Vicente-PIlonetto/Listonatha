package dev.viko.listaanimes.domain

/**
 * Links de redes e sites de uma pessoa da staff. O AniList não tem campo próprio para isso: eles vêm escritos
 * na descrição ("[Twitter](https://twitter.com/...)" ou o endereço solto). Cada link vira um botão com o ícone
 * do app que abre aquele site, quando ele está instalado.
 */
object StaffLinks {
    /** Site conhecido: nome mostrado e o pacote do app oficial no Android. */
    data class Site(val name: String, val pkg: String?)
    data class Link(val url: String, val site: Site)

    private val sites = listOf(
        listOf("twitter.com", "x.com") to Site("X", "com.twitter.android"),
        listOf("instagram.com") to Site("Instagram", "com.instagram.android"),
        listOf("threads.net", "threads.com") to Site("Threads", "com.instagram.barcelona"),
        listOf("youtube.com", "youtu.be") to Site("YouTube", "com.google.android.youtube"),
        listOf("tiktok.com") to Site("TikTok", "com.zhiliaoapp.musically"),
        listOf("facebook.com") to Site("Facebook", "com.facebook.katana"),
        listOf("twitch.tv") to Site("Twitch", "tv.twitch.android.app"),
        listOf("bsky.app") to Site("Bluesky", "xyz.blueskyweb.app"),
        listOf("pixiv.net") to Site("pixiv", "jp.pxv.android"),
        listOf("weibo.com", "weibo.cn") to Site("Weibo", "com.sina.weibo"),
        listOf("bilibili.com", "b23.tv") to Site("bilibili", "tv.danmaku.bili"),
        listOf("spotify.com") to Site("Spotify", "com.spotify.music"),
        listOf("wikipedia.org") to Site("Wikipedia", "org.wikipedia"),
        listOf("ameblo.jp") to Site("Ameba", "jp.co.cyberagent.android.ameba"),
        listOf("line.me") to Site("LINE", "jp.naver.line.android"),
    )

    /** Pacotes que o app precisa poder ver (vão no &lt;queries&gt; do manifesto). */
    val packages: List<String> get() = sites.mapNotNull { it.second.pkg }

    private val url = Regex("""https?://[^\s)\]<>"]+""")

    fun host(u: String): String = u.substringAfter("://").substringBefore('/').substringBefore('?').lowercase().removePrefix("www.").removePrefix("m.").removePrefix("mobile.")

    fun site(u: String): Site {
        val h = host(u)
        return sites.firstOrNull { (domains, _) -> domains.any { h == it || h.endsWith(".$it") } }?.second ?: Site(h, null)
    }

    /** Links da descrição, na ordem, sem repetir o mesmo endereço; imagens (img, ~~~) ficam de fora. */
    fun extract(description: String): List<Link> =
        url.findAll(description).map { it.value.trimEnd('.', ',', ';', '!', '?') }
            .filterNot { it.contains("img", true) && (it.endsWith(".png", true) || it.endsWith(".jpg", true) || it.endsWith(".gif", true)) }
            .distinctBy { it.trimEnd('/').lowercase() }
            .map { Link(it, site(it)) }
            .toList()
}
