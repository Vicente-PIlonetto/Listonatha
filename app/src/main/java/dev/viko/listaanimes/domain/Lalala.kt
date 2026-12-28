package dev.viko.listaanimes.domain

import kotlin.math.PI
import kotlin.math.sin

/**
 * Abertura rara com a Mimi cantando. A música é a do meme, tocada pelo player do YouTube (nada dela vem no app);
 * sem internet, ou se o vídeo sair do ar, toca a melodia gerada aqui.
 */
object Lalala {
    /** Uma chance em 10.000 (0,01%) a cada abertura. */
    const val ODDS = 10_000
    private const val ALWAYS = "ratoaquatico"

    const val VIDEO = "ACgZ1Dx7_Ek"
    /** O vídeo tem 20 s; passou disto, a abertura fecha sozinha. */
    const val VIDEO_MAX_MS = 25_000L
    /** Tempo para o vídeo começar antes de trocar pela melodia. */
    const val VIDEO_WAIT_MS = 6_000L

    /** Página do player oficial; avisa o app por `Lalala.playing()`, `Lalala.ended()` e `Lalala.failed()`. */
    fun page(origin: String): String = """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin"><style>html,body,#p{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style></head>
<body><div id="p"></div><script>
function onYouTubeIframeAPIReady(){new YT.Player('p',{width:'100%',height:'100%',videoId:'$VIDEO',
playerVars:{autoplay:1,playsinline:1,controls:0,rel:0,fs:0,origin:'$origin'},
events:{onReady:function(e){e.target.playVideo()},onError:function(){Lalala.failed()},
onStateChange:function(e){if(e.data===1)Lalala.playing();if(e.data===0)Lalala.ended()}}})}
</script><script src="https://www.youtube.com/iframe_api" onerror="Lalala.failed()"></script></body></html>"""

    fun isAlways(name: String?): Boolean = name?.lowercase() == ALWAYS
    fun plays(always: Boolean, roll: Int): Boolean = always || roll == 0

    data class Note(val word: String, val startMs: Int, val ms: Int, val hz: Double) { val pi get() = word == "PI" }

    /** Quatro "la" balançando e quatro "pi" agudos e curtos, duas vezes. */
    val notes: List<Note> = buildList {
        var at = 120
        listOf(listOf(523.25, 587.33, 659.25, 587.33), listOf(587.33, 659.25, 783.99, 659.25)).forEach { la ->
            la.forEach { add(Note("LA", at, 190, it)); at += 210 }
            repeat(4) { i -> add(Note("PI", at, 95, if (i % 2 == 0) 1567.98 else 1318.51)); at += 140 }
            at += 60
        }
    }
    val totalMs: Int = notes.last().let { it.startMs + it.ms } + 300

    /** Som em 16 bits, mono. "La" é macio e com vibrato; "pi" é um apito. */
    fun pcm(rate: Int): ShortArray {
        val out = ShortArray((rate.toLong() * totalMs / 1000).toInt())
        notes.forEach { n ->
            val from = (rate.toLong() * n.startMs / 1000).toInt()
            val len = (rate.toLong() * n.ms / 1000).toInt()
            for (i in 0 until len) {
                val s = i.toDouble() / rate
                val x = i.toDouble() / len
                // Entra e sai suave, para não estalar.
                val env = minOf(1.0, x / 0.08, (1 - x) / 0.25)
                val phase = 2 * PI * n.hz * s
                val v = if (n.pi) sin(phase) * 0.8 + sin(phase * 2) * 0.2
                else sin(phase + 0.25 * sin(2 * PI * 6 * s)) * 0.7 + sin(phase * 2) * 0.2 + sin(phase * 3) * 0.1
                out[from + i] = (v * env * 14_000).toInt().toShort()
            }
        }
        return out
    }
}
