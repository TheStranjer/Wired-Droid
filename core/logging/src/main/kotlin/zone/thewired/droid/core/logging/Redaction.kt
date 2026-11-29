package zone.thewired.droid.core.logging

/** Replaces tokens and other secrets in free text so they never reach the log. */
public object Redaction {
    private const val REDACTED = "[redacted]"

    /** The replacement that keeps the matched prefix (group 1) and swaps the secret. */
    private const val KEEP_PREFIX = """$1$REDACTED"""

    /** The replacement that keeps the matched JSON member (group 1) and swaps its quoted value. */
    private const val KEEP_QUOTED = """$1"$REDACTED""""

    /** Each pattern paired with the replacement that keeps its non-secret prefix (group 1). */
    private val RULES: List<Pair<Regex, String>> =
        listOf(
            Regex("""(Authorization\s*:\s*Bearer\s+)\S+""", RegexOption.IGNORE_CASE) to KEEP_PREFIX,
            Regex("""(\bBearer\s+)\S+""", RegexOption.IGNORE_CASE) to KEEP_PREFIX,
            Regex(
                """\b((?:access_token|code|client_secret|code_verifier|password)=)[^&\s"]+""",
                RegexOption.IGNORE_CASE,
            ) to KEEP_PREFIX,
            Regex(
                """("(?:access_token|refresh_token|client_secret|code_verifier|password)"\s*:\s*)"(?:[^"\\]|\\.)*"""",
                RegexOption.IGNORE_CASE,
            ) to KEEP_QUOTED,
            Regex("""(Sec-WebSocket-Protocol\s*:\s*)[^\r\n]+""", RegexOption.IGNORE_CASE) to KEEP_PREFIX,
        )

    /** Returns [text] with every known secret replaced by `[redacted]`; text without secrets is unchanged. */
    public fun redact(text: String): String =
        RULES.fold(text) { acc, (pattern, replacement) -> pattern.replace(acc, replacement) }
}
