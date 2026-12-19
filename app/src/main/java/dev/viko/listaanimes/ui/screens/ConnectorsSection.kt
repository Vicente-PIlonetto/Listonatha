package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.Connector
import dev.viko.listaanimes.domain.Connectors
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch

/**
 * Conectores personalizados: a pessoa cadastra um site ou app de busca (nome + URL com {título}) e a obra ganha
 * "Abrir em <nome>". O app não vem com nenhum e não sugere sites.
 */
@Composable
fun ConnectorsSection() {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Pair<String?, Connector>?>(null) }
    val list = s.connectors

    Text(
        t("Cadastre um site ou app de busca. Na página da obra aparece \"Abrir em\" com ele, já buscando o título."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
    list.forEach { k ->
        Row(
            Modifier.fillMaxWidth().clickable { editing = k.name to k }.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Link, null, tint = p.accent)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(k.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    Connectors.host(k.template) + " · " + listOfNotNull(t("Anime").takeIf { k.anime }, t("Mangá").takeIf { k.manga }).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { scope.launch { c.settings.setConnectors(list - k) } }) { Icon(Icons.Outlined.Delete, t("Apagar")) }
        }
    }
    Row(
        Modifier.fillMaxWidth().clickable { editing = null to Connector("", "https://") }.padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Add, null, tint = p.accent)
        Spacer(Modifier.width(14.dp))
        Text(t("Adicionar conector"), style = MaterialTheme.typography.bodyLarge, color = p.accent)
    }

    editing?.let { (from, k) ->
        val problem = Connectors.check(k, list, except = from)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (from == null) t("Novo conector") else t("Editar conector")) },
            text = {
                Column {
                    OutlinedTextField(k.name, { editing = from to k.copy(name = it.take(Connectors.MAX_NAME)) }, singleLine = true, label = { Text(t("Nome")) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.padding(4.dp))
                    OutlinedTextField(k.template, { editing = from to k.copy(template = it.trim()) }, singleLine = true, label = { Text(t("URL de busca")) }, modifier = Modifier.fillMaxWidth())
                    Text(
                        t("Use {título} onde vai o nome da obra. Ex.: https://site.com/?s={título}"),
                        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 6.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Checkbox(k.anime, { editing = from to k.copy(anime = it) })
                        Text(t("Anime"))
                        Spacer(Modifier.width(12.dp))
                        Checkbox(k.manga, { editing = from to k.copy(manga = it) })
                        Text(t("Mangá"))
                    }
                    val msg = when (problem) {
                        Connectors.Problem.NOT_HTTP -> t("A URL precisa começar com https://")
                        Connectors.Problem.NO_MARKER -> t("Falta o {título} na URL.")
                        Connectors.Problem.DUPLICATE -> t("Já existe um conector com esse nome.")
                        Connectors.Problem.NO_KIND -> t("Marque anime, mangá ou os dois.")
                        else -> null
                    }
                    if (msg != null && k.template.length > 8) Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = problem == null, onClick = {
                    val clean = k.copy(name = k.name.trim(), template = k.template.trim())
                    val next = if (from == null) list + clean else list.map { if (it.name == from) clean else it }
                    scope.launch { c.settings.setConnectors(next) }
                    editing = null
                }) { Text(t("Salvar")) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(t("Cancelar")) } },
            shape = RoundedCornerShape(6.dp),
        )
    }
}
