package dev.viko.listaanimes.domain

import dev.viko.listaanimes.i18n.t

/** Texto da barra "Desfazer" depois de uma mudança rápida na lista. null = nada mudou. */
object UndoText {
    fun label(before: ListEntry?, after: ListEntry): String? = when {
        before == null -> t("Adicionado como {0}", after.status.label(after.kind))
        before.status != after.status -> t("Marcado como {0}", after.status.label(after.kind))
        before.progress != after.progress ->
            if (after.kind == MediaKind.ANIME) t("Ep. {0} marcado", after.progress) else t("Cap. {0} marcado", after.progress)
        else -> null
    }

    /** Só desfaz se a entrada ainda é a que a mudança deixou (outra edição, sync ou nota depois disso cancela o desfazer). */
    fun stillApplies(after: ListEntry, current: ListEntry?): Boolean =
        current != null && current.copy(updatedAt = 0, entryId = null) == after.copy(updatedAt = 0, entryId = null)
}
