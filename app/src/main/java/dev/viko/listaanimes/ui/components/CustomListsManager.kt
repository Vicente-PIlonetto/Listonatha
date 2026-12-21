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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * Painel de tela cheia (por cima de tudo) com a barra de título do app: usado pelas telas de edição
 * que antes eram diálogos apertados (listas personalizadas, personagens do perfil).
 */
@Composable
fun FullScreenPanel(
    title: String,
    onBack: () -> Unit,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val p = AppTheme.palette
    // Entra e sai como uma tela do app (desliza da direita com fade); com "Menos movimento", só o fade.
    val visible = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    val calm = dev.viko.listaanimes.ui.theme.A11y.reduceMotion
    val close = { visible.targetState = false }
    LaunchedEffect(visible.currentState, visible.isIdle) { if (visible.isIdle && !visible.currentState && !visible.targetState) onBack() }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.setDimAmount(0f)
        val ease = androidx.compose.animation.core.FastOutSlowInEasing
        androidx.compose.animation.AnimatedVisibility(
            visible,
            enter = if (calm) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150))
                else androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(280, easing = ease)) { it / 3 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
            exit = if (calm) androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                else androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(240, easing = ease)) { it / 3 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)),
        ) {
            Column(Modifier.fillMaxSize().background(p.background).imePadding()) {
                TopBar(title, onBack = close, actions = actions)
                Column(Modifier.weight(1f).fillMaxWidth(), content = content)
                if (bottom != null) Column(Modifier.fillMaxWidth().background(p.background).navigationBarsPadding()) {
                    ThinDivider()
                    bottom()
                } else Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

/** Botão largo do rodapé dos painéis. */
@Composable
fun PanelButton(text: String, enabled: Boolean = true, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val p = AppTheme.palette
    androidx.compose.material3.Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = p.accent),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Até 3 capas sobrepostas, como uma pilha; sem obras, um quadro vazio com o ícone de lista. */
@Composable
internal fun CoverStack(covers: List<dev.viko.listaanimes.data.db.EntryWithMedia>, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val p = AppTheme.palette
    val shown = covers.take(3)
    Box(Modifier.width(size + (size * 0.45f) * 2).height(size * 1.42f)) {
        if (shown.isEmpty()) Box(
            Modifier.size(size, size * 1.42f).clip(RoundedCornerShape(8.dp)).background(p.surfaceAlt),
            contentAlignment = Alignment.Center,
        ) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null, tint = p.textTertiary) }
        // A da frente por cima: desenha de trás para frente.
        shown.indices.reversed().forEach { j ->
            val e = shown[j]
            Box(Modifier.padding(start = (size * 0.45f) * j).graphicsLayer { alpha = 1f - j * 0.18f }) {
                Cover(e.media?.coverMedium ?: e.media?.coverLarge, size, placeholder = e.media?.coverColor, adult = e.media?.isAdult == true)
            }
        }
    }
}

/**
 * Criar, renomear e apagar as listas personalizadas de [kind], em tela cheia. Os nomes ficam na conta do AniList,
 * então criar/renomear/apagar precisa de internet. [counts] = obras em cada lista. Tocar numa lista escolhe as obras dela.
 */
