package dev.viko.listaanimes.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import dev.viko.listaanimes.R
import dev.viko.listaanimes.data.repo.RecapResult
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.score.ScoreSystem
import dev.viko.listaanimes.domain.score.Scores
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt
import coil3.request.allowHardware
import coil3.toBitmap

/** Destaques que podem entrar na imagem. */
enum class RecapHighlight { COMPLETED, UNITS, TIME, BEST, GENRES, MONTH, SCORE }

enum class RecapFormat(val w: Int, val h: Int) { STORIES(1080, 1920), FEED(1080, 1350) }

/** Cores e textos já resolvidos (o desenho roda fora da composição). */
private class CardStyle(val bg: Int, val surface: Int, val text: Int, val secondary: Int, val accent: Int, val sans: Typeface, val sansBold: Typeface, val mono: Typeface)

/** Escolha dos destaques, formato, prévia e compartilhamento da imagem da retrospectiva. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecapShare(year: Int, data: RecapResult) {
    val ctx = LocalContext.current
    val p = AppTheme.palette
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    var format by rememberSaveable { mutableStateOf(RecapFormat.STORIES) }
    var picked by rememberSaveable { mutableStateOf(RecapHighlight.entries.map { it.name }.toSet()) }
    var image by remember { mutableStateOf<RenderedCard?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val open = dev.viko.listaanimes.domain.recap.RecapPeriod.isOpen(year, LocalDate.now())
    val style = CardStyle(
        p.background.toArgb(), p.surfaceAlt.toArgb(), p.text.toArgb(), p.textSecondary.toArgb(), p.accent.toArgb(),
        ResourcesCompat.getFont(ctx, R.font.ibm_plex_sans_regular) ?: Typeface.DEFAULT,
        ResourcesCompat.getFont(ctx, R.font.ibm_plex_sans_semibold) ?: Typeface.DEFAULT_BOLD,
        ResourcesCompat.getFont(ctx, R.font.ibm_plex_mono_semibold) ?: Typeface.MONOSPACE,
    )
    val labels = mapOf(
        RecapHighlight.COMPLETED to t("Concluídas"), RecapHighlight.UNITS to t("Episódios e capítulos"),
        RecapHighlight.TIME to t("Tempo assistido"), RecapHighlight.BEST to t("Melhores do ano"),
        RecapHighlight.GENRES to t("Gêneros"), RecapHighlight.MONTH to t("Mês mais ativo"), RecapHighlight.SCORE to t("Notas"),
    )
    // Destaques sem dado não aparecem para escolha (nada de "0" no lugar de "não sei").
    val available = RecapHighlight.entries.filter { hasData(it, data) }
    val texts = cardTexts(year, data, open, s.primaryScore)

    LaunchedEffect(format, picked, p, s.titleLanguage, s.primaryScore) {
        busy = true
        image = renderCard(ctx, data, texts, format, available.filter { it.name in picked }, style, s.titleLanguage)
        busy = false
    }

    Text(t("Destaques"), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        available.forEach { h ->
            Pill(labels.getValue(h), h.name in picked, { picked = if (h.name in picked) picked - h.name else picked + h.name })
        }
    }
    Text(t("Formato"), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(t("Stories 1080 × 1920"), format == RecapFormat.STORIES, { format = RecapFormat.STORIES })
        Pill(t("Feed 1080 × 1350"), format == RecapFormat.FEED, { format = RecapFormat.FEED })
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth(0.75f).aspectRatio(format.w / format.h.toFloat()).clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            image?.let { Image(it.bitmap.asImageBitmap(), t("Prévia da imagem da retrospectiva"), Modifier.fillMaxWidth()) }
            if (busy) CircularProgressIndicator(color = p.accent)
        }
    }
    image?.let { img ->
        if (img.skipped.isNotEmpty()) Text(
            t("Não couberam neste formato: {0}", img.skipped.joinToString(", ") { labels.getValue(it) }),
            style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
        )
        if (img.missingCovers > 0) Text(t("Algumas capas não carregaram e aparecem como blocos de cor."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
    }
    msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = p.textSecondary) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { image?.let { img -> scope.launch { msg = if (shareCard(ctx, img.bitmap, year)) null else t("Não foi possível compartilhar.") } } },
            enabled = image != null && !busy && picked.any { n -> available.any { it.name == n } },
            colors = ButtonDefaults.buttonColors(containerColor = p.accent), shape = RoundedCornerShape(6.dp),
            modifier = Modifier.weight(1f).height(48.dp),
        ) { Text(t("Compartilhar")) }
        if (android.os.Build.VERSION.SDK_INT >= 29) OutlinedButton(
            onClick = { image?.let { img -> scope.launch { msg = if (saveCard(ctx, img.bitmap, year)) t("Salva em Imagens/Listonatha.") else t("Não foi possível salvar.") } } },
            enabled = image != null && !busy, shape = RoundedCornerShape(6.dp), modifier = Modifier.weight(1f).height(48.dp),
        ) { Text(t("Salvar")) }
    }
}

private fun hasData(h: RecapHighlight, d: RecapResult): Boolean {
    val r = d.recap
    return when (h) {
        RecapHighlight.COMPLETED -> r.anime.completed + r.manga.completed > 0
        RecapHighlight.UNITS -> r.anime.unitsConsumed.isAvailable || r.manga.unitsConsumed.isAvailable
        RecapHighlight.TIME -> r.anime.minutes.isAvailable
        RecapHighlight.BEST -> shareableBest(d).isNotEmpty()
        RecapHighlight.GENRES -> r.genres.isNotEmpty()
        RecapHighlight.MONTH -> r.busiestMonths.isAvailable
        RecapHighlight.SCORE -> r.anime.averageScore.isAvailable || r.manga.averageScore.isAvailable
    }
}

/** Obras adultas nunca vão para a imagem compartilhável. */
private fun shareableBest(d: RecapResult): List<Media> =
    (d.recap.anime.topRated + d.recap.manga.topRated).mapNotNull { d.media[it.mediaId] }.filter { !it.isAdult }.take(5)

