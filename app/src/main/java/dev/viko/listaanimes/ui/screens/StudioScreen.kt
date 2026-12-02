package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.domain.ListFilter
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.StudioRules
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalListStatus
import dev.viko.listaanimes.ui.components.MediaListRow
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.SkeletonRows
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.coverKey
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class StudioViewModel(private val c: AppContainer, private val id: Int) : ViewModel() {
    val name = MutableStateFlow<String?>(null)
    val favourites = MutableStateFlow(0)
    val items = MutableStateFlow<List<Media>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    private var page = 0
    val hasNext = MutableStateFlow(true)
    private var job: Job? = null

    init { nextPage() }

    fun nextPage() {
        if (loading.value || !hasNext.value || job?.isActive == true) return
        job = viewModelScope.launch {
            loading.value = true
            try {
                val r = c.media.studio(id, page + 1)
                page++
                name.value = r.name
                favourites.value = r.favourites
                items.value = (items.value + r.items).distinctBy { it.id }
                hasNext.value = r.hasNext
                error.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.toUserMessage()
            } finally { loading.value = false }
        }
    }
}

/** Página do estúdio: obras em que ele é o estúdio principal, das mais novas para as mais antigas. */
@Composable
fun StudioScreen(nav: Nav, id: Int) {
    val vm = appViewModel(key = "studio-$id") { StudioViewModel(it, id) }
    val name by vm.name.collectAsStateWithLifecycle()
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val hasNext by vm.hasNext.collectAsStateWithLifecycle()
    val onList = LocalListStatus.current
    var filter by remember { mutableStateOf(ListFilter.ALL) }
    val p = AppTheme.palette
    val state = rememberLazyListState()
    EndReached(state) { vm.nextPage() }
    val shown = remember(items, onList, filter) { StudioRules.filterByList(items, onList.keys, filter) }
    val groups = remember(shown) { StudioRules.groupByYear(shown) }
    // O fim da lista só dispara ao rolar; com filtro e poucas linhas, busca as próximas páginas sozinho.
    androidx.compose.runtime.LaunchedEffect(shown.size, hasNext, loading, error) {
        if (!loading && error == null && StudioRules.needsMore(shown.size, hasNext)) vm.nextPage()
    }

    Column(Modifier.fillMaxSize().background(p.background)) {
        TopBar("", onBack = nav::back)
        LazyColumn(Modifier.fillMaxSize(), state = state) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(name ?: "", style = MaterialTheme.typography.headlineMedium)
                    if (name != null) Text(t("Favoritos · {0}", favourites), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ListFilter.ALL to t("Todas"), ListFilter.ON_LIST to t("Na minha lista"), ListFilter.OFF_LIST to t("Fora da lista"))
                        .forEach { (f, label) -> Pill(label, filter == f, { filter = f }) }
                }
            }
            item { RateLimitNotice() }
            error?.let { item { MessageBar(it) } }
            groups.forEach { (year, list) ->
                item(key = "y-$year") {
                    Text(year?.toString() ?: "TBA", style = MaterialTheme.typography.labelLarge, color = p.accent,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                }
                items(list, key = { it.id }) { m ->
                    val k = coverKey("st", m.id)
                    MediaListRow(m, k) { nav.detail(m.id, k) }
                }
            }
            if (!loading && !hasNext && groups.isEmpty() && error == null && name != null) item { EmptyState(t("Nada encontrado.")) }
            if (loading) item { SkeletonRows(if (items.isEmpty()) 6 else 2) }
        }
    }
}
