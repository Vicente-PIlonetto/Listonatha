package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.domain.CustomLists
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** O que o diálogo de nome está fazendo: criar uma lista nova ou renomear [from]. */
private data class NameEdit(val from: String?, val text: String)

/**
 * Criar, renomear e apagar as listas personalizadas de [kind]. Tudo vai direto ao AniList
 * (os nomes ficam na conta), então precisa de internet. [counts] = obras em cada lista.
 */
@Composable
fun CustomListsManager(kind: MediaKind, counts: Map<String, Int>? = null, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    // Sem contagem pronta (Início): conta pela lista no aparelho.
    val entries by remember(kind) { c.lists.observe(kind) }.collectAsStateWithLifecycle(emptyList())
    val counts = counts ?: entries.flatMap { it.entry.customLists.orEmpty() }.groupingBy { it }.eachCount()
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val profile by remember { c.media.observeCache("profile", dev.viko.listaanimes.data.repo.Profile.serializer()) }
        .collectAsStateWithLifecycle(null)
    val names = (if (kind == MediaKind.ANIME) profile?.animeCustomLists else profile?.mangaCustomLists).orEmpty()
    var edit by remember { mutableStateOf<NameEdit?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val offline = t("Não foi possível falar com o AniList agora. Precisa de internet.")

    fun run(block: suspend () -> Unit, after: () -> Unit) {
        busy = true; error = null
        scope.launch {
            runCatching { block() }.onSuccess { after() }.onFailure { error = offline }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(t("Listas personalizadas")) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (names.isEmpty()) Text(t("Nenhuma lista ainda."), color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
                names.forEach { n ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(n, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(t("{0} obras", counts[n] ?: 0), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                        IconButton(enabled = !busy, onClick = { edit = NameEdit(n, n) }) { Icon(Icons.Outlined.Edit, t("Renomear")) }
                        IconButton(enabled = !busy, onClick = { deleting = n }) { Icon(Icons.Outlined.Delete, t("Apagar")) }
                    }
                }
                TextButton(enabled = !busy, onClick = { edit = NameEdit(null, "") }, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Outlined.Add, null); Text(" " + t("Nova lista"))
                }
                if (busy) CircularProgressIndicator(Modifier.padding(top = 8.dp), color = p.accent)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(t("Fechar")) } },
        shape = RoundedCornerShape(6.dp),
    )

    edit?.let { e ->
        val problem = CustomLists.check(e.text, names, except = e.from)
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(if (e.from == null) t("Nova lista") else t("Renomear lista")) },
            text = {
                Column {
                    OutlinedTextField(e.text, { edit = e.copy(text = it.take(CustomLists.MAX_NAME)) }, singleLine = true, placeholder = { Text(t("Nome da lista")) })
                    if (problem == CustomLists.NameProblem.DUPLICATE) Text(t("Já existe uma lista com esse nome."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 6.dp))
                    if (e.from != null) Text(t("As obras desta lista vão junto para o nome novo."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = problem == null && e.text.trim() != e.from, onClick = {
                    val name = e.text.trim()
                    edit = null
                    run({ if (e.from == null) c.lists.setCustomListNames(kind, names + name) else c.lists.renameCustomList(kind, e.from, name) }) {}
                }) { Text(if (e.from == null) t("Criar") else t("Salvar")) }
            },
            dismissButton = { TextButton(onClick = { edit = null }) { Text(t("Cancelar")) } },
        )
    }

    deleting?.let { n ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(t("Apagar \"{0}\"?", n)) },
            text = { Text(t("A lista sai do seu AniList. As obras continuam na sua lista, só deixam de estar nesta.")) },
            confirmButton = {
                TextButton(onClick = { deleting = null; run({ c.lists.deleteCustomList(kind, n) }) {} }) { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(t("Cancelar")) } },
        )
    }
}