@Composable
fun CustomListsManager(
    initialKind: MediaKind, counts: Map<String, Int>? = null, switchKind: Boolean = false,
    /** Abre uma lista de curadoria (a tela dela). Sem isso, a aba Curadoria só lista e apaga. */
    onOpenCurated: ((String) -> Unit)? = null, initialCurated: Boolean = false, onDismiss: () -> Unit,
) {
    var kind by remember { mutableStateOf(initialKind) }
    // Terceira aba: as listas de curadoria, que ficam no aparelho e não no AniList.
    var curatedTab by remember { mutableStateOf(initialCurated) }
    var newCurated by remember { mutableStateOf(false) }
    var deletingCurated by remember { mutableStateOf<dev.viko.listaanimes.domain.CuratedList?>(null) }
    var members by remember { mutableStateOf<String?>(null) }
    val c = LocalContainer.current
    val entries by remember(kind) { c.lists.observe(kind) }.collectAsStateWithLifecycle(emptyList())
    // Sem contagem pronta (Início): conta pela lista no aparelho.
    val counts = counts?.takeIf { kind == initialKind } ?: entries.flatMap { it.entry.customLists.orEmpty() }.groupingBy { it }.eachCount()
    val byList = remember(entries) { entries.flatMap { e -> e.entry.customLists.orEmpty().map { it to e } }.groupBy({ it.first }, { it.second }) }
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val profile by remember { c.media.observeCache("profile", dev.viko.listaanimes.data.repo.Profile.serializer()) }
        .collectAsStateWithLifecycle(null)
    val names = (if (kind == MediaKind.ANIME) profile?.animeCustomLists else profile?.mangaCustomLists).orEmpty()
    var edit by remember { mutableStateOf<NameEdit?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var coverFor by remember { mutableStateOf<String?>(null) }
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)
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

    FullScreenPanel(
        t("Listas personalizadas"),
        onBack = { if (!busy) onDismiss() },
        bottom = { PanelButton(t("Nova lista"), enabled = !busy, icon = Icons.Outlined.Add) { if (curatedTab) newCurated = true else edit = NameEdit(null, "") } },
    ) {
        if (busy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth(), color = p.accent, trackColor = p.surfaceAlt)
        error?.let { MessageBar(it, t("OK")) { error = null } }
        // Todas as abas sempre, venha de onde vier: Anime, Mangá e Curadoria.
        Segmented(
            listOf(t("Anime"), t("Mangá"), t("Curadoria")), if (curatedTab) 2 else if (kind == MediaKind.ANIME) 0 else 1,
            { when (it) { 0 -> { kind = MediaKind.ANIME; curatedTab = false }; 1 -> { kind = MediaKind.MANGA; curatedTab = false }; else -> curatedTab = true } },
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (curatedTab) {
            val lists = curation?.lists.orEmpty()
            if (lists.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null, tint = p.textTertiary, modifier = Modifier.size(40.dp))
                    Text(t("Nenhuma lista ainda."), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                    Text(
                        t("Listas com título, descrição, ordem e nota para cada obra. Ficam só neste aparelho."),
                        style = MaterialTheme.typography.bodyMedium, color = p.textSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                    )
                }
                return@FullScreenPanel
            }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
                items(lists.size, key = { "cur-" + lists[it].id }) { i ->
                    val l = lists[i]
                    var menu by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = onOpenCurated != null) { onDismiss(); onOpenCurated?.invoke(l.id) }
                            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ListCoverImage(l.cover, Modifier.size(70.dp, 44.dp).clip(RoundedCornerShape(8.dp))) {
                            CoverMosaic(l.items.map { it.cover }, Modifier.size(70.dp, 44.dp).clip(RoundedCornerShape(8.dp)))
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(l.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(t("{0} obras", l.items.size), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 2.dp))
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, t("Mais opções")) }
                            androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                                if (onOpenCurated != null) androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(t("Abrir")) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                    onClick = { menu = false; onDismiss(); onOpenCurated(l.id) },
                                )
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menu = false; deletingCurated = l },
                                )
                            }
                        }
                    }
                    if (i < lists.lastIndex) ThinDivider(Modifier.padding(start = 20.dp))
                }
            }
            return@FullScreenPanel
        }
        if (names.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null, tint = p.textTertiary, modifier = Modifier.size(40.dp))
                Text(t("Nenhuma lista ainda."), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
                Text(
                    t("Agrupe obras do seu jeito: \"Rever\", \"Favoritos da infância\"... Elas ficam no seu AniList."),
                    style = MaterialTheme.typography.bodyMedium, color = p.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                )
            }
            return@FullScreenPanel
        }
        Text(
            t("Toque numa lista para escolher as obras."),
            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
            items(names.size, key = { "$kind-${names[it]}" }) { i ->
                val n = names[i]
                var menu by remember { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !busy) { members = n }.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val cover = curation?.customListCovers?.get(dev.viko.listaanimes.domain.CurationRules.customListKey(kind, n))
                    if (cover != null) ListCoverImage(cover, Modifier.size(70.dp, 44.dp).clip(RoundedCornerShape(8.dp))) { CoverStack(byList[n].orEmpty()) }
                    else CoverStack(byList[n].orEmpty())
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(n, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(t("{0} obras", counts[n] ?: 0), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 2.dp))
                    }
                    Box {
                        IconButton(enabled = !busy, onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, t("Mais opções")) }
                        androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(t("Escolher obras")) }, leadingIcon = { Icon(Icons.Outlined.Checklist, null) },
                                onClick = { menu = false; members = n },
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(t("Capa")) }, leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                onClick = { menu = false; coverFor = n },
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(t("Renomear")) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                onClick = { menu = false; edit = NameEdit(n, n) },
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; deleting = n },
                            )
                        }
                    }
                }
                if (i < names.lastIndex) ThinDivider(Modifier.padding(start = 20.dp))
            }
        }
    }

    if (newCurated) dev.viko.listaanimes.ui.screens.ListDetailsDialog("", "", false, new = true, onDismiss = { newCurated = false }) { title, desc, ranked ->
        scope.launch {
            val id = c.curation.create(title, desc)
            if (ranked) c.curation.edit(id) { it.copy(ranked = true) }
            if (onOpenCurated != null) { onDismiss(); onOpenCurated(id) }
        }
    }
    deletingCurated?.let { l ->
        AlertDialog(
            onDismissRequest = { deletingCurated = null },
            title = { Text(t("Apagar \"{0}\"?", l.title)) },
            text = { Text(t("A lista e as notas saem do aparelho. As obras continuam na sua lista do AniList.")) },
            confirmButton = { TextButton(onClick = { deletingCurated = null; scope.launch { c.curation.delete(l.id) } }) { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deletingCurated = null }) { Text(t("Cancelar")) } },
            containerColor = p.background, shape = RoundedCornerShape(12.dp),
        )
    }

    edit?.let { e ->
        val problem = CustomLists.check(e.text, names, except = e.from)
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(if (e.from == null) t("Nova lista") else t("Renomear lista")) },
            text = {
                Column {
                    OutlinedTextField(e.text, { edit = e.copy(text = it.take(CustomLists.MAX_NAME)) }, singleLine = true, placeholder = { Text(t("Nome da lista")) }, modifier = Modifier.fillMaxWidth())
                    if (problem == CustomLists.NameProblem.DUPLICATE) Text(t("Já existe uma lista com esse nome."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 6.dp))
                    if (e.from != null) Text(t("As obras desta lista vão junto para o nome novo."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = problem == null && e.text.trim() != e.from, onClick = {
                    val name = e.text.trim()
                    edit = null
                    run({ if (e.from == null) c.lists.setCustomListNames(kind, names + name) else { c.lists.renameCustomList(kind, e.from, name); c.curation.moveCustomListCover(kind, e.from, name) } }) {}
                }) { Text(if (e.from == null) t("Criar") else t("Salvar")) }
            },
            dismissButton = { TextButton(onClick = { edit = null }) { Text(t("Cancelar")) } },
            shape = RoundedCornerShape(6.dp),
        )
    }

    members?.let { n -> CustomListMembers(kind, n, onDismiss = { members = null }) }

    coverFor?.let { n ->
        val key = dev.viko.listaanimes.domain.CurationRules.customListKey(kind, n)
        val inside = byList[n].orEmpty().mapNotNull { it.media }
        val choices = inside.flatMap { m -> listOfNotNull(m.banner?.let { CoverChoice(it, m.id, wide = true) }, (m.coverLarge ?: m.coverMedium)?.let { CoverChoice(it, m.id, wide = false) }) }.distinctBy { it.url }
        ListCoverPicker(
            t("Capa de \"{0}\"", n), choices, curation?.customListCovers?.containsKey(key) == true,
            onPick = { cover -> scope.launch { c.curation.setCustomListCover(kind, n, cover) } }, onDismiss = { coverFor = null },
        )
    }

    deleting?.let { n ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(t("Apagar \"{0}\"?", n)) },
            text = { Text(t("A lista sai do seu AniList. As obras continuam na sua lista, só deixam de estar nesta.")) },
            confirmButton = {
                TextButton(onClick = { deleting = null; run({ c.lists.deleteCustomList(kind, n); c.curation.moveCustomListCover(kind, n, null) }) {} }) { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(t("Cancelar")) } },
            shape = RoundedCornerShape(6.dp),
        )
    }
}

