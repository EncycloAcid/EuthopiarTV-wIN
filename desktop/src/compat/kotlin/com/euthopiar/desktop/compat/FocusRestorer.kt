@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")

package com.euthopiar.desktop.compat

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusPropertiesModifierNode
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.pinFocusedChild
import androidx.compose.ui.focus.restoreFocusedChild
import androidx.compose.ui.focus.saveFocusedChild
import androidx.compose.ui.layout.PinnableContainer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo

/**
 * Modifier.focusRestorer that tolerates a stale pin. In Compose 1.7 the pinned lazy item can be
 * released by the list before the restorer releases it, so a mouse click inside a restoring
 * row/grid throws ("Release should only be called once") and the click is lost.
 * Shared code's focusRestorer import is pointed here by the build.
 */
fun Modifier.focusRestorer(onRestoreFailed: (() -> FocusRequester)? = null): Modifier =
    this then FixedFocusRestorerElement(onRestoreFailed)

private data class FixedFocusRestorerElement(val onRestoreFailed: (() -> FocusRequester)?) :
    ModifierNodeElement<FixedFocusRestorerNode>() {
    override fun create() = FixedFocusRestorerNode(onRestoreFailed)
    override fun update(node: FixedFocusRestorerNode) { node.onRestoreFailed = onRestoreFailed }
    override fun InspectorInfo.inspectableProperties() { name = "focusRestorer" }
}

private class FixedFocusRestorerNode(var onRestoreFailed: (() -> FocusRequester)?) :
    Modifier.Node(), CompositionLocalConsumerModifierNode, FocusPropertiesModifierNode, FocusRequesterModifierNode {

    private var pinnedHandle: PinnableContainer.PinnedHandle? = null

    private val onExit: (FocusDirection) -> FocusRequester = {
        saveFocusedChild()
        releasePin()
        pinnedHandle = pinFocusedChild()
        FocusRequester.Default
    }

    private val onEnter: (FocusDirection) -> FocusRequester = {
        // Release first: restoreFocusedChild() can re-enter this node.
        releasePin()
        if (restoreFocusedChild()) FocusRequester.Cancel
        else onRestoreFailed?.invoke() ?: FocusRequester.Default
    }

    override fun applyFocusProperties(focusProperties: FocusProperties) {
        focusProperties.enter = onEnter
        focusProperties.exit = onExit
    }

    private fun releasePin() {
        val handle = pinnedHandle ?: return
        pinnedHandle = null
        // Already released when the lazy layout disposed or recycled the item.
        runCatching { handle.release() }
    }

    override fun onDetach() {
        releasePin()
        super.onDetach()
    }
}
