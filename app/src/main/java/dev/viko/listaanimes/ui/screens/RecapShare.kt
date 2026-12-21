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
private class CardStyle(
    val bg: Int, val surface: Int, val text: Int, val secondary: Int, val accent: Int, val sans: Typeface, val sansBold: Typeface, val mono: Typeface,
    /** Fundo da página, tons dos blocos (iguais aos da tela), fonte fina dos números, título e a gata do loader. */
    val deep: Int, val tones: List<Int>, val light: Typeface, val display: Typeface, val cat: Bitmap?,
)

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
        deep = (LocalRecapLook.current?.bottom ?: p.surfaceAlt).toArgb(),
        tones = (0 until 4).map { i -> (LocalRecapLook.current?.tone(Metro.cycle[i], i, p.accent) ?: p.surfaceAlt).toArgb() },
        light = Typeface.create("sans-serif-light", Typeface.NORMAL),
        display = ResourcesCompat.getFont(ctx, R.font.bricolage_grotesque_extrabold) ?: Typeface.DEFAULT_BOLD,
        cat = remember { android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.loader_cat_open) },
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
            Modifier.fillMaxWidth(0.75f).aspectRatio(format.w / format.h.toFloat()),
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

/** Cor com outra opacidade (0–1). */
private fun Int.alpha(a: Float): Int = android.graphics.Color.argb((a * 255).toInt().coerceIn(0, 255), android.graphics.Color.red(this), android.graphics.Color.green(this), android.graphics.Color.blue(this))

private fun mix(a: Int, b: Int, f: Float): Int = android.graphics.Color.argb(
    255,
    (android.graphics.Color.red(a) + (android.graphics.Color.red(b) - android.graphics.Color.red(a)) * f).toInt(),
    (android.graphics.Color.green(a) + (android.graphics.Color.green(b) - android.graphics.Color.green(a)) * f).toInt(),
    (android.graphics.Color.blue(a) + (android.graphics.Color.blue(b) - android.graphics.Color.blue(a)) * f).toInt(),
)

/** Mancha de luz: gradiente radial que some na borda, como as do fundo da retrospectiva. */
private fun Canvas.blob(color: Int, alpha: Float, cx: Float, cy: Float, r: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.RadialGradient(cx, cy, r, intArrayOf(color.alpha(alpha), color.alpha(alpha * 0.4f), color.alpha(0f)), floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP)
    }
    drawCircle(cx, cy, r, paint)
}

