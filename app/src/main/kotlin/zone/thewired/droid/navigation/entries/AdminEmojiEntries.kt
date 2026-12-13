package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.emoji.EmojiPackRoute
import zone.thewired.droid.feature.admin.emoji.EmojiPacksRoute
import zone.thewired.droid.feature.admin.emoji.EmojiRemoteRoute
import zone.thewired.droid.navigation.AdminEmojiPackPage
import zone.thewired.droid.navigation.AdminEmojiPacks
import zone.thewired.droid.navigation.AdminEmojiRemote
import zone.thewired.droid.navigation.Navigator

/** Registers the emoji pack screens: the list, one pack, and getting packs from elsewhere. */
internal fun EntryProviderScope<NavKey>.emojiEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminEmojiPacks> { key ->
        EmojiPacksRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            onOpenPack = { name -> navigator.open(AdminEmojiPackPage(account = key.account, pack = name)) },
            onOpenRemote = { navigator.open(AdminEmojiRemote(account = key.account)) },
            viewModelFactory = factories.emojiPacks,
        )
    }
    entry<AdminEmojiPackPage> { key ->
        EmojiPackRoute(
            account = key.account,
            packName = key.pack,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.emojiPack,
        )
    }
    entry<AdminEmojiRemote> { key ->
        EmojiRemoteRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.emojiRemote,
        )
    }
}
