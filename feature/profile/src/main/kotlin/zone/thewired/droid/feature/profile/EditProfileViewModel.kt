package zone.thewired.droid.feature.profile

import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.EditableProfile
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "EditProfileViewModel"

/**
 * Holds the edit of the signed-in account's own profile: its name, bio and fields as the reader types
 * them, and whether it is loading or saving. It is built with the `storageKey` of the account. The text
 * lives in [TextFieldState]s that the screen's fields edit directly, so no keystroke is lost. It also
 * keeps the avatar and header image the person picked until they save.
 */
@HiltViewModel(assistedFactory = EditProfileViewModel.Factory::class)
public class EditProfileViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        /** Reads the images the person picks. */
        private val reader: ImageReader,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model that edits the profile of the account whose key is [account]. */
            public fun create(account: String): EditProfileViewModel
        }

        /** The edit as the screen shows it, apart from the text. */
        private val mutableState = MutableStateFlow(EditProfileUiState())

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<EditProfileEvent>(Channel.BUFFERED)

        /** The id of the account on its server, or null when the key is malformed. */
        private val ownId: String? = AccountKey.parse(account)?.userId

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The display name as it is typed. */
        public val displayName: TextFieldState = TextFieldState()

        /** The bio as it is typed. */
        public val note: TextFieldState = TextFieldState()

        /** The profile fields as they are typed. */
        public val fields: SnapshotStateList<FieldRow> = mutableStateListOf()

        /** Whether the edit is loading or saving, and what failed. */
        public val state: StateFlow<EditProfileUiState> = mutableState.asStateFlow()

        /** What the screen should do once, such as closing after a save; each event arrives once. */
        public val events: Flow<EditProfileEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch { load() }
        }

        /** Adds an empty field row, unless there are already [MAX_FIELDS]. */
        public fun addField() {
            if (fields.size >= MAX_FIELDS) return
            fields.add(FieldRow())
            refreshCanAddField()
        }

        /** Removes the field row at [index]; an index without a row changes nothing. */
        public fun removeField(index: Int) {
            if (index !in fields.indices) return
            fields.removeAt(index)
            refreshCanAddField()
        }

        /** Reads the avatar at [uri] and keeps it for the next save; a failure to read sets the error. */
        public fun onAvatarPicked(uri: Uri) {
            pick(uri = uri, name = "avatar") { upload, preview ->
                copy(pendingAvatar = upload, avatarPreview = preview)
            }
        }

        /** Reads the header image at [uri] and keeps it for the next save; a failure to read sets the error. */
        public fun onHeaderPicked(uri: Uri) {
            pick(uri = uri, name = "header") { upload, preview ->
                copy(pendingHeader = upload, headerPreview = preview)
            }
        }

        /** Saves the edit; a success asks the screen to close, a failure keeps the edit and sets the error. */
        public fun save() {
            if (mutableState.value.isSaving) return
            val edit = collectEdit()
            mutableState.update { it.copy(isSaving = true, error = null) }
            debug("save requested: ${edit.fields.size} fields")
            viewModelScope.launch {
                val api = sessionLookup.await()?.profiles
                when (val outcome = api?.updateProfile(edit) ?: Outcome.Failure(SessionError.Unauthorized)) {
                    is Outcome.Success -> {
                        debug("saved")
                        eventChannel.trySend(EditProfileEvent.Saved)
                    }

                    is Outcome.Failure -> {
                        debug("save failed: ${outcome.error}")
                        mutableState.update { it.copy(isSaving = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Loads the profile as it can be edited into the text fields. */
        private suspend fun load() {
            debug("load requested")
            val api = sessionLookup.await()?.profiles
            when (val outcome = api?.editableProfile() ?: Outcome.Failure(SessionError.Unauthorized)) {
                is Outcome.Success -> {
                    debug("profile arrived: ${outcome.value.fields.size} fields")
                    show(outcome.value)
                    loadImages(api)
                }

                is Outcome.Failure -> {
                    debug("load failed: ${outcome.error}")
                    mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                }
            }
        }

        /** Shows the current avatar and header image, unless the person already picked one; failing is fine. */
        private suspend fun loadImages(api: ProfileApi?) {
            val id = ownId ?: return
            val outcome = api?.profile(id)
            if (outcome !is Outcome.Success) {
                debug("images not loaded")
                return
            }
            debug("images arrived: header ${if (outcome.value.headerUrl == null) "absent" else "present"}")
            mutableState.update { current ->
                current.copy(
                    avatarPreview = current.avatarPreview ?: outcome.value.author.avatarUrl,
                    headerPreview = current.headerPreview ?: outcome.value.headerUrl,
                )
            }
        }

        /** Reads the image at [uri] and, if readable, stores it in the state with [change]; [name] is for the log. */
        private fun pick(
            uri: Uri,
            name: String,
            change: EditProfileUiState.(MediaUpload, String) -> EditProfileUiState,
        ) {
            val preview = uri.toString()
            debug("$name read requested")
            viewModelScope.launch {
                val upload = reader.read(preview)
                if (upload == null) {
                    debug("read failed: $name unreadable")
                    mutableState.update { it.copy(error = SessionError.NotFound) }
                } else {
                    debug("$name picked: ${upload.mimeType}, ${upload.bytes.size} bytes")
                    mutableState.update { it.change(upload, preview).copy(error = null) }
                }
            }
        }

        /** Puts [profile] into the text fields. */
        private fun show(profile: EditableProfile) {
            displayName.setTextAndPlaceCursorAtEnd(profile.displayName)
            note.setTextAndPlaceCursorAtEnd(profile.note)
            fields.clear()
            profile.fields.forEach { field ->
                fields.add(FieldRow(name = TextFieldState(field.name), value = TextFieldState(field.value)))
            }
            mutableState.update { it.copy(isLoading = false, hasRoomForField = fields.size < MAX_FIELDS) }
        }

        /** Sets whether another field row may be added from the number of rows now. */
        private fun refreshCanAddField() {
            mutableState.update { it.copy(hasRoomForField = fields.size < MAX_FIELDS) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
