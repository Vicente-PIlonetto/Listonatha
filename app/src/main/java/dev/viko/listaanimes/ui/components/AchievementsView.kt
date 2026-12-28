package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.clickable
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.Achievement
import dev.viko.listaanimes.domain.AchievementId
import dev.viko.listaanimes.domain.Achievements
import dev.viko.listaanimes.domain.Selo
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import java.time.LocalDate

/** Cor de cada nível: bronze, prata, ouro, platina, diamante. */
private val TIERS = listOf(Color(0xFFC07A3E), Color(0xFFB8BEC6), Color(0xFFE6B422), Color(0xFF7FD8E6), Color(0xFFB48CFF))

private fun tierColor(a: Achievement): Color =
    if (a.id == AchievementId.PLATINUM) PLATINUM else if (a.thresholds.size == 1) TIERS[2] else TIERS[((a.level - 1) * (TIERS.size - 1) / (a.thresholds.size - 1).coerceAtLeast(1)).coerceIn(0, TIERS.size - 1)]

private data class Look(val icon: ImageVector, val title: String, val goal: (Int) -> String)

@Composable
private fun look(id: AchievementId): Look = when (id) {
    AchievementId.ANIME -> Look(Icons.Outlined.Tv, t("Maratonista")) { t("Completar {0} animes", it) }
    AchievementId.EPISODES -> Look(Icons.Outlined.PlayCircle, t("Episódios")) { t("Ver {0} episódios", it) }
    AchievementId.TIME -> Look(Icons.Outlined.Schedule, t("Tempo de tela")) { t("{0} horas assistindo", it) }
    AchievementId.CHAPTERS -> Look(Icons.Outlined.MenuBook, t("Leitor")) { t("Ler {0} capítulos", it) }
    AchievementId.MANGA -> Look(Icons.Outlined.AutoStories, t("Estante cheia")) { t("Completar {0} mangás", it) }
    AchievementId.READING -> Look(Icons.Outlined.AutoStories, t("Rato de biblioteca")) { t("{0} horas lendo (estimado)", it) }
    AchievementId.SCORED -> Look(Icons.Outlined.StarOutline, t("Crítico")) { t("Dar nota a {0} obras", it) }
    AchievementId.PERFECT -> Look(Icons.Outlined.Star, t("Obra-prima")) { t("{0} obras com nota máxima", it) }
    AchievementId.EGGS -> Look(Icons.Outlined.Search, t("Curioso")) { t("Achar {0} segredos do app", it) }
    AchievementId.GENRES -> Look(Icons.Outlined.Category, t("Eclético")) { t("{0} gêneros com {1}+ obras", it, Achievements.GENRE_MIN) }
    AchievementId.MOVIES -> Look(Icons.Outlined.Movie, t("Cinéfilo")) { t("{0} filmes na lista", it) }
    AchievementId.EXTRAS -> Look(Icons.Outlined.VideoLibrary, t("Caçador de extras")) { t("{0} OVAs, ONAs e especiais", it) }
    AchievementId.FAVOURITES -> Look(Icons.Outlined.Favorite, t("Coração mole")) { t("{0} favoritos", it) }
    AchievementId.FOLLOWERS -> Look(Icons.Outlined.Group, t("Popular")) { t("{0} seguidores", it) }
    AchievementId.STREAK -> Look(Icons.Outlined.LocalFireDepartment, t("Sequência")) { t("{0} dias seguidos", it) }
    AchievementId.EARLY -> Look(Icons.Outlined.WorkspacePremium, t("Desde o começo")) { t("Early adopter do Listonatha") }
    AchievementId.SUPPORTER -> Look(Icons.Outlined.VolunteerActivism, t("Apoiador")) { t("Apoiou o Listonatha") }
    AchievementId.PLATINUM -> Look(Icons.Outlined.EmojiEvents, t("Platina")) { t("Todas as conquistas no nível máximo") }
}

/** As conquistas por assunto, na ordem da tela. */
private val SECTIONS: List<Pair<String, List<AchievementId>>> = listOf(
    "Assistindo" to listOf(AchievementId.ANIME, AchievementId.EPISODES, AchievementId.TIME, AchievementId.MOVIES, AchievementId.EXTRAS),
    "Lendo" to listOf(AchievementId.CHAPTERS, AchievementId.MANGA, AchievementId.READING),
    "Lista" to listOf(AchievementId.SCORED, AchievementId.PERFECT, AchievementId.GENRES, AchievementId.FAVOURITES),
    "Comunidade e app" to listOf(AchievementId.FOLLOWERS, AchievementId.STREAK, AchievementId.EGGS, AchievementId.EARLY, AchievementId.SUPPORTER),
)