/**
 * Escolher quais obras da sua lista ficam em [name], em tela cheia: busca por título, filtro "só as marcadas"
 * e as marcadas primeiro. Só obras que já estão na sua lista podem entrar (é assim no AniList).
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
    var onlyPicked by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val changed = picked != null && picked != initial

    // Par (entrada, obra) só com as obras já baixadas no aparelho.
    val shown = remember(all, query, initial, onlyPicked, if (onlyPicked) picked else null) {
        all.orEmpty().mapNotNull { e -> e.media?.let { e.entry to it } }
            .filter { query.isBlank() || it.second.title(s.titleLanguage).contains(query.trim(), ignoreCase = true) }
            .filter { !onlyPicked || it.first.mediaId in picked.orEmpty() }
            .sortedWith(compareByDescending<Pair<dev.viko.listaanimes.domain.ListEntry, dev.viko.listaanimes.domain.Media>> { it.first.mediaId in initial.orEmpty() }.thenBy { it.second.title(s.titleLanguage).lowercase() })
    }
    fun save() {
        busy = true; error = null
        scope.launch {
            // Grava no aparelho e entra na fila de envio: funciona offline, sobe quando der.
            runCatching { c.lists.setCustomListMembers(kind, name, picked.orEmpty()) }
                .onSuccess { onDismiss() }.onFailure { error = t("Não foi possível salvar.") }
            busy = false
        }
    }

    FullScreenPanel(
        name,
        onBack = { if (busy) Unit else if (changed) confirmDiscard = true else onDismiss() },
        bottom = { PanelButton(if (changed) t("Salvar ({0} marcadas)", picked?.size ?: 0) else t("Salvar"), enabled = !busy && changed) { save() } },
    ) {
        OutlinedTextField(
            query, { query = it }, singleLine = true, placeholder = { Text(t("Buscar na sua lista")) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, t("Limpar")) } }) else null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(t("Todas"), !onlyPicked, { onlyPicked = false })
            Spacer(Modifier.width(8.dp))
            Pill(t("Marcadas ({0})", picked?.size ?: 0), onlyPicked, { onlyPicked = true })
        }
        error?.let { MessageBar(it) }
        if (all != null && all.isEmpty()) EmptyState(t("Sua lista ainda está vazia."))
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
            items(shown.size, key = { shown[it].first.mediaId }) { i ->
                val (entry, media) = shown[i]
                val on = entry.mediaId in picked.orEmpty()
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (on) p.accent.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable(enabled = !busy) { picked = picked.orEmpty().let { if (on) it - entry.mediaId else it + entry.mediaId } }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(media.coverMedium ?: media.coverLarge, 44.dp, placeholder = media.coverColor, adult = media.isAdult)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(media.title(s.titleLanguage), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(entry.status.label(kind), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    androidx.compose.material3.Checkbox(on, null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = p.accent))
                }
            }
        }
    }
    if (confirmDiscard) AlertDialog(
        onDismissRequest = { confirmDiscard = false },
        title = { Text(t("Descartar as alterações?")) },
        text = { Text(t("As obras marcadas e desmarcadas agora não serão salvas.")) },
        confirmButton = { TextButton(onClick = { confirmDiscard = false; onDismiss() }) { Text(t("Descartar")) } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false; save() }) { Text(t("Salvar")) } },
        shape = RoundedCornerShape(6.dp),
    )
}

/**
 * Seção do perfil: um cartão por lista personalizada (capas, nome, quantas obras).
 * Tocar abre a escolha de obras; "Nova lista" e "gerenciar" abrem o gerenciador.
 */
