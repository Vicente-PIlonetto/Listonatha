package dev.viko.listaanimes.ui.screens

import androidx.compose.material.icons.outlined.FavoriteBorder
import dev.viko.listaanimes.ui.components.bounceOn
import dev.viko.listaanimes.i18n.t
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import coil3.request.transformations
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.CharacterInfo
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.PosterCard
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.coverKey
import dev.viko.listaanimes.ui.components.enterAnimation
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.components.shimmer
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class CharacterViewModel(private val c: AppContainer, private val id: Int) : ViewModel() {
    val info = MutableStateFlow<CharacterInfo?>(null)
    val error = MutableStateFlow<String?>(null)
    val notFound = MutableStateFlow(false)

    init { load() }

    fun load() = viewModelScope.launch {
        try { info.value = c.media.character(id); error.value = null } catch (e: Exception) {
            error.value = e.toUserMessage()
            notFound.value = (e as? dev.viko.listaanimes.data.api.ApiException)?.kind == dev.viko.listaanimes.data.api.ApiErrorKind.NOT_FOUND
        }
    }

    /** Favoritar com resposta imediata; desfaz se o AniList recusar. */
    fun toggleFavourite() = viewModelScope.launch {
        val cur = info.value ?: return@launch
        info.value = cur.copy(isFavourite = !cur.isFavourite)
        try { info.value = cur.copy(isFavourite = c.media.toggleCharacterFavourite(cur)) } catch (e: Exception) {
            info.value = cur; error.value = t("Não foi possível alterar o favorito.")
        }
    }
}

