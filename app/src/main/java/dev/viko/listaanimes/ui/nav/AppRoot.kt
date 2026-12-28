package dev.viko.listaanimes.ui.nav

import dev.viko.listaanimes.ui.components.panel
import androidx.compose.animation.core.animateFloat
import dev.viko.listaanimes.i18n.t
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import dev.viko.listaanimes.ui.components.isLandscape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.auth.SessionState
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.ui.components.LocalListStatus
import dev.viko.listaanimes.ui.components.LocalNavAnimScope
import dev.viko.listaanimes.ui.components.LocalQuickStatus
import dev.viko.listaanimes.ui.components.LocalSharedScope
import dev.viko.listaanimes.ui.components.LocalViewerId
import dev.viko.listaanimes.ui.components.QuickStatusSheet
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.screens.ActivityScreen
import dev.viko.listaanimes.ui.screens.BrowseScreen
import dev.viko.listaanimes.ui.screens.DetailScreen
import dev.viko.listaanimes.ui.screens.DiscoverScreen
import dev.viko.listaanimes.ui.screens.FollowsScreen
import dev.viko.listaanimes.ui.screens.ForumScreen
import dev.viko.listaanimes.ui.screens.GenreTagScreen
import dev.viko.listaanimes.ui.screens.HistoryScreen
import dev.viko.listaanimes.ui.screens.HomeScreen
import dev.viko.listaanimes.ui.screens.ListScreen
import dev.viko.listaanimes.ui.screens.LoginScreen
import dev.viko.listaanimes.ui.screens.MyReviewsScreen
import dev.viko.listaanimes.ui.screens.NotificationsScreen
import dev.viko.listaanimes.ui.screens.ProfileScreen
import dev.viko.listaanimes.ui.screens.ReviewEditorScreen
import dev.viko.listaanimes.ui.screens.ReviewReaderScreen
import dev.viko.listaanimes.ui.screens.ScheduleScreen
import dev.viko.listaanimes.ui.screens.SearchScreen
import dev.viko.listaanimes.ui.screens.SeasonScreen
import dev.viko.listaanimes.ui.screens.SettingsScreen
import dev.viko.listaanimes.ui.screens.SocialScreen
import dev.viko.listaanimes.ui.screens.ThreadScreen
import dev.viko.listaanimes.ui.screens.UserSearchScreen
import dev.viko.listaanimes.ui.screens.YouScreen
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("sem container") }

