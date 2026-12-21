package dev.viko.listaanimes.ui.screens

import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.CharacterRef
import dev.viko.listaanimes.data.repo.StaffInfo
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.StaffRoles
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Créditos carregados página a página; [loading] evita pedir a mesma página duas vezes. */
data class Paged2<T>(val items: List<T> = emptyList(), val page: Int = 0, val hasNext: Boolean = true, val loading: Boolean = false)

class StaffViewModel(private val c: AppContainer, private val id: Int) : ViewModel() {
    val info = MutableStateFlow<StaffInfo?>(null)
    val error = MutableStateFlow<String?>(null)
    val notFound = MutableStateFlow(false)
    val works = MutableStateFlow(Paged2<Pair<Media, String?>>())
    val voices = MutableStateFlow(Paged2<Pair<Media, List<CharacterRef>>>())

    init { load() }

    fun load() = viewModelScope.launch {
        try {
            info.value = c.media.staff(id); error.value = null
            if (works.value.page == 0) moreWorks()
            if (voices.value.page == 0) moreVoices()
        } catch (e: Exception) {
            error.value = e.toUserMessage()
            notFound.value = (e as? dev.viko.listaanimes.data.api.ApiException)?.kind == dev.viko.listaanimes.data.api.ApiErrorKind.NOT_FOUND
        }
    }

    fun moreWorks() {
        val w = works.value
        if (w.loading || !w.hasNext) return
        works.value = w.copy(loading = true)
        viewModelScope.launch {
            try {
                val p = c.media.staffWorks(id, w.page + 1)
                works.value = Paged2(w.items + p.items, w.page + 1, p.hasNext)
            } catch (e: Exception) { works.value = w.copy(loading = false); error.value = e.toUserMessage() }
        }
    }

    fun moreVoices() {
        val v = voices.value
        if (v.loading || !v.hasNext) return
        voices.value = v.copy(loading = true)
        viewModelScope.launch {
            try {
                val p = c.media.staffVoices(id, v.page + 1)
                voices.value = Paged2(v.items + p.items, v.page + 1, p.hasNext)
            } catch (e: Exception) { voices.value = v.copy(loading = false); error.value = e.toUserMessage() }
        }
    }
}

/** Página de staff (#64): ficha, vozes agrupadas por personagem e produção agrupada por função. */
@Composable
fun StaffScreen(nav: Nav, id: Int) {
    val vm = appViewModel(key = "staff-$id") { StaffViewModel(it, id) }
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val info by vm.info.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notFound by vm.notFound.collectAsStateWithLifecycle()
    val works by vm.works.collectAsStateWithLifecycle()
    val voices by vm.voices.collectAsStateWithLifecycle()
    val mine by remember { c.lists.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val onList = remember(mine) { mine.associateBy { it.entry.mediaId } }
    val p = AppTheme.palette
    val uri = LocalUriHandler.current
    val st = info

    val roles = remember(works.items) { StaffRoles.byRole(works.items) { it.id } }
    val chars = remember(voices.items) { StaffRoles.byCharacter(voices.items, { it.id }, { it.id }) }
    // Dubladores abrem em Vozes; o resto em Produção. Só mostra as abas quando os dois têm algo.
    var tab by remember(id) { mutableStateOf<Int?>(null) }
    val both = chars.isNotEmpty() && roles.isNotEmpty()
    val shown = tab ?: if (chars.isNotEmpty()) 0 else 1

    val state = rememberLazyListState()
    // Chegou perto do fim: pede a próxima página da aba aberta.
    val nearEnd by remember { derivedStateOf { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= state.layoutInfo.totalItemsCount - 4 } == true } }
    LaunchedEffect(nearEnd, shown, st != null) { if (nearEnd && st != null) { if (shown == 0) vm.moreVoices() else vm.moreWorks() } }

    Column(Modifier.fillMaxSize().background(p.background)) {
        TopBar(st?.name ?: "", onBack = nav::back, actions = {
            st?.siteUrl?.let { u -> IconButton(onClick = { runCatching { uri.openUri(u) } }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, t("Abrir no AniList")) } }
        })
        error?.let { MessageBar(it, t("Tentar de novo")) { vm.load() } }
        if (st == null) {
            if (notFound) EmptyState(t("Pessoa não encontrada"))
            else if (error == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.accent) }
            return@Column
        }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "head") { StaffHeader(st) }
            if (both) item(key = "tabs") {
                Segmented(listOf(t("Vozes"), t("Produção")), shown, { tab = it }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            if (shown == 0) {
                if (chars.isNotEmpty()) item(key = "vh") { SectionHeader(t("Personagens dublados"), chars.size) }
                items(chars, key = { "v-" + it.character.id }) { r ->
                    VoiceRow(r.character, r.media, onList, onCharacter = { nav.character(r.character.id) }, onMedia = { nav.detail(it) })
                }
            } else {
                roles.forEach { (role, list) ->
                    item(key = "r-$role") {
                        SectionHeader(role, list.size)
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(list, key = { it.id }) { m -> WorkCard(m, onList[m.id]) { nav.detail(m.id) } }
                        }
                    }
                }
            }
            val loading = if (shown == 0) voices.loading else works.loading
            if (loading) item(key = "more") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.accent, modifier = Modifier.size(24.dp)) }
            }
            if (!loading && chars.isEmpty() && roles.isEmpty() && !works.hasNext && !voices.hasNext) item { EmptyState(t("Nenhum crédito encontrado.")) }
        }
    }
}