private class CardTexts(
    val title: String, val period: String, val completedAnime: String, val completedManga: String,
    val episodes: String?, val chapters: String?, val unitsLabelEp: String, val unitsLabelCh: String,
    val hours: String?, val hoursLabel: String, val estimate: String,
    val bestLabel: String, val genresLabel: String, val genres: String, val monthLabel: String, val month: String,
    val scoreLabel: String, val score: String, val footer: String, val completedLabelA: String, val completedLabelM: String,
)

private fun cardTexts(year: Int, d: RecapResult, open: Boolean, system: ScoreSystem): CardTexts {
    val r = d.recap
    val nf = java.text.NumberFormat.getIntegerInstance(I18n.locale)
    fun month(m: Int) = java.time.Month.of(m).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, I18n.locale).replaceFirstChar { it.titlecase(I18n.locale) }
    val avgs = listOfNotNull(r.anime.averageScore.value?.let { t("Anime") + " " + Scores.text(it.roundToInt(), system) }, r.manga.averageScore.value?.let { t("Mangá") + " " + Scores.text(it.roundToInt(), system) })
    return CardTexts(
        title = t("Meu {0} no Listonatha", year),
        period = if (open) t("Dados até {0}", recapDate(d.dataUntil)) else t("1º de janeiro a 31 de dezembro de {0}", year),
        completedAnime = nf.format(r.anime.completed), completedManga = nf.format(r.manga.completed),
        completedLabelA = t("animes concluídos"), completedLabelM = t("mangás concluídos"),
        episodes = r.anime.unitsConsumed.value?.let(nf::format), chapters = r.manga.unitsConsumed.value?.let(nf::format),
        unitsLabelEp = t("episódios"), unitsLabelCh = t("capítulos"),
        hours = r.anime.minutes.value?.let { "≈ " + nf.format(it.minutes / 60) }, hoursLabel = t("horas assistidas"), estimate = t("estimativa"),
        bestLabel = t("Melhores do ano"), genresLabel = t("Gêneros favoritos"), genres = r.genres.take(3).joinToString(" · ") { it.first },
        monthLabel = t("Mês mais ativo"), month = r.busiestMonths.value.orEmpty().joinToString(", ") { month(it) },
        scoreLabel = t("Nota média"), score = avgs.joinToString("   "),
        footer = "Listonatha",
    )
}

