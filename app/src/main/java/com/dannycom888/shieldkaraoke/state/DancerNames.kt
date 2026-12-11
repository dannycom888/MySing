package com.dannycom888.shieldkaraoke.state

import com.dannycom888.shieldkaraoke.i18n.UiLang

/**
 * The one place dancer display names are resolved (v1.0.21).
 *
 * The host can rename the six dancers on the TV admin page —
 * friends come over, their names go on the dancers. A custom name
 * lives in [Prefs] per dancer key and wins in EVERY language: a
 * person's name is not translated. With no custom name the
 * bilingual defaults in [DancerKeys] apply, exactly as before.
 *
 * What is stored per orderer elsewhere (the dancer *selection*,
 * `Prefs.dancerSelections`) holds dancer KEYS, never names, so a
 * rename cannot disturb anyone's pick — it only changes how the
 * picked key is labelled.
 */
object DancerNames {

    /** Name length cap, in characters — the TV edit box enforces
     *  the same limit while typing. */
    const val MAX_NAME_LENGTH = 10

    /**
     * Clean a name typed on the TV (or read back from storage):
     * trim, drop control characters (including the storage
     * separator U+0001 and newlines) and angle brackets — a name
     * is rendered as text on the TV and injected into the phone
     * page, so markup characters have no business in it — then
     * cap at [MAX_NAME_LENGTH] characters without splitting a
     * surrogate pair. Null when nothing usable remains: an empty
     * name is never stored, callers fall back to the current name.
     */
    fun sanitize(raw: String?): String? {
        if (raw == null) return null
        val cleaned = raw.filter { it.code >= 0x20 && it.code != 0x7F && it != '<' && it != '>' }.trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.codePointCount(0, cleaned.length) > MAX_NAME_LENGTH) {
            cleaned.substring(0, cleaned.offsetByCodePoints(0, MAX_NAME_LENGTH))
        } else {
            cleaned
        }
    }

    /**
     * The name to show for dancer [key] in [lang]: the custom name
     * when one is set (verbatim, in both languages), otherwise the
     * default stage name for the language. Unknown / null keys
     * resolve as the default dancer, like everywhere else.
     */
    fun display(key: String?, lang: UiLang, customNames: Map<String, String>): String {
        // Name resolution keys off the NAME TABLE, not the
        // selectable roster: since v1.1.0 only Amy can be
        // picked, but a legacy entry or rename naming another
        // dancer still shows her own name (DancerKeys.isKnown).
        val validKey = if (DancerKeys.isKnown(key)) key!! else DancerKeys.DEFAULT
        val custom = sanitize(customNames[validKey])
        if (custom != null) return custom
        return if (lang == UiLang.EN) DancerKeys.labelEn(validKey) else DancerKeys.label(validKey)
    }

    /**
     * The default name the admin rename list may annotate a
     * row with ("默认：X"), or null when no annotation should
     * show (v1.1.10). The note exists so a host who renamed a
     * dancer can still see her factory name — but it must only
     * appear when the name on the row actually DIFFERS from
     * that default. Before v1.1.10 the row keyed the note off
     * the mere presence of a stored custom entry, so a stored
     * entry equal to the default itself (the rename dialog is
     * prefilled and saves verbatim — open it, change nothing,
     * save) produced a redundant note that merely repeated
     * the displayed name （秀颖's row showed 默认：秀颖 next to
     * 秀颖， while Amy's and Hannah's rows showed nothing).
     */
    fun defaultNameNote(key: String?, lang: UiLang, customNames: Map<String, String>): String? {
        val current = display(key, lang, customNames)
        val default = display(key, lang, emptyMap())
        return if (current != default) default else null
    }
}