/** Ficha do personagem: dados do AniList, descrição (com spoilers escondidos) e onde aparece. */
@Composable
fun CharacterScreen(nav: Nav, id: Int) {
    val vm = appViewModel(key = "character-$id") { CharacterViewModel(it, id) }
    val info by vm.info.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notFound by vm.notFound.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    val s = LocalSettings.current
    val uri = LocalUriHandler.current
    val ch = info
    // Ovo da Sakanade: só no Hirako, e só se o campo Shikai estiver na descrição.
    val shikai = remember(ch?.id, ch?.description) {
        ch?.takeIf { it.id == dev.viko.listaanimes.domain.Sakanade.HIRAKO }?.let { dev.viko.listaanimes.domain.Sakanade.split(it.description) }
    }
    // Volta ao normal ao sair do perfil (remember, não rememberSaveable). A orientação do sistema não muda.
    var flipped by remember(id) { mutableStateOf(false) }
    val ctxM = androidx.compose.ui.platform.LocalContext.current
    val still = remember { dev.viko.listaanimes.ui.components.reducedMotion(ctxM) }
    val angle by androidx.compose.animation.core.animateFloatAsState(
        if (flipped) 180f else 0f, androidx.compose.animation.core.tween(if (still) 0 else 450), label = "sakanade",
    )
    val eggC = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val eggScope = androidx.compose.runtime.rememberCoroutineScope()

    LazyColumn(Modifier.fillMaxSize().background(p.background).graphicsLayer { rotationZ = angle }) {
        item(key = "head") {
            Box(Modifier.fillMaxWidth().height(dev.viko.listaanimes.ui.components.headerHeight(300.dp, 0.78f)).clipToBounds()) {
                // Desfoque já na imagem (SoftBlur), não na GPU a cada quadro.
                val ctx0 = androidx.compose.ui.platform.LocalContext.current
                val bg = androidx.compose.runtime.remember(ch?.image) {
                    coil3.request.ImageRequest.Builder(ctx0).data(ch?.image).transformations(dev.viko.listaanimes.ui.components.SoftBlur(24)).build()
                }
                AsyncImage(
                    bg, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().background(p.surfaceAlt),
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to p.background.copy(alpha = 0.2f), 1f to p.background)))
                IconButton(
                    onClick = nav::back, modifier = Modifier.statusBarsPadding().padding(8.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = p.background.copy(alpha = 0.7f)),
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar")) }
                if (ch != null && dev.viko.listaanimes.ui.nav.LocalContainer.current.auth.token() != null) IconButton(
                    onClick = vm::toggleFavourite, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = p.background.copy(alpha = 0.7f)),
                ) {
                    Icon(
                        if (ch.isFavourite) Icons.Filled.Favorite else androidx.compose.material.icons.Icons.Outlined.FavoriteBorder,
                        if (ch.isFavourite) t("Favorito") else t("Favoritar"),
                        tint = if (ch.isFavourite) p.accent else p.text,
                        modifier = Modifier.bounceOn(ch.isFavourite),
                    )
                }
                Row(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                    if (ch == null) Box(Modifier.size(120.dp, 170.dp).clip(RoundedCornerShape(12.dp)).shimmer())
                    else CharacterPhoto(ch.id, ch.image, ch.name)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f).enterAnimation(1)) {
                        Text(ch?.name ?: "", style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        ch?.native?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary) }
                        if (ch != null && ch.favourites > 0) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Icon(Icons.Filled.Favorite, null, tint = p.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(java.text.NumberFormat.getIntegerInstance(dev.viko.listaanimes.i18n.I18n.locale).format(ch.favourites), style = Mono.style(13), color = p.textSecondary)
                        }
                    }
                }
            }
            if (notFound && ch == null) dev.viko.listaanimes.ui.components.NotFoundState(error ?: t("Personagem não encontrado"))
            else error?.let { MessageBar(it, t("Tentar de novo")) { vm.load() } }
        }
        if (ch == null) return@LazyColumn
        item(key = "facts") {
            val facts = listOfNotNull(
                ch.gender?.let { t("Gênero") to genderLabel(it) },
                ch.age?.let { t("Idade") to it },
                ch.birthday?.let { t("Aniversário") to it },
                ch.bloodType?.let { t("Tipo sanguíneo") to it },
            )
            if (facts.isNotEmpty() || shikai != null) FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).enterAnimation(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                facts.forEach { (k, v) ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
                        Text(v, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                shikai?.let { (value, _) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Shikai", style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
                            Text(value, style = MaterialTheme.typography.bodyMedium)
                        }
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).pressable(onClick = {
                                flipped = !flipped
                                if (flipped) eggScope.launch { eggC.settings.foundEgg(dev.viko.listaanimes.domain.Egg.SAKANADE) }
                            }),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.foundation.Image(
                                androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.ic_sakanade),
                                if (flipped) t("Desvirar o perfil") else t("Virar o perfil"),
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }
            }
            if (ch.alternative.isNotEmpty()) Text(
                t("Também chamado de ") + ch.alternative.take(6).joinToString(", "),
                style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val anime = ch.appearances.firstOrNull()?.media?.title(s.titleLanguage).orEmpty()
                LinkChip(t("Procurar na wiki"), Icons.Outlined.TravelExplore) {
                    runCatching { uri.openUri("https://www.google.com/search?q=" + Uri.encode("${ch.name} $anime wiki fandom")) }
                }
                ch.siteUrl?.let { url -> LinkChip(t("Ver no AniList"), Icons.AutoMirrored.Outlined.OpenInNew) { runCatching { uri.openUri(url) } } }
            }
        }
        val desc = shikai?.second ?: ch.description
        if (desc.isNotBlank()) item(key = "desc") {
            DescriptionBlock(desc)
        }
        if (ch.appearances.isNotEmpty()) item(key = "media") {
            SectionHeader(t("Aparece em"), ch.appearances.size)
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(ch.appearances, key = { it.media.id }) { a ->
                    Column(Modifier.width(112.dp)) {
                        val k = coverKey("ch$id", a.media.id)
                        PosterCard(a.media, { nav.detail(a.media.id, k) }, sharedKey = k)
                        a.role?.let { Text(roleLabel(it), style = MaterialTheme.typography.labelSmall, color = p.accent) }
                    }
                }
            }
            // Dubladores em todos os idiomas: japonês primeiro, depois os idiomas com mais dubladores.
            val voices = ch.appearances.flatMap { it.voices }.filter { it.language.isNotBlank() }.distinctBy { it.id to it.language }
            if (voices.isNotEmpty()) {
                val langs = voices.groupBy { it.language }.entries
                    .sortedWith(compareBy<Map.Entry<String, List<dev.viko.listaanimes.data.repo.VoiceCredit>>>({ it.key != "Japanese" }, { -it.value.size })).map { it.key }
                var lang by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(langs.first()) }
                if (lang !in langs) lang = langs.first()
                SectionHeader(t("Dubladores"), voices.distinctBy { it.id }.size)
                if (langs.size > 1) LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    items(langs, key = { it }) { l -> dev.viko.listaanimes.ui.components.Pill(voiceLanguage(l), l == lang, { lang = l }) }
                }
                androidx.compose.animation.AnimatedContent(lang, label = "voices") { cur ->
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(voices.filter { it.language == cur }, key = { it.id }) { va ->
                            Column(Modifier.width(72.dp).pressable(onClick = { nav.staff(va.id) }), horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(va.image, null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(32.dp)).background(p.surfaceAlt))
                                Text(va.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun DescriptionBlock(text: String) {
    val p = AppTheme.palette
    var expanded by remember { mutableStateOf(false) }
    var shown by remember(text) { mutableStateOf(text) }
    val long = text.length > 700
    SectionHeader(t("Sobre"))
    dev.viko.listaanimes.ui.components.TranslateChip(text, { shown = it }, Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp))
    Column(Modifier.padding(horizontal = 20.dp).enterAnimation(3)) {
        Box(Modifier.then(if (long && !expanded) Modifier.height(260.dp).clipToBounds() else Modifier)) {
            MarkdownView(shown)
            if (long && !expanded) Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(80.dp)
                    .background(Brush.verticalGradient(listOf(p.background.copy(alpha = 0f), p.background))),
            )
        }
        if (long) Text(
            if (expanded) t("Mostrar menos") else t("Ler tudo"),
            style = MaterialTheme.typography.labelLarge, color = p.accent,
            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).pressable(onClick = { expanded = !expanded }).padding(vertical = 8.dp, horizontal = 4.dp),
        )
    }
}

