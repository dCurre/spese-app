package com.dcapps.spese.feature.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dcapps.spese.core.locale.LocaleManager
import com.dcapps.spese.R
import com.dcapps.spese.core.auth.AuthManager
import com.dcapps.spese.core.auth.GuestProfile
import com.dcapps.spese.core.auth.SessionManager
import com.dcapps.spese.core.data.UserRepository
import com.dcapps.spese.core.model.UpdateUserRequest
import com.dcapps.spese.core.model.User
import com.dcapps.spese.core.network.ApiResult
import com.dcapps.spese.core.prefs.UiPreferences
import com.dcapps.spese.core.sync.ChecklistSyncEngine
import com.dcapps.spese.core.sync.ExpensesSyncEngine
import com.dcapps.spese.core.sync.GuestMigration
import com.dcapps.spese.core.sync.PricesSyncEngine
import com.dcapps.spese.core.ui.launchMutation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ProfileStats(
    val listsOwned: Int = 0,
    val listsParticipating: Int = 0,
    val expenses: Int = 0,
)

data class ProfileUiState(
    val user: User? = null,
    val stats: ProfileStats = ProfileStats(),
    val statsLoaded: Boolean = false,
    val uploading: Boolean = false,
    val message: String? = null,
    // Modalità ospite: nome/foto vengono dal profilo locale (GuestProfile), non da [user].
    val isGuest: Boolean = false,
    // Nome da mostrare: displayName dell'account, oppure nome ospite locale in guest.
    val displayName: String = "",
    // Foto da mostrare: profileImage dell'account, oppure URI foto locale in guest.
    val photo: String? = null,
    // Email dell'account (null in guest).
    val email: String? = null,
    // Logout in corso (sync finale + pulizia locale): blocca la UI con un indicatore.
    val signingOut: Boolean = false,
    // Logout con dati non ancora sincronizzati: chiedi conferma prima di cancellarli dal dispositivo.
    val showSignOutUnsyncedWarning: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authManager: AuthManager,
    private val session: SessionManager,
    private val guestProfile: GuestProfile,
    private val uiPreferences: UiPreferences,
    private val checklistSync: ChecklistSyncEngine,
    private val expensesSync: ExpensesSyncEngine,
    private val pricesSync: PricesSyncEngine,
    private val guestMigration: GuestMigration,
) : ViewModel() {

    /** Preferenza locale: mostrare il badge "in attesa di sync" sulle righe. */
    val showPendingSyncBadges: StateFlow<Boolean> = uiPreferences.showPendingSyncBadges

    val guestTheme: StateFlow<String> = uiPreferences.guestTheme

    fun setShowPendingSyncBadges(enabled: Boolean) = uiPreferences.setShowPendingSyncBadges(enabled)

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            user = session.currentUser.value,
            isGuest = session.isGuest,
            displayName = session.currentUser.value?.displayName ?: "",
            photo = session.currentUser.value?.profileImage,
            email = session.currentUser.value?.email,
        ),
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    val currentUser: StateFlow<User?> = session.currentUser

    init {
        loadStats()
        loadGuestProfile()
    }

    /** In modalità ospite popola nome/foto dal profilo locale (GuestProfile). */
    private fun loadGuestProfile() {
        if (!session.isGuest) return
        viewModelScope.launch {
            // get() persiste il nome di default stabile alla prima lettura, poi osserva i cambiamenti.
            guestProfile.get()
            guestProfile.observe().collect { data ->
                _uiState.update {
                    it.copy(
                        isGuest = true,
                        displayName = data.displayName,
                        photo = data.localPhotoUri,
                        email = null,
                    )
                }
            }
        }
    }

    private fun loadStats() {
        val user = session.currentUser.value ?: return
        viewModelScope.launch {
            when (val result = userRepository.getWithLists(user.email)) {
                is ApiResult.Success -> {
                    // Conserva tema/lingua APP correnti: il reload delle statistiche non deve
                    // sovrascrivere una scelta appena fatta dall'utente (che potrebbe non essere
                    // ancora stata persistita sul server).
                    val current = session.currentUser.value
                    val freshUser = result.data.user.copy(
                        appThemePreference = current?.appThemePreference ?: result.data.user.appThemePreference,
                        appLanguagePreference = current?.appLanguagePreference ?: result.data.user.appLanguagePreference,
                    )
                    session.setUser(freshUser)
                    val lists = result.data.expensesLists
                    _uiState.update {
                        it.copy(
                            user = freshUser,
                            displayName = freshUser.displayName,
                            photo = freshUser.profileImage,
                            email = freshUser.email,
                            statsLoaded = true,
                            stats = ProfileStats(
                                listsOwned = lists.count { l -> l.userId == user.id },
                                listsParticipating = lists.count { l -> l.userId != user.id },
                                expenses = lists.sumOf { l -> l.expensesCount ?: 0 },
                            ),
                        )
                    }
                }
                is ApiResult.Error ->
                    _uiState.update { it.copy(statsLoaded = true, message = result.message) }
            }
        }
    }

    /** Modifica nome e cognome dell'utente. In modalità ospite scrive solo il profilo locale. */
    fun updateNameSurname(name: String, surname: String) {
        if (session.isGuest) {
            val display = listOf(name.trim(), surname.trim()).filter { it.isNotBlank() }.joinToString(" ")
            viewModelScope.launch {
                guestProfile.setName(display.ifBlank { guestProfile.get().displayName })
                // Lo stato si aggiorna via observe() in loadGuestProfile().
            }
            return
        }
        val user = session.currentUser.value ?: return
        launchMutation(
            onError = { e -> _uiState.update { it.copy(message = e.message) } },
            onSuccess = {
                session.setUser(user.copy(name = name.trim(), surname = surname.trim()))
                _uiState.update { it.copy(user = session.currentUser.value, displayName = session.currentUser.value?.displayName ?: it.displayName) }
            },
            call = {
                userRepository.update(
                    user.id,
                    UpdateUserRequest(name = name.trim(), surname = surname.trim()),
                )
            },
        )
    }

    fun setTheme(theme: String) {
        val user = session.currentUser.value
            ?: return uiPreferences.setGuestTheme(theme) // ospite: preferenza del dispositivo
        // Tema SOLO dell'app (campo separato dal web). Aggiorna subito la sessione (si applica live).
        session.setUser(user.copy(appThemePreference = theme))
        _uiState.update { it.copy(user = user.copy(appThemePreference = theme)) }
        viewModelScope.launch {
            userRepository.update(user.id, UpdateUserRequest(appThemePreference = theme))
        }
    }

    /**
     * Cambia la lingua: aggiorna la sessione (sorgente di verità) e persiste sul backend.
     * NON chiama direttamente LocaleManager: l'applicazione effettiva della locale è reattiva al
     * cambiamento della sessione (LaunchedEffect in MainActivity), esattamente come per il tema.
     * Così c'è una sola applicazione della lingua e si evita il flicker alla prima scelta.
     */
    fun setLanguage(language: String) {
        // Ospite: nessuna sessione da osservare; la scelta la conserva AppCompat (autoStoreLocales).
        val user = session.currentUser.value ?: return LocaleManager.setLanguage(language)
        // Lingua SOLO dell'app (campo separato dal web). L'applicazione effettiva è reattiva
        // al cambiamento della sessione (LaunchedEffect in MainActivity), come per il tema.
        session.setUser(user.copy(appLanguagePreference = language))
        _uiState.update { it.copy(user = user.copy(appLanguagePreference = language)) }
        viewModelScope.launch {
            userRepository.update(user.id, UpdateUserRequest(appLanguagePreference = language))
        }
    }

    fun uploadAvatar(context: Context, uri: Uri) {
        // Ospite: niente upload sul backend → copia la foto in locale (filesDir) e salva il percorso.
        if (session.isGuest) {
            viewModelScope.launch {
                _uiState.update { it.copy(uploading = true, message = null) }
                val savedPath = runCatching {
                    val resolver = context.contentResolver
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("read failed")
                    val file = File(context.filesDir, "guest_avatar.jpg")
                    file.writeBytes(bytes)
                    file.toURI().toString()
                }.getOrNull()
                if (savedPath == null) {
                    _uiState.update { it.copy(uploading = false, message = context.getString(R.string.vm_image_read_error)) }
                } else {
                    guestProfile.setPhoto(savedPath)
                    _uiState.update { it.copy(uploading = false) } // la foto si aggiorna via observe()
                }
            }
            return
        }
        val user = session.currentUser.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(uploading = true, message = null) }
            val resolver = context.contentResolver
            val bytes = runCatching {
                resolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null) {
                _uiState.update { it.copy(uploading = false, message = context.getString(R.string.vm_image_read_error)) }
                return@launch
            }
            val mime = resolver.getType(uri) ?: "image/jpeg"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                else -> "jpg"
            }
            when (val result = userRepository.uploadProfileImage(user.id, bytes, "avatar.$ext", mime)) {
                is ApiResult.Success -> {
                    session.setUser(
                        user.copy(
                            profileImage = result.data.url,
                            profileImagesHistory = result.data.history,
                        )
                    )
                    _uiState.update { it.copy(uploading = false, user = session.currentUser.value) }
                }
                is ApiResult.Error ->
                    _uiState.update { it.copy(uploading = false, message = result.message) }
            }
        }
    }

    fun selectAvatar(url: String) {
        val user = session.currentUser.value ?: return
        launchMutation(
            onError = { e -> _uiState.update { it.copy(message = e.message) } },
            onSuccess = { data ->
                session.setUser(
                    user.copy(profileImage = data.url, profileImagesHistory = data.history)
                )
                _uiState.update { it.copy(user = session.currentUser.value) }
            },
            call = { userRepository.selectProfileImage(user.id, url) },
        )
    }

    /**
     * Logout sicuro (sync-then-wipe). Il DB local-first NON è partizionato per utente: al logout va
     * svuotato, altrimenti un successivo login con un altro account sullo stesso dispositivo vedrebbe i
     * dati del precedente (e rischierebbe di sincronizzarli come propri). Prima di cancellare tentiamo un
     * sync finale; se restano modifiche non sincronizzate (offline/errore) chiediamo conferma per non
     * perdere dati, altrimenti procediamo. La navigazione alla schermata di accesso è reattiva
     * (AuthViewModel osserva la fine della sessione).
     */
    fun signOut(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(signingOut = true) }
            // Sync finale bloccante su tutte le sezioni (best-effort: non lancia).
            checklistSync.sync()
            expensesSync.sync()
            pricesSync.sync()
            if (guestMigration.hasPendingData()) {
                _uiState.update { it.copy(signingOut = false, showSignOutUnsyncedWarning = true) }
            } else {
                performSignOut(context)
            }
        }
    }

    /** L'utente conferma il logout pur avendo dati non sincronizzati: verranno persi. */
    fun confirmSignOutDiscardingUnsynced(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(showSignOutUnsyncedWarning = false, signingOut = true) }
            performSignOut(context)
        }
    }

    /** Annulla il logout dal dialog "dati non sincronizzati": resta loggato, niente cancellazioni. */
    fun cancelSignOut() {
        _uiState.update { it.copy(showSignOutUnsyncedWarning = false) }
    }

    /** Pulizia locale totale (Room + cursori) e logout vero. La navigazione la gestisce l'AuthViewModel. */
    private suspend fun performSignOut(context: Context) {
        guestMigration.resetAllLocal()
        authManager.signOut(context)
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}
