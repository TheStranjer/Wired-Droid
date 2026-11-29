package zone.thewired.droid.protocol.activitypub.api.entity

import kotlin.test.Test

class InstanceEntityValueTest {
    private val statuses = StatusesConfigEntity(maxCharacters = 1000)
    private val media = MediaConfigEntity(maxMediaAttachments = 6)
    private val polls =
        PollsConfigEntity(maxOptions = 8, maxCharactersPerOption = 80, minExpiration = 600, maxExpiration = 604_800)
    private val configuration =
        InstanceV2ConfigurationEntity(statuses = statuses, mediaAttachments = media, polls = polls)

    @Test
    fun `statuses config has value semantics`() {
        assertValueSemantics(
            full = statuses,
            minimal = StatusesConfigEntity(),
            variants = listOf(statuses.copy(maxCharacters = 500)),
        )
    }

    @Test
    fun `media config has value semantics`() {
        assertValueSemantics(
            full = media,
            minimal = MediaConfigEntity(),
            variants = listOf(media.copy(maxMediaAttachments = 4)),
        )
    }

    @Test
    fun `polls config has value semantics`() {
        assertValueSemantics(
            full = polls,
            minimal = PollsConfigEntity(),
            variants =
                listOf(
                    PollsConfigEntity(maxCharactersPerOption = 80, minExpiration = 600, maxExpiration = 604_800),
                    PollsConfigEntity(maxOptions = 8, minExpiration = 600, maxExpiration = 604_800),
                    PollsConfigEntity(maxOptions = 8, maxCharactersPerOption = 80, maxExpiration = 604_800),
                    PollsConfigEntity(maxOptions = 8, maxCharactersPerOption = 80, minExpiration = 600),
                ),
        )
    }

    @Test
    fun `v1 poll limits have value semantics`() {
        val full =
            PollLimitsV1Entity(maxOptions = 20, maxOptionChars = 200, minExpiration = 0, maxExpiration = 31_536_000)
        assertValueSemantics(
            full = full,
            minimal = PollLimitsV1Entity(),
            variants =
                listOf(
                    PollLimitsV1Entity(maxOptionChars = 200, minExpiration = 0, maxExpiration = 31_536_000),
                    PollLimitsV1Entity(maxOptions = 20, minExpiration = 0, maxExpiration = 31_536_000),
                    PollLimitsV1Entity(maxOptions = 20, maxOptionChars = 200, maxExpiration = 31_536_000),
                    PollLimitsV1Entity(maxOptions = 20, maxOptionChars = 200, minExpiration = 0),
                ),
        )
    }

    @Test
    fun `v2 configuration has value semantics`() {
        assertValueSemantics(
            full = configuration,
            minimal = InstanceV2ConfigurationEntity(),
            variants =
                listOf(
                    InstanceV2ConfigurationEntity(mediaAttachments = media, polls = polls),
                    InstanceV2ConfigurationEntity(statuses = statuses, polls = polls),
                    InstanceV2ConfigurationEntity(statuses = statuses, mediaAttachments = media),
                ),
        )
    }

    @Test
    fun `v2 instance has value semantics`() {
        val full = InstanceV2Entity(configuration = configuration)
        assertValueSemantics(
            full = full,
            minimal = InstanceV2Entity(),
            variants = listOf(full.copy(configuration = InstanceV2ConfigurationEntity())),
        )
    }

    @Test
    fun `v1 instance has value semantics`() {
        val limits = PollLimitsV1Entity(maxOptions = 20)
        val full = InstanceV1Entity(maxTootChars = 5000, configuration = configuration, pollLimits = limits)
        assertValueSemantics(
            full = full,
            minimal = InstanceV1Entity(),
            variants =
                listOf(
                    InstanceV1Entity(configuration = configuration, pollLimits = limits),
                    InstanceV1Entity(maxTootChars = 5000, pollLimits = limits),
                    InstanceV1Entity(maxTootChars = 5000, configuration = configuration),
                ),
        )
    }
}
