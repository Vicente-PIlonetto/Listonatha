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
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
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
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Pair<String?, Connector>?>(null) }
    var imageFor by remember { mutableStateOf<String?>(null) }
    val list = s.connectors
    val hentaiOn = dev.viko.listaanimes.domain.AdultMode.tabOn(s.showAdult, s.hentaiTab)
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)
    fun imageOf(name: String) = curation?.customListCovers?.get(dev.viko.listaanimes.domain.CurationRules.connectorKey(name))

    Text(
        t("Cadastre um site ou app de busca. Na página da obra aparece \"Abrir em\" com ele, já buscando o título."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
    list.forEach { k ->
        Row(
            Modifier.fillMaxWidth().clickable { editing = k.name to k }.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Imagem própria do conector (#151): tocar no ícone escolhe, troca ou tira.
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).clickable { imageFor = k.name }, contentAlignment = Alignment.Center) {
                val img = imageOf(k.name)
                // Sem imagem escolhida, vale o ícone do próprio site.
                val siteIcon = dev.viko.listaanimes.data.api.rememberSiteIcon(k.template, needed = curation != null && img == null)
                if (img != null) dev.viko.listaanimes.ui.components.ListCoverImage(img, Modifier.fillMaxSize()) { Icon(Icons.Outlined.Link, null, tint = p.accent) }
                else if (siteIcon != null) coil3.compose.AsyncImage(siteIcon, t("Escolher imagem"), modifier = Modifier.fillMaxSize())
                else Icon(Icons.Outlined.AddPhotoAlternate, t("Escolher imagem"), tint = p.accent)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(k.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    Connectors.host(k.template) + " · " + listOfNotNull(t("Anime").takeIf { k.anime }, t("Mangá").takeIf { k.manga }, t("Hentai").takeIf { k.hentai && hentaiOn }).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { scope.launch { if (list.none { it != k && Connectors.host(it.template) == Connectors.host(k.template) }) dev.viko.listaanimes.data.api.SiteIcons.forget(ctx, k.template); c.settings.setConnectors(list - k); c.curation.moveConnectorImage(k.name, null) } }) { Icon(Icons.Outlined.Delete, t("Apagar")) }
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

    imageFor?.let { name ->
        dev.viko.listaanimes.ui.components.ListCoverPicker(
            t("Imagem de {0}", name), emptyList(), imageOf(name) != null,
            onPick = { cover -> scope.launch { c.curation.setConnectorImage(name, cover) } }, onDismiss = { imageFor = null },
            aspect = 1f, outWidth = 256, hint = t("Sem imagem escolhida, aparece o ícone do site. A imagem fica só neste aparelho, nesta conta."),
        )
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
                    // Quebra de linha quando não cabe (diálogo estreito, idiomas com palavras longas).
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 8.dp).fillMaxWidth()) {
                        @Composable
                        fun Option(label: String, on: Boolean, set: (Boolean) -> Unit) {
                            Row(
                                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp)).clickable { set(!on) }.padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(on, set)
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                        Option(t("Anime"), k.anime) { editing = from to k.copy(anime = it) }
                        Option(t("Mangá"), k.manga) { editing = from to k.copy(manga = it) }
                        // Só com a aba Hentai ligada; obras do gênero Hentai só usam conectores marcados aqui.
                        if (hentaiOn) Option(t("Hentai"), k.hentai) { editing = from to k.copy(hentai = it) }
                    }
                    val msg = when (problem) {
                        Connectors.Problem.NOT_HTTP -> t("A URL precisa começar com https://")
                        Connectors.Problem.NO_MARKER -> t("Falta o {título} na URL.")
                        Connectors.Problem.DUPLICATE -> t("Já existe um conector com esse nome.")
                        Connectors.Problem.NO_KIND -> if (hentaiOn) t("Marque anime, mangá ou hentai.") else t("Marque anime, mangá ou os dois.")
                        else -> null
                    }
                    if (msg != null && k.template.length > 8) Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = problem == null, onClick = {
                    val clean = k.copy(name = k.name.trim(), template = k.template.trim())
                    val next = if (from == null) list + clean else list.map { if (it.name == from) clean else it }
                    scope.launch { c.settings.setConnectors(next); if (from != null) c.curation.moveConnectorImage(from, clean.name) }
                    editing = null
                }) { Text(t("Salvar")) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(t("Cancelar")) } },
            shape = RoundedCornerShape(6.dp),
        )
    }
}
