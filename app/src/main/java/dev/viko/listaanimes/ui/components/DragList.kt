package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.CurationRules
import dev.viko.listaanimes.domain.DragSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Reordenar uma LazyColumn arrastando pela alça. O gesto fica na lista, não na linha: a linha arrastada muda de lugar
 * a cada troca, e um gesto preso a ela era cancelado no meio (soltava a cada posição).
 * [firstItem] é o índice, na LazyColumn, do primeiro item que se move (depois do cabeçalho).
 */
@Stable
class DragListState(private val list: LazyListState, private val firstItem: Int, private val scope: CoroutineScope) {
    /** Chave da linha na mão, ou encaixando depois de solta. */
    var dragging by mutableStateOf<Any?>(null)
        private set
    /** Topo da linha arrastada, na área visível da lista. */
    private var top by mutableFloatStateOf(0f)
    private var held = false
    private var settling: Job? = null

    /** Quanto desenhar a linha fora do lugar dela na lista; lido no desenho, sem recompor. */
    fun offset(key: Any): Float = if (key != dragging) 0f else info(key)?.let { top - it.offset } ?: 0f

    private fun info(key: Any?) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    internal fun startAt(y: Float): Boolean {
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index >= firstItem && y >= it.offset && y < it.offset + it.size } ?: return false
        settling?.cancel()
        dragging = item.key; top = item.offset.toFloat(); held = true
        return true
    }

    internal fun dragBy(dy: Float, onMove: (Int, Int) -> Unit) { top += dy; swap(onMove) }

    private fun swap(onMove: (Int, Int) -> Unit) {
        val me = info(dragging) ?: return
        val slots = list.layoutInfo.visibleItemsInfo.filter { it.index >= firstItem }.map { DragSlot(it.index - firstItem, it.offset, it.size) }
        val from = me.index - firstItem
        val to = CurationRules.dragTarget(slots, from, top, me.size)
        if (to == from) return
        // A lista se ancora na primeira linha visível: se ela troca de lugar, a rolagem pularia junto.
        val first = list.firstVisibleItemIndex
        if (me.index == first || to + firstItem == first) list.requestScrollToItem(first, list.firstVisibleItemScrollOffset)
        onMove(from, to)
    }

    internal fun release() {
        held = false
        val key = dragging ?: return
        // Encaixa do ponto em que foi solta, em vez de pular para o lugar.
        settling = scope.launch {
            withFrameNanos { }
            val target = info(key)
            if (target != null) Animatable(top).animateTo(target.offset.toFloat()) { top = value }
            dragging = null
        }
    }

    /** Perto das bordas a lista rola sozinha, mais rápido quanto mais perto. */
    internal suspend fun autoScroll(edge: Float, onMove: () -> (Int, Int) -> Unit) {
        while (held) {
            withFrameNanos { }
            val me = info(dragging) ?: continue
            val layout = list.layoutInfo
            val over = (top + me.size) - (layout.viewportEndOffset - edge)
            val under = (layout.viewportStartOffset + edge) - top
            val step = when { over > 0 -> over; under > 0 -> -under; else -> 0f }.coerceIn(-edge, edge) / edge * 18f
            if (step != 0f && list.scrollBy(step) != 0f) swap(onMove())
        }
    }
}

@Composable
fun rememberDragListState(list: LazyListState, firstItem: Int, onMove: (Int, Int) -> Unit): DragListState {
    val scope = rememberCoroutineScope()
    val state = remember(list, firstItem) { DragListState(list, firstItem, scope) }
    val move by rememberUpdatedState(onMove)
    val edge = with(LocalDensity.current) { 72.dp.toPx() }
    LaunchedEffect(state.dragging) { if (state.dragging != null) state.autoScroll(edge) { move } }
    return state
}

/** Liga o arraste: só começa dentro da faixa das alças, à esquerda ([handle] de largura); o resto da linha rola normalmente. */
@Composable
fun Modifier.dragToReorder(state: DragListState, handle: Dp, onMove: (Int, Int) -> Unit, onDrop: () -> Unit): Modifier {
    val move by rememberUpdatedState(onMove)
    val drop by rememberUpdatedState(onDrop)
    return pointerInput(state) {
        awaitEachGesture {
            // Passe inicial: a lista vê o toque antes das linhas e da rolagem.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.position.x > handle.toPx() || !state.startAt(down.position.y)) return@awaitEachGesture
            down.consume()
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    val dy = change.position.y - change.previousPosition.y
                    change.consume()
                    if (!change.pressed) break
                    if (dy != 0f) state.dragBy(dy) { a, b -> move(a, b) }
                }
            } finally {
                state.release()
                drop()
            }
        }
    }
}
