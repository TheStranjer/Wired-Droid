package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.feature.admin.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests which tabs and rows show, and which rows can be edited. */
class ConfigTabTest {
    /** The fields the test tabs show. */
    private enum class Field(
        override val kind: ConfigKind,
    ) : ConfigField {
        Name(ConfigKind.Text),
        Open(ConfigKind.Flag),
        Invite(ConfigKind.Flag),
        Crawl(ConfigKind.Whole),
        Mode(ConfigKind.Choice),
    }

    /** A row that depends on nothing. */
    private val name = ConfigRow(Field.Name, R.string.admin_config_pair_name)

    /** A row that needs the open switch off. */
    private val invite =
        ConfigRow(
            field = Field.Invite,
            label = R.string.admin_config_pair_reason,
            parent = Field.Open,
            isParentInverted = true,
        )

    /** A tab any account may see. */
    private val general =
        ConfigTab(
            title = R.string.admin_section_users,
            rows = listOf(name, ConfigRow(Field.Open, R.string.admin_config_pair_domain), invite),
        )

    /** A tab only an account that may crawl peers sees. */
    private val crawling =
        ConfigTab(
            title = R.string.admin_section_relays,
            rows = listOf(ConfigRow(Field.Crawl, R.string.admin_config_pair_pattern)),
            capability = Capability.AdminPeerCrawl,
        )

    /** Both tabs. */
    private val tabs = listOf(general, crawling)

    /** An account that may crawl peers. */
    private val crawler = Capabilities(setOf(Capability.AdminPeerCrawl))

    /** A loaded config with every field; the open switch is on. */
    private val loaded = ConfigUiState(snapshot = ConfigSamples.snapshot(Field.entries), isLoading = false)

    /** The fields of each tab that shows when the server answers [fields] to an account with [capabilities]. */
    private fun shown(
        fields: List<Field>,
        capabilities: Capabilities = crawler,
    ): List<List<ConfigField>> =
        tabs
            .visibleFor(ConfigSamples.snapshot(fields), capabilities)
            .map { tab -> tab.rows.map { it.field } }

    @Test
    fun `a tab keeps only the rows the server answered`() {
        assertEquals(listOf(listOf<ConfigField>(Field.Name, Field.Open)), shown(listOf(Field.Name, Field.Open)))
    }

    @Test
    fun `a tab without answered rows is hidden`() {
        assertEquals(listOf(listOf<ConfigField>(Field.Crawl)), shown(listOf(Field.Crawl)))
        assertEquals(emptyList<List<ConfigField>>(), shown(emptyList()))
    }

    @Test
    fun `a tab needing a capability shows only with it`() {
        assertEquals(2, shown(Field.entries).size)
        assertEquals(1, shown(Field.entries, Capabilities.NONE).size)
    }

    @Test
    fun `a child row follows its parent switch`() {
        assertFalse(loaded.isEnabled(invite))
        assertTrue(loaded.isEnabled(invite.copy(isParentInverted = false)))
        val closed = loaded.copy(drafts = mapOf(Field.Open to ConfigValue.Flag(false)))
        assertTrue(closed.isEnabled(invite))
        assertFalse(closed.isEnabled(invite.copy(isParentInverted = false)))
    }

    @Test
    fun `a row that needs a choice is enabled only while its parent holds that choice`() {
        val row =
            ConfigRow(
                field = Field.Crawl,
                label = R.string.admin_config_pair_pattern,
                parent = Field.Mode,
                parentChoice = "crawl",
            )
        val crawl = loaded.copy(drafts = mapOf(Field.Mode to ConfigValue.Text("crawl")))
        val passive = loaded.copy(drafts = mapOf(Field.Mode to ConfigValue.Text("passive")))

        assertTrue(crawl.isEnabled(row))
        assertFalse(passive.isEnabled(row))
        assertFalse(crawl.isEnabled(row.copy(isParentInverted = true)))
        assertTrue(passive.isEnabled(row.copy(isParentInverted = true)))
        assertFalse(crawl.copy(isBusy = true).isEnabled(row))
        assertTrue(loaded.copy(snapshot = ConfigSamples.snapshot(listOf(Field.Crawl))).isEnabled(row))
    }

    @Test
    fun `a row whose parent the server lacks is enabled`() {
        val lacking = loaded.copy(snapshot = ConfigSamples.snapshot(listOf(Field.Invite)))
        assertTrue(lacking.isEnabled(invite))
        assertTrue(loaded.isEnabled(name))
    }

    @Test
    fun `nothing is enabled while busy`() {
        val busy = loaded.copy(isBusy = true)
        assertFalse(busy.isEnabled(name))
        assertFalse(busy.isEnabled(invite.copy(isParentInverted = false)))
    }
}