/** Navegação usada pelas telas. */
class Nav(private val c: NavHostController) {
    fun back() { c.popBackStack() }
    fun detail(id: Int, coverKey: String? = null) = c.navigate("detail/$id?k=${Uri.encode(coverKey.orEmpty())}")
    /** [group]: só as obras de uma barra das Estatísticas. */
    fun list(kind: MediaKind, group: dev.viko.listaanimes.domain.StatsGroup? = null) =
        c.navigate("list/${kind.name}?group=${Uri.encode(group?.encode().orEmpty())}")
    /** Lista de outra pessoa, só para ver, com as notas no formato dela. */
    fun userList(userId: Int, name: String, kind: MediaKind, system: dev.viko.listaanimes.domain.score.ScoreSystem?, group: dev.viko.listaanimes.domain.StatsGroup? = null) =
        c.navigate("userlist/$userId/${kind.name}?name=${Uri.encode(name)}&system=${system?.name.orEmpty()}&group=${Uri.encode(group?.encode().orEmpty())}")
    fun search(kind: MediaKind) = c.navigate("search/${kind.name}")
    fun browse(preset: String, kind: MediaKind, country: String? = null, formats: List<String> = emptyList()) =
        c.navigate("browse/$preset/${kind.name}?country=${country.orEmpty()}&formats=${formats.joinToString(",")}")
    fun season(next: Boolean = false) = c.navigate("season?next=${if (next) 1 else 0}")
    fun genres(kind: MediaKind, genre: String? = null, tag: String? = null) =
        c.navigate("genres/${kind.name}?genre=${Uri.encode(genre.orEmpty())}&tag=${Uri.encode(tag.orEmpty())}")
    fun character(id: Int) = c.navigate("character/$id")
    fun staff(id: Int) = c.navigate("staff/$id")
    fun cast(mediaId: Int, title: String) = c.navigate("cast/$mediaId?t=${Uri.encode(title)}")
    fun crew(mediaId: Int, title: String) = c.navigate("crew/$mediaId?t=${Uri.encode(title)}")
    fun favCharacters(userId: Int) = c.navigate("favChars/$userId")
    fun favMedia(userId: Int, anime: Boolean) = c.navigate("favMedia/$userId/$anime")
    fun studio(id: Int) = c.navigate("studio/$id")
    fun compare(userId: Int, name: String) = c.navigate("compare/$userId?name=${Uri.encode(name)}")
    fun image(cover: String, banner: String?, startOnBanner: Boolean, name: String) =
        c.navigate("image?c=${Uri.encode(cover)}&b=${Uri.encode(banner.orEmpty())}&sb=${if (startOnBanner) 1 else 0}&n=${Uri.encode(name)}")
    fun reviewEditor(mediaId: Int) = c.navigate("review/$mediaId")
    fun reviewRead(id: Int) = c.navigate("reviewRead/$id")
    fun myReviews() = c.navigate("myReviews")
    fun history() = c.navigate("history")
    fun notifications() = c.navigate("notifications")
    fun settings(section: String? = null) = c.navigate(if (section == null) "settings" else "settings/$section")
    fun profile(id: Int) = c.navigate("profile?id=$id")
    fun achievements() = c.navigate("achievements")
    fun profileByName(name: String) = c.navigate("profile?name=${Uri.encode(name)}")
    fun activity(id: Int) = c.navigate("activity/$id")
    /** [title]: endereço de uma obra, já escolhida para enviar. */
    fun chat(user: dev.viko.listaanimes.data.repo.UserRef, title: String = "") = c.navigate("chat/${user.id}?name=${Uri.encode(user.name)}&title=${Uri.encode(title)}")
    fun follows(userId: Int, followers: Boolean) = c.navigate("follows/$userId/$followers")
    /** [chat]: tocar na pessoa abre a conversa, e não o perfil. */
    fun userSearch(chat: Boolean = false) = c.navigate("users?chat=$chat")
    fun stats(userId: Int) = c.navigate("stats/$userId")
    fun curated(id: String) = c.navigate("curated/$id")
    fun recap(year: Int = dev.viko.listaanimes.domain.recap.RecapPeriod.defaultYear(java.time.LocalDate.now())) = c.navigate("recap/$year")
    fun forum(mediaId: Int? = null, title: String? = null) =
        c.navigate("forum?media=${mediaId ?: -1}&title=${Uri.encode(title.orEmpty())}")
    fun thread(id: Int) = c.navigate("thread/$id")
    fun composeStatus() = c.navigate("compose?thread=false")
    fun composeThread(mediaId: Int? = null, title: String? = null) =
        c.navigate("compose?thread=true&media=${mediaId ?: -1}&title=${Uri.encode(title.orEmpty())}")
    fun customize() = c.navigate("customize")
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("home", dev.viko.listaanimes.i18n.tc("tab", "Início"), Icons.Outlined.Home, Icons.Filled.Home),
    Tab("schedule", t("Agenda"), Icons.Outlined.CalendarToday, Icons.Filled.CalendarToday),
    Tab("discover", t("Descobrir"), Icons.Outlined.Explore, Icons.Filled.Explore),
    Tab("social", t("Social"), Icons.Outlined.Forum, Icons.Filled.Forum),
    Tab("you", t("Você"), Icons.Outlined.Person, Icons.Filled.Person),
)
private val tabRoutes = tabs.map { it.route }.toSet()

private fun isTab(e: NavBackStackEntry) = e.destination.route in tabRoutes

private const val TAB_MS = 240

// Transições: entre abas, só fade; para dentro, desliza; voltar, o contrário. Duração fixa (tween):
// as molas antigas só paravam a 1 px do fim e a volta parecia não acabar.
private const val NAV_MS = 280
private val navEase = androidx.compose.animation.core.FastOutSlowInEasing
private val slide = tween<IntOffset>(NAV_MS, easing = navEase)

