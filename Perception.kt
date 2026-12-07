package com.blurr.voice.v2.perception

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.blurr.voice.RawScreenData
import com.blurr.voice.api.Eyes
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async

/**
 * Observes the current Android screen and turns its accessibility hierarchy
 * into a compact, context-rich description for the agent.
 */
@RequiresApi(Build.VERSION_CODES.R)
class Perception(
    private val eyes: Eyes,
    private val semanticParser: SemanticParser
) {

    suspend fun analyze(previousState: Set<String>? = null, all: Boolean? = false): ScreenAnalysis {
        return coroutineScope {
            val rawDataDeferred = async {
                if (all == true) eyes.getAllRawScreenData() else eyes.getRawScreenData()
            }
            val keyboardStatusDeferred = async { eyes.getKeyBoardStatus() }
            val currentActivityDeferred = async { eyes.getCurrentActivityName() }

            val rawTree = rawDataDeferred.await() ?: RawScreenData(null, 0, 0, 0, 0)
            val isKeyboardOpen = keyboardStatusDeferred.await()
            val activityName = currentActivityDeferred.await().ifBlank { "Unknown" }
            val rootNode = rawTree.rootNode

            val screenContext = buildString {
                appendLine("[Screen context]")
                appendLine("Foreground activity: $activityName")
                if (rawTree.screenWidth > 0 && rawTree.screenHeight > 0) {
                    appendLine("Screen size: ${rawTree.screenWidth} x ${rawTree.screenHeight} pixels")
                } else {
                    appendLine("Screen size: unavailable")
                }
                appendLine("Keyboard: ${if (isKeyboardOpen) "open" else "closed"}")
                appendLine("Scrollable content above: ${if (rawTree.pixelsAbove > 0) "yes (${rawTree.pixelsAbove} px)" else "no/unknown"}")
                appendLine("Scrollable content below: ${if (rawTree.pixelsBelow > 0) "yes (${rawTree.pixelsBelow} px)" else "no/unknown"}")
            }

            if (rootNode == null) {
                Log.w("Perception", "Accessibility hierarchy unavailable for activity=$activityName")
                return@coroutineScope ScreenAnalysis(
                    uiRepresentation = "$screenContext\nAccessibility hierarchy unavailable. The app may block accessibility inspection, or its screen may still be loading.",
                    isKeyboardOpen = isKeyboardOpen,
                    activityName = activityName,
                    elementMap = emptyMap(),
                    scrollUp = rawTree.pixelsAbove,
                    scrollDown = rawTree.pixelsBelow
                )
            }

            val (parsedUi, elementMap) = semanticParser.parseNodeTree(
                rootNode,
                previousState,
                rawTree.screenWidth,
                rawTree.screenHeight
            )

            val pagePosition = buildString {
                if (rawTree.pixelsAbove > 0) {
                    appendLine("More content exists above (${rawTree.pixelsAbove} pixels).")
                } else {
                    appendLine("No known content above the current view.")
                }
                if (rawTree.pixelsBelow > 0) {
                    appendLine("More content exists below (${rawTree.pixelsBelow} pixels).")
                } else {
                    appendLine("No known content below the current view.")
                }
            }

            val visibleElements = parsedUi.ifBlank {
                "No readable or interactive accessibility elements were exposed by this screen."
            }

            val fullDescription = buildString {
                append(screenContext)
                appendLine("Interactive elements detected: ${elementMap.size}")
                appendLine()
                appendLine("[Page position]")
                append(pagePosition)
                appendLine()
                appendLine("[Visible screen elements]")
                append(visibleElements)
            }.trim()

            ScreenAnalysis(
                uiRepresentation = fullDescription,
                isKeyboardOpen = isKeyboardOpen,
                activityName = activityName,
                elementMap = elementMap,
                scrollUp = rawTree.pixelsAbove,
                scrollDown = rawTree.pixelsBelow
            )
        }
    }
}
