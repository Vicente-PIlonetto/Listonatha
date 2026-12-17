package dev.viko.listaanimes.domain

/** Contas do enquadramento de foto (sem Android, para testar). Coordenadas em pixels da tela. */
object CropMath {
    data class Frame(val x: Float, val y: Float, val w: Float, val h: Float)
    data class Src(val left: Int, val top: Int, val width: Int, val height: Int)

    /** Maior moldura de proporção [aspect] (largura/altura) centrada na área, com [margin] de folga. */
    fun frame(viewW: Float, viewH: Float, aspect: Float, margin: Float): Frame {
        val maxW = viewW - 2 * margin
        val maxH = viewH - 2 * margin
        val w = minOf(maxW, maxH * aspect)
        val h = w / aspect
        return Frame((viewW - w) / 2, (viewH - h) / 2, w, h)
    }

    /** Zoom mínimo: a imagem sempre cobre a moldura inteira (sem faixa vazia). */
    fun minScale(imgW: Float, imgH: Float, frameW: Float, frameH: Float): Float = maxOf(frameW / imgW, frameH / imgH)

    /** Deslocamento máximo para a imagem (já no zoom) não sair de dentro da moldura. */
    fun clampOffset(x: Float, y: Float, scaledW: Float, scaledH: Float, frameW: Float, frameH: Float): Pair<Float, Float> {
        val mx = ((scaledW - frameW) / 2).coerceAtLeast(0f)
        val my = ((scaledH - frameH) / 2).coerceAtLeast(0f)
        return x.coerceIn(-mx, mx) to y.coerceIn(-my, my)
    }

    /** Pedaço da imagem original que aparece na moldura. */
    fun sourceRect(imgW: Int, imgH: Int, scale: Float, offX: Float, offY: Float, frameW: Float, frameH: Float): Src {
        val w = (frameW / scale).toInt().coerceIn(1, imgW)
        val h = (frameH / scale).toInt().coerceIn(1, imgH)
        val cx = imgW / 2f - offX / scale
        val cy = imgH / 2f - offY / scale
        val left = (cx - w / 2f).toInt().coerceIn(0, imgW - w)
        val top = (cy - h / 2f).toInt().coerceIn(0, imgH - h)
        return Src(left, top, w, h)
    }
}
