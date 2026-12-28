package dev.viko.listaanimes.ui.components

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.luminance
import dev.viko.listaanimes.i18n.t
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WorkspacePremium
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import dev.viko.listaanimes.data.settings.AnimatedBg
import dev.viko.listaanimes.data.settings.BannerSource
import dev.viko.listaanimes.data.settings.ProfileColor
import dev.viko.listaanimes.data.settings.ProfileStyle
import dev.viko.listaanimes.ui.theme.AppTheme
import java.io.File

fun ProfileColor.composeColors(): List<Color> = colors.map { Color(it) }

/** Arquivo do banner escolhido da galeria (copiado para o app). */
fun galleryBannerFile(context: Context) = File(context.filesDir, "profile_banner.jpg")

/** Arquivo da foto de perfil escolhida da galeria. */
fun galleryAvatarFile(context: Context) = File(context.filesDir, "profile_avatar.jpg")

private fun fileRequest(context: Context, f: File, prefix: String) =
    coil3.request.ImageRequest.Builder(context).data(f).memoryCacheKey("$prefix-${f.lastModified()}").diskCacheKey("$prefix-${f.lastModified()}").build()

/** Foto a mostrar no meu perfil: a da galeria (se escolhida) ou a do AniList. */
fun resolveAvatar(context: Context, style: ProfileStyle, anilistAvatar: String?): Any? =
    if (style.customAvatar) galleryAvatarFile(context).takeIf { it.exists() }?.let { fileRequest(context, it, "avatar") } ?: anilistAvatar
    else anilistAvatar

/** Banner a mostrar no meu perfil conforme a personalização. */
fun resolveBanner(context: Context, style: ProfileStyle, anilistBanner: String?): Any? = when (style.bannerSource) {
    BannerSource.ANILIST -> anilistBanner
    BannerSource.MEDIA -> style.mediaBanner ?: anilistBanner
    // A chave muda quando o arquivo muda, para o Coil não usar a imagem antiga.
    BannerSource.GALLERY -> galleryBannerFile(context).takeIf { it.exists() }?.let { fileRequest(context, it, "banner") }
    BannerSource.NONE -> null
}

/**
 * Cabeçalho de perfil: banner (ou o degradê da cor), fundo animado por cima,
 * avatar com anel colorido e nome com a cor/degradê do perfil.
 */
@Composable
fun ProfileHeader(
    name: String,
    avatar: Any?,
    banner: Any?,
    color: ProfileColor?,
    animated: AnimatedBg,
    subtitle: String?,
    modifier: Modifier = Modifier,
    top: @Composable RowScope.() -> Unit = {},
    trailing: @Composable () -> Unit = {},
    below: @Composable () -> Unit = {},
    selos: Set<dev.viko.listaanimes.domain.Selo> = emptySet(),
) {
    val p = AppTheme.palette
    val cols = color?.composeColors() ?: listOf(p.accent)
    val brush = if (cols.size > 1) Brush.linearGradient(cols) else Brush.linearGradient(listOf(cols[0], cols[0]))
    Column(modifier.fillMaxWidth()) {
        // Minimalista: só os botões do topo, sem banner nem fundo animado.
        if (LocalSettings.current.minimal) Row(Modifier.fillMaxWidth().statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically, content = top)
        else Box(Modifier.fillMaxWidth().height(headerHeight(190.dp, 0.4f))) {
            if (banner != null) {
                AsyncImage(banner, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(p.surfaceAlt))
            } else {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(cols.map { it.copy(alpha = 0.55f) } + p.background)))
            }
            AnimatedBackground(animated, cols, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to p.background)))
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically, content = top)
        }
        Row(Modifier.padding(start = 20.dp, end = 20.dp).padding(top = 0.dp), verticalAlignment = Alignment.Bottom) {
            Box(
                Modifier.padding(top = 0.dp).size(92.dp).clip(RoundedCornerShape(22.dp)).background(brush).padding(3.dp)
                    .clip(RoundedCornerShape(19.dp)).background(p.background).padding(2.dp),
            ) { Avatar(avatar, 82.dp, Modifier.clip(RoundedCornerShape(17.dp))) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(bottom = 6.dp)) {
                Text(
                    name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    // Nome em cor sólida (a primeira cor do perfil); o degradê fica só no anel do avatar.
                    style = MaterialTheme.typography.headlineSmall, color = cols.first(),
                )
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                if (selos.isNotEmpty()) SeloRow(selos)
                below()
            }
            Box(Modifier.padding(bottom = 6.dp)) { trailing() }
        }
    }
}

