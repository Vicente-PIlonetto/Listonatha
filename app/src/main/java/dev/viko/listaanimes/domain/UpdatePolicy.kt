package dev.viko.listaanimes.domain

import kotlinx.serialization.Serializable

/** Versão no formato das tags de release (`v1.5.0`, `1.5.0`, `v1.0`). Sufixos como `-rc1` não contam. */
@Serializable
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })
    override fun toString() = "$major.$minor.$patch"

    companion object {
        private val pattern = Regex("""^v?(\d+)\.(\d+)(?:\.(\d+))?$""")
        fun parse(tag: String): AppVersion? = pattern.matchEntire(tag.trim())?.destructured?.let { (a, b, c) ->
            AppVersion(a.toInt(), b.toInt(), c.ifEmpty { "0" }.toInt())
        }
    }
}

/** Uma release publicada no GitHub. [apkUrl] é null quando ela não tem APK anexado. */
@Serializable
data class ReleaseInfo(val version: AppVersion, val notes: String, val apkUrl: String?, val apkSize: Long?)

sealed interface UpdateDecision {
    data object UpToDate : UpdateDecision
    /** Dá para adiar. */
    data class Optional(val latest: ReleaseInfo, val behind: Int) : UpdateDecision
    /** Versão antiga demais: o app só abre depois de atualizar. */
    data class Required(val latest: ReleaseInfo, val behind: Int) : UpdateDecision
}

object UpdatePolicy {
    /** Releases saem a cada ~2 semanas: até 3 versões atrás ainda dá para usar. */
    const val MAX_BEHIND = 3

    /**
     * Todas as releases mais novas contam para "quantas atrás"; a instalada é a mais nova que tem APK.
     * Sem nenhuma com APK, nunca bloqueia: não haveria como sair da tela.
     */
    fun decide(installed: AppVersion, releases: List<ReleaseInfo>): UpdateDecision {
        val newer = releases.filter { it.version > installed }.distinctBy { it.version }
        val newest = newer.maxByOrNull { it.version } ?: return UpdateDecision.UpToDate
        val target = newer.filter { it.apkUrl != null }.maxByOrNull { it.version }
            ?: return UpdateDecision.Optional(newest, newer.size)
        return if (newer.size > MAX_BEHIND) UpdateDecision.Required(target, newer.size) else UpdateDecision.Optional(target, newer.size)
    }
}
