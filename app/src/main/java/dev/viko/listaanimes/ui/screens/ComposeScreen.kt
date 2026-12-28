package dev.viko.listaanimes.ui.screens

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.ForumCategories
import dev.viko.listaanimes.domain.ComposeRules
import dev.viko.listaanimes.domain.Edit
import dev.viko.listaanimes.domain.ThreadIssue
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.ImageInsertButton
import dev.viko.listaanimes.ui.components.LocalViewerId
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Rascunho do que está sendo escrito, um por conta e por tipo. */
private class ComposeDraft(ctx: Context, private val key: String) {
    private val prefs = ctx.getSharedPreferences("compose_drafts", Context.MODE_PRIVATE)
    val title: String get() = prefs.getString("$key-title", "").orEmpty()
    val body: String get() = prefs.getString("$key-body", "").orEmpty()
    fun save(title: String, body: String) = prefs.edit().putString("$key-title", title).putString("$key-body", body).apply()
    fun clear() = prefs.edit().remove("$key-title").remove("$key-body").apply()
}

class ComposeViewModel(private val c: AppContainer) : ViewModel() {
    val sending = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** 0 = status publicado; outro número = tópico criado. */
    val sent = MutableStateFlow<Int?>(null)

    fun send(thread: Boolean, title: String, body: String, categories: Set<Int>, mediaId: Int?) {
        if (sending.value || sent.value != null) return
        sending.value = true
        viewModelScope.launch {
            try {
                sent.value = if (thread) c.social.saveThread(title, body, categories, mediaId) else { c.social.postStatus(body); 0 }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() } finally { sending.value = false }
        }
    }
}

/** Escrever um status ou um tópico do fórum, com formatação, imagens, prévia e rascunho. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComposeScreen(nav: Nav, thread: Boolean, mediaId: Int?, mediaTitle: String?) {
    // O rascunho é da conta: espera saber qual é.
    val me = LocalViewerId.current ?: return
    val ctx = LocalContext.current
    val p = AppTheme.palette
    val vm = appViewModel(key = "compose-$thread-$mediaId") { ComposeViewModel(it) }
    val sending by vm.sending.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val sent by vm.sent.collectAsStateWithLifecycle()
    val draft = remember(me) { ComposeDraft(ctx, "$me-" + if (thread) "thread-${mediaId ?: 0}" else "status") }
    var title by rememberSaveable { mutableStateOf(draft.title) }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(draft.body.let { TextFieldValue(it, TextRange(it.length)) }) }
    var categories by rememberSaveable { mutableStateOf(if (mediaId != null) listOf(1) else emptyList<Int>()) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    LaunchedEffect(title, body.text) { if (vm.sent.value == null) draft.save(title, body.text) }
    LaunchedEffect(sent) {
        val id = sent ?: return@LaunchedEffect
        draft.clear()
        nav.back()
        if (id > 0) nav.thread(id)
    }
    fun apply(e: Edit) { body = TextFieldValue(e.text, TextRange(e.start, e.end)) }
    fun mark(before: String, after: String) = apply(ComposeRules.wrap(body.text, body.selection.start, body.selection.end, before, after))
    val issue = if (thread) ComposeRules.threadIssue(title, body.text, categories.toSet()) else null
    val ready = !sending && !uploading && body.text.isNotBlank() && issue == null

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(if (thread) t("Novo tópico") else t("Novo status"), onBack = nav::back) {
            TextButton(onClick = { preview = !preview }) { Text(if (preview) t("Editar") else t("Prévia"), color = p.textSecondary) }
            TextButton(enabled = ready, onClick = { vm.send(thread, title, body.text, categories.toSet(), mediaId) }) {
                Text(if (sending) t("Publicando…") else t("Publicar"), color = if (ready) p.accent else p.textTertiary)
            }
        }
        error?.let { MessageBar(it, t("OK")) { vm.error.value = null } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (preview) {
                if (thread && title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                MarkdownView(body.text, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            } else {
                if (thread) {
                    PlainField(title, { title = it.take(ComposeRules.TITLE.last) }, t("Título"), MaterialTheme.typography.titleLarge)
                    if (mediaTitle != null) Text(t("Sobre {0}", mediaTitle), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                    FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Avisos do site são só da moderação do AniList.
                        ForumCategories.all.filter { it.first != 13 }.forEach { (id, name) ->
                            Pill(name, id in categories, { categories = if (id in categories) categories - id else categories + id })
                        }
                    }
                    ThinDivider(Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
                TextField(
                    body, { body = it }, placeholder = { Text(if (thread) t("Escreva o tópico…") else t("No que você está pensando?"), color = p.textTertiary) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(horizontal = 4.dp), textStyle = MaterialTheme.typography.bodyLarge, colors = plainColors(),
                )
            }
        }
        if (!preview) {
            ThinDivider()
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                ImageInsertButton(enabled = !sending, onBusy = { uploading = it }) { url -> apply(ComposeRules.image(body.text, body.selection.max, url)) }
                Tool(Icons.Outlined.FormatBold, t("Negrito")) { mark("__", "__") }
                Tool(Icons.Outlined.FormatItalic, t("Itálico")) { mark("_", "_") }
                Tool(Icons.Outlined.VisibilityOff, t("Spoiler")) { mark("~!", "!~") }
                Tool(Icons.Outlined.Link, t("Link")) { mark("[", "](https://)") }
            }
        }
        val hint = when (issue) {
            ThreadIssue.TITLE -> t("O título precisa ter de {0} a {1} letras.", ComposeRules.TITLE.first, ComposeRules.TITLE.last)
            ThreadIssue.BODY -> t("O texto precisa ter pelo menos {0} letras.", ComposeRules.BODY.first)
            ThreadIssue.CATEGORY -> t("Escolha pelo menos uma categoria.")
            null -> null
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(hint ?: t("O rascunho fica salvo neste aparelho."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.weight(1f))
            Spacer(Modifier.padding(4.dp))
            Text("${body.text.length}", style = Mono.style(12), color = p.textTertiary)
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, onClick: () -> Unit) =
    IconButton(onClick = onClick) { Icon(icon, label, tint = AppTheme.palette.textSecondary) }

@Composable
private fun plainColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = AppTheme.palette.accent,
)

@Composable
private fun PlainField(value: String, onChange: (String) -> Unit, hint: String, style: androidx.compose.ui.text.TextStyle) = TextField(
    value, onChange, placeholder = { Text(hint, style = style, color = AppTheme.palette.textTertiary) }, textStyle = style, colors = plainColors(),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
)