/** Ícone e nome de cada selo. */
@Composable
private fun seloLook(selo: dev.viko.listaanimes.domain.Selo): Pair<androidx.compose.ui.graphics.vector.ImageVector, String> = when (selo) {
    dev.viko.listaanimes.domain.Selo.DEV -> Icons.Outlined.Code to t("Dev")
    dev.viko.listaanimes.domain.Selo.TESTER -> Icons.Outlined.Code to t("Tester")
    dev.viko.listaanimes.domain.Selo.EARLY_ADOPTER -> Icons.Outlined.WorkspacePremium to t("Early adopter")
    dev.viko.listaanimes.domain.Selo.APOIADOR -> Icons.Outlined.VolunteerActivism to t("Apoiador")
    dev.viko.listaanimes.domain.Selo.EARLY_SUPPORTER -> Icons.Outlined.AutoAwesome to t("Early supporter")
    dev.viko.listaanimes.domain.Selo.APOIADOR_1 -> Icons.Outlined.EmojiEvents to t("#1 Apoiador")
    dev.viko.listaanimes.domain.Selo.APOIADOR_2 -> Icons.Outlined.Star to t("#2 Apoiador")
    dev.viko.listaanimes.domain.Selo.PLATINA -> Icons.Outlined.EmojiEvents to t("Platina")
}

@Composable
private fun SeloChip(selo: dev.viko.listaanimes.domain.Selo, showLabel: Boolean) {
    val p = AppTheme.palette
    val (icon, label) = seloLook(selo)
    val color = seloColor(selo)
    val filled = selo.special || selo == dev.viko.listaanimes.domain.Selo.PLATINA
    val fg = if (filled) readableOn(color) else color
    Row(
        Modifier.clip(RoundedCornerShape(6.dp))
            .then(if (filled) Modifier.background(color) else Modifier.border(0.75.dp, color, RoundedCornerShape(6.dp)))
            .padding(horizontal = if (showLabel) 6.dp else 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(icon, label, tint = fg, modifier = Modifier.size(13.dp))
        if (showLabel) {
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
        }
    }
}

/** Quantos selos cabem ao lado do nome; o resto fica no "+N", que abre todos em grade. */
private const val SELOS_SHOWN = 4

/**
 * Selos ao lado do nome: só os ícones; um toque abre os nomes (e outro fecha).
 * Passando de [SELOS_SHOWN], um botão "+N" abre um popup com todos em grade.
 * Os especiais (dev, #1 apoiador, early supporter) vêm cheios, na cor de destaque.
 */
@Composable
fun SeloRow(selos: Set<dev.viko.listaanimes.domain.Selo>) {
    val p = AppTheme.palette
    val shown = dev.viko.listaanimes.domain.Selo.entries.filter { it in selos && it.visible }
    if (shown.isEmpty()) return
    var grid by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val visible = shown.take(SELOS_SHOWN)
    val extra = shown.size - visible.size
    // Sempre só os ícones numa linha fixa; os nomes ficam na grade que o "+" abre (nada estica nem corta).
    Row(
        Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).clickable { grid = true },
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { SeloChip(it, false) }
        Box(
            // Mesmo tamanho dos selos: ícone de 13 dp com 2 dp de folga em cima e embaixo.
            Modifier.clip(RoundedCornerShape(6.dp))
                .border(0.75.dp, p.accent, RoundedCornerShape(6.dp)).padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (extra > 0) Text("+$extra", style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp), color = p.accent)
            else androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Add, t("Ver selos"), tint = p.accent, modifier = Modifier.size(13.dp))
        }
    }
    if (grid) SeloSheet(shown) { grid = false }
}