class RenderedCard(val bitmap: Bitmap, val skipped: List<RecapHighlight>, val missingCovers: Int)

private suspend fun loadCover(ctx: Context, url: String?): Bitmap? {
    if (url == null) return null
    return withTimeoutOrNull(8_000) {
        runCatching {
            val req = coil3.request.ImageRequest.Builder(ctx).data(url).allowHardware(false).build()
            val res = coil3.SingletonImageLoader.get(ctx).execute(req)
            (res as? coil3.request.SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }
}

private suspend fun renderCard(
    ctx: Context, d: RecapResult, tx: CardTexts, format: RecapFormat, picked: List<RecapHighlight>, st: CardStyle,
    lang: dev.viko.listaanimes.domain.TitleLanguage,
): RenderedCard {
    // Capas primeiro (com prazo): o desenho só começa com tudo carregado ou desistido.
    val best = if (RecapHighlight.BEST in picked) shareableBest(d) else emptyList()
    val covers = best.map { m -> m to loadCover(ctx, m.coverLarge ?: m.coverMedium) }
    return withContext(Dispatchers.Default) {
        val bmp = Bitmap.createBitmap(format.w, format.h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(st.bg)
        val pad = 80f
        val w = format.w - pad * 2
        fun paint(tf: Typeface, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size; this.color = color }
        val accentBar = Paint().apply { color = st.accent }
        c.drawRect(0f, 0f, format.w.toFloat(), 16f, accentBar)

        var y = pad + 40f
        // Título quebra em duas linhas se precisar.
        val titleP = paint(st.sansBold, 76f, st.text)
        for (line in wrap(tx.title, titleP, w, 2)) { y += 80f; c.drawText(line, pad, y, titleP) }
        y += 56f
        c.drawText(tx.period, pad, y, paint(st.sans, 34f, st.secondary))
        y += 50f

        val footerTop = format.h - pad - 40f
        val skipped = mutableListOf<RecapHighlight>()
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.surface }

        fun drawTiles(items: List<Pair<String, String>>, note: String?) {
            val gap = 24f
            val tw = (w - gap * (items.size - 1)) / items.size
            items.forEachIndexed { i, (value, label) ->
                val x = pad + i * (tw + gap)
                c.drawRoundRect(RectF(x, y, x + tw, y + 200f), 28f, 28f, box)
                val vp = paint(st.mono, 84f, st.text)
                while (vp.measureText(value) > tw - 48f && vp.textSize > 40f) vp.textSize -= 4f
                c.drawText(value, x + 28f, y + 110f, vp)
                c.drawText(ellipsize(label, paint(st.sans, 32f, st.secondary), tw - 48f), x + 28f, y + 168f, paint(st.sans, 32f, st.secondary))
            }
            if (note != null) c.drawText(note, pad, y + 200f + 40f, paint(st.sans, 28f, st.accent))
        }

        for (h in picked) {
            val height = when (h) {
                RecapHighlight.BEST -> if (covers.isEmpty()) 0f else 60f + w / 5f * 1.5f + 30f
                RecapHighlight.TIME -> 260f
                RecapHighlight.GENRES, RecapHighlight.MONTH, RecapHighlight.SCORE -> 130f
                else -> 230f
            }
            if (height == 0f) continue
            if (y + height > footerTop) { skipped += h; continue }
            when (h) {
                RecapHighlight.COMPLETED -> drawTiles(listOf(tx.completedAnime to tx.completedLabelA, tx.completedManga to tx.completedLabelM), null)
                RecapHighlight.UNITS -> drawTiles(listOfNotNull(tx.episodes?.let { it to tx.unitsLabelEp }, tx.chapters?.let { it to tx.unitsLabelCh }), null)
                RecapHighlight.TIME -> drawTiles(listOf(tx.hours!! to tx.hoursLabel), tx.estimate)
                RecapHighlight.BEST -> {
                    c.drawText(tx.bestLabel, pad, y + 40f, paint(st.sansBold, 38f, st.text))
                    val gap = 18f
                    val cw = (w - gap * 4) / 5f
                    val ch = cw * 1.5f
                    covers.forEachIndexed { i, (m, b) ->
                        val x = pad + i * (cw + gap)
                        val r = RectF(x, y + 64f, x + cw, y + 64f + ch)
                        val clip = android.graphics.Path().apply { addRoundRect(r, 16f, 16f, android.graphics.Path.Direction.CW) }
                        c.save(); c.clipPath(clip)
                        if (b != null) {
                            // Recorte central, como ContentScale.Crop.
                            val scale = maxOf(r.width() / b.width, r.height() / b.height)
                            val sw = r.width() / scale; val sh = r.height() / scale
                            val src = android.graphics.Rect(((b.width - sw) / 2).toInt(), ((b.height - sh) / 2).toInt(), ((b.width + sw) / 2).toInt(), ((b.height + sh) / 2).toInt())
                            c.drawBitmap(b, src, r, Paint(Paint.FILTER_BITMAP_FLAG))
                        } else {
                            // Capa que falhou: bloco na cor da obra com a inicial do título.
                            val col = m.coverColor?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() } ?: st.surface
                            c.drawRect(r, Paint().apply { color = col })
                            val ip = paint(st.sansBold, cw * 0.5f, st.text).apply { textAlign = Paint.Align.CENTER }
                            c.drawText(m.title(lang).take(1).uppercase(), r.centerX(), r.centerY() + ip.textSize / 3, ip)
                        }
                        c.restore()
                        val badge = paint(st.mono, 30f, st.bg)
                        c.drawRoundRect(RectF(x + 8f, y + 72f, x + 56f, y + 116f), 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.accent })
                        c.drawText("${i + 1}", x + 22f, y + 105f, badge)
                    }
                }
                RecapHighlight.GENRES -> line(c, pad, y, w, tx.genresLabel, tx.genres, st)
                RecapHighlight.MONTH -> line(c, pad, y, w, tx.monthLabel, tx.month, st)
                RecapHighlight.SCORE -> line(c, pad, y, w, tx.scoreLabel, tx.score, st)
            }
            y += height
        }
        val fp = paint(st.sansBold, 40f, st.accent)
        c.drawText(tx.footer, pad, format.h - pad, fp)
        RenderedCard(bmp, skipped, covers.count { it.second == null })
    }
}

