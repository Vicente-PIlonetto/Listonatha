package dev.viko.listaanimes.data.backup

import dev.viko.listaanimes.i18n.t
import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.db.ReviewDraft
import dev.viko.listaanimes.data.db.SpecialScore
import dev.viko.listaanimes.data.settings.Settings
import dev.viko.listaanimes.data.settings.SettingsRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.first

/** O que só existe no app (o resto o AniList guarda). */
@Serializable
data class Backup(
    val version: Int = 3,
    /** Conta que gerou o backup (v2+); null em backups antigos. */
    val accountId: Int? = null,
    val appVersion: String? = null,
    val exportedAt: Long,
    val settings: Settings,
    val specialScores: List<SpecialScore>,
    val reviewDrafts: List<ReviewDraft>,
    val profileStyle: dev.viko.listaanimes.data.settings.ProfileStyle = dev.viko.listaanimes.data.settings.ProfileStyle(),
    /** v3+: listas de curadoria e capas de listas. Backups antigos não têm e não apagam as atuais. */
    val curation: dev.viko.listaanimes.domain.Curation? = null,
    /** v3+: fotos da galeria usadas como capa (nome do arquivo → JPEG em base64). */
    val curationImages: Map<String, String> = emptyMap(),
)

/** Formato do arquivo de backup. */
object BackupFormat {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    fun encode(b: Backup): String = json.encodeToString(Backup.serializer(), b)
    fun decode(text: String): Backup = json.decodeFromString(Backup.serializer(), text)

    /** Texto do backup: o próprio arquivo, ou o backup.json de dentro de um .zip (começa com "PK"). */
    fun unwrap(bytes: ByteArray): String {
        if (bytes.size < 2 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) return bytes.decodeToString()
        java.util.zip.ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.name.substringAfterLast('/') == "backup.json") return zip.readBytes().decodeToString()
            }
        }
        error("zip sem backup.json")
    }

    /** Backup marcado com outra conta: restaurar substitui os dados desta, então pede confirmação. */
    fun isFromOtherAccount(b: Backup, activeAccount: Int?): Boolean = b.accountId != null && activeAccount != null && b.accountId != activeAccount
}

class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    suspend fun build(): Backup = Backup(
        accountId = settings.viewerIdNow(),
        appVersion = dev.viko.listaanimes.BuildConfig.VERSION_NAME,
        exportedAt = System.currentTimeMillis() / 1000,
        settings = settings.current(),
        specialScores = db.specials().all(),
        reviewDrafts = db.drafts().all(),
        profileStyle = settings.profileStyle.first(),
        curation = settings.curation.first(),
        curationImages = curationDir()?.let { dir ->
            val c = settings.curation.first()
            (c.lists.mapNotNull { it.cover?.galleryFile } + c.customListCovers.values.mapNotNull { it.galleryFile }).toSet()
                .mapNotNull { n -> java.io.File(dir, n).takeIf { it.exists() }?.let { n to android.util.Base64.encodeToString(it.readBytes(), android.util.Base64.NO_WRAP) } }.toMap()
        }.orEmpty(),
    )

    private suspend fun curationDir(): java.io.File? = settings.viewerIdNow()?.let { java.io.File(context.filesDir, "curation/$it") }

    fun encode(b: Backup): String = BackupFormat.encode(b)
    fun decode(text: String): Backup = BackupFormat.decode(text)

    /** Lê o arquivo sem aplicar nada (para avisar se é de outra conta). */
    suspend fun peek(uri: Uri): Backup = decode(read(uri))

    /** Aceita o backup.json direto ou o .zip da exportação completa (lê o backup.json de dentro). */
    private fun read(uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(t("Não foi possível ler o arquivo"))
        return BackupFormat.unwrap(bytes)
    }

    suspend fun export(uri: Uri) {
        val text = encode(build())
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
            ?: error(t("Não foi possível abrir o arquivo"))
    }

    /** Substitui notas especiais, rascunhos e configurações pelo conteúdo do arquivo. */
    suspend fun import(uri: Uri): Backup {
        val b = decode(read(uri))
        db.withTransaction {
            db.specials().clear()
            db.specials().insertAll(b.specialScores)
            db.drafts().clear()
            b.reviewDrafts.forEach { db.drafts().upsert(it) }
        }
        settings.restore(b.settings)
        settings.setProfileStyle(b.profileStyle)
        b.curation?.let { cur ->
            curationDir()?.let { dir ->
                dir.mkdirs()
                // Só nomes simples: um backup editado não escreve fora da pasta.
                b.curationImages.filterKeys { it.matches(Regex("[A-Za-z0-9-]+\\.jpg")) }.forEach { (n, data) ->
                    runCatching { java.io.File(dir, n).writeBytes(android.util.Base64.decode(data, android.util.Base64.NO_WRAP)) }
                }
            }
            settings.editCuration { cur }
        }
        return b
    }
}