@Composable
fun CustomListsSection(entries: List<dev.viko.listaanimes.data.db.EntryWithMedia>, profile: dev.viko.listaanimes.data.repo.Profile?, nav: dev.viko.listaanimes.ui.nav.Nav? = null) {
    val p = AppTheme.palette
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    val lists = profile?.animeCustomLists.orEmpty().map { MediaKind.ANIME to it } + profile?.mangaCustomLists.orEmpty().map { MediaKind.MANGA to it }
    var manage by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Pair<MediaKind, String>?>(null) }
    val curation by LocalContainer.current.curation.curation.collectAsStateWithLifecycle(null)
    val byList = remember(entries) {
        entries.flatMap { e -> e.entry.customLists.orEmpty().map { (e.entry.kind to it) to e } }.groupBy({ it.first }, { it.second })
    }

    // Listas do AniList e de curadoria juntas (a curadoria é só uma marcação na hora de criar).
    val curated = if (nav == null) emptyList() else curation?.lists.orEmpty()
    SectionHeader(t("Listas"), (lists.size + curated.size).takeIf { it > 0 }, action = t("gerenciar"), onAction = { manage = true })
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
                // Capa escolhida (#145); sem ela, até 3 capas sobrepostas, como uma pilha.
                val cover = curation?.customListCovers?.get(dev.viko.listaanimes.domain.CurationRules.customListKey(k, n))
                if (cover != null) ListCoverImage(cover, Modifier.height(66.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))) {}
                else androidx.compose.foundation.layout.Box(Modifier.height(66.dp).fillMaxWidth()) {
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
        items(curated.size, key = { "cur-" + curated[it].id }) { i ->
            val l = curated[i]
            Column(
                Modifier.width(150.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt)
                    .pressable({ nav?.curated(l.id) }).padding(12.dp),
            ) {
                ListCoverImage(l.cover, Modifier.height(66.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))) {
                    CoverMosaic(l.items.map { it.cover }, Modifier.height(66.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)))
                }
                Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                Text(t("Curadoria · {0} obras", l.items.size), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
        }
        item(key = "new") {
            Column(
                Modifier.width(150.dp).height(if (lists.isEmpty() && curated.isEmpty()) 96.dp else 128.dp).clip(RoundedCornerShape(16.dp))
                    .border(1.dp, p.divider, RoundedCornerShape(16.dp)).pressable({ if (nav != null) creating = true else manage = true }).padding(12.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Outlined.Add, null, tint = p.accent)
                Text(t("Nova lista"), style = MaterialTheme.typography.labelLarge, color = p.accent, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (lists.isEmpty() && curated.isEmpty()) Text(
        t("Agrupe obras do seu jeito, como \"Rever\". Listas do AniList aparecem lá também; as de curadoria ficam só neste aparelho."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
    )
    if (manage) CustomListsManager(MediaKind.ANIME, switchKind = true, onOpenCurated = nav?.let { n -> { id: String -> n.curated(id) } }, onDismiss = { manage = false })
    if (creating) NewListDialog(
        onDismiss = { creating = false },
        onAniList = { kind, name ->
            scope.launch {
                val names = (if (kind == MediaKind.ANIME) profile?.animeCustomLists else profile?.mangaCustomLists).orEmpty()
                runCatching { c.lists.setCustomListNames(kind, (names + name).distinct()) }
            }
        },
        onCurated = { title, desc, ranked ->
            scope.launch {
                val id = c.curation.create(title, desc)
                if (ranked) c.curation.edit(id) { it.copy(ranked = true) }
                nav?.curated(id)
            }
        },
    )
    open?.let { (k, n) -> CustomListMembers(k, n, onDismiss = { open = null }) }
}


/**
 * "Nova lista" da aba Você: o mesmo diálogo para os dois tipos. Com "Lista de curadoria" desligado, cria a lista
 * no AniList (anime ou mangá); ligado, cria a de curadoria (descrição e ranking), que fica no aparelho.
 */
@Composable
fun NewListDialog(onDismiss: () -> Unit, onAniList: (MediaKind, String) -> Unit, onCurated: (String, String, Boolean) -> Unit) {
    val p = AppTheme.palette
    var name by remember { mutableStateOf("") }
    var curated by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf(MediaKind.ANIME) }
    var desc by remember { mutableStateOf("") }
    var ranked by remember { mutableStateOf(false) }
    val max = if (curated) dev.viko.listaanimes.domain.CurationRules.TITLE_MAX else CustomLists.MAX_NAME
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Nova lista")) },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(max) }, singleLine = true, label = { Text(t("Nome da lista")) }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clickable { curated = !curated }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("Lista de curadoria"), style = MaterialTheme.typography.bodyLarge)
                        Text(t("Fica só neste aparelho. Tem descrição, ordem e nota em cada obra."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    androidx.compose.material3.Switch(curated, { curated = it })
                }
                if (curated) {
                    OutlinedTextField(
                        desc, { desc = it.take(dev.viko.listaanimes.domain.CurationRules.DESCRIPTION_MAX) }, label = { Text(t("Descrição")) },
                        minLines = 2, maxLines = 6, modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth().clickable { ranked = !ranked }, verticalAlignment = Alignment.CenterVertically) {
                        Text(t("Ranking"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(ranked, { ranked = it })
                    }
                } else Segmented(listOf(t("Anime"), t("Mangá")), kind.ordinal, { kind = MediaKind.entries[it] })
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                if (curated) onCurated(name.trim(), desc, ranked) else onAniList(kind, name.trim())
                onDismiss()
            }) { Text(t("Criar")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
        containerColor = p.background, shape = RoundedCornerShape(12.dp),
    )
}
