package zone.thewired.droid.feature.admin.config

import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.ConnectedConfigField
import zone.thewired.droid.feature.admin.R

/** The connected tab: Wired-only, how the instance ranks and finds posts. */
internal val CONNECTED_TAB: ConfigTab =
    ConfigTab(
        title = R.string.admin_config_tab_connected,
        rows =
            listOf(
                ConfigRow(field = ConnectedConfigField.Mode, label = R.string.admin_config_connected_mode),
                ConfigRow(field = ConnectedConfigField.TextEmbeddings, label = R.string.admin_config_connected_text),
                ConfigRow(field = ConnectedConfigField.ImageEmbeddings, label = R.string.admin_config_connected_images),
                ConfigRow(field = ConnectedConfigField.LearnedRanking, label = R.string.admin_config_connected_learned),
            ),
        capability = Capability.AdminConnected,
    )
