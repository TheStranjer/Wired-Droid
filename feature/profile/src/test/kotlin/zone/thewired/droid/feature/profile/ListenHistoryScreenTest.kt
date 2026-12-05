package zone.thewired.droid.feature.profile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListenHistoryScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val opened = mutableListOf<String>()
    private var backs = 0

    private val full =
        SampleData.scrobble(id = "full", title = "Duvet").copy(
            album = "Twilight",
            lengthMillis = 205_000L,
            externalLink = LINK,
            createdAt = ProfileFixtures.now - 5.minutes,
        )

    private val titleOnly =
        SampleData.scrobble(id = "title", title = "Untitled").copy(
            artist = null,
            lengthMillis = null,
            createdAt = ProfileFixtures.now - 3.hours,
        )

    private val timed =
        SampleData.scrobble(id = "timed", title = "Cello").copy(
            artist = "Eiko",
            lengthMillis = 214_000L,
            createdAt = ProfileFixtures.now - 2.days,
        )

    private fun show(
        listens: List<Scrobble> = listOf(full, titleOnly, timed),
        theme: ThemeName = ThemeName.Wired,
        isSourceShown: Boolean = true,
    ) {
        val states =
            LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = false),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            )
        val data: PagingData<Scrobble> =
            if (listens.isEmpty()) {
                PagingData.empty(sourceLoadStates = states)
            } else {
                PagingData.from(listens, sourceLoadStates = states)
            }
        compose.setContent {
            val items = flowOf(data).collectAsLazyPagingItems()
            WiredTheme(theme) {
                ListenHistoryScreen(
                    listens = items,
                    now = ProfileFixtures.now,
                    onOpenLink = { opened += it },
                    onBack = { backs++ },
                    isSourceShown = isSourceShown,
                )
            }
        }
    }

    @Test
    fun `draws the listens in the wired theme`() {
        show(theme = ThemeName.Wired)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the listens in the lain theme`() {
        show(theme = ThemeName.Lain)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the listens in the bnet theme`() {
        show(theme = ThemeName.Bnet)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws an empty history`() {
        show(listens = emptyList())
        compose.onNodeWithText("nothing here yet").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows each listen's details`() {
        show()
        compose.onNodeWithText("> listens").assertIsDisplayed()
        compose.onNodeWithText("♪ Duvet").assertIsDisplayed()
        compose.onNodeWithText("bôa · from Twilight · 3:25").assertIsDisplayed()
        compose.onNodeWithText("5m").assertIsDisplayed()
        compose.onNodeWithText("Eiko · 3:34").assertIsDisplayed()
        compose.onNodeWithText("via", substring = true).assertDoesNotExist()
    }

    @Test
    fun `shows the app a listen was played in last`() {
        show(listens = listOf(timed.copy(source = "Spotify")))
        compose.onNodeWithText("Eiko · 3:34 · via Spotify").assertIsDisplayed()
    }

    @Test
    fun `leaves the app out while it is hidden`() {
        show(listens = listOf(timed.copy(source = "Spotify")), isSourceShown = false)
        compose.onNodeWithText("Eiko · 3:34").assertIsDisplayed()
        compose.onNodeWithText("via", substring = true).assertDoesNotExist()
    }

    @Test
    fun `shows a title alone without details`() {
        show(listens = listOf(titleOnly))
        compose.onNodeWithText("♪ Untitled").assertIsDisplayed()
        compose.onNodeWithText("·", substring = true).assertDoesNotExist()
        compose.onNodeWithText("").assertDoesNotExist()
    }

    @Test
    fun `opens a listen's link`() {
        show()
        compose.onNodeWithText("♪ Duvet").assert(
            SemanticsMatcher("has the click label 'open what played'") {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == "open what played"
            },
        )
        compose.onNodeWithText("♪ Duvet").performClick()
        assertEquals(listOf(LINK), opened)
    }

    @Test
    fun `a listen without a link does nothing when tapped`() {
        show()
        compose.onNodeWithText("♪ Untitled").assertHasNoClickAction()
    }

    @Test
    fun `goes back`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}

/** The address of what the first listen played. */
private const val LINK = "https://music.example/duvet"
