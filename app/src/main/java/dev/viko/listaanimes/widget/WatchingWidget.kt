package dev.viko.listaanimes.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.allowRgb565
import kotlinx.coroutines.async
import coil3.toBitmap
import dev.viko.listaanimes.App
import dev.viko.listaanimes.MainActivity
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.ProgressRules
import dev.viko.listaanimes.domain.WidgetPick
import dev.viko.listaanimes.i18n.t
import kotlinx.coroutines.flow.first

private val Bg = Color(0xFF1B1A18)
private val Fg = Color(0xFFEDE8DF)
private val Dim = Color(0xFF9A948A)
private val Accent = Color(0xFFE0457B)
/** Altura do número de episódios e do botão +1 embaixo da capa. */
private val BELOW_COVER = 58.dp
private val TITLE_H = 18.dp

/** Widget "Assistindo": capas do que está em andamento, com +1 em cada uma. */
class WatchingWidget : GlanceAppWidget() {
    // Redesenha no tamanho real do widget: as capas acompanham a largura e a altura que o lançador dá.
    override val sizeMode = androidx.glance.appwidget.SizeMode.Exact

    private data class Item(val entry: ListEntry, val media: Media, val cover: Bitmap?, val canIncrement: Boolean)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val c = (context.applicationContext as App).container
        val lang = c.settings.current().titleLanguage
        // Sem conta logada, nada de lista antiga nem +1 sem sessão.
        val rows = if (c.auth.token() == null) emptyList() else c.db.entries().observeAll(MediaKind.ANIME).first()
        val byId = rows.associateBy { it.entry.mediaId }
        val picked = WidgetPick.watching(rows.map { it.entry }).mapNotNull { e -> byId[e.mediaId]?.media?.let { e to it } }
        // Capas em paralelo: rede lenta não segura o widget uma capa de cada vez.
        val covers = kotlinx.coroutines.coroutineScope {
            picked.map { (_, m) -> async { loadCover(context, m.coverMedium ?: m.coverLarge) } }.map { it.await() }
        }
        val items = picked.mapIndexed { i, (e, m) -> Item(e, m, covers[i], ProgressRules.canIncrement(e, m)) }
        provideContent { Content(context, items.map { it to it.media.title(lang) }) }
    }

    @Composable
    private fun Content(context: Context, items: List<Pair<Item, String>>) {
        Column(
            GlanceModifier.fillMaxSize().background(ColorProvider(Bg)).cornerRadius(16.dp).padding(10.dp)
                .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
        ) {
            Text(t("Assistindo"), style = TextStyle(color = ColorProvider(Fg), fontSize = 14.sp, fontWeight = FontWeight.Medium))
            if (items.isEmpty()) {
                Text(t("Nada em andamento."), style = TextStyle(color = ColorProvider(Dim), fontSize = 12.sp), modifier = GlanceModifier.padding(top = 8.dp))
                return@Column
            }
            // Capa 2:3 pelo espaço que sobra: largura de uma coluna, sem passar da altura livre.
            val size = androidx.glance.LocalSize.current
            val cols = maxOf(items.size, 3)
            val colW = (size.width - 20.dp) / cols - 6.dp
            val free = size.height - 20.dp - 26.dp - BELOW_COVER
            // Com folga na altura, o nome da obra aparece embaixo da capa.
            val showTitle = free - colW * 1.5f >= TITLE_H
            val coverH = minOf(colW * 1.5f, if (showTitle) free - TITLE_H else free).coerceAtLeast(48.dp)
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                items.forEach { (item, title) ->
                    Column(GlanceModifier.width(colW + 6.dp).padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val open = actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_MEDIA_ID, item.media.id))
                        if (item.cover != null) Image(
                            ImageProvider(item.cover), title, contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.fillMaxWidth().height(coverH).cornerRadius(8.dp).clickable(open),
                        ) else Box(GlanceModifier.fillMaxWidth().height(coverH).cornerRadius(8.dp).background(ColorProvider(Dim)).clickable(open)) {}
                        if (showTitle) Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(Fg), fontSize = 11.sp), modifier = GlanceModifier.padding(top = 4.dp))
                        val total = item.media.episodes?.let { "/$it" }.orEmpty()
                        Text("${item.entry.progress}$total", style = TextStyle(color = ColorProvider(Dim), fontSize = 11.sp), modifier = GlanceModifier.padding(top = 4.dp))
                        if (item.canIncrement) Box(
                            GlanceModifier.fillMaxWidth().padding(top = 4.dp).cornerRadius(8.dp).background(ColorProvider(Accent.copy(alpha = 0.2f)))
                                .clickable(actionRunCallback<PlusOneAction>(actionParametersOf(PlusOneAction.MEDIA to item.media.id))),
                            contentAlignment = Alignment.Center,
                        ) { Text("+1", style = TextStyle(color = ColorProvider(Accent), fontSize = 13.sp, fontWeight = FontWeight.Bold), modifier = GlanceModifier.padding(vertical = 4.dp)) }
                    }
                }
            }
            }
        }
    }

    private suspend fun loadCover(context: Context, url: String?): Bitmap? {
        url ?: return null
        // RGB_565 e tamanho pequeno: as quatro capas cabem com folga no limite do widget (~1 MB).
        val req = ImageRequest.Builder(context).data(url).size(150, 216).allowHardware(false).allowRgb565(true).build()
        return (SingletonImageLoader.get(context).execute(req) as? SuccessResult)?.image?.toBitmap()
    }

    companion object {
        suspend fun refresh(context: Context) {
            try { WatchingWidget().updateAll(context) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) {}
        }
    }
}

/** +1 no widget: mesma regra do botão da lista, e o widget redesenha. */
class PlusOneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[MEDIA] ?: return
        // Sem barra de desfazer: ela apareceria do nada na próxima vez que o app abrisse.
        (context.applicationContext as App).container.lists.increment(id, offer = false)
        WatchingWidget().update(context, glanceId)
    }

    companion object { val MEDIA = ActionParameters.Key<Int>("media") }
}

class WatchingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WatchingWidget()
}