/**
 * Abrir ou voltar de uma obra: a capa voa entre as telas. Se a tela também deslizasse, a capa
 * pousaria onde a tela ainda não chegou (ficava deslocada e depois pulava), então aqui é só fade e um zoom leve.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.coverFlight() =
    initialState.destination.route?.startsWith("detail/") == true || targetState.destination.route?.startsWith("detail/") == true

private val calm get() = dev.viko.listaanimes.ui.theme.A11y.reduceMotion

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition = when {
    // Menos movimento (Acessibilidade): só um fade curto, sem deslizar nem dar zoom.
    calm -> fadeIn(tween(150))
    // Entre abas a animação é feita no próprio conteúdo (veja screen()), sem camadas extras:
    // aqui só mantém a transição viva pelo tempo da animação.
    isTab(initialState) && isTab(targetState) -> slideInVertically(tween(TAB_MS)) { 0 }
    coverFlight() -> fadeIn(tween(220, delayMillis = 40)) + androidx.compose.animation.scaleIn(tween(NAV_MS, easing = navEase), initialScale = 0.97f)
    else -> slideInHorizontally(slide) { it / 3 } + fadeIn(tween(200))
}
private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition = when {
    calm -> fadeOut(tween(120))
    isTab(initialState) && isTab(targetState) -> slideOutVertically(tween(TAB_MS)) { 0 }
    coverFlight() -> fadeOut(tween(200))
    else -> slideOutHorizontally(slide) { -it / 8 } + fadeOut(tween(180))
}
private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition =
    if (calm) fadeIn(tween(150)) else if (coverFlight()) fadeIn(tween(220)) else slideInHorizontally(slide) { -it / 8 } + fadeIn(tween(200))
private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    if (calm) fadeOut(tween(120)) else if (coverFlight()) fadeOut(tween(200)) + androidx.compose.animation.scaleOut(tween(NAV_MS, easing = navEase), targetScale = 0.97f)
    else slideOutHorizontally(slide) { it / 3 } + fadeOut(tween(160))

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppRoot(openLink: dev.viko.listaanimes.domain.AppLink?, onLinkOpened: () -> Unit) {
    val c = LocalContainer.current
    val session by c.auth.state.collectAsStateWithLifecycle()
    if (session == SessionState.LOGGED_OUT) {
        // Sem abas para aquecer: a intro não espera.
        LaunchedEffect(Unit) { dev.viko.listaanimes.ui.components.Warmup.done.value = true }
        val ctx = LocalContext.current
        var first by remember {
            mutableStateOf(dev.viko.listaanimes.domain.Onboarding.shouldShow(dev.viko.listaanimes.ui.screens.OnboardingStore(ctx).done, loggedOut = true, savedAccounts = c.auth.savedAccounts().size))
        }
        if (first) dev.viko.listaanimes.ui.screens.OnboardingScreen { first = false } else LoginScreen()
        return
    }
    // Quem já tem conta aqui não vê os primeiros passos depois, nem ao sair da conta.
    val appCtx = LocalContext.current
    LaunchedEffect(Unit) { dev.viko.listaanimes.ui.screens.OnboardingStore(appCtx).done = true }
    val controller = rememberNavController()
    val nav = remember(controller) { Nav(controller) }
    // ViewModels das abas: os mesmos no aquecimento da abertura e nas abas de verdade (os dados já chegam prontos).
    // Somem ao sair da conta, junto com esta parte da tela.
    val tabVms = remember { object : androidx.lifecycle.ViewModelStoreOwner { override val viewModelStore = androidx.lifecycle.ViewModelStore() } }
    androidx.compose.runtime.DisposableEffect(tabVms) { onDispose { tabVms.viewModelStore.clear() } }
    val back by controller.currentBackStackEntryAsState()
    val route = back?.destination?.route
    val p = AppTheme.palette
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val statusMap by remember(c) { c.lists.observeAll().map { l -> l.associate { it.entry.mediaId to it.entry.status } } }
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val viewerId by c.settings.viewerId.collectAsStateWithLifecycle(initialValue = null)
    var quick by remember { mutableStateOf<Media?>(null) }
    // Obra recém-marcada como completa, esperando (ou não) uma nota.
    var rateAfter by remember { mutableStateOf<Media?>(null) }
    // +1 no último episódio/capítulo: completa sozinho e pergunta a nota (se a opção estiver ligada).
    LaunchedEffect(Unit) {
        c.lists.completedUnscored.collect { id ->
            if (c.settings.settings.first().askScoreOnComplete) c.db.media().get(id)?.let { rateAfter = it }
        }
    }
    // Nota pelo toque longo (obra já na lista).
    var scoreFor by remember { mutableStateOf<Media?>(null) }
    val settingsNow = dev.viko.listaanimes.ui.components.LocalSettings.current

    // Links do AniList (em reviews, atividades e fórum) abrem dentro do app.
    val defaultUri = LocalUriHandler.current
    val uriHandler = remember(nav, defaultUri) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val m = Regex("""^https?://(?:www\.)?anilist\.co/(anime|manga|user|activity|forum/thread|character)/([^/?#]+)""").find(uri)
                if (m != null) {
                    val (kind, value) = m.destructured
                    val id = value.toIntOrNull()
                    when {
                        (kind == "anime" || kind == "manga") && id != null -> return nav.detail(id)
                        kind == "user" -> return nav.profileByName(Uri.decode(value))
                        kind == "activity" && id != null -> return nav.activity(id)
                        kind == "forum/thread" && id != null -> return nav.thread(id)
                        kind == "character" && id != null -> return nav.character(id)
                    }
                }
                runCatching { defaultUri.openUri(uri) }
            }
        }
    }

    LaunchedEffect(openLink) {
        when (openLink) {
            null -> return@LaunchedEffect
            is dev.viko.listaanimes.domain.AppLink.Media -> nav.detail(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.Character -> nav.character(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.Staff -> nav.staff(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.Studio -> nav.studio(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.Activity -> nav.activity(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.Thread -> nav.thread(openLink.id)
            is dev.viko.listaanimes.domain.AppLink.User -> nav.profileByName(openLink.name)
            dev.viko.listaanimes.domain.AppLink.Search -> nav.search(MediaKind.ANIME)
            dev.viko.listaanimes.domain.AppLink.MyList -> nav.list(MediaKind.ANIME)
            dev.viko.listaanimes.domain.AppLink.Schedule -> controller.navigate("schedule") {
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        onLinkOpened()
    }

    CompositionLocalProvider(
        LocalListStatus provides statusMap,
        LocalViewerId provides viewerId,
        LocalQuickStatus provides { m: Media -> quick = m },
        dev.viko.listaanimes.ui.components.LocalScoreSaver provides { id: Int, raw: Int, sp: Int? ->
            scope.launch { c.db.entries().get(id)?.let { c.lists.save(it.copy(scoreRaw = raw), sp) } }
        },
        LocalUriHandler provides uriHandler,
    ) {
        // A barra de baixo fica por cima do conteúdo: animar a barra não força remedir a tela.
        // As abas reservam o espaço dela com um padding fixo (veja screen()).
        // Na horizontal, os botões do Android e o recorte da câmera ficam na lateral: nada da tela vai para baixo deles.
        Box(
            Modifier.fillMaxSize().drawBehind { with(p) { drawBackdrop() } }.windowInsetsPadding(
                WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
            ),
        ) {
            val landscape = isLandscape()
            val showTabs = route == null || route in tabRoutes
            fun goTab(r: String) = controller.navigate(r) {
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            Row(Modifier.fillMaxSize()) {
                // Na horizontal, as abas ficam numa barra lateral: a de baixo comeria um quarto da altura.
                if (landscape && showTabs) {
                    androidx.compose.material3.NavigationRail(
                        containerColor = p.background,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars).only(WindowInsetsSides.Vertical)),
                    ) {
                        Spacer(Modifier.weight(1f))
                        tabs.forEachIndexed { i, t ->
                                val p = AppTheme.paletteAt(i)
                            val selected = route == t.route
                            androidx.compose.material3.NavigationRailItem(
                                selected = selected, onClick = { goTab(t.route) },
                                icon = { TabIcon(t, selected) }, label = { Text(t.label) },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = p.accent, selectedTextColor = p.accent,
                                    unselectedIconColor = p.textTertiary, unselectedTextColor = p.textTertiary,
                                    indicatorColor = if (p.edge != null || p.flat) androidx.compose.ui.graphics.Color.Transparent else p.accent.copy(alpha = 0.16f),
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    androidx.compose.material3.VerticalDivider(color = p.divider, thickness = 0.5.dp)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val warmed by dev.viko.listaanimes.ui.components.Warmup.done.collectAsStateWithLifecycle()
                    if (dev.viko.listaanimes.ui.components.Warmup.active && !warmed) WarmupHost(nav, tabVms)
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedScope provides this, LocalTabVms provides tabVms) {
                            NavHost(
                                controller, startDestination = "home",
                                enterTransition = { enter() }, exitTransition = { exit() },
                                popEnterTransition = { popEnter() }, popExitTransition = { popExit() },
                            ) { graph(nav) }
                        }
                    }
                }
            }
                AnimatedVisibility(
                    visible = showTabs && !landscape,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                    enter = slideInVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) { it } + fadeIn(),
                    exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(120)),
                ) {
                    Column {
                        ThinDivider()
                        NavigationBar(containerColor = p.background.copy(alpha = p.barAlpha), tonalElevation = 0.dp) {
                            tabs.forEachIndexed { i, t ->
                                val p = AppTheme.paletteAt(i)
                                val selected = route == t.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { goTab(t.route) },
                                    icon = { TabIcon(t, selected) },
                                    label = { Text(t.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = p.accent, selectedTextColor = p.accent,
                                        unselectedIconColor = p.textTertiary, unselectedTextColor = p.textTertiary,
                                        indicatorColor = if (p.edge != null) androidx.compose.ui.graphics.Color.Transparent else p.accent.copy(alpha = 0.16f),
                                    ),
                                )
                            }
                        }
                    }
                }
            UndoBar(c.lists, tabBarVisible = showTabs && !landscape)
        }

        quick?.let { m ->
            val current = statusMap[m.id]
            val quickRow by remember(m.id) { c.lists.observeEntry(m.id) }.collectAsStateWithLifecycle(initialValue = null)
            QuickStatusSheet(
                media = m, current = current, progress = quickRow?.entry?.progress,
                onDismiss = { quick = null },
                onPick = { st ->
                    quick = null
                    scope.launch {
                        c.lists.add(m, st)
                        val scored = (c.db.entries().get(m.id)?.scoreRaw ?: 0) > 0
                        if (st == dev.viko.listaanimes.domain.ListStatus.COMPLETED && current != st && !scored && settingsNow.askScoreOnComplete) rateAfter = m
                    }
                },
                onRemove = { quick = null; scope.launch { c.lists.remove(m.id) } },
                onOpen = { quick = null; nav.detail(m.id) },
                onScore = { quick = null; scoreFor = m },
                isPrivate = quickRow?.entry?.isPrivate == true,
                onPrivate = { on -> scope.launch { c.lists.setPrivate(m.id, on) } },
            )
        }
        scoreFor?.let { m ->
            val row by remember(m.id) { c.lists.observeEntry(m.id) }.collectAsStateWithLifecycle(initialValue = null)
            val e = row?.entry
            if (e != null) dev.viko.listaanimes.ui.components.ScorePickerSheet(
                initialRaw = e.scoreRaw, initialSpecial = row?.special?.position, system = settingsNow.primaryScore,
                subtitle = m.title(settingsNow.titleLanguage),
                onDismiss = { scoreFor = null },
                onSave = { picked -> scoreFor = null; scope.launch { c.lists.save(e.copy(scoreRaw = picked.raw), picked.special) } },
            )
        }
        val scoreOffer by c.settings.scoreOffer.collectAsStateWithLifecycle(initialValue = null)
        scoreOffer?.let { offer ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { scope.launch { c.settings.keepMyScore() } },
                title = { Text(t("Seu AniList usa {0}", offer.label)) },
                text = { Text(t("Aqui as notas aparecem em {0}. Quer usar o mesmo sistema do AniList? As notas não mudam, só o jeito de mostrar.", settingsNow.primaryScore.label)) },
                confirmButton = { androidx.compose.material3.TextButton(onClick = { scope.launch { c.settings.setPrimaryScore(offer) } }) { Text(t("Usar {0}", offer.label)) } },
                dismissButton = { androidx.compose.material3.TextButton(onClick = { scope.launch { c.settings.keepMyScore() } }) { Text(t("Manter como está")) } },
                containerColor = p.background, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            )
        }
        rateAfter?.let { m ->
            dev.viko.listaanimes.ui.components.ScorePickerSheet(
                initialRaw = 0, initialSpecial = null, system = settingsNow.primaryScore,
                title = t("Que nota você dá?"),
                subtitle = m.title(settingsNow.titleLanguage) + t(" foi para Completo."),
                skipLabel = t("Agora não"),
                onDismiss = { rateAfter = null },
                onSave = { picked ->
                    rateAfter = null
                    scope.launch { c.db.entries().get(m.id)?.let { c.lists.save(it.copy(scoreRaw = picked.raw), picked.special) } }
                },
            )
        }
        dev.viko.listaanimes.ui.components.NewYearWatcher()
    }
}

/** Cada destino recebe o AnimatedVisibilityScope para as capas compartilhadas. */
private val LocalTabVms = androidx.compose.runtime.staticCompositionLocalOf<androidx.lifecycle.ViewModelStoreOwner?> { null }

