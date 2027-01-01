package dev.viko.listaanimes.data.settings

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import dev.viko.listaanimes.i18n.t
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.domain.score.ScoreSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
/** [OLED_PLUS]: preto com a cor de destaque tingindo cartões, divisórias e textos (só apoiadores). */
enum class ThemeMode(val label: String) { SYSTEM(t("Sistema")), LIGHT(t("Claro")), DARK(t("Escuro")), OLED(t("Preto (OLED)")), OLED_PLUS(t("OLED+")) }

/** Cor de destaque: (claro, escuro). */
@Serializable
enum class Accent(val label: String, val light: Long, val dark: Long) {
    TERRACOTA(t("Terracota"), 0xFFC9430A, 0xFFD98A66),
    AZUL(t("Azul"), 0xFF006DD9, 0xFF6FAEE8),
    VERDE(t("Verde"), 0xFF00872F, 0xFF7CC08E),
    ROSA(t("Rosa"), 0xFFD6156F, 0xFFE58AAE),
    ROXO(t("Roxo"), 0xFF6A2BF0, 0xFFAD96E6),
    AMBAR(t("Âmbar"), 0xFFB07400, 0xFFE2B252),
    VERMELHO(t("Vermelho"), 0xFFDB1424, 0xFFE88080),
    /** Branco no escuro/OLED; no tema claro vira grafite (branco sumiria no fundo claro). */
    BRANCO(t("Branco"), 0xFF4A4A4A, 0xFFF2F2F2),
    /** Cinza lavanda do tema Bleach (#DAD8E5); no claro, um lavanda escuro para ter contraste. */
    BLEACH(t("Lavanda"), 0xFF5E5A78, 0xFFDAD8E5),
    /** Azul do Vytra UI; com ele, o app usa a paleta inteira do Vytra (ver vytraPalette). */
    VYTRA("Vytra", 0xFF1671C4, 0xFF8BBCEA);

    /** Só as cores com ícone próprio de contorno; as outras usam o ícone do [iconBase]. */
    val iconBase: Accent get() = when (this) { BLEACH -> BRANCO; VYTRA -> AZUL; else -> this }

    /** Cor do ícone da Orihime: o Vytra não tem um próprio. */
    val orihimeIcon: Accent get() = if (this == VYTRA) AZUL else this

    companion object {
        /** Ordem dos seletores: a volta do círculo de cores a partir do vermelho, com os neutros no fim. A ordem do enum não muda. */
        val byTone: List<Accent> by lazy { listOf(VERMELHO, TERRACOTA, AMBAR, VERDE, AZUL, VYTRA, ROXO, ROSA, BLEACH, BRANCO) }
    }
}

/** Transparência dos cartões no tema Vytra. */
@Serializable
enum class Glass(val label: String) { OFF(t("Nenhuma")), LIGHT(t("Leve")), STRONG(t("Forte")) }

/** Fonte dos textos. Os números continuam na de largura fixa, para as colunas não dançarem. */
@Serializable
enum class AppFont(val label: String) { APP(t("Padrão")), PHONE(t("Do celular")), SERIF(t("Serifada")) }

