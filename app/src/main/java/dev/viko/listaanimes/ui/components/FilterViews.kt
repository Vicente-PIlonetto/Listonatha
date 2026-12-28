package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.TriFilter
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme

/**
 * Valores que dá para incluir ou excluir (gêneros, tags). [options] vem na ordem de exibição, com a contagem quando
 * existe. Com [search], mostra os escolhidos e os [limit] primeiros, e o resto aparece digitando.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriFilterGroup(
    title: String, options: List<Pair<String, Int?>>, filter: TriFilter, onChange: (TriFilter) -> Unit,
    search: String? = null, limit: Int = Int.MAX_VALUE,
) {
    if (options.isEmpty() && !filter.active) return
    val p = AppTheme.palette
    var q by remember { mutableStateOf("") }
    Text(title, style = MaterialTheme.typography.labelMedium, color = p.textSecondary, modifier = Modifier.padding(top = 16.dp))
    Text(t("Um toque inclui, dois excluem."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(bottom = 8.dp))
    if (search != null) OutlinedTextField(
        q, { q = it }, placeholder = { Text(search) }, singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(4.dp),
    )
    val counts = options.toMap()
    val chosen = (filter.include + filter.exclude).toList()
    val text = q.trim()
    val rest = options.map { it.first }.filter { it !in filter.include && it !in filter.exclude && (text.isEmpty() || it.contains(text, ignoreCase = true)) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (chosen + rest.take(limit)).forEach { v -> TriOption(v, counts[v], v in filter.include, v in filter.exclude) { onChange(filter.tap(v)) } }
    }
    if (text.isNotEmpty() && rest.isEmpty()) Text(t("Nada com esse nome."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
}

@Composable
private fun TriOption(label: String, count: Int?, included: Boolean, excluded: Boolean, onTap: () -> Unit) {
    val p = AppTheme.palette
    val color = when { included -> p.accent; excluded -> MaterialTheme.colorScheme.error; else -> p.textSecondary }
    val state = when { included -> t("Incluída"); excluded -> t("Excluída"); else -> t("Sem filtro") }
    val shape = RoundedCornerShape(4.dp)
    Row(
        Modifier.clip(shape).border(1.dp, if (included || excluded) color else p.divider, shape).clickable(onClick = onTap)
            .semantics { stateDescription = state }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (included || excluded) Icon(if (included) Icons.Outlined.Check else Icons.Outlined.Block, null, tint = color, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color, textDecoration = if (excluded) TextDecoration.LineThrough else null)
        if (count != null) Text("$count", style = dev.viko.listaanimes.ui.theme.Mono.style(11), color = p.textTertiary)
    }
}
