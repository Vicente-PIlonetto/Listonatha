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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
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
fun CustomListsManager(initialKind: MediaKind, counts: Map<String, Int>? = null, switchKind: Boolean = false, onDismiss: () -> Unit) {
    var kind by remember { mutableStateOf(initialKind) }
    var members by remember { mutableStateOf<String?>(null) }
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
                if (switchKind) Row(Modifier.padding(bottom = 8.dp)) {
                    MediaKind.entries.forEach { k ->
                        androidx.compose.material3.FilterChip(
                            selected = kind == k, onClick = { kind = k },
                            label = { Text(if (k == MediaKind.ANIME) t("Anime") else t("Mangá")) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
                if (names.isEmpty()) Text(t("Nenhuma lista ainda."), color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
                names.forEach { n ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Tocar no nome: escolher as obras que ficam nela.
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).clickable(enabled = !busy) { members = n }.padding(vertical = 4.dp)) {
                            Text(n, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(t("{0} obras", counts[n] ?: 0) + " · " + t("tocar para escolher"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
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

    members?.let { n -> CustomListMembers(kind, n, onDismiss = { members = null }) }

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

/**
 * Escolher quais obras da sua lista ficam em [name]: busca por título, marcadas primeiro.
 * Só obras que já estão na sua lista podem entrar (é assim no AniList).
 */
@Composable
fun CustomListMembers(kind: MediaKind, name: String, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    val entries by remember(kind) { c.lists.observe(kind) }.collectAsStateWithLifecycle(null)
    var picked by remember { mutableStateOf<Set<Int>?>(null) }
    // Marca inicial: quem já está na lista (uma vez, quando a lista do aparelho chega).
    val all = entries
    if (picked == null && all != null) picked = all.filter { name in it.entry.customLists.orEmpty() }.map { it.entry.mediaId }.toSet()
    val initial = remember(all != null) { picked }
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Par (entrada, obra) só com as obras já baixadas no aparelho.
    val shown = remember(all, query, initial) {
        all.orEmpty().mapNotNull { e -> e.media?.let { e.entry to it } }
            .filter { query.isBlank() || it.second.title(s.titleLanguage).contains(query.trim(), ignoreCase = true) }
            .sortedWith(compareByDescending<Pair<dev.viko.listaanimes.domain.ListEntry, dev.viko.listaanimes.domain.Media>> { it.first.mediaId in initial.orEmpty() }.thenBy { it.second.title(s.titleLanguage).lowercase() })
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text(t("Buscar na sua lista")) }, modifier = Modifier.fillMaxWidth())
                Text(t("{0} marcadas", picked?.size ?: 0), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(vertical = 6.dp))
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(shown.size, key = { shown[it].first.mediaId }) { i ->
                        val (entry, media) = shown[i]
                        val on = entry.mediaId in picked.orEmpty()
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !busy) { picked = picked.orEmpty().let { if (on) it - entry.mediaId else it + entry.mediaId } }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Cover(media.coverMedium ?: media.coverLarge, 34.dp, placeholder = media.coverColor, adult = media.isAdult)
                            Text(
                                media.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            )
                            androidx.compose.material3.Checkbox(on, null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = p.accent))
                        }
                    }
                }
                if (all != null && all.isEmpty()) Text(t("Sua lista ainda está vazia."), color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && picked != null && picked != initial, onClick = {
                busy = true; error = null
                scope.launch {
                    // Grava no aparelho e entra na fila de envio: funciona offline, sobe quando der.
                    runCatching { c.lists.setCustomListMembers(kind, name, picked.orEmpty()) }
                        .onSuccess { onDismiss() }.onFailure { error = t("Não foi possível salvar.") }
                    busy = false
                }
            }) { Text(t("Salvar")) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(t("Cancelar")) } },
        shape = RoundedCornerShape(6.dp),
    )
}

/**
 * Seção do perfil: um cartão por lista personalizada (capas, nome, quantas obras).
 * Tocar abre a escolha de obras; "Nova lista" e "gerenciar" abrem o gerenciador.
 */
@Composable
fun CustomListsSection(entries: List<dev.viko.listaanimes.data.db.EntryWithMedia>, profile: dev.viko.listaanimes.data.repo.Profile?) {
    val p = AppTheme.palette
    val lists = profile?.animeCustomLists.orEmpty().map { MediaKind.ANIME to it } + profile?.mangaCustomLists.orEmpty().map { MediaKind.MANGA to it }
    var manage by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Pair<MediaKind, String>?>(null) }
    val byList = remember(entries) {
        entries.flatMap { e -> e.entry.customLists.orEmpty().map { (e.entry.kind to it) to e } }.groupBy({ it.first }, { it.second })
    }

    SectionHeader(t("Listas personalizadas"), lists.size.takeIf { it > 0 }, action = t("gerenciar"), onAction = { manage = true })
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        items(lists.size, key = { "${lists[it].first}-${lists[it].second}" }) { i ->
            val (k, n) = lists[i]
            val inside = byList[k to n].orEmpty()
            Column(
                Modifier.width(150.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt)
                    .pressable({ open = k to n }).padding(12.dp),
            ) {
                // Até 3 capas sobrepostas, como uma pilha.
                androidx.compose.foundation.layout.Box(Modifier.height(66.dp).fillMaxWidth()) {
                    inside.take(3).forEachIndexed { j, e ->
                        Cover(e.media?.coverMedium ?: e.media?.coverLarge, 44.dp, Modifier.padding(start = (j * 26).dp), placeholder = e.media?.coverColor, adult = e.media?.isAdult == true)
                    }
                    if (inside.isEmpty()) Icon(Icons.Outlined.Add, null, tint = p.textTertiary, modifier = Modifier.align(Alignment.CenterStart))
                }
                Text(n, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                Text(
                    (if (k == MediaKind.ANIME) t("Anime") else t("Mangá")) + " · " + t("{0} obras", inside.size),
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                )
            }
        }
        item(key = "new") {
            Column(
                Modifier.width(150.dp).height(if (lists.isEmpty()) 96.dp else 128.dp).clip(RoundedCornerShape(16.dp))
                    .border(1.dp, p.divider, RoundedCornerShape(16.dp)).pressable({ manage = true }).padding(12.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Outlined.Add, null, tint = p.accent)
                Text(t("Nova lista"), style = MaterialTheme.typography.labelLarge, color = p.accent, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (lists.isEmpty()) Text(
        t("Agrupe obras do seu jeito: \"Rever\", \"Favoritos da infância\"... Elas ficam no seu AniList."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
    )
    if (manage) CustomListsManager(MediaKind.ANIME, switchKind = true, onDismiss = { manage = false })
    open?.let { (k, n) -> CustomListMembers(k, n, onDismiss = { open = null }) }
}