/**
 * Monta cada aba por alguns quadros, por baixo da intro (que cobre a tela toda), e some.
 * Os ViewModels ficam em [owner], o mesmo que as abas usam depois.
 */
@Composable
private fun WarmupHost(nav: Nav, owner: androidx.lifecycle.ViewModelStoreOwner) {
    var step by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { dev.viko.listaanimes.ui.components.Warmup.done.value = true } }
    LaunchedEffect(Unit) {
        // Deixa a intro desenhar os primeiros quadros antes.
        repeat(2) { androidx.compose.runtime.withFrameNanos { } }
        for (i in 0..3) { step = i; repeat(3) { androidx.compose.runtime.withFrameNanos { } } }
        dev.viko.listaanimes.ui.components.Warmup.done.value = true
    }
    CompositionLocalProvider(androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides owner) {
        Box(Modifier.fillMaxSize().padding(bottom = 81.dp)) {
            androidx.compose.runtime.key(step) {
                when (step) {
                    0 -> ScheduleScreen(nav)
                    1 -> DiscoverScreen(nav)
                    2 -> SocialScreen(nav)
                    3 -> YouScreen(nav)
                }
            }
        }
    }
}

/** Quadro das abas: a nova sobe um pouco e aparece; deixa o espaço da barra de baixo. */
@Composable
private fun TabFrame(scope: androidx.compose.animation.AnimatedContentScope, entry: NavBackStackEntry, content: @Composable (NavBackStackEntry) -> Unit) {
    // A opacidade é aplicada direto no desenho (ModulateAlpha), sem copiar a tela inteira para uma camada; é bem mais leve na GPU.
    val v by scope.transition.animateFloat(
        transitionSpec = { tween(TAB_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing) }, label = "tab",
    ) { if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f }
    // Espaço fixo da barra de baixo (80dp + barra de navegação do sistema).
    Box(
        Modifier.fillMaxSize().padding(bottom = if (isLandscape()) 0.dp else 81.dp).navigationBarsPadding().graphicsLayer {
            alpha = v
            translationY = (1f - v) * 18.dp.toPx()
            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        },
    ) { content(entry) }
}

