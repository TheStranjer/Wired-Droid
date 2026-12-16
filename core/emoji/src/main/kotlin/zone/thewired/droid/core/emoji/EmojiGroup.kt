package zone.thewired.droid.core.emoji

/** The groups the Unicode standard sorts emoji into, in their standard order; the skin-tone components are left out. */
public enum class EmojiGroup {
    /** Smileys and emotions. */
    SmileysEmotion,

    /** People and body parts. */
    PeopleBody,

    /** Animals and nature. */
    AnimalsNature,

    /** Food and drink. */
    FoodDrink,

    /** Travel and places. */
    TravelPlaces,

    /** Activities. */
    Activities,

    /** Objects. */
    Objects,

    /** Symbols. */
    Symbols,

    /** Flags. */
    Flags,
}

/** Each group at the number the data gives it; the gap is the components' number. */
private val GROUPS_BY_INDEX: List<EmojiGroup?> =
    listOf(
        EmojiGroup.SmileysEmotion,
        EmojiGroup.PeopleBody,
        null,
        EmojiGroup.AnimalsNature,
        EmojiGroup.FoodDrink,
        EmojiGroup.TravelPlaces,
        EmojiGroup.Activities,
        EmojiGroup.Objects,
        EmojiGroup.Symbols,
        EmojiGroup.Flags,
    )

/** The group the data numbers [index]; null for the components (2) and any number the data does not use. */
internal fun groupAt(index: Int): EmojiGroup? = GROUPS_BY_INDEX.getOrNull(index)
