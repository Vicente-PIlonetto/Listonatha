package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme

/** Regras de quando um texto de outra pessoa pode ter spoiler para mim. */
object SpoilerRules {
    private fun finished(status: ListStatus?) = status == ListStatus.COMPLETED || status == ListStatus.REPEATING

    /** Anotação de quem já terminou ou passou do meu progresso, enquanto eu ainda não terminei. */
    fun note(myStatus: ListStatus?, myProgress: Int, theirStatus: ListStatus?, theirProgress: Int): Boolean =
        !finished(myStatus) && (finished(theirStatus) || theirProgress > myProgress)

    /** Review (fala da obra toda) de uma obra que está na minha lista e eu ainda não terminei. */
    fun review(myStatus: ListStatus?): Boolean = myStatus != null && !finished(myStatus)
}

/**
 * Texto que pode ter spoiler: com [guarded], vem borrado (no Android 11 ou antes, escondido) com o aviso por cima;
 * tocar revela e fica revelado.
 */
@Composable
fun SpoilerText(text: String, guarded: Boolean, style: TextStyle, color: Color, maxLines: Int = Int.MAX_VALUE, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    var shown by rememberSaveable(text) { mutableStateOf(false) }
    val hide = guarded && !shown
    if (!hide) { Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier); return }
    val canBlur = android.os.Build.VERSION.SDK_INT >= 31
    Box(modifier.clip(RoundedCornerShape(6.dp)).clickable { shown = true }) {
        Text(
            if (canBlur) text else "\u2022".repeat(text.length.coerceIn(8, 40)),
            style = style, color = color.copy(alpha = 0.7f), maxLines = maxLines.coerceAtMost(2), overflow = TextOverflow.Ellipsis,
            modifier = if (canBlur) Modifier.blur(7.dp) else Modifier,
        )
        Text(
            t("Pode ter spoiler · tocar para ver"), style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = p.accent,
            modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 2.dp),
        )
    }
}