/** Os selos do perfil, um por linha: o desenho, o nome e por que a pessoa tem. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SeloSheet(selos: List<dev.viko.listaanimes.domain.Selo>, onDismiss: () -> Unit) {
    val p = AppTheme.palette
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp), containerColor = p.surfaceSolid, contentColor = p.text, dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text(t("Selos"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            selos.forEach { selo ->
                val (icon, label) = seloLook(selo)
                val color = seloColor(selo)
                val filled = selo.special || selo == dev.viko.listaanimes.domain.Selo.PLATINA
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            .then(if (filled) Modifier.background(color) else Modifier.border(1.dp, color, RoundedCornerShape(8.dp))),
                        contentAlignment = Alignment.Center,
                    ) { androidx.compose.material3.Icon(icon, null, tint = if (filled) readableOn(color) else color, modifier = Modifier.size(22.dp)) }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(label, style = MaterialTheme.typography.titleSmall)
                        Text(seloReason(selo), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                }
            }
        }
    }
}

val PLATINUM = Color(0xFFCFE6F2)

private fun readableOn(c: Color): Color = if (c.luminance() > 0.35f) Color(0xFF111111) else Color.White

@Composable
private fun seloColor(selo: dev.viko.listaanimes.domain.Selo): Color = if (selo == dev.viko.listaanimes.domain.Selo.PLATINA) PLATINUM else AppTheme.palette.accent

@Composable
private fun seloReason(selo: dev.viko.listaanimes.domain.Selo): String = when (selo) {
    dev.viko.listaanimes.domain.Selo.DEV -> t("Faz o Listonatha")
    dev.viko.listaanimes.domain.Selo.TESTER -> t("Testa as versões antes de todo mundo")
    dev.viko.listaanimes.domain.Selo.EARLY_ADOPTER -> t("Usa o Listonatha desde o começo")
    dev.viko.listaanimes.domain.Selo.APOIADOR -> t("Apoiou o Listonatha")
    dev.viko.listaanimes.domain.Selo.EARLY_SUPPORTER -> t("Um dos 10 primeiros apoiadores")
    dev.viko.listaanimes.domain.Selo.APOIADOR_1 -> t("Apoiador número {0} do Listonatha", 1)
    dev.viko.listaanimes.domain.Selo.APOIADOR_2 -> t("Apoiador número {0} do Listonatha", 2)
    dev.viko.listaanimes.domain.Selo.PLATINA -> t("Todas as conquistas no nível máximo")
}

/** Junta a platina aos selos, no perfil da própria conta ([viewerId]). */
@Composable
fun withPlatinum(selos: Set<dev.viko.listaanimes.domain.Selo>, viewerId: Int?): Set<dev.viko.listaanimes.domain.Selo> {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val owners by c.settings.platinumAccounts.collectAsStateWithLifecycle(initialValue = emptySet())
    return if (viewerId != null && viewerId.toString() in owners) selos + dev.viko.listaanimes.domain.Selo.PLATINA else selos
}

/** Bolinha de cor (sólida ou degradê) para escolher a cor do perfil. */
@Composable
fun ColorSwatch(color: ProfileColor, selected: Boolean, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    val cols = color.composeColors()
    val ring by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    Box(
        modifier.size(44.dp).border(ring, p.text, RoundedCornerShape(22.dp)).padding(5.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (cols.size > 1) Brush.sweepGradient(cols + cols.first()) else Brush.linearGradient(listOf(cols[0], cols[0]))),
    )
}

/** "12 seguidores · 30 seguindo", cada parte abre a lista (como no Spotify). */
@Composable
fun FollowStats(followers: Int?, following: Int?, onFollowers: () -> Unit, onFollowing: () -> Unit, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    // Sem espaço, "6 seguindo" desce inteiro para a linha de baixo (nunca corta nem quebra a palavra).
    androidx.compose.foundation.layout.FlowRow(modifier.padding(top = 4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        FollowPart(followers, if (followers == 1) t("seguidor") else t("seguidores"), onFollowers)
        Text("  ·  ", style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
        FollowPart(following, t("seguindo"), onFollowing)
    }
}

@Composable
private fun FollowPart(n: Int?, label: String, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).pressable(onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dev.viko.listaanimes.ui.components.AnimatedProgressText(n?.toString() ?: "–", dev.viko.listaanimes.ui.theme.Mono.style(14, androidx.compose.ui.text.font.FontWeight.SemiBold), p.text)
        Text(" $label", style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, softWrap = false)
    }
}

/** Fileira de personagens favoritos (foto redonda + nome). */
@Composable
fun FavCharacterRow(list: List<dev.viko.listaanimes.data.repo.FavCharacter>, onClick: (Int) -> Unit) {
    val p = AppTheme.palette
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        items(list.size, key = { list[it].id }) { i ->
            val ch = list[i]
            Column(Modifier.width(76.dp).clip(RoundedCornerShape(8.dp)).pressable(onClick = { onClick(ch.id) }), horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(ch.image, ch.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(34.dp)).background(p.surfaceAlt))
                Text(ch.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