private fun line(c: Canvas, x: Float, y: Float, w: Float, label: String, value: String, st: CardStyle) {
    val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = st.sans; textSize = 30f; color = st.secondary }
    val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = st.sansBold; textSize = 48f; color = st.text }
    c.drawText(label, x, y + 36f, lp)
    c.drawText(ellipsize(value, vp, w), x, y + 96f, vp)
}

private fun ellipsize(s: String, p: Paint, max: Float): String {
    if (p.measureText(s) <= max) return s
    var e = s
    while (e.isNotEmpty() && p.measureText("$e…") > max) e = e.dropLast(1)
    return "$e…"
}

private fun wrap(s: String, p: Paint, max: Float, lines: Int): List<String> {
    val out = mutableListOf<String>()
    var cur = ""
    for (word in s.split(' ')) {
        val next = if (cur.isEmpty()) word else "$cur $word"
        if (p.measureText(next) <= max || cur.isEmpty()) cur = next else { out += cur; cur = word }
    }
    if (cur.isNotEmpty()) out += cur
    return if (out.size <= lines) out else out.take(lines - 1) + ellipsize(out.drop(lines - 1).joinToString(" "), p, max)
}

private suspend fun writePng(ctx: Context, bmp: Bitmap, year: Int): File = withContext(Dispatchers.IO) {
    File(ctx.cacheDir, "compartilhar").apply { mkdirs() }.let { dir ->
        File(dir, "listonatha-retrospectiva-$year.png").apply { outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
}

private suspend fun shareCard(ctx: Context, bmp: Bitmap, year: Int): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", writePng(ctx, bmp, year))
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = android.content.ClipData.newRawUri("", uri)
    }
    ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
}.isSuccess

/** Só Android 10+: grava em Imagens/Listonatha sem pedir permissão de armazenamento. */
private suspend fun saveCard(ctx: Context, bmp: Bitmap, year: Int): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "listonatha-retrospectiva-$year-${System.currentTimeMillis() / 1000}.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/Listonatha")
        }
        val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
        ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }.isSuccess
}