@Composable
private fun LinkChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(p.accent.copy(alpha = 0.15f)).pressable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.accent)
    }
}

private fun genderLabel(g: String) = when (g.lowercase()) {
    "male" -> t("Masculino")
    "female" -> t("Feminino")
    "non-binary" -> t("Não binário")
    else -> g
}

private fun roleLabel(r: String) = when (r) {
    "MAIN" -> dev.viko.listaanimes.i18n.tc("role", "Principal")
    "SUPPORTING" -> t("Secundário")
    else -> t("Figurante")
}

/** Easter egg: segurar a foto de um personagem específico mostra outra foto (só existe no APK, fora do repositório). */
private const val EGG_CHARACTER = 89
private const val EGG_ASSET = "secret/shinji_extra.jpg"
private const val EGG_HOLD_MS = 3000L

@Composable
private fun CharacterPhoto(id: Int, image: String?, name: String) {
    val p = AppTheme.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val eggC = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val egg = remember(id) { id == EGG_CHARACTER && runCatching { ctx.assets.list("secret")?.contains(EGG_ASSET.substringAfter('/')) == true }.getOrDefault(false) }
    var pressed by remember { androidx.compose.runtime.mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    androidx.compose.animation.Crossfade(
        targetState = egg && pressed, animationSpec = androidx.compose.animation.core.tween(200), label = "foto",
        modifier = Modifier.size(120.dp, 170.dp).clip(shape).background(p.surfaceAlt)
            .then(if (egg) Modifier.pointerInput(Unit) {
                // Só troca depois de segurar um bom tempo; soltar antes não mostra nada.
                detectTapGestures(onPress = {
                    kotlinx.coroutines.coroutineScope {
                        val reveal = launch { kotlinx.coroutines.delay(EGG_HOLD_MS); pressed = true; eggC.settings.foundEgg(dev.viko.listaanimes.domain.Egg.HIDDEN_PHOTO) }
                        tryAwaitRelease()
                        reveal.cancel()
                        pressed = false
                    }
                })
            } else Modifier),
    ) { alt ->
        AsyncImage(if (alt) "file:///android_asset/$EGG_ASSET" else image, name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}


/** Nome do idioma do AniList ("Japanese", "Portuguese"...) no idioma do app. */
internal fun voiceLanguage(l: String): String = when (l) {
    "Japanese" -> t("Japonês"); "English" -> t("Inglês"); "Portuguese" -> t("Português"); "Spanish" -> t("Espanhol")
    "Korean" -> t("Coreano"); "French" -> t("Francês"); "German" -> t("Alemão"); "Italian" -> t("Italiano")
    "Hebrew" -> t("Hebraico"); "Hungarian" -> t("Húngaro")
    else -> l
}