@Composable
private fun StaffHeader(st: StaffInfo) {
    val p = AppTheme.palette
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            AsyncImage(st.image, null, contentScale = ContentScale.Crop, modifier = Modifier.size(110.dp, 150.dp).clip(RoundedCornerShape(8.dp)).background(p.surfaceAlt))
            Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(st.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
                st.native?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary) }
                if (st.occupations.isNotEmpty()) Text(st.occupations.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.accent)
                if (st.favourites > 0) Text(t("{0} favoritos", st.favourites), style = Mono.style(12), color = p.textTertiary)
            }
        }
        val facts = listOfNotNull(
            st.birthday?.let { t("Nascimento") to it },
            st.death?.let { t("Falecimento") to it },
            st.age?.let { t("Idade") to "$it" },
            st.homeTown?.let { t("Cidade natal") to it },
            st.yearsActive?.let { t("Em atividade") to it },
            st.alternative.takeIf { it.isNotEmpty() }?.let { t("Outros nomes") to it.joinToString(", ") },
        )
        facts.forEach { (k, v) ->
            Row {
                Text(k, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.width(110.dp))
                Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        // Redes e sites da pessoa, com o ícone do app que abre cada um (se instalado).
        val links = remember(st.description) { dev.viko.listaanimes.domain.StaffLinks.extract(st.description) }
        if (links.isNotEmpty()) StaffLinksRow(links)
        // A descrição do AniList repete a ficha em "__Campo:__ valor"; aqui só o texto, recolhido.
        val text = remember(st.description) { st.description.lines().filterNot { it.trimStart().startsWith("__") }.joinToString("\n").trim() }
        if (text.isNotBlank()) {
            Box(Modifier.then(if (expanded) Modifier else Modifier.height(96.dp)).fillMaxWidth()) { MarkdownView(text) }
            TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) { Text(if (expanded) t("Mostrar menos") else t("Mostrar mais")) }
        }
    }
}

/** Personagem à esquerda; as obras em que ela dubla esse personagem, em linha. */
@Composable
private fun VoiceRow(ch: CharacterRef, media: List<Media>, onList: Map<Int, EntryWithMedia>, onCharacter: () -> Unit, onMedia: (Int) -> Unit) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(76.dp).pressable(onClick = onCharacter)) {
            AsyncImage(ch.image, null, contentScale = ContentScale.Crop, modifier = Modifier.size(76.dp, 100.dp).clip(RoundedCornerShape(6.dp)).background(p.surfaceAlt))
            Text(ch.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            media.forEach { m ->
                val e = onList[m.id]
                Row(Modifier.fillMaxWidth().pressable(onClick = { onMedia(m.id) }, scaleTo = 0.98f), verticalAlignment = Alignment.CenterVertically) {
                    Cover(m.coverMedium ?: m.coverLarge, 34.dp, placeholder = m.coverColor, adult = m.isAdult)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = if (e != null) p.accent else p.text)
                        Text(listOfNotNull(m.seasonYear ?: m.startYear, m.format?.let { dev.viko.listaanimes.domain.Labels.format(it) }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    if (e != null && e.entry.scoreRaw > 0) ScoreView(e.entry.scoreRaw, e.special?.position, s.primaryScore, null, ScoreSize.Small)
                }
            }
        }
    }
}

/** Capa da obra; se está na sua lista, ganha a borda de destaque e a sua nota. */
@Composable
private fun WorkCard(m: Media, e: EntryWithMedia?, onClick: () -> Unit) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    Column(Modifier.width(100.dp).pressable(onClick = onClick)) {
        Box {
            Cover(m.coverLarge ?: m.coverMedium, 100.dp, placeholder = m.coverColor, adult = m.isAdult)
            if (e != null) Box(
                Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(p.background.copy(alpha = 0.9f)).padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                if (e.entry.scoreRaw > 0) ScoreView(e.entry.scoreRaw, e.special?.position, s.primaryScore, null, ScoreSize.Small)
                else Text(t("Na lista"), style = MaterialTheme.typography.labelSmall, color = p.accent)
            }
        }
        Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        (m.seasonYear ?: m.startYear)?.let { Text("$it", style = Mono.style(11), color = p.textTertiary) }
    }
}


@Composable
private fun StaffLinksRow(links: List<dev.viko.listaanimes.domain.StaffLinks.Link>) {
    val p = AppTheme.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        links.forEach { l ->
            val pkg = l.site.pkg?.takeIf { dev.viko.listaanimes.ui.components.StreamingApps.isInstalled(ctx, it) }
            val icon = remember(pkg) {
                pkg?.let { runCatching { ctx.packageManager.getApplicationIcon(it) }.getOrNull() }
                    ?.let { d -> runCatching { d.toBitmap(72, 72).asImageBitmap() }.getOrNull() }
            }
            Row(
                Modifier.clip(RoundedCornerShape(18.dp)).background(p.surfaceAlt).pressable(onClick = {
                    // Abre no app oficial quando instalado; senão, no que o Android escolher (navegador).
                    val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(l.url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { ctx.startActivity(if (pkg != null) android.content.Intent(i).setPackage(pkg) else i) }.onFailure { runCatching { ctx.startActivity(i) } }
                }).padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                    if (icon != null) androidx.compose.foundation.Image(icon, null, modifier = Modifier.fillMaxSize())
                    else Text(l.site.name.take(1).uppercase(), style = MaterialTheme.typography.labelLarge, color = p.accent)
                }
                Text(l.site.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
