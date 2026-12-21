package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.CastRow
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Idiomas de dublagem do AniList (StaffLanguage), com o nome mostrado. */
private val VOICE_LANGUAGES = listOf(
    "JAPANESE" to "Japonês", "ENGLISH" to "Inglês", "PORTUGUESE" to "Português", "SPANISH" to "Espanhol", "KOREAN" to "Coreano",
    "FRENCH" to "Francês", "GERMAN" to "Alemão", "ITALIAN" to "Italiano", "HEBREW" to "Hebraico", "HUNGARIAN" to "Húngaro",
)

class CastViewModel(private val c: AppContainer, private val mediaId: Int) : ViewModel() {
    val language = MutableStateFlow("JAPANESE")
    val rows = MutableStateFlow(Paged2<CastRow>())
    val error = MutableStateFlow<String?>(null)
    private var job: Job? = null

    init { more() }

    fun setLanguage(l: String) {
        if (l == language.value) return
        job?.cancel()
        language.value = l
        rows.value = Paged2()
        more()
    }

    fun more() {
        val r = rows.value
        if (r.loading || !r.hasNext) return
        rows.value = r.copy(loading = true)
        val lang = language.value
        job = viewModelScope.launch {
            try {
                val page = c.media.cast(mediaId, r.page + 1, lang)
                if (lang == language.value) rows.value = Paged2(r.items + page.items, r.page + 1, page.hasNext)
                error.value = null
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                rows.value = r.copy(loading = false); error.value = e.toUserMessage()
            }
        }
    }
}

/** Todos os personagens de uma obra (#148): personagem à esquerda, dublador no idioma escolhido à direita. */
@Composable
fun CastScreen(nav: Nav, mediaId: Int, title: String) {
    val vm = appViewModel(key = "cast-$mediaId") { CastViewModel(it, mediaId) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    val lang by vm.language.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    val state = rememberLazyListState()
    val nearEnd by remember { derivedStateOf { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= state.layoutInfo.totalItemsCount - 5 } == true } }
    LaunchedEffect(nearEnd, lang) { if (nearEnd) vm.more() }

    Column(Modifier.fillMaxSize().background(p.background)) {
        TopBar(t("Personagens"), onBack = nav::back)
        if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 20.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VOICE_LANGUAGES, key = { it.first }) { (k, label) -> Pill(t(label), lang == k, { vm.setLanguage(k) }) }
        }
        error?.let { MessageBar(it, t("Tentar de novo")) { vm.more() } }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            items(rows.items, key = { it.character.id }) { r ->
                Row(Modifier.fillMaxWidth().animateItem().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Personagem
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).pressable(onClick = { if (r.character.id > 0) nav.character(r.character.id) }, scaleTo = 0.98f), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(r.character.image, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp, 70.dp).clip(RoundedCornerShape(6.dp)).background(p.surfaceAlt))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(r.character.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(roleName(r.character.role), style = MaterialTheme.typography.labelSmall, color = p.textTertiary)
                        }
                    }
                    // Dublador (pode não ter nesse idioma: o personagem continua na lista)
                    val va = r.voice
                    if (va != null) Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).pressable(onClick = { nav.staff(va.id) }, scaleTo = 0.98f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        Text(va.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp))
                        AsyncImage(va.image, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp, 70.dp).clip(RoundedCornerShape(6.dp)).background(p.surfaceAlt))
                    } else Text(t("Sem dublagem neste idioma"), style = MaterialTheme.typography.labelSmall, color = p.textTertiary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
            if (rows.loading) item(key = "more") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.accent, modifier = Modifier.size(24.dp)) }
            }
            if (!rows.loading && rows.items.isEmpty() && !rows.hasNext) item { EmptyState(t("Nenhum personagem cadastrado.")) }
        }
    }
}

private fun roleName(r: String?) = when (r) {
    "MAIN" -> dev.viko.listaanimes.i18n.tc("role", "Principal")
    "SUPPORTING" -> t("Secundário")
    null -> ""
    else -> t("Figurante")
}


class CrewViewModel(private val c: AppContainer, private val mediaId: Int) : ViewModel() {
    val rows = MutableStateFlow(Paged2<dev.viko.listaanimes.data.repo.StaffCredit>())
    val error = MutableStateFlow<String?>(null)

    init { more() }

    fun more() {
        val r = rows.value
        if (r.loading || !r.hasNext) return
        rows.value = r.copy(loading = true)
        viewModelScope.launch {
            try {
                val page = c.media.crew(mediaId, r.page + 1)
                rows.value = Paged2(r.items + page.items, r.page + 1, page.hasNext)
                error.value = null
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                rows.value = r.copy(loading = false); error.value = e.toUserMessage()
            }
        }
    }
}

/**
 * Equipe completa da obra: uma linha por pessoa com todas as funções dela; os filtros no topo são as funções
 * mais comuns (Direção, Roteiro, Key Animation...).
 */
@Composable
fun CrewScreen(nav: Nav, mediaId: Int, title: String) {
    val vm = appViewModel(key = "crew-$mediaId") { CrewViewModel(it, mediaId) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    var role by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val people = remember(rows.items) {
        rows.items.groupBy { it.id }.map { (_, cs) -> cs.first() to cs.map { dev.viko.listaanimes.domain.StaffRoles.baseRole(it.role) }.distinct() }
    }
    val roles = remember(people) { people.flatMap { it.second }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(8).map { it.key } }
    val shown = remember(people, role) { if (role == null) people else people.filter { role in it.second } }
    val state = rememberLazyListState()
    val nearEnd by remember { derivedStateOf { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= state.layoutInfo.totalItemsCount - 5 } == true } }
    LaunchedEffect(nearEnd, role) { if (nearEnd) vm.more() }

    Column(Modifier.fillMaxSize().background(p.background)) {
        TopBar(t("Staff"), onBack = nav::back)
        if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 20.dp))
        if (roles.size > 1) LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "all") { Pill(t("Todos"), role == null, { role = null }) }
            items(roles, key = { it }) { r -> Pill(r, role == r, { role = if (role == r) null else r }) }
        }
        error?.let { MessageBar(it, t("Tentar de novo")) { vm.more() } }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            items(shown, key = { it.first.id }) { (st, rs) ->
                Row(
                    Modifier.fillMaxWidth().animateItem().clip(RoundedCornerShape(8.dp)).pressable(onClick = { nav.staff(st.id) }, scaleTo = 0.98f)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(st.image, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)).background(p.surfaceAlt))
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(st.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(rs.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = p.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (rows.loading) item(key = "more") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.accent, modifier = Modifier.size(24.dp)) }
            }
            if (!rows.loading && rows.items.isEmpty() && !rows.hasNext) item { EmptyState(t("Nenhum crédito encontrado.")) }
        }
    }
}
