package com.blurr.voice.utilities

import android.content.Context
import com.blurr.voice.api.TTSVoice

object VoicePreferenceManager {
    // FIX: Changed PREFS_NAME to match SettingsActivity for consistency.
    // This ensures both read/write to the same preferences file.
    private const val PREFS_NAME = "BlurrSettings" // THIS LINE WAS CHANGED

    private const val KEY_SELECTED_VOICE = "selected_voice"
    private const val KEY_SPEECH_RATE = "jarvis_speech_rate"
    private const val KEY_SPEECH_PITCH = "jarvis_speech_pitch"

    /** Native Android TTS rate. Values are clamped to keep speech understandable. */
    fun getSpeechRate(context: Context): Float = context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getFloat(KEY_SPEECH_RATE, 1.0f)
        .coerceIn(0.75f, 1.25f)

    fun saveSpeechRate(context: Context, rate: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_SPEECH_RATE, rate.coerceIn(0.75f, 1.25f))
            .apply()
    }

    /** Native Android TTS pitch. Values are clamped to avoid extreme voice changes. */
    fun getSpeechPitch(context: Context): Float = context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getFloat(KEY_SPEECH_PITCH, 1.0f)
        .coerceIn(0.85f, 1.15f)

    fun saveSpeechPitch(context: Context, pitch: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_SPEECH_PITCH, pitch.coerceIn(0.85f, 1.15f))
            .apply()
    }

    fun getSelectedVoice(context: Context): TTSVoice {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Ensure this default also matches your intended default (CHIRP_PUCK)
        val selectedVoiceName = sharedPreferences.getString(KEY_SELECTED_VOICE, TTSVoice.CHIRP_UK_CHARON.name)

        return TTSVoice.valueOf(selectedVoiceName ?: TTSVoice.CHIRP_UK_CHARON.name)
    }

    fun saveSelectedVoice(context: Context, voice: TTSVoice) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit()
            .putString(KEY_SELECTED_VOICE, voice.name)
            .apply()
    }
}