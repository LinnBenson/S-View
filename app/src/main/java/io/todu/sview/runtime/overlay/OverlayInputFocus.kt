package io.todu.sview.runtime.overlay

import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.inputmethod.CursorAnchorInfo
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/** 只在编辑期间让系统把按键和返回手势交给悬浮窗。所有回调都在主线程执行。 */
internal class OverlayInputFocus(
    private val root: View,
    private val changeFocusable: (Boolean) -> Unit,
) {
    private var owner: Any? = null
    private var pendingShow: (() -> Unit)? = null
    private var keyboardVisible = false
    private var binding: WebInput? = null
    private val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { focused ->
        if (focused) {
            // 等系统完成输入连接的切换，再转发第一次点击产生的键盘请求。
            root.post { if (root.hasWindowFocus()) showPending() }
        } else {
            release()
        }
    }

    /** 监听根窗口，避免替换 GeckoView 自身的触摸和输入法处理。 */
    fun attach() {
        root.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        root.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) release()
            false
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            if (owner != null && root.hasWindowFocus()) {
                val visible = insets.isVisible(WindowInsetsCompat.Type.ime())
                // 返回手势收起键盘后，网页的输入框可能仍保持 DOM 焦点。
                if (keyboardVisible && !visible) release()
                keyboardVisible = visible
            }
            insets
        }
    }

    fun request(editor: Any, show: () -> Unit) {
        owner = editor
        pendingShow = show
        changeFocusable(true)
        if (root.hasWindowFocus()) showPending()
    }

    private fun showPending() {
        val show = pendingShow ?: return
        pendingShow = null
        show()
    }

    /** 旧输入框的延迟失焦不能取消新输入框的请求。 */
    fun release(editor: Any? = owner) {
        if (owner == null || owner !== editor) return
        owner = null
        pendingShow = null
        keyboardVisible = false
        changeFocusable(false)
    }

    fun bind(view: GeckoView, session: GeckoSession) {
        binding?.let { unbind(it.view) }
        val input = WebInput(view, session, session.textInput.delegate)
        binding = input
        session.textInput.setDelegate(input)
    }

    fun unbind(view: GeckoView) {
        val input = binding?.takeIf { it.view === view } ?: return
        binding = null
        input.session.textInput.setDelegate(input.original)
        release(input)
    }

    fun detach() {
        binding?.let { unbind(it.view) }
        release()
        root.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
        root.setOnTouchListener(null)
        ViewCompat.setOnApplyWindowInsetsListener(root, null)
    }

    /** 保留 Gecko 对选区、拼写、组合输入和光标位置的处理。 */
    private inner class WebInput(
        val view: GeckoView,
        val session: GeckoSession,
        val original: GeckoSession.TextInputDelegate,
    ) : GeckoSession.TextInputDelegate {
        // Gecko 接口的 Java 默认方法为空，Kotlin 的 by 委托不会自动转发它们。
        override fun restartInput(session: GeckoSession, reason: Int) =
            original.restartInput(session, reason)

        override fun updateSelection(session: GeckoSession, start: Int, end: Int, composingStart: Int, composingEnd: Int) =
            original.updateSelection(session, start, end, composingStart, composingEnd)

        override fun updateExtractedText(session: GeckoSession, request: ExtractedTextRequest, text: ExtractedText) =
            original.updateExtractedText(session, request, text)

        override fun updateCursorAnchorInfo(session: GeckoSession, info: CursorAnchorInfo) =
            original.updateCursorAnchorInfo(session, info)


        override fun showSoftInput(session: GeckoSession) {
            if (binding !== this || !view.isShown) return
            view.requestFocus()
            val needsConnection = !root.hasWindowFocus()
            request(this) {
                if (needsConnection) original.restartInput(session, GeckoSession.TextInputDelegate.RESTART_REASON_FOCUS)
                original.showSoftInput(session)
            }
        }

        override fun hideSoftInput(session: GeckoSession) {
            if (owner !== this) return
            original.hideSoftInput(session)
            release(this)
        }
    }
}
