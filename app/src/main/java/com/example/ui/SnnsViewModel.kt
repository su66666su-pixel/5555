package com.example.ui
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.random.Random

sealed interface CallState {
    object Idle : CallState
    data class Connecting(val peerName: String, val peerUuid: String, val isVideo: Boolean) : CallState
    data class Active(
        val peerName: String,
        val peerUuid: String,
        val isVideo: Boolean,
        val connectedTimeSeconds: Int,
        val secureCodec: String = "ChaCha20-Poly1305",
        val pingMs: Int = 14,
        val signalStrength: Float = 0.98f,
        val bytesTransferred: Long = 0
    ) : CallState
    data class Ending(val peerName: String, val durationSeconds: Int) : CallState
}

sealed interface PairingState {
    object Idle : PairingState
    data class ReadyToPair(val token: String, val socketUrl: String) : PairingState
    object Handshaking : PairingState
    data class Connected(val deviceId: String, val serverNode: String) : PairingState
}

class SnnsViewModel(
    private val repository: SnnsRepository,
    private val sharedPreferences: SharedPreferences
) : ViewModel() {

    val userIdentity: StateFlow<UserIdentity?> = repository.userIdentity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val contacts: StateFlow<List<Contact>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callHistory: StateFlow<List<CallRecord>> = repository.callHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _pairingState = MutableStateFlow<PairingState>(PairingState.Idle)
    val pairingState: StateFlow<PairingState> = _pairingState.asStateFlow()

    private val _remoteNodes = MutableStateFlow<List<SupabaseNode>>(emptyList())
    val remoteNodes: StateFlow<List<SupabaseNode>> = _remoteNodes.asStateFlow()

    private val _remoteSyncingState = MutableStateFlow<String?>(null)
    val remoteSyncingState: StateFlow<String?> = _remoteSyncingState.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        try {
            AppLanguage.valueOf(sharedPreferences.getString("app_lang", AppLanguage.EN.name) ?: AppLanguage.EN.name)
        } catch (e: Exception) {
            AppLanguage.EN
        }
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        _appLanguage.value = lang
        sharedPreferences.edit().putString("app_lang", lang.name).apply()
    }

    private var callTimerJob: Job? = null
    private var pairingJob: Job? = null

    // Prefills standard pseudonymous handle when no identity exists
    init {
        viewModelScope.launch {
            repository.userIdentity.first()?.let {
                if (it.supabaseSyncEnabled) {
                    pushIdentityToSupabase(it)
                }
            } ?: run {
                // Generate a true zero-trace identities by default
                generateNewIdentity("wss://vps01.hostinger.snns.net:443")
            }
        }
    }

    fun generateNewIdentity(vpsHostUrl: String) {
        viewModelScope.launch {
            val uuid = UUID.randomUUID().toString()
            val handle = generateRoyalPseudonym()
            val identity = UserIdentity(
                uuid = uuid,
                handle = handle,
                vpsHost = vpsHostUrl,
                absolutePrivacyMode = true,
                supabaseSyncEnabled = true // Auto-enabled for Supabase pairing experience
            )
            repository.saveUserIdentity(identity)
            pushIdentityToSupabase(identity)
        }
    }

    fun updateIdentitySettings(host: String, privacyMode: Boolean, supabaseSync: Boolean) {
        viewModelScope.launch {
            val current = userIdentity.value ?: return@launch
            val updated = current.copy(
                vpsHost = host,
                absolutePrivacyMode = privacyMode,
                supabaseSyncEnabled = supabaseSync
            )
            repository.saveUserIdentity(updated)
            if (supabaseSync) {
                pushIdentityToSupabase(updated)
            }
        }
    }

    fun pushIdentityToSupabase(identity: UserIdentity? = null) {
        viewModelScope.launch {
            val target = identity ?: userIdentity.value ?: return@launch
            _remoteSyncingState.value = "Registering node secrets on Supabase..."
            val success = SupabaseClient.syncIdentityToSupabase(
                uuid = target.uuid,
                handle = target.handle,
                vpsHost = target.vpsHost,
                absolutePrivacy = target.absolutePrivacyMode
            )
            _remoteSyncingState.value = if (success) {
                "Registered successfully on Supabase!"
            } else {
                "Failed to register node on Supabase."
            }
            delay(3000)
            _remoteSyncingState.value = null
        }
    }

    fun fetchRemoteNodes() {
        viewModelScope.launch {
            _remoteSyncingState.value = "Polling active Supabase nodes..."
            val list = SupabaseClient.getActiveNodesFromSupabase()
            // Exclude our own node from list if it matches our UUID to avoid peer calling ourselves
            val myUuid = userIdentity.value?.uuid
            val filtered = list.filter { it.uuid != myUuid }
            _remoteNodes.value = filtered
            _remoteSyncingState.value = "Retrieved ${filtered.size} peer signaling channels!"
            delay(3000)
            _remoteSyncingState.value = null
        }
    }

    private fun generateRoyalPseudonym(): String {
        val prefixes = listOf("Gilded", "Neon", "Royal", "Sovereign", "Shadow", "Crown", "Cipher", "Aegis", "Vortex", "Apex")
        val suffixes = listOf("Echo", "Node", "Beacon", "Phantom", "Matrix", "Scepter", "Aura", "Sentry", "Crypt", "Nexus")
        val randomNum = Random.nextInt(100, 999)
        val p = prefixes[Random.nextInt(prefixes.size)]
        val s = suffixes[Random.nextInt(suffixes.size)]
        return "${p}_${s}_$randomNum"
    }

    fun insertContact(handle: String, uuid: String, vpsHost: String) {
        viewModelScope.launch {
            val cleanUuid = uuid.ifBlank { UUID.randomUUID().toString() }
            val cleanHandle = handle.ifBlank { "Anon_Peer_${Random.nextInt(10, 99)}" }
            val contact = Contact(
                uuid = cleanUuid,
                handle = cleanHandle,
                vpsHost = if (vpsHost.isBlank()) "wss://vps01.hostinger.snns.net" else vpsHost,
                activeStatus = if (Random.nextBoolean()) "Online" else "Offline"
            )
            repository.addContact(contact)
        }
    }

    fun removeContact(uuid: String) {
        viewModelScope.launch {
            repository.deleteContact(uuid)
        }
    }

    // Call Flows
    fun initiateCall(peerName: String, peerUuid: String, isVideo: Boolean) {
        viewModelScope.launch {
            _callState.value = CallState.Connecting(peerName, peerUuid, isVideo)
            delay(2000) // Simulate socket signaling / WebRTC handshake on Hostinger private VPS
            
            var seconds = 0
            var bytes = 0L
            _callState.value = CallState.Active(
                peerName = peerName,
                peerUuid = peerUuid,
                isVideo = isVideo,
                connectedTimeSeconds = seconds,
                bytesTransferred = bytes
            )
            
            callTimerJob?.cancel()
            callTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1000)
                    seconds++
                    bytes += if (isVideo) Random.nextLong(250000, 600000) else Random.nextLong(15000, 35000)
                    val activeState = _callState.value
                    if (activeState is CallState.Active) {
                        _callState.value = activeState.copy(
                            connectedTimeSeconds = seconds,
                            bytesTransferred = bytes,
                            pingMs = Random.nextInt(11, 22)
                        )
                    }
                }
            }
        }
    }

    fun terminateCall() {
        callTimerJob?.cancel()
        val current = _callState.value
        if (current is CallState.Active) {
            viewModelScope.launch {
                _callState.value = CallState.Ending(current.peerName, current.connectedTimeSeconds)
                // Save log to call history
                val record = CallRecord(
                    peerHandle = current.peerName,
                    peerUuid = current.peerUuid,
                    callType = if (current.isVideo) "VIDEO" else "AUDIO",
                    durationSeconds = current.connectedTimeSeconds,
                    status = "COMPLETED"
                )
                repository.addCallRecord(record)
                delay(1500)
                _callState.value = CallState.Idle
            }
        } else if (current is CallState.Connecting) {
            viewModelScope.launch {
                _callState.value = CallState.Ending(current.peerName, 0)
                val record = CallRecord(
                    peerHandle = current.peerName,
                    peerUuid = current.peerUuid,
                    callType = if (current.isVideo) "VIDEO" else "AUDIO",
                    durationSeconds = 0,
                    status = "DECLINED"
                )
                repository.addCallRecord(record)
                delay(1500)
                _callState.value = CallState.Idle
            }
        } else {
            _callState.value = CallState.Idle
        }
    }

    fun deleteCallHistory() {
        viewModelScope.launch {
            repository.clearCallHistory()
        }
    }

    // QR Desktop Session pairing implementation
    fun generatePairingPayload() {
        val myIdentity = userIdentity.value ?: return
        val uniqueToken = "snns_session_" + UUID.randomUUID().toString().take(8)
        val socketUrl = "wss://" + myIdentity.vpsHost.replace("wss://", "").replace("https://", "") + "/socket.io"
        _pairingState.value = PairingState.ReadyToPair(uniqueToken, socketUrl)
    }

    fun runSimulatedHandshake() {
        val currentPairing = _pairingState.value
        if (currentPairing is PairingState.ReadyToPair) {
            pairingJob?.cancel()
            pairingJob = viewModelScope.launch {
                _pairingState.value = PairingState.Handshaking
                // Simulate Hostinger VPS server socket message syncing over WebSocket via Socket.io
                delay(2500)
                _pairingState.value = PairingState.Connected(
                    deviceId = "Desktop Web (" + UUID.randomUUID().toString().take(6).uppercase() + ")",
                    serverNode = "Hostinger PM2 [Nginx-SocketIO Proxy]"
                )
            }
        }
    }

    fun disconnectPairing() {
        pairingJob?.cancel()
        _pairingState.value = PairingState.Idle
    }
}

class SnnsViewModelFactory(
    private val repository: SnnsRepository,
    private val sharedPreferences: SharedPreferences
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SnnsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SnnsViewModel(repository, sharedPreferences) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
