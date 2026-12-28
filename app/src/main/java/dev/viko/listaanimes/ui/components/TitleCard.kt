package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.data.repo.UserRef
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException

/** Obra citada numa postagem ou conversa: capa e nome no lugar do endereço. Tocar abre a obra no app. */
@Composable
fun TitleCard(id: Int, url: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    val c = LocalContainer.current
    val uri = LocalUriHandler.current
    val media by produceState<Media?>(null, id) {
        value = try { c.media.card(id) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    }
    val m = media?.takeIf { !it.isAdult || s.showAdult }
    Row(
        modifier.fillMaxWidth().panel(8.dp).clickable(role = Role.Button) { runCatching { uri.openUri(url) } }.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (m == null) Text(url, style = MaterialTheme.typography.bodyMedium, color = p.accent, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(4.dp))
        else {
            Cover(m.coverMedium ?: m.coverLarge, 52.dp, placeholder = m.coverColor, adult = m.isAdult)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(m.title(s.titleLanguage), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(Labels.format(m.format), (m.seasonYear ?: m.startYear)?.toString()).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
        }
        trailing?.invoke()
    }
}

/** Compartilhar uma obra: com alguém que você segue, dentro do app, ou por outro app. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ShareTitleSheet(media: Media, onPerson: (UserRef) -> Unit, onOther: () -> Unit, onDismiss: () -> Unit) {
    val p = AppTheme.palette
    val c = LocalContainer.current
    val me = LocalViewerId.current
    var people by remember { mutableStateOf<List<UserRef>>(emptyList()) }
    LaunchedEffect(me) {
        if (me != null) try { people = c.social.follows(me, followers = false, page = 1).items } catch (e: CancellationException) { throw e } catch (_: Exception) { }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp), containerColor = p.surfaceSolid, contentColor = p.text, dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 20.dp)) {
            TitleCard(media.id, media.url, Modifier.padding(horizontal = 20.dp))
            if (people.isNotEmpty()) {
                Text(t("Enviar para"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 20.dp, top = 18.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(people, key = { it.id }) { u -> PersonTile(u) { onDismiss(); onPerson(u) } }
                }
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onDismiss(); onOther() }.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Share, null, tint = p.textSecondary, modifier = Modifier.size(22.dp))
                Text(t("Compartilhar por outro app"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
            }
        }
    }
}

/** Foto e nome embaixo, para as fileiras de pessoas. */
@Composable
fun PersonTile(u: UserRef, onClick: () -> Unit) = Column(
    Modifier.width(60.dp).clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally,
) {
    Avatar(u.avatar, 52.dp)
    Text(u.name, style = MaterialTheme.typography.labelSmall, color = AppTheme.palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
}
