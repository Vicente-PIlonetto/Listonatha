package dev.viko.listaanimes.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.viko.listaanimes.data.repo.FavCharacter
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/** Todos os personagens favoritos de alguém, em grade (3 colunas; 4 deitado). */
@Composable
fun FavCharactersScreen(nav: Nav, userId: Int) {
    val c = LocalContainer.current
    val vm = appViewModel(key = "favChars-$userId") { PagedViewModel<FavCharacter> { page -> it.social.favCharacters(userId, page) } }
    LaunchedEffect(Unit) { vm.start() }
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    // No próprio perfil, quem foi escondido na edição do perfil continua escondido aqui.
    val me by c.settings.viewerId.collectAsStateWithLifecycle(initialValue = null)
    val style by c.settings.profileStyle.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.data.settings.ProfileStyle())
    val shown = if (me == userId) items.filter { it.id !in style.hiddenCharacters } else items
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val grid = rememberLazyGridState()
    val nearEnd by remember { derivedStateOf { (grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= grid.layoutInfo.totalItemsCount - 6 } }
    LaunchedEffect(grid) { snapshotFlow { nearEnd }.distinctUntilChanged().filter { it }.collect { vm.nextPage() } }

    Column(Modifier.fillMaxSize()) {
        TopBar(t("Personagens favoritos"), onBack = nav::back)
        error?.let { MessageBar(it, t("Tentar de novo")) { vm.refresh() } }
        if (!loading && shown.isEmpty() && error == null) EmptyState(t("Nenhum favorito."))
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (landscape) 4 else 3),
            state = grid,
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(shown, key = { it.id }) { ch -> CharacterCard(ch) { nav.character(ch.id) } }
            if (loading) item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppTheme.palette.accent)
                }
            }
        }
    }
}

@Composable
private fun CharacterCard(ch: FavCharacter, onClick: () -> Unit) {
    val p = AppTheme.palette
    Box(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(10.dp)).background(p.surfaceAlt).pressable(onClick = onClick)) {
        AsyncImage(ch.image, ch.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                .padding(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
        ) {
            Text(ch.name, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