@Composable
private fun sectionTitle(key: String) = when (key) {
    "Assistindo" -> t("Assistindo"); "Lendo" -> t("Lendo"); "Lista" -> t("Lista"); else -> t("Comunidade e app")
}

/**
 * Aba de conquistas do perfil: o mapa de calor do último ano e as conquistas, calculadas dos números públicos
 * do AniList (aparecem iguais para qualquer pessoa que abrir o perfil).
 */
@Composable
fun ProfileAchievements(userId: Int, mine: Boolean, followers: Int?, selos: Set<Selo>) {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val days = rememberHeatDays(userId, mine)
    var input by remember(userId) { mutableStateOf<dev.viko.listaanimes.domain.AchievementInput?>(null) }
    var failed by remember(userId) { mutableStateOf(false) }
    LaunchedEffect(userId) {
        runCatching { c.social.achievementInput(userId) }.onSuccess { input = it }.onFailure { failed = true }
    }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (days != null) ProfileHeatmap(days, mine)
        Spacer(Modifier.height(20.dp))
        val base = input
        if (base == null) {
            if (failed) EmptyState(t("Não deu para carregar as conquistas.")) else SkeletonRows(3)
            return@Column
        }
        // Os segredos achados ficam só neste aparelho: aparecem no próprio perfil.
        val eggs = LocalSettings.current.eggsFound
        val list = Achievements.evaluate(base.copy(
            followers = followers, streak = days?.let { Achievements.longestStreak(it) }, selos = selos,
            eggs = if (mine) eggs.count { k -> dev.viko.listaanimes.domain.Egg.entries.any { it.key == k } } else null,
        ))
        var open by remember { mutableStateOf<Achievement?>(null) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Conquistas"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${list.sumOf { it.level }} / ${list.sumOf { it.thresholds.size }}", style = Mono.style(13), color = p.textSecondary)
        }
        list.firstOrNull { it.id == AchievementId.PLATINUM }?.let { PlatinumRow(it) }
        SECTIONS.forEach { (key, ids) ->
            // Mais adiantadas primeiro dentro de cada assunto.
            val items = list.filter { it.id in ids }.sortedByDescending { it.level.toFloat() / it.thresholds.size }
            if (items.isEmpty()) return@forEach
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sectionTitle(key), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${items.sumOf { it.level }} / ${items.sumOf { it.thresholds.size }}", style = Mono.style(12), color = p.textTertiary)
            }
            items.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 14.dp)) {
                    row.forEach { a -> Medal(a, Modifier.weight(1f)) { open = a } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        open?.let { AchievementSheet(it) { open = null } }
    }
}

/** Quanto falta para a platina, ou a platina ganha. */
@Composable
private fun PlatinumRow(a: Achievement) {
    val p = AppTheme.palette
    val total = a.thresholds.first()
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).panel(8.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        MedalRing(a, a.value.toFloat() / total, 56.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(t("Platina"), style = MaterialTheme.typography.titleMedium, color = if (a.unlocked) platinumText() else p.text)
            Text(
                if (a.unlocked) t("Todas as conquistas no nível máximo") else t("{0} de {1} conquistas no nível máximo", a.value, total),
                style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
            )
        }
    }
}

/** A cor da platina quase some no fundo claro: lá o texto usa a cor normal. */
@Composable
private fun platinumText(): Color = AppTheme.palette.let { if (it.background.red + it.background.green < 0.6f) PLATINUM else it.text }

