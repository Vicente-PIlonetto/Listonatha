package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.layout.offset
import dev.viko.listaanimes.i18n.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.ActivityKind
import dev.viko.listaanimes.data.repo.UserRef
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.SocialText
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono

/** Id da minha conta, para saber o que é meu (apagar, editar). */
val LocalViewerId = staticCompositionLocalOf<Int?> { null }

fun timeAgo(epoch: Long): String {
    val d = nowEpoch() - epoch
    return when {
        d < 60 -> t("agora")
        d < 3600 -> t("{0} min", d / 60)
        d < 86400 -> "${d / 3600} h"
        d < 30 * 86400 -> "${d / 86400} d"
        d < 365 * 86400 -> t("{0} mês", d / (30 * 86400))
        else -> "${d / (365 * 86400)} a"
    }
}

@Composable
fun Avatar(url: Any?, size: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        url, null, contentScale = ContentScale.Crop,
        modifier = modifier.size(size).panel(4.dp),
    )
}

/** De onde vem a lista de quem curtiu (atividade ou resposta) e para onde leva cada nome. */
data class LikesSource(val id: Int, val target: dev.viko.listaanimes.data.repo.LikeTarget, val onUser: (UserRef) -> Unit)

/** Coração que "pula" ao curtir. Com [likes], tocar no número abre a lista de quem curtiu. */
@Composable
fun LikeButton(liked: Boolean, count: Int, onToggle: () -> Unit, likes: LikesSource? = null) {
    val p = AppTheme.palette
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    var showLikes by remember { mutableStateOf(false) }
    LaunchedEffect(liked) {
        if (first) { first = false; return@LaunchedEffect }
        scale.snapTo(0.6f)
        scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
    }
    Row(Modifier.clip(RoundedCornerShape(4.dp)), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clickable(onClick = onToggle).padding(start = 8.dp, end = if (count > 0) 2.dp else 8.dp, top = 6.dp, bottom = 6.dp)) {
            Icon(
                if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (liked) t("Descurtir") else t("Curtir"),
                tint = if (liked) p.accent else p.textTertiary,
                modifier = Modifier.size(17.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            )
        }
        if (count > 0) {
            Box(
                Modifier.then(if (likes != null) Modifier.clickable { showLikes = true } else Modifier.clickable(onClick = onToggle))
                    .padding(start = 2.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            ) { AnimatedProgressText("$count", Mono.style(12), if (liked) p.accent else p.textTertiary) }
        }
    }
    if (showLikes && likes != null) LikesSheet(likes) { showLikes = false }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LikesSheet(src: LikesSource, onDismiss: () -> Unit) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val p = AppTheme.palette
    var users by remember { mutableStateOf<List<UserRef>?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(src.id) {
        try { users = c.social.likes(src.id, src.target) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { error = true }
    }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = p.background) {
        Text(t("Curtido por"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        val list = users
        when {
            error -> MessageBar(t("Não foi possível carregar."))
            list == null -> SkeletonRows(3)
            list.isEmpty() -> EmptyState(t("Ninguém curtiu ainda."))
            else -> androidx.compose.foundation.lazy.LazyColumn(Modifier.padding(bottom = 24.dp)) {
                items(list.size) { i -> UserRow(list[i]) { onDismiss(); src.onUser(list[i]) } }
            }
        }
    }
}

@Composable
fun ReplyCount(count: Int, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(
        Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.ChatBubbleOutline, t("Respostas"), tint = p.textTertiary, modifier = Modifier.size(16.dp))
        if (count > 0) {
            Spacer(Modifier.width(4.dp))
            Text("$count", style = Mono.style(12), color = p.textTertiary)
        }
    }
}

@Composable
fun UserLine(user: UserRef?, createdAt: Long, onUser: (UserRef) -> Unit, recipient: UserRef? = null, trailing: @Composable () -> Unit = {}) {
    val p = AppTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            user?.name ?: t("Usuário"), style = MaterialTheme.typography.labelLarge, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(enabled = user != null) { user?.let(onUser) },
        )
        if (recipient != null) {
            Text(" → ", style = MaterialTheme.typography.labelLarge, color = p.textTertiary)
            Text(recipient.name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { onUser(recipient) })
        }
        Spacer(Modifier.width(8.dp))
        Text(timeAgo(createdAt), style = Mono.style(11), color = p.textTertiary)
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** Atividade no feed: lista ("Assistiu ao episódio 5 de X"), status em texto ou mensagem. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ActivityRow(
    item: ActivityItem,
    expanded: Boolean,
    onUser: (UserRef) -> Unit,
    onMedia: (Media, String) -> Unit,
    onOpen: () -> Unit,
    onLike: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val m = item.media.takeIf { item.kind == ActivityKind.LIST }
    // Sem cartão: foto à esquerda, texto no meio e a capa à direita, com uma linha fina entre as atividades.
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = onLongClick).padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
    ) {
        Avatar(item.user?.avatar, 36.dp, Modifier.clickable { item.user?.let(onUser) })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            UserLine(item.user, item.createdAt, onUser, recipient = item.recipient.takeIf { item.kind == ActivityKind.MESSAGE }) {
                if (item.isPrivate) Icon(Icons.Outlined.Lock, t("Privada"), tint = p.textTertiary, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.height(4.dp))
            if (item.kind == ActivityKind.LIST) {
                Text(SocialText.listActivity(item.status, item.progress, m?.kind ?: dev.viko.listaanimes.domain.MediaKind.ANIME), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                if (m != null) Text(
                    m.title(s.titleLanguage), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onMedia(m, coverKey("act${item.id}", m.id)) },
                )
            } else {
                val text = item.text.orEmpty()
                if (expanded || text.length < 700) PostText(text)
                else {
                    PostText(text.take(600) + "…")
                    Text(t("ver tudo"), style = MaterialTheme.typography.labelMedium, color = p.accent, modifier = Modifier.padding(top = 4.dp))
                }
            }
            // Alinhado ao texto: os botões têm 8 dp de margem interna.
            Row(Modifier.fillMaxWidth().offset(x = (-8).dp)) {
                LikeButton(item.isLiked, item.likeCount, onLike, LikesSource(item.id, dev.viko.listaanimes.data.repo.LikeTarget.ACTIVITY, onUser))
                ReplyCount(item.replyCount, onOpen)
            }
        }
        if (m != null) {
            Spacer(Modifier.width(12.dp))
            Cover(m.coverMedium ?: m.coverLarge, 48.dp, placeholder = m.coverColor, adult = m.isAdult, sharedKey = coverKey("act${item.id}", m.id),
                modifier = Modifier.clickable { onMedia(m, coverKey("act${item.id}", m.id)) })
        }
    }
}

/** Campo de resposta fixo embaixo. */
/**
 * Barra de resposta. Com [mentionPeople], digitar @ mostra sugestões (quem está na conversa primeiro)
 * e tocar numa completa o nome.
 */
@Composable
fun ReplyBar(
    placeholder: String,
    sending: Boolean,
    replyingTo: String? = null,
    onCancelReply: () -> Unit = {},
    mentionPeople: List<UserRef> = emptyList(),
    inThread: Set<Int> = emptySet(),
    me: Int? = null,
    /** Texto que falhou ao enviar: volta para o campo, se nada novo foi escrito. */
    restore: String? = null,
    /** Obra escolhida, mostrada em cima do campo; com ela dá para enviar sem texto. */
    attachment: (@Composable () -> Unit)? = null,
    onTitle: (() -> Unit)? = null,
    onSend: (String) -> Unit,
) {
    val p = AppTheme.palette
    var value by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }
    LaunchedEffect(restore) { if (restore != null && value.text.isBlank()) value = androidx.compose.ui.text.input.TextFieldValue(restore, androidx.compose.ui.text.TextRange(restore.length)) }
    val query = dev.viko.listaanimes.data.repo.ChatRules.mentionQuery(value.text, value.selection.start)
    val suggestions = if (query == null || mentionPeople.isEmpty()) emptyList()
        else dev.viko.listaanimes.data.repo.ChatRules.suggest(query, mentionPeople, inThread, me)
    Column(Modifier.fillMaxWidth().background(p.background).navigationBarsPadding().imePadding()) {
        ThinDivider()
        if (suggestions.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
            suggestions.forEach { u ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                        val (t2, c2) = dev.viko.listaanimes.data.repo.ChatRules.applyMention(value.text, value.selection.start, u.name)
                        value = androidx.compose.ui.text.input.TextFieldValue(t2, androidx.compose.ui.text.TextRange(c2))
                    }.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(u.avatar, 26.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("@" + u.name, style = MaterialTheme.typography.bodyMedium, color = if (u.id in inThread) p.accent else p.text)
                }
            }
        }
        if (replyingTo != null) Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Respondendo a {0}", replyingTo), style = MaterialTheme.typography.labelMedium, color = p.textSecondary, modifier = Modifier.weight(1f))
            IconButton(onClick = onCancelReply, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, t("Cancelar"), modifier = Modifier.size(16.dp)) }
        }
        attachment?.invoke()
        Row(Modifier.padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            var uploading by remember { mutableStateOf(false) }
            ImageInsertButton(enabled = !sending, onBusy = { uploading = it }) { url ->
                val e = dev.viko.listaanimes.domain.ComposeRules.image(value.text, value.selection.max, url)
                value = androidx.compose.ui.text.input.TextFieldValue(e.text, androidx.compose.ui.text.TextRange(e.start))
            }
            if (onTitle != null) IconButton(onClick = onTitle, enabled = !sending) { Icon(Icons.Outlined.VideoLibrary, t("Enviar anime ou mangá"), tint = p.textSecondary) }
            OutlinedTextField(
                value = value, onValueChange = { value = it }, placeholder = { Text(placeholder) },
                maxLines = 5, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp),
            )
            IconButton(
                enabled = (value.text.isNotBlank() || attachment != null) && !sending && !uploading,
                onClick = { onSend(value.text.trim()); value = androidx.compose.ui.text.input.TextFieldValue("") },
            ) { Icon(Icons.AutoMirrored.Filled.Send, t("Enviar"), tint = if (value.text.isNotBlank() || attachment != null) p.accent else p.textTertiary) }
        }
    }
}

@Composable
fun UserRow(user: UserRef, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(user.avatar, 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(user.name, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Pequena etiqueta com borda (ex.: "Segue você", categoria do fórum). */
@Composable
fun Tag(text: String, accent: Boolean = false) {
    val p = AppTheme.palette
    Box(
        Modifier.border(0.75.dp, if (accent) p.accent else p.divider, RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    ) { Text(text, style = MaterialTheme.typography.labelSmall, color = if (accent) p.accent else p.textSecondary) }
}
