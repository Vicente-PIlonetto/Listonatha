package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import dev.viko.listaanimes.i18n.t
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.FuzzyDate
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.ProgressRules
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

private val SP = ZoneId.systemDefault()

/** Editor completo de uma entrada da lista. */
@Composable
fun EntryEditorSheet(
    media: Media,
    initial: ListEntry,
    initialSpecial: Int?,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ListEntry, Int?) -> Unit,
    onRemove: () -> Unit,
) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    var e by remember { mutableStateOf(initial) }
    var special by remember { mutableStateOf(initialSpecial) }
    var scorePicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<String?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unit = if (media.kind == MediaKind.ANIME) t("Episódios") else t("Capítulos")

    fun setProgress(v: Int) {
        e = ProgressRules.applyProgress(e, media, v, LocalDate.now(SP), System.currentTimeMillis() / 1000)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        containerColor = p.background,
        dragHandle = null,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(media.title(s.titleLanguage), style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Spacer(Modifier.height(16.dp))

            Label(t("Status"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ListStatus.entries.forEach { st ->
                    Pill(st.label(media.kind), e.status == st, icon = st.icon(media.kind), onClick = {
                        e = ProgressRules.applyStatus(e, media, st, LocalDate.now(SP), System.currentTimeMillis() / 1000)
                    })
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label(unit)
                    Stepper(e.progress, media.total) { setProgress(it) }
                }
                if (media.kind == MediaKind.MANGA) {
                    Column(Modifier.weight(1f)) {
                        Label(t("Volumes"))
                        Stepper(e.progressVolumes, media.volumes) { e = e.copy(progressVolumes = it) }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Label(t("Nota"))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { scorePicker = true }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (e.scoreRaw > 0) ScoreView(e.scoreRaw, special, s.primaryScore, s.secondaryScore, ScoreSize.Normal)
                else Text(t("Sem nota"), style = MaterialTheme.typography.bodyLarge, color = p.textSecondary)
            }

            Spacer(Modifier.height(14.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Label(t("Início"))
                    DateText(e.startedAt) { dateField = "start" }
                }
                Column(Modifier.weight(1f)) {
                    Label(t("Fim"))
                    DateText(e.completedAt) { dateField = "end" }
                }
            }

            Spacer(Modifier.height(18.dp))
            Label(if (media.kind == MediaKind.ANIME) t("Vezes que revi") else t("Vezes que reli"))
            Stepper(e.repeat, null) { e = e.copy(repeat = it) }

            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = e.notes.orEmpty(),
                onValueChange = { e = e.copy(notes = it.take(6000)) },
                label = { Text(t("Anotação")) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(4.dp),
            )

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Privado"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = e.isPrivate,
                    onCheckedChange = { e = e.copy(isPrivate = it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.background, uncheckedBorderColor = p.divider, uncheckedTrackColor = p.surfaceAlt, uncheckedThumbColor = p.textTertiary),
                )
            }

            CustomListsPicker(media.kind, e.customLists, onChange = { e = e.withCustomLists(it) })

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isNew) TextButton(onClick = { confirmRemove = true }) { Text(t("Remover da lista"), color = p.textSecondary) }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onSave(e, special) },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.text, contentColor = p.background),
                ) { Text(t("Salvar")) }
            }
        }
    }

    if (scorePicker) ScorePickerSheet(
        initialRaw = e.scoreRaw,
        initialSpecial = special,
        system = s.primaryScore,
        onDismiss = { scorePicker = false },
        onSave = { picked -> e = e.copy(scoreRaw = picked.raw); special = picked.special; scorePicker = false },
    )

    dateField?.let { field ->
        val current = if (field == "start") e.startedAt else e.completedAt
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (current.toLocalDate() ?: LocalDate.now(SP)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { dateField = null },
            confirmButton = {
                TextButton(onClick = {
                    val d = state.selectedDateMillis?.let { FuzzyDate.of(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: FuzzyDate.EMPTY
                    e = if (field == "start") e.copy(startedAt = d) else e.copy(completedAt = d)
                    dateField = null
                }) { Text(t("Salvar")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    e = if (field == "start") e.copy(startedAt = FuzzyDate.EMPTY) else e.copy(completedAt = FuzzyDate.EMPTY)
                    dateField = null
                }) { Text(t("Limpar")) }
            },
        ) { DatePicker(state, showModeToggle = false, title = null, headline = null) }
    }

    if (confirmRemove) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text(t("Remover da lista?")) },
        text = { Text(t("A obra sai da sua lista no AniList, com progresso e nota.")) },
        confirmButton = { TextButton(onClick = { confirmRemove = false; onRemove() }) { Text(t("Remover")) } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(t("Cancelar")) } },
        shape = RoundedCornerShape(6.dp),
    )
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun DateText(d: FuzzyDate, onClick: () -> Unit) {
    Text(
        if (d.isEmpty) "–" else d.format(),
        style = Mono.style(15),
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
    )
}

