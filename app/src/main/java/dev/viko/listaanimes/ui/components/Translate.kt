package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import dev.viko.listaanimes.domain.PostLanguage
import dev.viko.listaanimes.i18n.AppLanguage
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * Tradução no aparelho (ML Kit). Os textos do AniList vêm em inglês.
 * O markdown é preservado: só os trechos de texto entre marcações são traduzidos.
 */
object TextTranslator {
    fun target(): String? = I18n.lang.takeUnless { it == AppLanguage.EN }?.let { mlkit(it.tag) }

    /** Código do ML Kit para uma tag de idioma do app ("pt-BR", "en", "zh-CN"…). */
    fun mlkit(tag: String): String? = when (AppLanguage.entries.firstOrNull { it.tag.equals(tag, true) } ?: AppLanguage.entries.firstOrNull { it.tag.substringBefore('-') == tag.substringBefore('-').lowercase() && it != AppLanguage.SYSTEM }) {
        AppLanguage.PT_BR -> TranslateLanguage.PORTUGUESE
        AppLanguage.EN -> TranslateLanguage.ENGLISH
        AppLanguage.ES -> TranslateLanguage.SPANISH
        AppLanguage.FR -> TranslateLanguage.FRENCH
        AppLanguage.DE -> TranslateLanguage.GERMAN
        AppLanguage.IT -> TranslateLanguage.ITALIAN
        AppLanguage.RU -> TranslateLanguage.RUSSIAN
        AppLanguage.JA -> TranslateLanguage.JAPANESE
        AppLanguage.ZH -> TranslateLanguage.CHINESE
        else -> null
    }

    private val TOKENS = Regex("""(~!|!~|~~~|__|\*\*|\[|\]\([^)]*\)|<[^>]+>|https?://\S+|@\w+|img\d*%?\([^)]*\)|\n)""")

    suspend fun translate(text: String): String { return translate(text, TranslateLanguage.ENGLISH, target() ?: return text) }

    /** Traduz de [source] para [lang] (códigos do ML Kit); baixa o modelo se preciso. */
    suspend fun translate(text: String, source: String, lang: String): String {
        if (source == lang) return text
        val tr = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(lang).build())
        try {
            suspendCoroutine { c -> tr.downloadModelIfNeeded().addOnSuccessListener { c.resume(Unit) }.addOnFailureListener { c.resumeWithException(it) } }
            val out = StringBuilder()
            var last = 0
            suspend fun piece(s: String) {
                if (s.none { it.isLetter() }) { out.append(s); return }
                val lead = s.takeWhile { it.isWhitespace() }
                val trail = s.takeLastWhile { it.isWhitespace() }
                val core = s.trim()
                val done = suspendCoroutine<String> { c -> tr.translate(core).addOnSuccessListener { c.resume(it) }.addOnFailureListener { c.resumeWithException(it) } }
                out.append(lead).append(done).append(trail)
            }
            TOKENS.findAll(text).forEach { m ->
                piece(text.substring(last, m.range.first))
                out.append(m.value)
                last = m.range.last + 1
            }
            piece(text.substring(last))
            return out.toString()
        } finally { tr.close() }
    }
}

/** Idiomas já reconhecidos, para a lista não pular ao voltar a rolagem. Texto vazio = não oferece tradução. */
private val knownLanguages = android.util.LruCache<String, String>(300)
private val translated = android.util.LruCache<String, String>(60)

/** Idioma de origem de uma postagem que dá para traduzir; null se já está no idioma do app. Tudo no aparelho. */
private suspend fun foreignLanguage(text: String): String? {
    val mine = TextTranslator.mlkit(I18n.lang.tag) ?: return null
    val key = "$mine|$text"
    knownLanguages.get(key)?.let { return it.ifEmpty { null } }
    val sample = PostLanguage.sample(text)
    val found = if (sample == null) null else {
        val client = LanguageIdentification.getClient()
        try {
            suspendCoroutine<String> { c -> client.identifyLanguage(sample).addOnSuccessListener { c.resume(it) }.addOnFailureListener { c.resumeWithException(it) } }
                .let { PostLanguage.source(it, mine) }?.let(TranslateLanguage::fromLanguageTag)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            return null
        } finally { client.close() }
    }
    knownLanguages.put(key, found.orEmpty())
    return found
}

/** Texto de postagem, resposta ou tópico, com "Traduzir" embaixo só quando está em outro idioma. */
@Composable
fun PostText(text: String, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val mine = TextTranslator.mlkit(I18n.lang.tag)
    val from by androidx.compose.runtime.produceState(knownLanguages.get("$mine|$text")?.ifEmpty { null }, text) { value = foreignLanguage(text) }
    var state by androidx.compose.runtime.saveable.rememberSaveable(text) { mutableStateOf(0) } // 0 original, 2 traduzido, 3 erro
    // Fora do que é guardado: se a postagem sair da tela no meio, ela volta com "Traduzir", e não presa em "Traduzindo…".
    var busy by remember(text) { mutableStateOf(false) }
    val done = if (state == 2) translated.get("$mine|$text") else null
    androidx.compose.foundation.layout.Column(modifier) {
        MarkdownView(done ?: text)
        val source = from
        if (source != null && mine != null) Text(
            when { busy -> t("Traduzindo…"); done != null -> t("Ver original"); state == 3 -> t("Não foi possível traduzir"); else -> t("Traduzir") },
            style = MaterialTheme.typography.labelMedium, color = p.accent,
            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(enabled = !busy, role = androidx.compose.ui.semantics.Role.Button) {
                if (done != null) { state = 0; return@clickable }
                if (translated.get("$mine|$text") != null) { state = 2; return@clickable }
                busy = true
                scope.launch {
                    state = try {
                        translated.put("$mine|$text", TextTranslator.translate(text, source, mine)); 2
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) { 3 }
                    busy = false
                }
            }.padding(vertical = 6.dp),
        )
    }
}

/** Botão "Traduzir" / "Ver original". [onText] recebe o texto a mostrar. */
@Composable
fun TranslateChip(original: String, onText: (String) -> Unit, modifier: Modifier = Modifier) {
    if (TextTranslator.target() == null) return
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    var state by remember(original) { mutableStateOf(0) } // 0 original, 1 traduzindo, 2 traduzido, 3 erro
    var cached by remember(original) { mutableStateOf<String?>(null) }
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(p.accent.copy(alpha = 0.14f))
            .pressable(onClick = {
                when (state) {
                    1 -> {}
                    2 -> { state = 0; onText(original) }
                    else -> {
                        cached?.let { state = 2; onText(it); return@pressable }
                        state = 1
                        scope.launch {
                            try { val r = TextTranslator.translate(original); cached = r; state = 2; onText(r) } catch (e: Exception) { state = 3 }
                        }
                    }
                }
            })
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state == 1) CircularProgressIndicator(Modifier.size(14.dp), color = p.accent, strokeWidth = 2.dp)
        else Icon(Icons.Outlined.Translate, null, tint = p.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            when (state) { 1 -> t("Traduzindo…"); 2 -> t("Ver original"); 3 -> t("Não foi possível traduzir"); else -> t("Traduzir") },
            style = MaterialTheme.typography.labelMedium, color = p.accent,
        )
    }
}
