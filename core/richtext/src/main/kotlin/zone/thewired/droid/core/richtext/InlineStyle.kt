package zone.thewired.droid.core.richtext

/** How a run of inline text is set. */
public enum class InlineStyle {
    /** Heavier weight: `strong`, `b`. */
    Bold,

    /** Slanted: `em`, `i`. */
    Italic,

    /** Underlined: `u`. */
    Underline,

    /** Struck through: `del`, `s`. */
    Strikethrough,

    /** Inline code in the monospace face: `code`. */
    Code,
}
