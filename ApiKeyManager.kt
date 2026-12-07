package com.blurr.voice.utilities

import com.blurr.voice.BuildConfig
import java.util.concurrent.atomic.AtomicInteger

/**
 * A thread-safe, singleton object to manage and rotate a list of API keys.
 * This ensures that every part of the app gets the next key in the sequence.
 */
object ApiKeyManager {

    // Normalize configuration once. Empty entries and whitespace must never be
    // treated as usable credentials.
    private val apiKeys: List<String> = BuildConfig.GEMINI_API_KEYS
        .split(",")
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()

    private val currentIndex = AtomicInteger(0)

    /**
     * Gets the next API key from the list in a circular, round-robin fashion.
     * @return The next API key as a String.
     */
    fun hasConfiguredKeys(): Boolean = apiKeys.isNotEmpty()

    /** Returns a non-secret status suitable for diagnostics and settings UI. */
    fun configurationStatus(): String = if (hasConfiguredKeys()) {
        "Gemini direct access is configured (${apiKeys.size} key(s))."
    } else {
        "No direct Gemini key is configured. Add one in AI settings or configure a proxy."
    }

    fun getNextKeyOrNull(): String? {
        if (apiKeys.isEmpty()) return null

        // Atomic rotation keeps concurrent requests from selecting the same slot
        // unnecessarily and never exposes blank configuration entries.
        val index = currentIndex.getAndIncrement().let { Math.floorMod(it, apiKeys.size) }
        return apiKeys[index]
    }

    /**
     * Compatibility accessor for callers that require a direct Gemini key.
     * Prefer getNextKeyOrNull() when missing credentials should be handled gracefully.
     */
    fun getNextKey(): String = getNextKeyOrNull()
        ?: throw IllegalStateException(configurationStatus())
}