@Composable
private fun Stepper(value: Int, max: Int?, onChange: (Int) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    val p = AppTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onChange((value - 1).coerceAtLeast(0)) }) { Text("−", style = Mono.style(18), color = p.textSecondary) }
        Text(
            if (max != null && max > 0) "$value/$max" else "$value",
            style = Mono.style(16),
            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { dialog = true }.padding(horizontal = 6.dp, vertical = 4.dp),
        )
        TextButton(onClick = { onChange(if (max != null && max > 0) (value + 1).coerceAtMost(max) else value + 1) }) {
            Text("+", style = Mono.style(18), color = p.accent)
        }
        Spacer(Modifier.width(4.dp))
    }
    if (dialog) NumberDialog(t("Valor"), value, max?.takeIf { it > 0 }, { dialog = false }) { onChange(it); dialog = false }
}


/**
 * Listas personalizadas da entrada: um botão largo com as listas em que a obra está; tocar abre uma folha
 * com uma linha grande por lista (marcar/desmarcar grava na hora) e "Nova lista".
 * [current] null = ainda não sincronizado com esta versão: mostra tudo desmarcado e só grava se a pessoa mexer.
 */
@Composable
fun CustomListsPicker(
    kind: MediaKind, current: List<String>?, onChange: (List<String>) -> Unit, media: dev.viko.listaanimes.domain.Media? = null, inList: Boolean = true,
    /** Desenho próprio do botão (quantas listas marcadas, abrir a folha); sem ele, o cartão grande. */
    trigger: (@Composable (count: Int, open: () -> Unit) -> Unit)? = null,
) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val p = AppTheme.palette
    val profile by remember { c.media.observeCache("profile", dev.viko.listaanimes.data.repo.Profile.serializer()) }
        .collectAsStateWithLifecycleCompat()
    var created by remember { mutableStateOf(listOf<String>()) }
    val names = ((if (kind == MediaKind.ANIME) profile?.animeCustomLists else profile?.mangaCustomLists).orEmpty() + created).distinct()
    val on = current.orEmpty()
    var open by remember { mutableStateOf(false) }
    // Com [media], as listas de curadoria aparecem junto: são as mesmas listas, só marcadas como curadoria na criação.
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)
    val curated = if (media == null) emptyList() else curation?.lists.orEmpty()
    val curatedOn = curated.filter { l -> l.items.any { it.mediaId == media?.id } }.map { it.title }
    val shown = (if (inList) on else emptyList()) + curatedOn
    val total = (if (inList) names.size else 0) + curated.size

    if (trigger != null) {
        trigger(shown.size) { open = true }
        if (open) CustomListsSheet(kind, if (inList) names else emptyList(), on, media, inList, onCreated = { created = created + it }, onChange = onChange, onDismiss = { open = false })
        return
    }
    Spacer(Modifier.height(18.dp))
    Text(t("Listas personalizadas"), style = MaterialTheme.typography.labelLarge, color = p.textSecondary)
    Spacer(Modifier.height(8.dp))
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(shape)
            .background(if (shown.isEmpty()) androidx.compose.ui.graphics.Color.Transparent else p.accent.copy(alpha = 0.10f))
            .border(1.dp, if (shown.isEmpty()) p.divider else p.accent.copy(alpha = 0.5f), shape)
            .clickable { open = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(36.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(p.accent.copy(alpha = 0.16f)),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null, tint = p.accent) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (shown.isEmpty()) {
                Text(t("Adicionar a uma lista"), style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (total == 0) t("Crie listas do seu jeito, como \"Rever\".") else t("{0} listas disponíveis", total),
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                )
            } else {
                Text(shown.joinToString(", "), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(t("Em {0} de {1} listas", shown.size, total.coerceAtLeast(shown.size)), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
        }
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.textTertiary)
    }
    if (open) CustomListsSheet(kind, if (inList) names else emptyList(), on, media, inList, onCreated = { created = created + it }, onChange = onChange, onDismiss = { open = false })
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CustomListsSheet(
    kind: MediaKind, names: List<String>, on: List<String>, media: dev.viko.listaanimes.domain.Media?, inList: Boolean,
    onCreated: (String) -> Unit, onChange: (List<String>) -> Unit, onDismiss: () -> Unit,
) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val p = AppTheme.palette
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val entries by remember(kind) { c.lists.observe(kind) }.collectAsStateWithLifecycle(emptyList())
    val counts = remember(entries) { entries.flatMap { it.entry.customLists.orEmpty() }.groupingBy { it }.eachCount() }
    // Marcações da folha (a obra muda na hora; aqui só para o desenho responder sem esperar a gravação).
    var marked by remember { mutableStateOf(on) }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // Fora da lista do AniList, só dá para usar listas de curadoria (ficam no aparelho).
    var curatedNew by remember { mutableStateOf(!inList) }
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)
    val curated = if (media == null) emptyList() else curation?.lists.orEmpty()
    fun toggleCurated(id: String, inside: Boolean) {
        val m = media ?: return
        scope.launch {
            c.curation.edit(id) { l ->
                if (inside) dev.viko.listaanimes.domain.CurationRules.remove(l, m.id)
                else dev.viko.listaanimes.domain.CurationRules.add(l, dev.viko.listaanimes.domain.CurationRules.snapshot(m))
            }
        }
    }
    fun toggle(n: String) {
        marked = if (n in marked) marked - n else marked + n
        onChange(marked)
    }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.background,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            Text(t("Listas"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                t("Marque as listas em que esta obra entra. Grava na hora."),
                style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(names.size, key = { names[it] }) { i ->
                    val n = names[i]
                    val sel = n in marked
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp)
                            .background(if (sel) p.accent.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { toggle(n) }.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(sel, null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = p.accent))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(n, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(t("{0} obras", counts[n] ?: 0), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                    }
                }
                items(curated.size, key = { "cur-" + curated[it].id }) { i ->
                    val l = curated[i]
                    val sel = l.items.any { it.mediaId == media?.id }
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp)
                            .background(if (sel) p.accent.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { toggleCurated(l.id, sel) }.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(sel, null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = p.accent))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(l.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(t("Curadoria · {0} obras", l.items.size), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                    }
                }
            }
            if (!inList && media != null) Text(
                t("Listas do AniList só aparecem para obras que estão na sua lista."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            if (names.isEmpty() && curated.isEmpty() && !creating) Text(
                t("Nenhuma lista ainda."), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            dev.viko.listaanimes.ui.components.ThinDivider()
            if (creating) Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    newName, { newName = it.take(50); error = null }, singleLine = true, placeholder = { Text(t("Nome da lista")) },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp)) }
                if (media != null) androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clickable(enabled = inList) { curatedNew = !curatedNew },
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t("Lista de curadoria"), style = MaterialTheme.typography.bodyLarge)
                        Text(t("Fica só neste aparelho. Tem descrição, ordem e nota em cada obra."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    androidx.compose.material3.Switch(curatedNew, { curatedNew = it }, enabled = inList)
                }
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                    TextButton(onClick = { creating = false }) { Text(t("Cancelar")) }
                    TextButton(enabled = !busy && newName.isNotBlank() && (curatedNew || newName.trim() !in names), onClick = {
                        val name = newName.trim()
                        busy = true
                        if (curatedNew && media != null) scope.launch {
                            val id = c.curation.create(name, "")
                            c.curation.edit(id) { dev.viko.listaanimes.domain.CurationRules.add(it, dev.viko.listaanimes.domain.CurationRules.snapshot(media)) }
                            creating = false; newName = ""; busy = false
                        } else scope.launch {
                            runCatching { c.lists.setCustomListNames(kind, (names + name).distinct()) }
                                .onSuccess { onCreated(name); marked = (marked + name).distinct(); onChange(marked); creating = false; newName = "" }
                                .onFailure { error = t("Não foi possível criar a lista agora. Precisa de internet.") }
                            busy = false
                        }
                    }) { Text(t("Criar e marcar")) }
                }
            } else androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { creating = true; newName = ""; error = null }.padding(horizontal = 20.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Add, null, tint = p.accent)
                Text(t("Nova lista"), style = MaterialTheme.typography.bodyLarge, color = p.accent, modifier = Modifier.padding(start = 16.dp))
            }
            androidx.compose.material3.Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(52.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = p.accent),
            ) { Text(t("Pronto")) }
        }
    }
}

@Composable
private fun <T> kotlinx.coroutines.flow.Flow<T?>.collectAsStateWithLifecycleCompat(): androidx.compose.runtime.State<T?> =
    collectAsStateWithLifecycle(initialValue = null)
