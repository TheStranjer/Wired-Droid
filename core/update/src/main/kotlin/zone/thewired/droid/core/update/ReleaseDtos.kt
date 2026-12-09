package zone.thewired.droid.core.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The part of GitHub's "latest release" answer the lookup reads. */
@Serializable
internal data class ReleaseDto(
    /** The release's git tag, such as `v1.2.3`. */
    @SerialName("tag_name") val tag: String,
    /** The release notes, absent when the release has none. */
    val body: String? = null,
    /** The files attached to the release. */
    val assets: List<AssetDto> = emptyList(),
)

/** One file attached to a release. */
@Serializable
internal data class AssetDto(
    /** The file's name. */
    val name: String,
    /** The file's size in bytes. */
    val size: Long,
    /** The address the file is downloaded from. */
    @SerialName("browser_download_url") val url: String,
)
