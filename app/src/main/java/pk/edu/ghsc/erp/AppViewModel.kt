package pk.edu.ghsc.erp

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import pk.edu.ghsc.erp.data.AuthResult
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.SchoolRepository
import pk.edu.ghsc.erp.data.SeedBuilder
import pk.edu.ghsc.erp.data.Session

/** A screen inside a role portal. [tab] pre-selects an inner tab (used by drawer deep links). */
data class Route(val id: String, val tab: Int = 0)

class AppViewModel : ViewModel() {

    val repo = SchoolRepository(SeedBuilder().build())

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val _route = MutableStateFlow(Route("home"))
    val route: StateFlow<Route> = _route.asStateFlow()

    /** null = follow the system theme until the user toggles. */
    private val _dark = MutableStateFlow<Boolean?>(null)
    val dark: StateFlow<Boolean?> = _dark.asStateFlow()

    private val _activeChild = MutableStateFlow<String?>(null)
    val activeChild: StateFlow<String?> = _activeChild.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    private val _seen = MutableStateFlow<Set<String>>(emptySet())
    val seenNotices: StateFlow<Set<String>> = _seen.asStateFlow()

    /** Diary entry ids the student has ticked off in the Homework Hub (per-device, per-session). */
    private val _homeworkDone = MutableStateFlow<Set<String>>(emptySet())
    val homeworkDone: StateFlow<Set<String>> = _homeworkDone.asStateFlow()

    fun toggleHomework(id: String) {
        _homeworkDone.value = if (id in _homeworkDone.value) _homeworkDone.value - id else _homeworkDone.value + id
    }

    /** Video lectures the student has watched (demo player). */
    private val _watched = MutableStateFlow<Set<String>>(emptySet())
    val watched: StateFlow<Set<String>> = _watched.asStateFlow()
    fun markWatched(id: String) { _watched.value = _watched.value + id }

    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()

    private val _noticesOpen = MutableStateFlow(false)
    val noticesOpen: StateFlow<Boolean> = _noticesOpen.asStateFlow()

    /** Returns an error message, or null on success. */
    fun login(role: Role, identifier: String, password: String): String? =
        when (val r = repo.authenticate(role, identifier, password)) {
            is AuthResult.Ok -> { start(r.session); null }
            is AuthResult.Fail -> r.message
        }

    fun loginDemo(role: Role) {
        val (id, pw) = repo.demoCredentials(role)
        login(role, id, pw)?.let { toast(it) }
    }

    private fun start(s: Session) {
        _session.value = s
        _route.value = Route("home")
        _activeChild.value = null
        _searchOpen.value = false
        _noticesOpen.value = false
        toast("Signed in as ${s.name}")
    }

    fun logout() {
        _session.value = null
        _route.value = Route("home")
        _activeChild.value = null
        _searchOpen.value = false
        _noticesOpen.value = false
    }

    fun go(id: String, tab: Int = 0) { _route.value = Route(id, tab) }
    fun go(r: Route) { _route.value = r }

    fun toast(msg: String) { _toasts.tryEmit(msg) }

    fun toggleDark(systemDark: Boolean) { _dark.value = !(_dark.value ?: systemDark) }

    fun setActiveChild(id: String) { _activeChild.value = id }

    fun markSeen(ids: Collection<String>) { _seen.value = _seen.value + ids }

    fun setSearchOpen(b: Boolean) { _searchOpen.value = b }
    fun setNoticesOpen(b: Boolean) { _noticesOpen.value = b }
}