private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    CompositionLocalProvider(LocalNavAnimScope provides this) {
        val tabVms = LocalTabVms.current
        if (route in tabRoutes && tabVms != null) CompositionLocalProvider(androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides tabVms) {
            TabFrame(this, entry, content)
        } else if (route in tabRoutes) TabFrame(this, entry, content)
        else if (route.startsWith("image")) content(entry) // tela cheia preta: os controles já evitam a barra
        // Telas fora das abas: o fim da tela para acima dos botões do Android, em vez de ficar atrás deles.
        else Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))) { content(entry) }
    }
}

private fun NavGraphBuilder.graph(nav: Nav) {
    screen("home") { HomeScreen(nav) }
    screen("schedule") { ScheduleScreen(nav) }
    screen("discover") { DiscoverScreen(nav) }
    screen("social") { SocialScreen(nav) }
    screen("you") { YouScreen(nav) }
    screen("list/{kind}?group={group}", listOf(navArgument("group") { type = NavType.StringType; defaultValue = "" })) {
        ListScreen(nav, MediaKind.valueOf(it.arguments!!.getString("kind")!!), group = dev.viko.listaanimes.domain.StatsGroup.decode(it.arguments!!.getString("group")))
    }
    screen(
        "userlist/{userId}/{kind}?name={name}&system={system}&group={group}",
        listOf(
            navArgument("userId") { type = NavType.IntType },
            navArgument("name") { type = NavType.StringType; defaultValue = "" },
            navArgument("system") { type = NavType.StringType; defaultValue = "" },
            navArgument("group") { type = NavType.StringType; defaultValue = "" },
        ),
    ) {
        val a = it.arguments!!
        ListScreen(
            nav, MediaKind.valueOf(a.getString("kind")!!),
            dev.viko.listaanimes.ui.screens.OtherList(a.getInt("userId"), a.getString("name").orEmpty(), dev.viko.listaanimes.domain.score.ScoreSystem.parse(a.getString("system"))),
            group = dev.viko.listaanimes.domain.StatsGroup.decode(a.getString("group")),
        )
    }
    screen("detail/{id}?k={k}", listOf(
        navArgument("id") { type = NavType.IntType },
        navArgument("k") { type = NavType.StringType; defaultValue = "" },
    )) { DetailScreen(nav, it.arguments!!.getInt("id"), it.arguments!!.getString("k")?.takeIf { k -> k.isNotBlank() }) }
    screen("search/{kind}") { SearchScreen(nav, MediaKind.valueOf(it.arguments!!.getString("kind")!!)) }
    screen(
        "browse/{preset}/{kind}?country={country}&formats={formats}",
        listOf(
            navArgument("country") { type = NavType.StringType; defaultValue = "" },
            navArgument("formats") { type = NavType.StringType; defaultValue = "" },
        ),
    ) {
        val a = it.arguments!!
        BrowseScreen(
            nav, a.getString("preset")!!, MediaKind.valueOf(a.getString("kind")!!),
            a.getString("country")?.takeIf { s -> s.isNotBlank() },
            a.getString("formats").orEmpty().split(",").filter { s -> s.isNotBlank() },
        )
    }
    screen("season?next={next}", listOf(navArgument("next") { type = NavType.IntType; defaultValue = 0 })) {
        SeasonScreen(nav, it.arguments!!.getInt("next") == 1)
    }
    screen("genres/{kind}?genre={genre}&tag={tag}", listOf(
        navArgument("genre") { type = NavType.StringType; defaultValue = "" },
        navArgument("tag") { type = NavType.StringType; defaultValue = "" },
    )) {
        val a = it.arguments!!
        GenreTagScreen(nav, MediaKind.valueOf(a.getString("kind")!!), a.getString("genre")?.takeIf { g -> g.isNotBlank() }, a.getString("tag")?.takeIf { t -> t.isNotBlank() })
    }
    screen("image?c={c}&b={b}&sb={sb}&n={n}", listOf(
        navArgument("c") { type = NavType.StringType; defaultValue = "" },
        navArgument("b") { type = NavType.StringType; defaultValue = "" },
        navArgument("sb") { type = NavType.IntType; defaultValue = 0 },
        navArgument("n") { type = NavType.StringType; defaultValue = "" },
    )) {
        val a = it.arguments!!
        dev.viko.listaanimes.ui.screens.ImageViewerScreen(
            nav, a.getString("c").orEmpty(), a.getString("b")?.takeIf { b -> b.isNotBlank() }, a.getInt("sb") == 1, a.getString("n").orEmpty(),
        )
    }
    screen("compare/{userId}?name={name}", listOf(
        navArgument("userId") { type = NavType.IntType },
        navArgument("name") { type = NavType.StringType; defaultValue = "" },
    )) { dev.viko.listaanimes.ui.screens.CompareScreen(nav, it.arguments!!.getInt("userId"), it.arguments!!.getString("name").orEmpty()) }
    screen("studio/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.StudioScreen(nav, it.arguments!!.getInt("id"))
    }
    screen("favMedia/{userId}/{anime}", listOf(navArgument("userId") { type = NavType.IntType }, navArgument("anime") { type = NavType.BoolType })) {
        dev.viko.listaanimes.ui.screens.FavMediaScreen(nav, it.arguments!!.getInt("userId"), it.arguments!!.getBoolean("anime"))
    }
    screen("favChars/{userId}", listOf(navArgument("userId") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.FavCharactersScreen(nav, it.arguments!!.getInt("userId"))
    }
    screen("staff/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.StaffScreen(nav, it.arguments!!.getInt("id"))
    }
    screen("crew/{id}?t={t}", listOf(navArgument("id") { type = NavType.IntType }, navArgument("t") { type = NavType.StringType; defaultValue = "" })) {
        dev.viko.listaanimes.ui.screens.CrewScreen(nav, it.arguments!!.getInt("id"), it.arguments!!.getString("t").orEmpty())
    }
    screen("cast/{id}?t={t}", listOf(navArgument("id") { type = NavType.IntType }, navArgument("t") { type = NavType.StringType; defaultValue = "" })) {
        dev.viko.listaanimes.ui.screens.CastScreen(nav, it.arguments!!.getInt("id"), it.arguments!!.getString("t").orEmpty())
    }
    screen("character/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.CharacterScreen(nav, it.arguments!!.getInt("id"))
    }
    screen("review/{mediaId}", listOf(navArgument("mediaId") { type = NavType.IntType })) { ReviewEditorScreen(nav, it.arguments!!.getInt("mediaId")) }
    screen("reviewRead/{id}", listOf(navArgument("id") { type = NavType.IntType })) { ReviewReaderScreen(nav, it.arguments!!.getInt("id")) }
    screen("myReviews") { MyReviewsScreen(nav) }
    screen("history") { HistoryScreen(nav) }
    screen("notifications") { NotificationsScreen(nav) }
    screen("settings") { ChosenSettings { SettingsScreen(nav) } }
    screen("settings/{section}") { ChosenSettings { SettingsScreen(nav, it.arguments?.getString("section")) } }
    screen("achievements") { dev.viko.listaanimes.ui.screens.AchievementsScreen(nav) }
    screen("profile?id={id}&name={name}", listOf(
        navArgument("id") { type = NavType.IntType; defaultValue = -1 },
        navArgument("name") { type = NavType.StringType; defaultValue = "" },
    )) {
        val id = it.arguments!!.getInt("id").takeIf { v -> v > 0 }
        val name = it.arguments!!.getString("name")?.takeIf { v -> v.isNotBlank() }
        ProfileScreen(nav, id, name)
    }
    screen("chat/{id}?name={name}&title={title}", listOf(navArgument("title") { type = NavType.StringType; defaultValue = "" }, navArgument("id") { type = NavType.IntType }, navArgument("name") { type = NavType.StringType; defaultValue = "" })) {
        dev.viko.listaanimes.ui.screens.ChatScreen(nav, it.arguments!!.getInt("id"), it.arguments!!.getString("name").orEmpty(), it.arguments!!.getString("title").orEmpty().ifBlank { null })
    }
    screen("activity/{id}", listOf(navArgument("id") { type = NavType.IntType })) { ActivityScreen(nav, it.arguments!!.getInt("id")) }
    screen("follows/{userId}/{followers}", listOf(
        navArgument("userId") { type = NavType.IntType },
        navArgument("followers") { type = NavType.BoolType },
    )) { FollowsScreen(nav, it.arguments!!.getInt("userId"), it.arguments!!.getBoolean("followers")) }
    screen("users?chat={chat}", listOf(navArgument("chat") { type = NavType.BoolType; defaultValue = false })) { UserSearchScreen(nav, it.arguments!!.getBoolean("chat")) }
    screen("stats/{userId}", listOf(navArgument("userId") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.StatsScreen(nav, it.arguments!!.getInt("userId"))
    }
    screen("recap/{year}", listOf(navArgument("year") { type = NavType.IntType })) {
        dev.viko.listaanimes.ui.screens.RecapScreen(nav, it.arguments!!.getInt("year"))
    }
    screen("curated/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
        dev.viko.listaanimes.ui.screens.CuratedListScreen(nav, it.arguments!!.getString("id")!!)
    }
    screen("customize") { dev.viko.listaanimes.ui.screens.CustomizeProfileScreen(nav) }
    screen("forum?media={media}&title={title}", listOf(
        navArgument("media") { type = NavType.IntType; defaultValue = -1 },
        navArgument("title") { type = NavType.StringType; defaultValue = "" },
    )) {
        ForumScreen(nav, it.arguments!!.getInt("media").takeIf { v -> v > 0 }, it.arguments!!.getString("title")?.takeIf { v -> v.isNotBlank() })
    }
    screen("compose?thread={thread}&media={media}&title={title}", listOf(
        navArgument("thread") { type = NavType.BoolType; defaultValue = false },
        navArgument("media") { type = NavType.IntType; defaultValue = -1 },
        navArgument("title") { type = NavType.StringType; defaultValue = "" },
    )) {
        val a = it.arguments!!
        dev.viko.listaanimes.ui.screens.ComposeScreen(nav, a.getBoolean("thread"), a.getInt("media").takeIf { v -> v > 0 }, a.getString("title")?.takeIf { v -> v.isNotBlank() })
    }
    screen("thread/{id}", listOf(navArgument("id") { type = NavType.IntType })) { ThreadScreen(nav, it.arguments!!.getInt("id")) }
}

/** Abre o login do AniList numa aba do navegador dentro do app; o retorno volta pelo link listaanimes://auth. */
fun startLogin(context: android.content.Context, c: AppContainer) = openInApp(context, c.auth.authorizeUrl())

/** Página do AniList para criar conta. */
const val ANILIST_SIGNUP = "https://anilist.co/signup"

/** Abre [uri] numa Custom Tab (sem sair do app). Sem navegador compatível, abre no navegador normal. */
fun openInApp(context: android.content.Context, uri: android.net.Uri, toolbarColor: Int? = null) {
    val tab = androidx.browser.customtabs.CustomTabsIntent.Builder().setShowTitle(true).apply {
        toolbarColor?.let { setDefaultColorSchemeParams(androidx.browser.customtabs.CustomTabColorSchemeParams.Builder().setToolbarColor(it).build()) }
    }.build()
    tab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { tab.launchUrl(context, uri) } catch (_: android.content.ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Barra "Ep. 8 marcado · Desfazer" que some sozinha depois de alguns segundos. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.UndoBar(lists: dev.viko.listaanimes.data.repo.ListRepository, tabBarVisible: Boolean) {
    val offer by lists.undo.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val p = AppTheme.palette
    val o = offer
    LaunchedEffect(o?.id) { o?.let { kotlinx.coroutines.delay(5000); lists.dismissUndo(it.id) } }
    AnimatedVisibility(
        visible = o != null,
        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
            .navigationBarsPadding().padding(bottom = if (tabBarVisible) 88.dp else 16.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically { it / 2 } + fadeIn(), exit = fadeOut(tween(150)),
    ) {
        var last by remember { mutableStateOf(o) }
        if (o != null) last = o
        val shown = last ?: return@AnimatedVisibility
        Row(
            Modifier.fillMaxWidth().panel(8.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(shown.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 14.dp))
            TextButton(onClick = { scope.launch { lists.undo(shown.id) } }) { Text(t("Desfazer"), color = p.accent) }
        }
    }
}

/** As configurações mostram o que foi escolhido, mesmo no modo minimalista. */
@Composable
private fun ChosenSettings(content: @Composable () -> Unit) =
    CompositionLocalProvider(dev.viko.listaanimes.ui.components.LocalSettings provides dev.viko.listaanimes.ui.components.LocalChosenSettings.current, content = content)

/** Ícone da aba, que pula ao ser escolhido. */
@Composable
private fun TabIcon(t: Tab, selected: Boolean) {
    val p = AppTheme.palette
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) { scale.snapTo(0.7f); scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 600f)) }
    }
    androidx.compose.animation.Crossfade(selected, label = "tab", modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }.drawBehind {
        if (selected && p.glow > 0f) drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.accent.copy(alpha = p.glow * 0.6f), androidx.compose.ui.graphics.Color.Transparent), radius = 26.dp.toPx()), 26.dp.toPx())
    }) { s ->
        Icon(if (s) t.selectedIcon else t.icon, null, tint = if (s) p.accent else p.textTertiary)
    }
}