/** As silhuetas da gata do loader em diagonal, bem fracas, como no site e nos blocos. */
private fun catPattern(cat: Bitmap, cell: Int): android.graphics.BitmapShader {
    val side = cell * 2
    val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    val icon = (cell * 0.42f).toInt()
    val p = Paint().apply { colorFilter = android.graphics.PorterDuffColorFilter(android.graphics.Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN) }
    listOf(0 to 0, cell to 0, cell / 2 to cell, cell + cell / 2 to cell, cell / 2 - side to cell).forEach { (x, y) ->
        c.drawBitmap(cat, null, android.graphics.Rect(x, y, x + icon, y + icon), p)
    }
    return android.graphics.BitmapShader(out, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
}

/**
 * A imagem no mesmo visual da retrospectiva: fundo escuro com manchas de luz e as gatas do loader, o ano grande,
 * e os destaques num mosaico de blocos retos de vidro escuro (número fino grande, rótulo em minúsculas).
 * O mosaico estica até o rodapé; o que não cabe com o tamanho mínimo fica de fora e é avisado.
 */
private suspend fun renderCard(
    ctx: Context, d: RecapResult, tx: CardTexts, format: RecapFormat, picked: List<RecapHighlight>, st: CardStyle,
    lang: dev.viko.listaanimes.domain.TitleLanguage,
): RenderedCard {
    val best = if (RecapHighlight.BEST in picked) shareableBest(d) else emptyList()
    val covers = best.map { m -> m to loadCover(ctx, m.coverLarge ?: m.coverMedium) }
    return withContext(Dispatchers.Default) {
        val W = format.w.toFloat(); val H = format.h.toFloat()
        val bmp = Bitmap.createBitmap(format.w, format.h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun paint(tf: Typeface, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size; this.color = color }

        // Fundo: quase preto no tom da página, manchas de luz e as gatas.
        c.drawPaint(Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, 0f, H, mix(st.bg, android.graphics.Color.BLACK, 0.45f), mix(st.deep, android.graphics.Color.BLACK, 0.7f), android.graphics.Shader.TileMode.CLAMP)
        })
        c.blob(st.deep, 0.75f, W * 0.15f, H * 0.18f, W * 0.95f)
        c.blob(st.tones[1], 0.55f, W * 0.95f, H * 0.5f, W * 0.9f)
        c.blob(st.accent, 0.35f, W * 0.3f, H * 0.85f, W * 0.75f)
        c.blob(android.graphics.Color.WHITE, 0.06f, W * 0.6f, H * 0.3f, W * 0.5f)
        st.cat?.let { cat -> c.drawPaint(Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = catPattern(cat, 150); alpha = 14 }) }

        val pad = 64f
        val w = W - pad * 2
        // Cabeçalho: o ano enorme na cor de destaque, o título e o período.
        var y = pad
        val yearP = paint(st.display, if (format == RecapFormat.STORIES) 210f else 150f, st.accent)
        y += yearP.textSize * 0.82f
        c.drawText(tx.title.filter { it.isDigit() }.take(4).ifEmpty { tx.title }, pad - 6f, y, yearP)
        val titleP = paint(st.sansBold, 50f, st.text)
        for (line in wrap(tx.title, titleP, w, 2)) { y += 62f; c.drawText(line, pad, y, titleP) }
        y += 44f
        c.drawText(tx.period, pad, y, paint(st.sans, 30f, st.secondary))
        y += 40f

        val footer = H - pad
        val gap = 12f
        // Cada destaque vira uma fileira de blocos: (blocos, peso, altura mínima).
        class Cell(val value: String, val label: String, val small: Boolean = false)
        class Band(val h: RecapHighlight, val cells: List<Cell>, val weight: Float, val min: Float)
        val bands = mutableListOf<Band>()
        val skipped = mutableListOf<RecapHighlight>()
        val coverBand = if (covers.isEmpty()) 0f else (w - gap * 4) / 5f * 1.5f + 56f
        for (h in picked) when (h) {
            RecapHighlight.COMPLETED -> bands += Band(h, listOf(Cell(tx.completedAnime, tx.completedLabelA), Cell(tx.completedManga, tx.completedLabelM)), 1.3f, 190f)
            RecapHighlight.UNITS -> listOfNotNull(tx.episodes?.let { Cell(it, tx.unitsLabelEp) }, tx.chapters?.let { Cell(it, tx.unitsLabelCh) }).takeIf { it.isNotEmpty() }?.let { bands += Band(h, it, 1f, 170f) }
            RecapHighlight.TIME -> bands += Band(h, listOf(Cell(tx.hours!!, tx.hoursLabel + " · " + tx.estimate)), 1f, 170f)
            RecapHighlight.GENRES -> bands += Band(h, listOf(Cell(tx.genres, tx.genresLabel, small = true)), 0.75f, 140f)
            RecapHighlight.MONTH -> bands += Band(h, listOf(Cell(tx.month, tx.monthLabel, small = true)), 0.75f, 140f)
            RecapHighlight.SCORE -> bands += Band(h, listOf(Cell(tx.score, tx.scoreLabel, small = true)), 0.75f, 140f)
            RecapHighlight.BEST -> {}
        }
        // Mês e nota lado a lado quando os dois entram: aproveita a largura.
        val m = bands.indexOfFirst { it.h == RecapHighlight.MONTH }; val sc = bands.indexOfFirst { it.h == RecapHighlight.SCORE }
        if (m >= 0 && sc >= 0) { bands[m] = Band(RecapHighlight.MONTH, bands[m].cells + bands[sc].cells, 0.8f, 150f); bands.removeAt(sc) }
        // Tira de baixo para cima o que não cabe no mínimo.
        val room = footer - 70f - y - coverBand
        while (bands.isNotEmpty() && bands.sumOf { it.min.toDouble() } + gap * (bands.size - 1) > room) { skipped += bands.removeAt(bands.lastIndex).h }
        if (m >= 0 && sc >= 0 && RecapHighlight.MONTH in skipped) skipped += RecapHighlight.SCORE
        val extra = room - (bands.sumOf { it.min.toDouble() }.toFloat() + gap * (bands.size - 1).coerceAtLeast(0))
        val totalW = bands.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
        var order = 0
        for (band in bands) {
            val bh = band.min + extra * band.weight / totalW
            val tw = (w - gap * (band.cells.size - 1)) / band.cells.size
            band.cells.forEachIndexed { i, cell ->
                val x = pad + i * (tw + gap)
                val r = RectF(x, y, x + tw, y + bh)
                val tone = st.tones[order++ % st.tones.size]
                c.save(); c.clipRect(r)
                c.drawRect(r, Paint().apply { color = android.graphics.Color.BLACK.alpha(0.42f) })
                c.blob(tone, 0.6f, x + tw * (0.25f + 0.5f * (order % 2)), y + bh * 0.35f, maxOf(tw, bh) * 0.9f)
                c.blob(st.accent, 0.16f, x + tw * 0.8f, y + bh * 0.9f, maxOf(tw, bh) * 0.6f)
                c.restore()
                c.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = android.graphics.Color.WHITE.alpha(0.09f) })
                val vp = if (cell.small) paint(st.sansBold, 46f, st.text) else paint(st.light, minOf(bh * 0.55f, 150f), st.text)
                while (vp.measureText(cell.value) > tw - 48f && vp.textSize > 34f) vp.textSize -= 4f
                c.drawText(ellipsize(cell.value, vp, tw - 48f), x + 24f, y + 22f + vp.textSize * 0.9f, vp)
                val lp = paint(st.sans, 30f, st.text)
                c.drawText(ellipsize(cell.label.lowercase(I18n.locale), lp, tw - 48f), x + 24f, y + bh - 24f, lp)
            }
            y += bh + gap
        }
        if (covers.isNotEmpty()) {
            c.drawText(tx.bestLabel.lowercase(I18n.locale), pad, y + 36f, paint(st.sans, 30f, st.secondary))
            val cw = (w - gap * 4) / 5f
            val ch = cw * 1.5f
            covers.forEachIndexed { i, (md, b) ->
                val x = pad + i * (cw + gap)
                val r = RectF(x, y + 52f, x + cw, y + 52f + ch)
                if (b != null) {
                    val scale = maxOf(r.width() / b.width, r.height() / b.height)
                    val sw = r.width() / scale; val sh = r.height() / scale
                    val src = android.graphics.Rect(((b.width - sw) / 2).toInt(), ((b.height - sh) / 2).toInt(), ((b.width + sw) / 2).toInt(), ((b.height + sh) / 2).toInt())
                    c.drawBitmap(b, src, r, Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    val col = md.coverColor?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() } ?: st.tones[i % st.tones.size]
                    c.drawRect(r, Paint().apply { color = col })
                    val ip = paint(st.sansBold, cw * 0.5f, st.text).apply { textAlign = Paint.Align.CENTER }
                    c.drawText(md.title(lang).take(1).uppercase(), r.centerX(), r.centerY() + ip.textSize / 3, ip)
                }
                // Número num quadradinho reto na cor de destaque, no canto de baixo.
                val badge = RectF(x, r.bottom - 50f, x + 50f, r.bottom)
                c.drawRect(badge, Paint().apply { color = st.accent })
                c.drawText("${i + 1}", badge.centerX(), badge.bottom - 13f, paint(st.sansBold, 32f, st.bg).apply { textAlign = Paint.Align.CENTER })
            }
        }
        // Rodapé: o nome do app e a gata.
        val fp = paint(st.display, 44f, st.accent)
        c.drawText(tx.footer, pad, footer, fp)
        st.cat?.let { cat ->
            val s = 44
            val x = (pad + fp.measureText(tx.footer) + 14f).toInt()
            c.drawBitmap(cat, null, android.graphics.Rect(x, (footer - s + 4).toInt(), x + s, (footer + 4).toInt()), Paint().apply { colorFilter = android.graphics.PorterDuffColorFilter(st.accent, android.graphics.PorterDuff.Mode.SRC_IN) })
        }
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
