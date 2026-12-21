package dev.viko.listaanimes.data.backup

import android.content.Context
import android.net.Uri
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.FavCharacter
import dev.viko.listaanimes.data.repo.Profile
import dev.viko.listaanimes.data.repo.SocialRepository
import dev.viko.listaanimes.data.settings.SettingsRepository
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.i18n.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exportação completa num .zip: um CSV por tipo de dado (lista, diário, reviews, favoritos, postagens, perfil)
 * mais o backup.json que o app restaura. O que está no aparelho sai sempre; o que só existe no AniList
 * (postagens, todos os personagens favoritos) precisa de internet e fica de fora sem ela, avisado no LEIA-ME.
 */
class DataExport(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val backup: BackupManager,
    private val social: SocialRepository,
    private val json: Json,
) {
    data class Result(val entries: Int, val online: Boolean)

    /** Nome sugerido: listonatha-<usuário>-<data>.zip. */
    suspend fun fileName(): String {
        val name = profile()?.name?.replace(Regex("[^A-Za-z0-9_-]"), "") ?: "export"
        return "listonatha-$name-${java.time.LocalDate.now()}.zip"
    }

    private suspend fun profile(): Profile? =
        db.cache().get("profile")?.let { runCatching { json.decodeFromString(Profile.serializer(), it.json) }.getOrNull() }

    suspend fun export(uri: Uri, onStep: (String) -> Unit = {}): Result = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis() / 1000
        val account = settings.viewerIdNow()
        val s = settings.current()
        val profile = profile()

        onStep(t("Lendo a lista…"))
        val entries = db.entries().observeEverything().first()
        val events = account?.let { db.progressEvents().allFor(it) }.orEmpty()
        val activities = account?.let { db.listActivities().allFor(it) }.orEmpty()
        val mediaIds = (events.map { it.mediaId } + activities.map { it.mediaId }).distinct()
        val media = mediaIds.chunked(500).flatMap { db.media().getAll(it) }.associateBy { it.id }
        val favAnime = db.media().observeFavourites(MediaKind.ANIME).first()
        val favManga = db.media().observeFavourites(MediaKind.MANGA).first()

        // Só existe no AniList: tenta buscar; sem internet, segue com o que tem.
        var online = true
        onStep(t("Buscando postagens e favoritos no AniList…"))
        val posts = mutableListOf<ActivityItem>()
        val characters = mutableListOf<FavCharacter>()
        if (profile != null) {
            runCatching {
                var page = 1
                while (page <= MAX_PAGES) {
                    val p = social.feed(page, following = false, userId = profile.id, postsOnly = true)
                    posts += p.items
                    if (!p.hasNext) break
                    page++
                }
                page = 1
                while (page <= MAX_PAGES) {
                    val p = social.favCharacters(profile.id, page)
                    characters += p.items
                    if (!p.hasNext) break
                    page++
                }
            }.onFailure {
                online = false
                if (characters.isEmpty()) characters += profile.favCharacters
            }
        } else online = false

        onStep(t("Montando o arquivo…"))
        val files = linkedMapOf(
            "LEIA-ME.txt" to readme(online),
            "profile.csv" to ExportTables.profile(profile, now, dev.viko.listaanimes.BuildConfig.VERSION_NAME, zone),
            "anime.csv" to ExportTables.entries(MediaKind.ANIME, entries, s.primaryScore, zone),
            "manga.csv" to ExportTables.entries(MediaKind.MANGA, entries, s.primaryScore, zone),
            "diary.csv" to ExportTables.diary(events, activities, media, zone),
            "reviews.csv" to ExportTables.reviews(db.reviews().mineAll(), zone),
            "favorites.csv" to ExportTables.favorites(favAnime, favManga, characters),
            "posts.csv" to ExportTables.posts(posts, zone),
            "lists.csv" to ExportTables.curatedLists(settings.curation.first()),
            "backup.json" to backup.encode(backup.build()),
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error(t("Não foi possível abrir o arquivo"))
        ZipOutputStream(out.buffered()).use { zip ->
            files.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            // Fotos usadas como capa das listas, para quem quiser guardar fora do app.
            account?.let { java.io.File(context.filesDir, "curation/$it") }?.listFiles()?.filter { it.isFile }?.forEach { f ->
                zip.putNextEntry(ZipEntry("list-covers/${f.name}"))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        Result(entries.size, online)
    }

    private fun readme(online: Boolean): String = buildString {
        appendLine(t("Exportação do Listonatha"))
        appendLine()
        appendLine(t("Os arquivos .csv abrem no Excel, Google Planilhas ou LibreOffice."))
        appendLine("- profile.csv: " + t("seu perfil e números gerais"))
        appendLine("- anime.csv, manga.csv: " + t("cada obra da lista, com status, progresso, nota, datas, notas e listas personalizadas"))
        appendLine("- diary.csv: " + t("o histórico de progresso (registrado pelo app e o do AniList)"))
        appendLine("- reviews.csv: " + t("suas reviews"))
        appendLine("- favorites.csv: " + t("animes, mangás e personagens favoritos"))
        appendLine("- posts.csv: " + t("suas postagens e as mensagens no seu perfil"))
        appendLine("- lists.csv: " + t("suas listas de curadoria, na ordem, com as notas de cada obra"))
        appendLine("- list-covers/: " + t("fotos usadas como capa das listas"))
        appendLine("- backup.json: " + t("para restaurar no app (Configurações > Exportar e importar > Importar)"))
        if (!online) {
            appendLine()
            appendLine(t("Sem conexão com o AniList na hora da exportação: postagens e parte dos favoritos ficaram de fora."))
        }
    }

    private companion object { const val MAX_PAGES = 200 }
}
