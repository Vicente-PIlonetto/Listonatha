package dev.viko.listaanimes.domain

/** Texto do relatório de erros enviado por email (sem token nem dados da lista: só o que ajuda a achar o bug). */
object CrashReport {
    data class Info(
        val appVersion: String,
        val versionCode: Int,
        val android: String,
        val sdk: Int,
        val device: String,
        val language: String,
        val theme: String,
        val accent: String,
        val user: String?,
    )

    fun subject(appVersion: String, crashed: Boolean): String =
        "Listonatha $appVersion: " + if (crashed) "crash" else "relatório"

    /** Corpo: o que a pessoa contou (se contou), o aparelho e, se houve, o erro. */
    fun body(info: Info, crash: String?, note: String = ""): String = buildString {
        if (note.isNotBlank()) { appendLine(note.trim()); appendLine() }
        appendLine("App: ${info.appVersion} (${info.versionCode})")
        appendLine("Android: ${info.android} (SDK ${info.sdk})")
        appendLine("Aparelho: ${info.device}")
        appendLine("Idioma: ${info.language}")
        appendLine("Tema: ${info.theme} / ${info.accent}")
        info.user?.let { appendLine("AniList: $it") }
        if (crash != null) {
            appendLine()
            appendLine("--- crash ---")
            appendLine(crash.trim())
        }
    }

    /** O app de email recusa textos enormes: corta e avisa que o resto está no anexo. */
    fun clip(text: String, max: Int = 30_000): String =
        if (text.length <= max) text else text.take(max) + "\n[…] (completo no anexo)"

    /** O que é gravado na hora do crash: quando, em qual tela/thread e a pilha completa. */
    fun crashText(whenIso: String, thread: String, stack: String): String = "Quando: $whenIso\nThread: $thread\n\n$stack"
}