@Serializable
data class Settings(
    val titleLanguage: TitleLanguage = TitleLanguage.ROMAJI,
    /** Se o idioma ainda segue o da conta (até eu mudar nas Configurações). */
    val titleLanguageFromAccount: Boolean = true,
    val primaryScore: ScoreSystem = ScoreSystem.LETTERS,
    val secondaryScore: ScoreSystem? = ScoreSystem.POINT_100,
    val myServices: Set<String> = emptySet(),
    /** Conectores que a pessoa cadastrou ("Abrir em <nome>" na obra). O app não traz nenhum. */
    val connectors: List<dev.viko.listaanimes.domain.Connector> = emptyList(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.TERRACOTA,
    val materialYou: Boolean = false,
    val oled: Boolean = false,
    val gridLayout: Boolean = false,
    /** Mostrar a nota na grade e permitir dar nota tocando nela. */
    val gridScore: Boolean = false,
    /** Ao marcar Completo pelo status rápido, abrir o seletor de nota. */
    val askScoreOnComplete: Boolean = true,
    /** Cor do ícone do app; null = segue a cor de destaque. */
    val iconAccent: Accent? = null,
    /** Ícone com fundo escuro. */
    val iconDark: Boolean = false,
    /** Ícone CCL (só vale para early adopters). */
    val iconCcl: Boolean = false,
    /** Ícone da Mimi: null = nunca escolheu (vira Mimi se não tinha fixado uma cor; ver IconRules.useMimi). */
    val iconMimi: Boolean? = null,
    /** Mimi colorida nos ícones de cor (só apoiadores). */
    val iconColored: Boolean = false,
    /** Apoiadores: abertura completa (true) ou só o contorno da Mimi piscando. */
    val introFull: Boolean = true,
    /** #1 apoiador (e dev): abertura da Poke no lugar da abertura completa. */
    /** Desligada por padrão: liberada para todos, liga pelo tema da Poke ou pelo switch. */
    val introPoke: Boolean = false,
    /** #1 apoiador (e dev): a Poke colorida piscando no carregamento, no lugar da silhueta. */
    val loaderPoke: Boolean = false,
    /** #1 apoiador: ícone da Poke no lançador (tem prioridade sobre os outros). */
    val iconPoke: Boolean = false,
    /** Abertura Shikai (Bleach): pública e opcional, nunca ligada sozinha. */
    val introShikai: Boolean = false,
    /** Som das aberturas que têm som (Shikai). */
    val introSound: Boolean = true,
    /** Carregamento com a mão da Pernida (Bleach), no lugar da silhueta. */
    val loaderPernida: Boolean = false,
    /** Ícone da Orihime: segue a cor de destaque e o ícone escuro. */
    val iconOrihime: Boolean = false,
    /** Fundo do ícone da Orihime: segue a cor do app (true) ou fica no lavanda do Bleach. A camisa nunca muda. */
    val orihimeFollow: Boolean = false,
    /** Lista: linhas e números de progresso na cor de cada capa (false = todos na cor de destaque). */
    val coverColors: Boolean = true,
    /** Página da obra tingida com a cor da capa; desligado, fica sempre na cor de destaque do app. */
    val detailTint: Boolean = true,
    /** OLED+: a cor de destaque vaza também no fundo (quase preto, tingido), como no Material You. */
    val plusBleed: Boolean = false,
    /** Tema Vytra: quanto do fundo aparece através dos cartões. */
    val vytraGlass: Glass = Glass.LIGHT,
    /** Estilo Vytra (blocos retos, borda e luz) em qualquer tema e cor. */
    val vytraStyle: Boolean = false,
    /** Só o essencial: sem banners, cartões, luz, mascotes e cores de capa. Não apaga as outras escolhas. */
    val minimal: Boolean = false,
    /** Estilo colorido: cada parte da tela numa cor. Não combina com o minimalista; ligar um desliga o outro. */
    val colorful: Boolean = false,
    /** Borra anotações e reviews que podem ter spoiler (de quem passou do seu ponto na obra); tocar revela. */
    val spoilerGuard: Boolean = true,
    // Acessibilidade.
    /** Menos movimento no app, mesmo com as animações do sistema ligadas: troca de tela só com fade, sem cascatas e loaders parados. */
    val reduceMotion: Boolean = false,
    /** Escala extra do texto do app, por cima da do sistema (1.0, 1.15 ou 1.3). */
    val textScale: Float = 1f,
    /** Textos secundários e divisórias mais fortes. */
    val highContrast: Boolean = false,
    /** Cores de status seguras para daltonismo (paleta Okabe–Ito). */
    val colorblind: Boolean = false,
    /** Textos em negrito no app todo. */
    val boldText: Boolean = false,
    /** Fonte dos textos do app. */
    val font: AppFont = AppFont.APP,
    /** Lista: barra de progresso embaixo de cada obra. */
    val progressBar: Boolean = true,
    /** A Mimi aparecendo de surpresa pela interface (easter egg). */
    val mimiEggs: Boolean = true,
    /** Easter eggs já achados neste aparelho ([dev.viko.listaanimes.domain.Egg]). */
    val eggsFound: Set<String> = emptySet(),
    /** A Poke aparece pelo app no lugar da Mimi (tema da Poke). */
    val mascotPoke: Boolean = false,
    /** Ferramentas de teste liberadas (7 toques na versão, tela Sobre). Não vai no backup. */
    val devTools: Boolean = false,
    /** Mostrar obras 18+ nas buscas e no Descobrir. */
    val showAdult: Boolean = false,
    /** Aba Hentai (#152), por conta: com o 18+ ligado, as obras adultas saem do resto do app e ficam só nela. */
    val hentaiTab: Boolean = false,
    /** Obras 18+ nas listas de outras pessoas abertas no app (só com o 18+ ligado). */
    val othersAdult: Boolean = false,
    /** Minhas entradas 18+ ficam privadas no AniList (por conta). */
    val adultPrivate: Boolean = false,
    /** Desfocar capas de obras 18+ (vem ligado). */
    val blurAdult: Boolean = true,
    /** Gêneros e tags que nunca aparecem em buscas e no Descobrir. */
    val blockedGenres: Set<String> = emptySet(),
    val blockedTags: Set<String> = emptySet(),
    /** Fórum separado por categoria. */
    val forumByCategory: Boolean = false,
    val notifySocial: Boolean = false,
    val notifyEpisodes: Boolean = false,
    val notifyRelated: Boolean = false,
    val notifyDataChange: Boolean = false,
    /** Alguém que eu sigo terminou uma obra que está na minha lista. */
    val notifyFriendsDone: Boolean = false,
    val scheduleShowAll: Boolean = false,
    val homeCollapsed: Set<String> = emptySet(),
    /** Ordem das categorias (status), no Início e na lista completa. Sempre com as seis. */
    val statusOrder: List<ListStatus> = DEFAULT_STATUS_ORDER,
    /** Categorias que não viram aba no Início (na lista completa aparecem todas). */
    val homeHidden: Set<ListStatus> = DEFAULT_HOME_HIDDEN,
) {
    /** O que a interface mostra: no modo minimalista, os enfeites ficam desligados sem perder o que foi escolhido. */
    fun shown(): Settings = if (!minimal) this else copy(colorful = false, vytraStyle = false, mimiEggs = false, detailTint = false, coverColors = false)

    /** Abas do Início: a ordem escolhida sem as escondidas (pelo menos uma). */
    val homeTabs: List<ListStatus> get() = statusOrder.filter { it !in homeHidden }.ifEmpty { statusOrder.take(1) }
}

val DEFAULT_STATUS_ORDER = listOf(ListStatus.CURRENT, ListStatus.PLANNING, ListStatus.REPEATING, ListStatus.PAUSED, ListStatus.COMPLETED, ListStatus.DROPPED)
val DEFAULT_HOME_HIDDEN = setOf(ListStatus.COMPLETED, ListStatus.DROPPED)

/** Lê a ordem salva; status que faltarem (ou inválidos) entram no fim, na ordem padrão. */
fun normalizeStatusOrder(order: List<ListStatus>): List<ListStatus> =
    (order.distinct() + DEFAULT_STATUS_ORDER).distinct()

private fun parseStatusOrder(raw: String?): List<ListStatus> =
    normalizeStatusOrder(raw?.split(',')?.mapNotNull { ListStatus.parse(it) }.orEmpty())

private val connectorJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
private val connectorList = kotlinx.serialization.builtins.ListSerializer(dev.viko.listaanimes.domain.Connector.serializer())

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val filterHistory = stringPreferencesKey("filter_history")
        val curation = stringPreferencesKey("curation")
        val updateJson = stringPreferencesKey("update_cache_json")
        val updateCheckedAt = longPreferencesKey("update_checked_at")
        val updateDialogDay = longPreferencesKey("update_dialog_shown_day")
        val titleLang = stringPreferencesKey("title_language")
        val titleFromAccount = booleanPreferencesKey("title_from_account")
        val primary = stringPreferencesKey("primary_score")
        val secondary = stringPreferencesKey("secondary_score")
        val services = stringSetPreferencesKey("my_services")
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val materialYou = booleanPreferencesKey("material_you")
        val oled = booleanPreferencesKey("oled")
        val grid = booleanPreferencesKey("grid_layout")
        val gridScore = booleanPreferencesKey("grid_score")
        val askScore = booleanPreferencesKey("ask_score_complete")
        val iconAccent = stringPreferencesKey("icon_accent")
        val iconDark = booleanPreferencesKey("icon_dark")
        val iconCcl = booleanPreferencesKey("icon_ccl")
        val iconMimi = booleanPreferencesKey("icon_mimi")
        val iconColored = booleanPreferencesKey("icon_colored")
        val introFull = booleanPreferencesKey("intro_full")
        val introPoke = booleanPreferencesKey("intro_poke")
        val loaderPoke = booleanPreferencesKey("loader_poke")
        val iconPoke = booleanPreferencesKey("icon_poke")
        val introShikai = booleanPreferencesKey("intro_shikai")
        val introSound = booleanPreferencesKey("intro_sound")
        val loaderPernida = booleanPreferencesKey("loader_pernida")
        val iconOrihime = booleanPreferencesKey("icon_orihime")
        val orihimeFollow = booleanPreferencesKey("orihime_follow")
        val connectors = stringPreferencesKey("connectors")
        val coverColors = booleanPreferencesKey("cover_colors")
        val detailTint = booleanPreferencesKey("detail_tint")
        val newYearSeen = intPreferencesKey("new_year_seen")
        val plusBleed = booleanPreferencesKey("plus_bleed")
        val vytraGlass = stringPreferencesKey("vytra_glass")
        val vytraStyle = booleanPreferencesKey("vytra_style")
        val minimal = booleanPreferencesKey("minimal")
        val colorful = booleanPreferencesKey("colorful")
        val spoilerGuard = booleanPreferencesKey("spoiler_guard")
        val reduceMotion = booleanPreferencesKey("a11y_reduce_motion")
        val textScale = androidx.datastore.preferences.core.floatPreferencesKey("a11y_text_scale")
        val highContrast = booleanPreferencesKey("a11y_high_contrast")
        val colorblind = booleanPreferencesKey("a11y_colorblind")
        val boldText = booleanPreferencesKey("a11y_bold")
        val font = stringPreferencesKey("font")
        val progressBar = booleanPreferencesKey("progress_bar")
        val mimiEggs = booleanPreferencesKey("mimi_eggs")
        val eggsFound = stringSetPreferencesKey("eggs_found")
        val mascotPoke = booleanPreferencesKey("mascot_poke")
        val achievementsSeen = stringSetPreferencesKey("achievements_seen")
        val platinumAccounts = stringSetPreferencesKey("platinum_accounts")
        val devTools = booleanPreferencesKey("dev_tools")
        val showAdult = booleanPreferencesKey("show_adult")
        // Texto ("1"/"0") porque as chaves por conta são guardadas como texto ao trocar de conta.
        val hentaiTab = stringPreferencesKey("hentai_tab")
        /** Formato de nota da conta no AniList e o último sobre o qual a pessoa decidiu. */
        val accountScore = stringPreferencesKey("account_score")
        val answeredScore = stringPreferencesKey("answered_score")
        val othersAdult = booleanPreferencesKey("others_adult")
        val adultPrivate = stringPreferencesKey("adult_private")
        val blurAdult = booleanPreferencesKey("blur_adult")
        val blockedGenres = stringSetPreferencesKey("blocked_genres")
        val blockedTags = stringSetPreferencesKey("blocked_tags")
        val forumByCategory = booleanPreferencesKey("forum_by_category")
        val nSocial = booleanPreferencesKey("notify_social")
        val nEpisodes = booleanPreferencesKey("notify_episodes")
        val nRelated = booleanPreferencesKey("notify_related")
        val nData = booleanPreferencesKey("notify_data_change")
        val nFriends = booleanPreferencesKey("notify_friends_done")
        val friendsPushedAt = androidx.datastore.preferences.core.longPreferencesKey("friends_pushed_at")
        val scheduleAll = booleanPreferencesKey("schedule_show_all")
        val selosJson = stringPreferencesKey("selos_json")
        val recentSearches = stringPreferencesKey("recent_searches")
        val selosAt = androidx.datastore.preferences.core.longPreferencesKey("selos_at")
        val collapsed = stringSetPreferencesKey("home_collapsed")
        val sortAnime = stringPreferencesKey("list_sort_anime")
        val sortManga = stringPreferencesKey("list_sort_manga")
        val statusOrder = stringPreferencesKey("status_order")
        val homeHidden = stringSetPreferencesKey("home_hidden")
        val viewerId = intPreferencesKey("viewer_id")
        val lastSync = longPreferencesKey("last_sync")
        val notifSeen = longPreferencesKey("notifications_seen_at")
        val notifPushed = longPreferencesKey("notifications_pushed_at")
        val knownServices = stringSetPreferencesKey("known_services")
        val profileStyle = stringPreferencesKey("profile_style")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            titleLanguage = p[K.titleLang]?.let { runCatching { TitleLanguage.valueOf(it) }.getOrNull() } ?: TitleLanguage.ROMAJI,
            titleLanguageFromAccount = p[K.titleFromAccount] ?: true,
            primaryScore = ScoreSystem.parse(p[K.primary]) ?: ScoreSystem.LETTERS,
            secondaryScore = if (p[K.secondary] == "NONE") null else ScoreSystem.parse(p[K.secondary]) ?: ScoreSystem.POINT_100,
            myServices = p[K.services] ?: emptySet(),
            connectors = p[K.connectors]?.let { runCatching { connectorJson.decodeFromString(connectorList, it) }.getOrNull() }.orEmpty(),
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            accent = p[K.accent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: Accent.TERRACOTA,
            materialYou = p[K.materialYou] ?: false,
            oled = p[K.oled] ?: false,
            gridLayout = p[K.grid] ?: false,
            gridScore = p[K.gridScore] ?: false,
            askScoreOnComplete = p[K.askScore] ?: true,
            iconAccent = p[K.iconAccent]?.let { v -> Accent.entries.firstOrNull { it.name == v } },
            iconDark = p[K.iconDark] ?: false,
            iconCcl = p[K.iconCcl] ?: false,
            iconMimi = p[K.iconMimi],
            iconColored = p[K.iconColored] ?: false,
            introFull = p[K.introFull] ?: true,
            introPoke = p[K.introPoke] ?: false,
            loaderPoke = p[K.loaderPoke] ?: false,
            iconPoke = p[K.iconPoke] ?: false,
            introShikai = p[K.introShikai] ?: false,
            introSound = p[K.introSound] ?: true,
            loaderPernida = p[K.loaderPernida] ?: false,
            iconOrihime = p[K.iconOrihime] ?: false,
            orihimeFollow = p[K.orihimeFollow] ?: false,
            coverColors = p[K.coverColors] ?: true,
            detailTint = p[K.detailTint] ?: true,
            plusBleed = p[K.plusBleed] ?: false,
            vytraGlass = Glass.entries.firstOrNull { it.name == p[K.vytraGlass] } ?: Glass.LIGHT,
            minimal = p[K.minimal] ?: false,
            colorful = p[K.colorful] ?: false,
            vytraStyle = p[K.vytraStyle] ?: (p[K.accent] == Accent.VYTRA.name),
            spoilerGuard = p[K.spoilerGuard] ?: true,
            reduceMotion = p[K.reduceMotion] ?: false,
            textScale = p[K.textScale] ?: 1f,
            highContrast = p[K.highContrast] ?: false,
            colorblind = p[K.colorblind] ?: false,
            boldText = p[K.boldText] ?: false,
            font = AppFont.entries.firstOrNull { it.name == p[K.font] } ?: AppFont.APP,
            progressBar = p[K.progressBar] ?: true,
            mimiEggs = p[K.mimiEggs] ?: true,
            eggsFound = p[K.eggsFound] ?: emptySet(),
            mascotPoke = p[K.mascotPoke] ?: false,
            devTools = p[K.devTools] ?: false,
            showAdult = p[K.showAdult] ?: false,
            hentaiTab = p[K.hentaiTab] == "1",
            othersAdult = p[K.othersAdult] ?: false,
            adultPrivate = p[K.adultPrivate] == "1",
            blurAdult = p[K.blurAdult] ?: true,
            blockedGenres = p[K.blockedGenres] ?: emptySet(),
            blockedTags = p[K.blockedTags] ?: emptySet(),
            forumByCategory = p[K.forumByCategory] ?: false,
            notifySocial = p[K.nSocial] ?: false,
            notifyEpisodes = p[K.nEpisodes] ?: false,
            notifyRelated = p[K.nRelated] ?: false,
            notifyDataChange = p[K.nData] ?: false,
            notifyFriendsDone = p[K.nFriends] ?: false,
            scheduleShowAll = p[K.scheduleAll] ?: false,
            homeCollapsed = p[K.collapsed] ?: emptySet(),
            statusOrder = parseStatusOrder(p[K.statusOrder]),
            homeHidden = p[K.homeHidden]?.mapNotNull { ListStatus.parse(it) }?.toSet() ?: DEFAULT_HOME_HIDDEN,
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).distinctUntilChanged() // decodifica fora do processo principal; repassa só mudanças

    suspend fun current(): Settings = settings.first()

    private val styleJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val profileStyle: Flow<ProfileStyle> = context.dataStore.data.map { p ->
        p[K.profileStyle]?.let { runCatching { styleJson.decodeFromString(ProfileStyle.serializer(), it) }.getOrNull() } ?: ProfileStyle()
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).distinctUntilChanged()

    suspend fun setProfileStyle(s: ProfileStyle) = context.dataStore.edit { it[K.profileStyle] = styleJson.encodeToString(ProfileStyle.serializer(), s) }

    /** Listas de curadoria e capas de listas da conta ativa (#111, #145). */
    val curation: Flow<dev.viko.listaanimes.domain.Curation> = context.dataStore.data.map { it[K.curation] }.distinctUntilChanged()
        .map { dev.viko.listaanimes.domain.CurationRules.decode(it) }.flowOn(kotlinx.coroutines.Dispatchers.Default)

    /** Muda a coleção numa transação só: duas edições seguidas nunca se perdem. */
    suspend fun editCuration(change: (dev.viko.listaanimes.domain.Curation) -> dev.viko.listaanimes.domain.Curation) = context.dataStore.edit {
        it[K.curation] = dev.viko.listaanimes.domain.CurationRules.encode(change(dev.viko.listaanimes.domain.CurationRules.decode(it[K.curation])))
    }

    val viewerId: Flow<Int?> = context.dataStore.data.map { it[K.viewerId] }
    val lastSync: Flow<Long> = context.dataStore.data.map { it[K.lastSync] ?: 0L }
    val notificationsSeenAt: Flow<Long> = context.dataStore.data.map { it[K.notifSeen] ?: 0L }
    val knownServices: Flow<Set<String>> = context.dataStore.data.map { it[K.knownServices] ?: emptySet() }

    suspend fun viewerIdNow(): Int? = viewerId.first()
    suspend fun setViewerId(id: Int) = context.dataStore.edit { it[K.viewerId] = id }
    suspend fun setLastSync(at: Long) = context.dataStore.edit { it[K.lastSync] = at }
    suspend fun setNotificationsSeenAt(at: Long) = context.dataStore.edit { it[K.notifSeen] = at }
    suspend fun notificationsPushedAt(): Long = context.dataStore.data.first()[K.notifPushed] ?: 0L
    suspend fun setNotificationsPushedAt(at: Long) = context.dataStore.edit { it[K.notifPushed] = at }
    suspend fun addKnownServices(sites: Collection<String>) = context.dataStore.edit {
        it[K.knownServices] = (it[K.knownServices] ?: emptySet()) + sites
    }

    suspend fun setTitleLanguage(lang: TitleLanguage, fromAccount: Boolean) = context.dataStore.edit {
        it[K.titleLang] = lang.name
        it[K.titleFromAccount] = fromAccount
    }
    /** Escolher o sistema aqui também responde à pergunta sobre o formato da conta: ela só volta se mudar no AniList. */
    suspend fun setPrimaryScore(s: ScoreSystem) = context.dataStore.edit { p ->
        p[K.primary] = s.name
        if (p[K.secondary] == s.name) p[K.secondary] = "NONE"
        p[K.accountScore]?.let { p[K.answeredScore] = it }
    }

    /** Formato da conta no AniList a oferecer, ou null (ver [dev.viko.listaanimes.domain.score.ScoreFormatOffer]). */
    val scoreOffer: Flow<ScoreSystem?> = context.dataStore.data.map { p ->
        dev.viko.listaanimes.domain.score.ScoreFormatOffer.offer(
            ScoreSystem.parse(p[K.accountScore]), ScoreSystem.parse(p[K.primary]) ?: ScoreSystem.LETTERS, ScoreSystem.parse(p[K.answeredScore]),
        )
    }.distinctUntilChanged()
    suspend fun setAccountScore(s: ScoreSystem?) = context.dataStore.edit { p -> if (s != null) p[K.accountScore] = s.name else p.remove(K.accountScore) }
    suspend fun keepMyScore() = context.dataStore.edit { p -> p[K.accountScore]?.let { p[K.answeredScore] = it } }
    suspend fun setSecondaryScore(s: ScoreSystem?) = context.dataStore.edit { it[K.secondary] = s?.name ?: "NONE" }
    suspend fun setMyServices(s: Set<String>) = context.dataStore.edit { it[K.services] = s }
    suspend fun setConnectors(v: List<dev.viko.listaanimes.domain.Connector>) = context.dataStore.edit { it[K.connectors] = connectorJson.encodeToString(connectorList, v) }
    /** Aplica um tema pronto de uma vez (uma só escrita, a tela não pisca passo a passo). */
    suspend fun applyLook(l: Look) = context.dataStore.edit {
        it[K.theme] = l.theme.name
        it[K.accent] = l.accent.name
        it[K.materialYou] = false
        // O tema Vytra liga o estilo; os outros não mexem nele, que é uma escolha à parte.
        if (l == Look.VYTRA) it[K.vytraStyle] = true
        it[K.introPoke] = l.poke
        it[K.loaderPoke] = l.poke
        it[K.iconPoke] = l.poke
        it[K.mascotPoke] = l.poke
        // Pacote Bleach: abertura, carregamento e ícone vêm junto com o tema (e saem quando troca de tema).
        it[K.introShikai] = l.bleach
        it[K.loaderPernida] = l.bleach
        val hadOrihime = it[K.iconOrihime] == true
        it[K.iconOrihime] = l.bleach
        it[K.mimiEggs] = l.mimiEggs
        when {
            l.bleach -> { it[K.iconMimi] = false; it.remove(K.iconAccent); it[K.iconCcl] = false }
            l.mimiIcon -> it[K.iconMimi] = true
            // Saindo da Orihime: volta ao padrão (Mimi), como quem nunca escolheu ícone.
            hadOrihime -> { it.remove(K.iconMimi); it.remove(K.iconAccent) }
            it[K.iconMimi] == true -> { it[K.iconMimi] = false; it.remove(K.iconAccent) }
        }
    }

    suspend fun foundEgg(e: dev.viko.listaanimes.domain.Egg) = context.dataStore.edit {
        val now = it[K.eggsFound] ?: emptySet()
        if (e.key !in now) it[K.eggsFound] = now + e.key
    }

    suspend fun setTheme(t: ThemeMode) = context.dataStore.edit { it[K.theme] = t.name }
    suspend fun setAccent(a: Accent) = context.dataStore.edit { it[K.accent] = a.name }
    suspend fun setMaterialYou(v: Boolean) = context.dataStore.edit { it[K.materialYou] = v }
    suspend fun setOled(v: Boolean) = context.dataStore.edit { it[K.oled] = v }
    suspend fun setGridLayout(v: Boolean) = context.dataStore.edit { it[K.grid] = v }
    suspend fun setGridScore(v: Boolean) = context.dataStore.edit { it[K.gridScore] = v }
    suspend fun setAskScoreOnComplete(v: Boolean) = context.dataStore.edit { it[K.askScore] = v }
    suspend fun setIconAccent(v: Accent?) = context.dataStore.edit { if (v == null) it.remove(K.iconAccent) else it[K.iconAccent] = v.name; it[K.iconMimi] = false; it[K.iconOrihime] = false; it[K.iconPoke] = false; it[K.iconCcl] = false }
    suspend fun setIconColored(v: Boolean) = context.dataStore.edit { it[K.iconColored] = v }
    suspend fun setIntroFull(v: Boolean) = context.dataStore.edit { it[K.introFull] = v }
    suspend fun setIntroPoke(v: Boolean) = context.dataStore.edit { it[K.introPoke] = v; if (v) it[K.introShikai] = false }
    suspend fun setLoaderPoke(v: Boolean) = context.dataStore.edit { it[K.loaderPoke] = v; if (v) it[K.loaderPernida] = false }
    /** Uma abertura por vez: ligar a Shikai desliga a da Poke (e vice-versa). */
    suspend fun setIntroShikai(v: Boolean) = context.dataStore.edit { it[K.introShikai] = v; if (v) it[K.introPoke] = false }
    suspend fun setIntroSound(v: Boolean) = context.dataStore.edit { it[K.introSound] = v }
    suspend fun setLoaderPernida(v: Boolean) = context.dataStore.edit { it[K.loaderPernida] = v; if (v) it[K.loaderPoke] = false }
    /** Ícone da Orihime: segue a cor de destaque (limpa a cor fixa do ícone). */
    suspend fun setIconOrihime() = context.dataStore.edit { it[K.iconOrihime] = true; it[K.iconMimi] = false; it.remove(K.iconAccent); it[K.iconPoke] = false; it[K.iconCcl] = false }
    suspend fun setOrihimeFollow(v: Boolean) = context.dataStore.edit { it[K.orihimeFollow] = v }
    /** Contas deste aparelho que já tiraram a platina; uma vez ganha, fica. */
    val platinumAccounts: Flow<Set<String>> = context.dataStore.data.map { it[K.platinumAccounts].orEmpty() }
    suspend fun addPlatinum(viewerId: Int) = context.dataStore.edit { it[K.platinumAccounts] = it[K.platinumAccounts].orEmpty() + viewerId.toString() }

    /** Níveis de conquista já avisados ("ANIME:3"); null = nunca registrado (primeira vez não avisa nada). */
    suspend fun achievementsSeen(): Map<dev.viko.listaanimes.domain.AchievementId, Int>? =
        context.dataStore.data.first()[K.achievementsSeen]?.mapNotNull { e ->
            val (id, lv) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            val a = runCatching { dev.viko.listaanimes.domain.AchievementId.valueOf(id) }.getOrNull() ?: return@mapNotNull null
            a to (lv.toIntOrNull() ?: 0)
        }?.toMap()

    suspend fun setAchievementsSeen(m: Map<dev.viko.listaanimes.domain.AchievementId, Int>) =
        context.dataStore.edit { it[K.achievementsSeen] = m.map { (k, v) -> "${k.name}:$v" }.toSet() }

    suspend fun setMascotPoke(v: Boolean) = context.dataStore.edit { it[K.mascotPoke] = v }
    suspend fun setIconPoke(v: Boolean) = context.dataStore.edit { it[K.iconPoke] = v; if (v) it[K.iconCcl] = false }
    suspend fun setCoverColors(v: Boolean) = context.dataStore.edit { it[K.coverColors] = v }
    suspend fun setDetailTint(v: Boolean) = context.dataStore.edit { it[K.detailTint] = v }

    /** Último ano em que a animação de ano novo já apareceu. */
    suspend fun newYearSeen(): Int = context.dataStore.data.first()[K.newYearSeen] ?: 0
    suspend fun setNewYearSeen(year: Int) = context.dataStore.edit { it[K.newYearSeen] = year }
    suspend fun setMinimal(v: Boolean) = context.dataStore.edit { it[K.minimal] = v; if (v) it[K.colorful] = false }
    suspend fun setColorful(v: Boolean) = context.dataStore.edit { it[K.colorful] = v; if (v) it[K.minimal] = false }
    suspend fun setVytraStyle(v: Boolean) = context.dataStore.edit { it[K.vytraStyle] = v }
    suspend fun setVytraGlass(v: Glass) = context.dataStore.edit { it[K.vytraGlass] = v.name }
    suspend fun setPlusBleed(v: Boolean) = context.dataStore.edit { it[K.plusBleed] = v }
    suspend fun setSpoilerGuard(v: Boolean) = context.dataStore.edit { it[K.spoilerGuard] = v }
    suspend fun setReduceMotion(v: Boolean) = context.dataStore.edit { it[K.reduceMotion] = v }
    suspend fun setTextScale(v: Float) = context.dataStore.edit { it[K.textScale] = v }
    suspend fun setHighContrast(v: Boolean) = context.dataStore.edit { it[K.highContrast] = v }
    suspend fun setColorblind(v: Boolean) = context.dataStore.edit { it[K.colorblind] = v }
    suspend fun setBoldText(v: Boolean) = context.dataStore.edit { it[K.boldText] = v }
    suspend fun setFont(v: AppFont) = context.dataStore.edit { it[K.font] = v.name }
    suspend fun setProgressBar(v: Boolean) = context.dataStore.edit { it[K.progressBar] = v }
    suspend fun setMimiEggs(v: Boolean) = context.dataStore.edit { it[K.mimiEggs] = v }
    suspend fun setDevTools(v: Boolean) = context.dataStore.edit { it[K.devTools] = v }
    suspend fun setIconMimi() = context.dataStore.edit { it[K.iconMimi] = true; it[K.iconOrihime] = false; it[K.iconPoke] = false; it[K.iconCcl] = false }
    /** Vinda da 1.4.4 com um ícone de cor ativo: guarda que fica nele (só se nunca escolheu). */
    suspend fun keepColorIconIfUnset() = context.dataStore.edit { if (it[K.iconMimi] == null) it[K.iconMimi] = false }
    suspend fun setIconDark(v: Boolean) = context.dataStore.edit { it[K.iconDark] = v }
    suspend fun setIconCcl(v: Boolean) = context.dataStore.edit { it[K.iconCcl] = v; if (v) it[K.iconPoke] = false }
    suspend fun setShowAdult(v: Boolean) = context.dataStore.edit { it[K.showAdult] = v }
    suspend fun setOthersAdult(v: Boolean) = context.dataStore.edit { it[K.othersAdult] = v }
    suspend fun setAdultPrivate(v: Boolean) = context.dataStore.edit { it[K.adultPrivate] = if (v) "1" else "0" }
    suspend fun setHentaiTab(v: Boolean) = context.dataStore.edit { it[K.hentaiTab] = if (v) "1" else "0" }
    suspend fun setBlurAdult(v: Boolean) = context.dataStore.edit { it[K.blurAdult] = v }
    suspend fun setBlockedGenres(v: Set<String>) = context.dataStore.edit { it[K.blockedGenres] = v }
    suspend fun setBlockedTags(v: Set<String>) = context.dataStore.edit { it[K.blockedTags] = v }
    suspend fun setForumByCategory(v: Boolean) = context.dataStore.edit { it[K.forumByCategory] = v }
    suspend fun setNotifySocial(v: Boolean) = context.dataStore.edit { it[K.nSocial] = v }
    suspend fun setNotifyEpisodes(v: Boolean) = context.dataStore.edit { it[K.nEpisodes] = v }
    suspend fun setNotifyRelated(v: Boolean) = context.dataStore.edit { it[K.nRelated] = v }
    suspend fun setNotifyDataChange(v: Boolean) = context.dataStore.edit { it[K.nData] = v }
    suspend fun setNotifyFriendsDone(v: Boolean) = context.dataStore.edit {
        it[K.nFriends] = v
        // Ao ligar, começa a contar de agora (não avisa o histórico antigo).
        if (v) it[K.friendsPushedAt] = System.currentTimeMillis() / 1000
    }
    suspend fun friendsPushedAt(): Long = context.dataStore.data.first()[K.friendsPushedAt] ?: 0L
    suspend fun setFriendsPushedAt(at: Long) = context.dataStore.edit { it[K.friendsPushedAt] = at }
    suspend fun setScheduleShowAll(v: Boolean) = context.dataStore.edit { it[K.scheduleAll] = v }

    /** Buscas recentes, mais nova primeiro (uma por linha). */
    val recentSearches: Flow<List<String>> = context.dataStore.data.map { p -> p[K.recentSearches]?.split('\n')?.filter { it.isNotBlank() }.orEmpty() }
    suspend fun addRecentSearch(q: String) = context.dataStore.edit { p ->
        val cur = p[K.recentSearches]?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
        p[K.recentSearches] = dev.viko.listaanimes.domain.RecentSearches.push(cur, q.replace('\n', ' ')).joinToString("\n")
    }
    suspend fun removeRecentSearch(q: String) = context.dataStore.edit { p ->
        p[K.recentSearches] = p[K.recentSearches]?.split('\n')?.filter { it.isNotBlank() && it != q }.orEmpty().joinToString("\n")
    }

    /** Última cópia do selos.json e quando foi baixada (ms). */
    val selosJson: Flow<String?> = context.dataStore.data.map { it[K.selosJson] }
    suspend fun selosFetchedAt(): Long = context.dataStore.data.first()[K.selosAt] ?: 0L
    suspend fun setSelos(json: String, at: Long) = context.dataStore.edit { it[K.selosJson] = json; it[K.selosAt] = at }
    /** Ordenação escolhida na lista completa (nome do ListSort), uma por tipo. */
    suspend fun listSort(kind: dev.viko.listaanimes.domain.MediaKind): String? =
        context.dataStore.data.first()[if (kind == dev.viko.listaanimes.domain.MediaKind.ANIME) K.sortAnime else K.sortManga]
    suspend fun setListSort(kind: dev.viko.listaanimes.domain.MediaKind, name: String) =
        context.dataStore.edit { it[if (kind == dev.viko.listaanimes.domain.MediaKind.ANIME) K.sortAnime else K.sortManga] = name }
    suspend fun setStatusOrder(v: List<ListStatus>) = context.dataStore.edit { it[K.statusOrder] = normalizeStatusOrder(v).joinToString(",") { s -> s.name } }
    suspend fun setHomeHidden(v: Set<ListStatus>) = context.dataStore.edit { it[K.homeHidden] = v.map { s -> s.name }.toSet() }
    suspend fun resetStatusOrder() = context.dataStore.edit { it.remove(K.statusOrder); it.remove(K.homeHidden) }
    suspend fun toggleCollapsed(key: String) = context.dataStore.edit {
        val cur = it[K.collapsed] ?: emptySet()
        it[K.collapsed] = if (key in cur) cur - key else cur + key
    }

    /** Última lista de releases do GitHub (para avisar de atualização sem internet). */
    val updateCache = object : dev.viko.listaanimes.data.update.UpdateCache {
        override suspend fun read(): Pair<String, Long>? = context.dataStore.data.first().let { p -> p[K.updateJson]?.let { it to (p[K.updateCheckedAt] ?: 0L) } }
        override suspend fun write(json: String, at: Long) { context.dataStore.edit { it[K.updateJson] = json; it[K.updateCheckedAt] = at } }
    }

    /** Dia (epoch day) em que o aviso de atualização opcional apareceu pela última vez. */
    suspend fun updateDialogDay(): Long = context.dataStore.data.first()[K.updateDialogDay] ?: -1L
    suspend fun setUpdateDialogDay(day: Long) = context.dataStore.edit { it[K.updateDialogDay] = day }

    /** Filtros usados recentemente na busca (mais novo primeiro). */
    val filterHistory: Flow<List<dev.viko.listaanimes.domain.SearchFilters>> =
        context.dataStore.data.map { dev.viko.listaanimes.domain.FilterHistory.decode(it[K.filterHistory]) }
    suspend fun pushFilterHistory(f: dev.viko.listaanimes.domain.SearchFilters) = context.dataStore.edit { p ->
        val cur = dev.viko.listaanimes.domain.FilterHistory.decode(p[K.filterHistory])
        p[K.filterHistory] = dev.viko.listaanimes.domain.FilterHistory.encode(dev.viko.listaanimes.domain.FilterHistory.push(cur, f))
    }
    suspend fun removeFilterHistory(f: dev.viko.listaanimes.domain.SearchFilters) = context.dataStore.edit { p ->
        p[K.filterHistory] = dev.viko.listaanimes.domain.FilterHistory.encode(dev.viko.listaanimes.domain.FilterHistory.decode(p[K.filterHistory]) - f)
    }

    /** Configurações que pertencem à conta ativa: ao trocar de conta, saem daqui e ficam guardadas com os dados dela. */
    private val accountScoped get() = listOf(K.profileStyle, K.filterHistory, K.curation, K.hentaiTab, K.adultPrivate, K.accountScore, K.answeredScore)

    /** Tira as configurações da conta ativa (devolve o que havia). */
    suspend fun takeAccountScoped(): Map<String, String> {
        var out = emptyMap<String, String>()
        context.dataStore.edit { p ->
            out = accountScoped.mapNotNull { k -> p[k]?.let { k.name to it } }.toMap()
            accountScoped.forEach { p.remove(it) }
        }
        return out
    }

    /** Devolve as configurações guardadas de uma conta que voltou a ficar ativa. */
    suspend fun putAccountScoped(values: Map<String, String>) = context.dataStore.edit { p ->
        accountScoped.forEach { k -> values[k.name]?.let { p[k] = it } }
    }

    /** Troca de conta: zera o que é da conta anterior (sincronização, notificações vistas, idioma da conta). */
    suspend fun resetAccountState() = context.dataStore.edit {
        it.remove(K.lastSync)
        it.remove(K.notifSeen)
        it.remove(K.notifPushed)
        it[K.titleFromAccount] = true
    }

    /** Restaura tudo de um backup. */
    suspend fun restore(s: Settings) = context.dataStore.edit {
        it[K.titleLang] = s.titleLanguage.name
        it[K.titleFromAccount] = s.titleLanguageFromAccount
        it[K.primary] = s.primaryScore.name
        it[K.secondary] = s.secondaryScore?.name ?: "NONE"
        it[K.services] = s.myServices
        it[K.connectors] = connectorJson.encodeToString(connectorList, s.connectors)
        it[K.theme] = s.theme.name
        it[K.accent] = s.accent.name
        it[K.materialYou] = s.materialYou
        it[K.oled] = s.oled
        it[K.grid] = s.gridLayout
        it[K.gridScore] = s.gridScore
        it[K.askScore] = s.askScoreOnComplete
        if (s.iconAccent == null) it.remove(K.iconAccent) else it[K.iconAccent] = s.iconAccent.name
        it[K.iconDark] = s.iconDark
        it[K.iconCcl] = s.iconCcl
        it[K.iconColored] = s.iconColored
        it[K.introFull] = s.introFull
        it[K.introPoke] = s.introPoke
        it[K.loaderPoke] = s.loaderPoke
        it[K.iconPoke] = s.iconPoke
        it[K.introShikai] = s.introShikai
        it[K.introSound] = s.introSound
        it[K.loaderPernida] = s.loaderPernida
        it[K.iconOrihime] = s.iconOrihime
        it[K.orihimeFollow] = s.orihimeFollow
        it[K.coverColors] = s.coverColors
        it[K.detailTint] = s.detailTint
        it[K.plusBleed] = s.plusBleed
        it[K.vytraGlass] = s.vytraGlass.name
        it[K.vytraStyle] = s.vytraStyle
        it[K.minimal] = s.minimal
        it[K.colorful] = s.colorful
        it[K.spoilerGuard] = s.spoilerGuard
        it[K.reduceMotion] = s.reduceMotion
        it[K.textScale] = s.textScale
        it[K.highContrast] = s.highContrast
        it[K.colorblind] = s.colorblind
        it[K.boldText] = s.boldText
        it[K.font] = s.font.name
        it[K.progressBar] = s.progressBar
        it[K.mimiEggs] = s.mimiEggs
        it[K.showAdult] = s.showAdult
        it[K.blurAdult] = s.blurAdult
        it[K.blockedGenres] = s.blockedGenres
        it[K.blockedTags] = s.blockedTags
        it[K.forumByCategory] = s.forumByCategory
        it[K.nSocial] = s.notifySocial
        it[K.nEpisodes] = s.notifyEpisodes
        it[K.nRelated] = s.notifyRelated
        it[K.nData] = s.notifyDataChange
        it[K.nFriends] = s.notifyFriendsDone
        it[K.scheduleAll] = s.scheduleShowAll
        it[K.collapsed] = s.homeCollapsed
        it[K.statusOrder] = normalizeStatusOrder(s.statusOrder).joinToString(",") { st -> st.name }
        it[K.homeHidden] = s.homeHidden.map { st -> st.name }.toSet()
    }
}