/** Desenho da conquista com o anel do progresso até o próximo nível. */
@Composable
private fun MedalRing(a: Achievement, progress: Float, size: androidx.compose.ui.unit.Dp) {
    val p = AppTheme.palette
    val col = if (a.unlocked) tierColor(a) else p.textTertiary
    Box(
        Modifier.size(size).drawBehind {
            val w = 3.dp.toPx()
            val box = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            val at = androidx.compose.ui.geometry.Offset(w / 2, w / 2)
            if (a.unlocked) drawCircle(col.copy(alpha = 0.16f), this.size.minDimension / 2 - w * 1.8f)
            drawArc(p.divider, 0f, 360f, false, at, box, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
            if (progress > 0f) drawArc(col, -90f, 360f * progress.coerceIn(0f, 1f), false, at, box, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
        },
        contentAlignment = Alignment.Center,
    ) { Icon(look(a.id).icon, null, tint = col, modifier = Modifier.size(size * 0.42f)) }
}

private fun Achievement.progress(): Float = next?.let { value.toFloat() / it } ?: 1f

@Composable
private fun Medal(a: Achievement, modifier: Modifier, onClick: () -> Unit) {
    val p = AppTheme.palette
    Column(modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MedalRing(a, a.progress(), 64.dp)
        Text(
            look(a.id).title, style = MaterialTheme.typography.labelMedium, color = if (a.unlocked) p.text else p.textSecondary, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
        )
        if (a.thresholds.size > 1) Text("${a.level}/${a.thresholds.size}", style = Mono.style(11), color = p.textTertiary)
    }
}

/** Todos os níveis de uma conquista, com os que já saíram marcados. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AchievementSheet(a: Achievement, onDismiss: () -> Unit) {
    val p = AppTheme.palette
    val l = look(a.id)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp), containerColor = p.surfaceSolid, contentColor = p.text, dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).navigationBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedalRing(a, a.progress(), 64.dp)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(l.title, style = MaterialTheme.typography.titleMedium)
                    if (a.thresholds.size > 1) Text(a.next?.let { "${a.value} / $it" } ?: "${a.value}", style = Mono.style(13), color = p.textSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))
            a.thresholds.forEachIndexed { i, goal ->
                val done = i < a.level
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(l.goal(goal), style = MaterialTheme.typography.bodyMedium, color = if (done) p.text else p.textSecondary, modifier = Modifier.weight(1f))
                    if (done) Icon(Icons.Outlined.Check, t("Concluída"), tint = p.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Aviso de conquista desbloqueada, dentro do app (como o da Steam, sem notificação do sistema):
 * desce do topo, fica uns segundos e sobe. Várias de uma vez entram em fila.
 */
@Composable
fun AchievementToastHost(unlocked: kotlinx.coroutines.flow.SharedFlow<List<Achievement>>) {
    val queue = remember { androidx.compose.runtime.mutableStateListOf<Achievement>() }
    LaunchedEffect(unlocked) { unlocked.collect { queue.addAll(it) } }
    var current by remember { mutableStateOf<Achievement?>(null) }
    var visible by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    // Um laço só: antes o efeito reiniciava ao mostrar o aviso (a chave mudava), cancelava o
    // "esconder" e o aviso ficava na tela até chegar outra conquista.
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.snapshotFlow { queue.isNotEmpty() }.first { it }
            current = queue.removeAt(0)
            dismissed = false
            visible = true
            // Fila grande (primeira sincronização): cada uma passa mais rápido.
            val ms = if (queue.size >= 2) 1800L else 3000L
            kotlinx.coroutines.withTimeoutOrNull(ms) { androidx.compose.runtime.snapshotFlow { dismissed }.first { it } }
            visible = false
            kotlinx.coroutines.delay(400)
            current = null
        }
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible && current != null,
            enter = androidx.compose.animation.slideInVertically { -it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { -it } + androidx.compose.animation.fadeOut(),
        ) {
            current?.let { Box(Modifier.clickable { dismissed = true }) { AchievementToast(it) } }
        }
    }
}

@Composable
private fun AchievementToast(a: Achievement) {
    val l = look(a.id)
    val col = tierColor(a)
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Color(0xFF1B1D22))
            .border(1.dp, col.copy(alpha = 0.6f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(col.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(l.icon, null, tint = col, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t("Conquista desbloqueada"), style = MaterialTheme.typography.labelSmall, color = Color(0xFFB9BDC6))
            Text(l.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
            Text(
                if (a.thresholds.size > 1) t("Nível {0}/{1}", a.level, a.thresholds.size) + " · " + l.goal(a.thresholds[a.level - 1]) else l.goal(a.thresholds.first()),
                style = MaterialTheme.typography.bodySmall, color = col, maxLines = 1,
            )
        }
        Icon(Icons.Outlined.EmojiEvents, null, tint = col, modifier = Modifier.size(22.dp))
    }
}
