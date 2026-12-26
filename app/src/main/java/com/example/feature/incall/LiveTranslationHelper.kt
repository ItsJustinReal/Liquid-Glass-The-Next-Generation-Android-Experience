package com.example.feature.incall

import java.util.Locale

data class TranslationEntry(
    val id: Long,
    val original: String,
    val translated: String,
    val targetLang: TranslationLanguage
)

enum class TranslationLanguage(val displayName: String, val locale: Locale) {
    ENGLISH("English", Locale.US),
    SPANISH("Spanish", Locale("es", "ES")),
    FRENCH("French", Locale.FRANCE),
    GERMAN("German", Locale.GERMANY),
    ROMANIAN("Romanian", Locale("ro", "RO")),
    RUSSIAN("Russian", Locale("ru", "RU")),
    ITALIAN("Italian", Locale.ITALY)
}

/**
 * Lightweight on-device phrase translator paired with Android SpeechRecognizer + TextToSpeech
 * so Live Translation works instantly with zero API keys or setup blockers.
 */
object OnDevicePhraseTranslator {

    private val dictionary: Map<String, Map<TranslationLanguage, String>> = mapOf(
        "hello" to mapOf(
            TranslationLanguage.ENGLISH to "Hello",
            TranslationLanguage.SPANISH to "Hola",
            TranslationLanguage.FRENCH to "Bonjour",
            TranslationLanguage.GERMAN to "Hallo",
            TranslationLanguage.ROMANIAN to "Salut",
            TranslationLanguage.RUSSIAN to "Привет",
            TranslationLanguage.ITALIAN to "Ciao"
        ),
        "hi" to mapOf(
            TranslationLanguage.ENGLISH to "Hi",
            TranslationLanguage.SPANISH to "Hola",
            TranslationLanguage.FRENCH to "Salut",
            TranslationLanguage.GERMAN to "Hallo",
            TranslationLanguage.ROMANIAN to "Bună",
            TranslationLanguage.RUSSIAN to "Привет",
            TranslationLanguage.ITALIAN to "Ciao"
        ),
        "thank you" to mapOf(
            TranslationLanguage.ENGLISH to "Thank you",
            TranslationLanguage.SPANISH to "Gracias",
            TranslationLanguage.FRENCH to "Merci",
            TranslationLanguage.GERMAN to "Danke",
            TranslationLanguage.ROMANIAN to "Mulțumesc",
            TranslationLanguage.RUSSIAN to "Спасибо",
            TranslationLanguage.ITALIAN to "Grazie"
        ),
        "please hold" to mapOf(
            TranslationLanguage.ENGLISH to "Please hold a moment",
            TranslationLanguage.SPANISH to "Por favor, espere un momento",
            TranslationLanguage.FRENCH to "Veuillez patienter un instant",
            TranslationLanguage.GERMAN to "Bitte warten Sie einen Moment",
            TranslationLanguage.ROMANIAN to "Vă rog așteptați un moment",
            TranslationLanguage.RUSSIAN to "Пожалуйста, подождите минуту",
            TranslationLanguage.ITALIAN to "Per favore attenda un momento"
        ),
        "one moment" to mapOf(
            TranslationLanguage.ENGLISH to "One moment please",
            TranslationLanguage.SPANISH to "Un momento por favor",
            TranslationLanguage.FRENCH to "Un instant s'il vous plaît",
            TranslationLanguage.GERMAN to "Einen Moment bitte",
            TranslationLanguage.ROMANIAN to "Un moment vă rog",
            TranslationLanguage.RUSSIAN to "Одну минуту, пожалуйста",
            TranslationLanguage.ITALIAN to "Un momento per favore"
        ),
        "how are you" to mapOf(
            TranslationLanguage.ENGLISH to "How are you?",
            TranslationLanguage.SPANISH to "¿Cómo estás?",
            TranslationLanguage.FRENCH to "Comment allez-vous ?",
            TranslationLanguage.GERMAN to "Wie geht es Ihnen?",
            TranslationLanguage.ROMANIAN to "Ce mai faci?",
            TranslationLanguage.RUSSIAN to "Как дела?",
            TranslationLanguage.ITALIAN to "Come stai?"
        ),
        "i will call you back" to mapOf(
            TranslationLanguage.ENGLISH to "I will call you back",
            TranslationLanguage.SPANISH to "Te devolveré la llamada",
            TranslationLanguage.FRENCH to "Je vous rappellerai",
            TranslationLanguage.GERMAN to "Ich rufe Sie zurück",
            TranslationLanguage.ROMANIAN to "Te sun înapoi",
            TranslationLanguage.RUSSIAN to "Я вам перезвоню",
            TranslationLanguage.ITALIAN to "Ti richiamo"
        ),
        "goodbye" to mapOf(
            TranslationLanguage.ENGLISH to "Goodbye",
            TranslationLanguage.SPANISH to "Adiós",
            TranslationLanguage.FRENCH to "Au revoir",
            TranslationLanguage.GERMAN to "Auf Wiedersehen",
            TranslationLanguage.ROMANIAN to "La revedere",
            TranslationLanguage.RUSSIAN to "До свидания",
            TranslationLanguage.ITALIAN to "Arrivederci"
        ),
        "yes" to mapOf(
            TranslationLanguage.ENGLISH to "Yes",
            TranslationLanguage.SPANISH to "Sí",
            TranslationLanguage.FRENCH to "Oui",
            TranslationLanguage.GERMAN to "Ja",
            TranslationLanguage.ROMANIAN to "Da",
            TranslationLanguage.RUSSIAN to "Да",
            TranslationLanguage.ITALIAN to "Sì"
        ),
        "no" to mapOf(
            TranslationLanguage.ENGLISH to "No",
            TranslationLanguage.SPANISH to "No",
            TranslationLanguage.FRENCH to "Non",
            TranslationLanguage.GERMAN to "Nein",
            TranslationLanguage.ROMANIAN to "Nu",
            TranslationLanguage.RUSSIAN to "Нет",
            TranslationLanguage.ITALIAN to "No"
        )
    )

    val quickPhrases = listOf(
        "Hello",
        "One moment",
        "Please hold",
        "How are you",
        "Thank you",
        "I will call you back",
        "Goodbye"
    )

    fun translate(input: String, target: TranslationLanguage): String {
        val cleaned = input.trim().lowercase(Locale.US).trimEnd('.', '?', '!')
        dictionary[cleaned]?.get(target)?.let { return it }

        // Word-by-word lookup fallback for common greetings/replies
        val match = dictionary.entries.firstOrNull { cleaned.contains(it.key) }
        if (match != null) {
            return match.value[target] ?: input.trim()
        }
        return "[${target.displayName}] ${input.trim()}"
    }
}
