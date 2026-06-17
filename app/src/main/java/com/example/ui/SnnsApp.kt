package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String) {
    object Aegis : Screen("aegis", "Aegis Profile")
    object Contacts : Screen("contacts", "Secure Nodes")
    object PairSync : Screen("pairsync", "Web Pair")
    object Logs : Screen("logs", "Zero-Trace Vault")
    object Nodes : Screen("nodes", "VPS Configuration")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnnsApp(viewModel: SnnsViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val userIdentity by viewModel.userIdentity.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val callHistory by viewModel.callHistory.collectAsState()
    val callState by viewModel.callState.collectAsState()
    val pairingState by viewModel.pairingState.collectAsState()
    val currentLanguage by viewModel.appLanguage.collectAsState()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Aegis) }
    var snackbarHostState = remember { SnackbarHostState() }

    // Dialog State
    var showAddContactDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackPitch)
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (callState is CallState.Idle) {
                    NavigationBar(
                        containerColor = BlackCarbon,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .border(width = 1.dp, color = GoldNeon.copy(alpha = 0.2f), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .height(80.dp)
                    ) {
                        val screens = listOf(
                            Screen.Aegis,
                            Screen.Contacts,
                            Screen.PairSync,
                            Screen.Logs,
                            Screen.Nodes
                        )

                        screens.forEach { screen ->
                            val selected = currentScreen == screen
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentScreen = screen },
                                icon = {
                                    val icon = when (screen) {
                                        Screen.Aegis -> if (selected) Icons.Filled.Security else Icons.Filled.Security
                                        Screen.Contacts -> if (selected) Icons.Filled.People else Icons.Filled.PeopleOutline
                                        Screen.PairSync -> if (selected) Icons.Filled.QrCodeScanner else Icons.Filled.QrCode
                                        Screen.Logs -> if (selected) Icons.Filled.History else Icons.Filled.HistoryToggleOff
                                        Screen.Nodes -> if (selected) Icons.Filled.Dns else Icons.Filled.Dns
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = screen.title,
                                    )
                                },
                                label = {
                                    val titleKey = when (screen) {
                                        Screen.Aegis -> "nav_aegis"
                                        Screen.Contacts -> "nav_nodes"
                                        Screen.PairSync -> "nav_pair"
                                        Screen.Logs -> "nav_logs"
                                        Screen.Nodes -> "nav_vps"
                                    }
                                    Text(
                                        text = Localization.getString(titleKey, currentLanguage).split(" ").first().uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = GoldNeon.copy(alpha = 0.15f),
                                    selectedIconColor = GoldNeon,
                                    selectedTextColor = GoldNeon,
                                    unselectedIconColor = GoldNeon.copy(alpha = 0.4f),
                                    unselectedTextColor = GoldNeon.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentScreen) {
                    Screen.Aegis -> AegisProfileScreen(
                        userIdentity = userIdentity,
                        viewModel = viewModel,
                        onCopyToClipboard = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            scope.launch {
                                snackbarHostState.showSnackbar("Handle copied safely to secure container.")
                            }
                        }
                    )
                    Screen.Contacts -> {
                        val remoteNodes by viewModel.remoteNodes.collectAsState()
                        val remoteSyncingState by viewModel.remoteSyncingState.collectAsState()
                        ContactsScreen(
                            contacts = contacts,
                            onAddContactClicked = { showAddContactDialog = true },
                            onRemoveContact = { uuid -> viewModel.removeContact(uuid) },
                            onCallContact = { contact, video ->
                                viewModel.initiateCall(
                                    peerName = contact.handle,
                                    peerUuid = contact.uuid,
                                    isVideo = video
                                )
                            },
                            remoteNodes = remoteNodes,
                            remoteSyncingState = remoteSyncingState,
                            onFetchRemoteNodes = { viewModel.fetchRemoteNodes() },
                            onAddRemoteAsContact = { node ->
                                viewModel.insertContact(node.handle, node.uuid, node.vpsHost)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Activated secure channel for @${node.handle}!")
                                }
                            },
                            currentLanguage = currentLanguage
                        )
                    }
                    Screen.PairSync -> PairSyncScreen(
                        pairingState = pairingState,
                        viewModel = viewModel,
                        userIdentity = userIdentity,
                        onCopyToClipboard = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            scope.launch {
                                snackbarHostState.showSnackbar("Socket connection payload copied.")
                            }
                        }
                    )
                    Screen.Logs -> LogsScreen(
                        callRecords = callHistory,
                        onClearLogs = { viewModel.deleteCallHistory() }
                    )
                    Screen.Nodes -> NodesConfigurationScreen(
                        userIdentity = userIdentity,
                        viewModel = viewModel,
                        onSaveConfig = { host, privacy, sync ->
                            viewModel.updateIdentitySettings(host, privacy, sync)
                            scope.launch {
                                snackbarHostState.showSnackbar("Hostinger VPS config synced with PM2 daemon.")
                            }
                        }
                    )
                }
            }
        }

        // Immersive overlay call screen when alert/state is active!
        AnimatedVisibility(
            visible = callState !is CallState.Idle,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            SecureCallingOverlay(
                callState = callState,
                onHangup = { viewModel.terminateCall() }
            )
        }

        // Add Contact Dialog
        if (showAddContactDialog) {
            AddContactDialog(
                onDismiss = { showAddContactDialog = false },
                onAdd = { handle, uuid, host ->
                    viewModel.insertContact(handle, uuid, host)
                    showAddContactDialog = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Node channel registered.")
                    }
                }
            )
        }
    }
}

// --- SCREEN 1: AEGIS PROFILE ---
@Composable
fun AegisProfileScreen(
    userIdentity: UserIdentity?,
    viewModel: SnnsViewModel,
    onCopyToClipboard: (String) -> Unit
) {
    val currentLanguage by viewModel.appLanguage.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (currentLanguage == AppLanguage.EN) "ABSOLUTE PRIVACY" else Localization.getString("aegis_privacy_interface", currentLanguage).uppercase(),
                        color = GoldNeon.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "@${(userIdentity?.handle ?: "offline_node").lowercase()}",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                }
                
                // Gold Royal Avatar Ring
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, GoldNeon, CircleShape)
                        .background(BlackCard, CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(GoldNeon, SleekDarkGold)
                                )
                            )
                    )
                }
            }
        }

        // Premium Multi-Language Selector Pills (English, Arabic, Hindi, Ethiopian, Bangladeshi)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.25f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SECURE CHANNEL LANGUAGE / لغة القناة الآمنة",
                        color = GoldNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.values().forEach { lang ->
                            val isSelected = currentLanguage == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) GoldNeon else BlackPitch
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) GoldNeon else GoldNeon.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        viewModel.setLanguage(lang)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.nativeName,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Identity profile Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Localization.getString("aegis_privacy_interface", currentLanguage).uppercase(),
                            color = GoldMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(GreenActive.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PRIVACY: MAX",
                                color = GreenActive,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = Localization.getString("pseudonym_handle", currentLanguage).uppercase(),
                            color = GoldNeon.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = userIdentity?.handle ?: "Awaiting generation...",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onCopyToClipboard(userIdentity?.handle ?: "") },
                                modifier = Modifier.testTag("copy_handle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Handle",
                                    tint = GoldNeon,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = Localization.getString("private_signature", currentLanguage).uppercase(),
                            color = GoldNeon.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = userIdentity?.uuid ?: "Loading system parameters...",
                                color = GoldMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onCopyToClipboard(userIdentity?.uuid ?: "") }) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy UUID",
                                    tint = GoldNeon,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = GoldNeon.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.generateNewIdentity(userIdentity?.vpsHost ?: "wss://vps01.hostinger.snns.net") },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("regenerate_identity")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                              )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = Localization.getString("re_roll_alias", currentLanguage).uppercase(),
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Encryption Statistics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = Localization.getString("security_metrics", currentLanguage).uppercase(),
                    color = GoldNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = Localization.getString("algorithm", currentLanguage),
                        value = "Curve25519",
                        subtitle = "ChaCha20-Poly1305",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = Localization.getString("ledger_state", currentLanguage),
                        value = if (userIdentity?.absolutePrivacyMode == true) "ACTIVE" else "DISABLED",
                        subtitle = "Device SQLite only",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = Localization.getString("reverse_signaling", currentLanguage),
                        value = "HTTPS/WSS",
                        subtitle = "VPS SSL Verified",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = Localization.getString("discovery_net", currentLanguage),
                        value = if (userIdentity?.supabaseSyncEnabled == true) "OAUTH" else "LOCAL ONLY",
                        subtitle = "Decrypted Local DB",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.border(1.dp, GoldNeon.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = BlackCard),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title.uppercase(),
                color = GoldNeon.copy(alpha = 0.6f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = value,
                color = GoldNeon,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp
            )
        }
    }
}

// --- SCREEN 2: CONTACTS SCREEN ---
@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    onAddContactClicked: () -> Unit,
    onRemoveContact: (String) -> Unit,
    onCallContact: (Contact, Boolean) -> Unit,
    remoteNodes: List<SupabaseNode>,
    remoteSyncingState: String?,
    onFetchRemoteNodes: () -> Unit,
    onAddRemoteAsContact: (SupabaseNode) -> Unit,
    currentLanguage: AppLanguage
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Peer Endpoints Local Registry Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Localization.getString("peer_endpoints", currentLanguage).uppercase(),
                        color = GoldNeon,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${contacts.size} " + Localization.getString("registered_local_nodes", currentLanguage),
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = onAddContactClicked,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_contact_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        tint = Color.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.getString("add_node", currentLanguage).uppercase(),
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Local Contacts List
        if (contacts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldNeon.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = BlackCard.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VpnKey,
                            contentDescription = "Empty",
                            tint = GoldNeon.copy(alpha = 0.4f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = Localization.getString("no_local_channels", currentLanguage),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(contacts) { contact ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldNeon.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = BlackCard),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(GoldNeon.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, GoldNeon, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.handle.take(2).uppercase(),
                                color = GoldNeon,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = contact.handle,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (contact.activeStatus == "Online") GreenActive else Color.Gray,
                                            shape = CircleShape
                                        )
                                )
                            }
                            Text(
                                text = contact.vpsHost,
                                color = GoldNeon.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Dial Action Buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { onCallContact(contact, false) },
                                modifier = Modifier.testTag("voice_call_${contact.handle}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "Secure Audio Call",
                                    tint = GoldNeon
                                )
                            }
                            IconButton(
                                onClick = { onCallContact(contact, true) },
                                modifier = Modifier.testTag("video_call_${contact.handle}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Secure Video Call",
                                    tint = GoldNeon.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = { onRemoveContact(contact.uuid) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove Contact",
                                    tint = RedAlert.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Divider with Supabase Banner
        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = GoldNeon.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Supabase Live Peer Signaling Directory Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Localization.getString("peer_discovery", currentLanguage).uppercase(),
                        color = GoldNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = bgStatusText(remoteSyncingState, remoteNodes.size),
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = onFetchRemoteNodes,
                    colors = ButtonDefaults.buttonColors(containerColor = BlackCard),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, GoldNeon.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Sync Nodes",
                        tint = GoldNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.getString("discover", currentLanguage).uppercase(),
                        color = GoldNeon,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Live syncing progress indicator bar
        if (remoteSyncingState != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GoldNeon.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = GoldNeon,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = remoteSyncingState,
                            color = GoldNeon,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Discovered nodes
        if (remoteNodes.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldNeon.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = BlackCard.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No signaling nodes loaded yet.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Press DISCOVER to pull live peer nodes synced on Supabase PostgreSQL network.",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(remoteNodes) { node ->
                // Check if this node is already in local contacts to prevent redundant adding
                val alreadyAdded = contacts.any { it.uuid == node.uuid }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldNeon.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BlackCard.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val infiniteTransition = rememberInfiniteTransition(label = "remote_pulse")
                                val remotePulseAlpha by infiniteTransition.animateFloat(
                                    initialValue = 0.3f,
                                    targetValue = 1.0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1200, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "pulse"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(GreenActive.copy(alpha = remotePulseAlpha), CircleShape)
                                        .border(1.dp, GreenActive, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "@${node.handle}",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Host: ${node.vpsHost}",
                                color = GoldNeon.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (alreadyAdded) {
                            Box(
                                modifier = Modifier
                                    .background(GoldNeon.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = Localization.getString("connected", currentLanguage).uppercase(),
                                    color = GoldNeon,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Button(
                                onClick = { onAddRemoteAsContact(node) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddLink,
                                    contentDescription = "Activate Channel",
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = Localization.getString("activate_channel", currentLanguage).uppercase(),
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun bgStatusText(syncState: String?, nodeCount: Int): String {
    if (syncState != null) return "Polling active ledger..."
    return if (nodeCount == 0) "Zero-trace sync container active" else "$nodeCount live nodes online"
}

// --- SCREEN 3: PAIRING / QR CONSOLE ---
@Composable
fun PairSyncScreen(
    pairingState: PairingState,
    viewModel: SnnsViewModel,
    userIdentity: UserIdentity?,
    onCopyToClipboard: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "DESKTOP PAIRING GATEWAY",
                    color = GoldNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Scan QR to Sync Web Next.js Session",
                    color = Color.Gray,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (pairingState) {
                        is PairingState.Idle -> {
                            Box(
                                modifier = Modifier
                                    .size(280.dp)
                                    .border(2.dp, GoldNeon.copy(alpha = 0.2f), RoundedCornerShape(48.dp))
                                    .padding(16.dp)
                                    .border(1.dp, GoldNeon.copy(alpha = 0.4f), RoundedCornerShape(40.dp))
                                    .background(Color.Transparent)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "◈",
                                        color = GoldNeon,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    Text(
                                        text = "Sync with desktop to enable peer-to-peer signaling",
                                        color = GoldNeon.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = { viewModel.generatePairingPayload() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .testTag("initiate_pairing")
                                    ) {
                                        Text(
                                            text = "SCAN QR PAIRING",
                                            color = Color.Black,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        is PairingState.ReadyToPair -> {
                            // Perfect Procedural QR-Code Drawing on standard Compose Canvas!
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .border(2.dp, GoldNeon, RoundedCornerShape(8.dp))
                                    .background(Color.Black)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProceduralGoldQrCanvas(pairingState.token)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "SECURE PAIRING CODE",
                                    color = GoldMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(BlackPitch, RoundedCornerShape(6.dp))
                                        .clickable { onCopyToClipboard(pairingState.token) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = pairingState.token,
                                        color = GoldNeon,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = GoldRoyal,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Point the Desktop Client's scanner to this code using socket.io loopback on: \n${pairingState.socketUrl}",
                                color = Color.Gray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.runSimulatedHandshake() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenActive),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("simulate_handshake")
                                ) {
                                    Text(
                                        text = "SIMULATE handshake",
                                        color = BlackPitch,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.disconnectPairing() },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RedAlert),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "CANCEL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        is PairingState.Handshaking -> {
                            Box(
                                modifier = Modifier.size(240.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // Dynamic loader rotating
                                val infiniteTransition = rememberInfiniteTransition(label = "loader")
                                val rotationAngle by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1500, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "rotation"
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Pending Signaler",
                                        tint = GoldNeon,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .rotate(rotationAngle)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "HANDSHAKING OVER HOSTINGER VPS...",
                                        color = GoldNeon,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "Port 80 Nginx Reverse Gateway Proxying",
                                        color = Color.Gray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        is PairingState.Connected -> {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .border(2.dp, GreenActive, RoundedCornerShape(8.dp))
                                    .background(BlackPitch),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Paired Done",
                                        tint = GreenActive,
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "SESSION SYNCHRONIZED",
                                        color = GreenActive,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pairingState.deviceId,
                                        color = Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            StatCard(
                                title = "Signaling Server",
                                value = pairingState.serverNode,
                                subtitle = "VPS Node Process PM2 Managed",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { viewModel.disconnectPairing() },
                                colors = ButtonDefaults.buttonColors(containerColor = RedAlert),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "TERMINATE DESKTOP LINK",
                                    color = BlackPitch,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Draw a beautiful procedural Gold/Black QR code!
@Composable
fun ProceduralGoldQrCanvas(token: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val sizeSide = size.width
        val squareCount = 19
        val unitSize = sizeSide / squareCount

        // Clean Canvas Black background
        drawRect(color = Color.Black, size = size)

        // Finder Pattern 1: Top-Left
        drawFinderPattern(0f, 0f, unitSize)

        // Finder Pattern 2: Top-Right
        drawFinderPattern((squareCount - 7) * unitSize, 0f, unitSize)

        // Finder Pattern 3: Bottom-Left
        drawFinderPattern(0f, (squareCount - 7) * unitSize, unitSize)

        // Fill in pseudo modules randomly but consistent with token hash
        val tokenHash = token.hashCode()
        val random = kotlin.random.Random(tokenHash)

        for (row in 0 until squareCount) {
            for (col in 0 until squareCount) {
                // Skip Finder patterns
                if (row < 8 && col < 8) continue
                if (row < 8 && col >= squareCount - 8) continue
                if (row >= squareCount - 8 && col < 8) continue

                // Add nice borders/timing patterns
                val isTiming = (row == 6 || col == 6)
                if (isTiming) {
                    if ((row + col) % 2 == 0) {
                        drawRect(
                            color = GoldNeon,
                            topLeft = Offset(col * unitSize, row * unitSize),
                            size = Size(unitSize, unitSize)
                        )
                    }
                    continue
                }

                if (random.nextBoolean()) {
                    drawRect(
                        color = if (random.nextInt(3) == 0) GoldRoyal else GoldNeon,
                        topLeft = Offset(col * unitSize, row * unitSize),
                        size = Size(unitSize, unitSize)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFinderPattern(
    x: Float,
    y: Float,
    unitSize: Float
) {
    // Outer large box (7x7 modules)
    drawRect(
        color = GoldNeon,
        topLeft = Offset(x, y),
        size = Size(7 * unitSize, 7 * unitSize)
    )
    // Middle empty container (5x5 modules)
    drawRect(
        color = Color.Black,
        topLeft = Offset(x + unitSize, y + unitSize),
        size = Size(5 * unitSize, 5 * unitSize)
    )
    // Inner center box (3x3 modules)
    drawRect(
        color = GoldRoyal,
        topLeft = Offset(x + 2 * unitSize, y + 2 * unitSize),
        size = Size(3 * unitSize, 3 * unitSize)
    )
}

// --- SCREEN 4: VAULT LOGS SCREEN ---
@Composable
fun LogsScreen(
    callRecords: List<CallRecord>,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ZERO-TRACE HISTORY",
                    color = GoldNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${callRecords.size} Closed Encrypted Sockets",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

            if (callRecords.isNotEmpty()) {
                IconButton(onClick = onClearLogs) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear Vault Logs",
                        tint = RedAlert
                    )
                }
            }
        }

        if (callRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Safe",
                        tint = GoldMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "History is clean. Perfect Cover.",
                        color = GoldMuted,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Zero tracking tokens were saved.",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(callRecords) { record ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoldNeon.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = BlackCard),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (record.callType == "VIDEO") GoldRoyal.copy(alpha = 0.1f) else GoldMuted.copy(alpha = 0.15f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (record.callType == "VIDEO") Icons.Filled.Videocam else Icons.Filled.Call,
                                        contentDescription = null,
                                        tint = if (record.callType == "VIDEO") GoldNeon else GoldRoyal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = record.peerHandle,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (record.durationSeconds > 0) "Duration: ${record.durationSeconds}s" else "No connection established",
                                        color = if (record.durationSeconds > 0) GoldRoyal else RedAlert,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatTimestamp(record.timestamp),
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = record.status,
                                    color = if (record.status == "COMPLETED") GreenActive else RedAlert,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val date = java.util.Date(timestamp)
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
    return sdf.format(date)
}

// --- SCREEN 5: NODES CONFIG (VPS CONTROLS) ---
@Composable
fun NodesConfigurationScreen(
    userIdentity: UserIdentity?,
    viewModel: SnnsViewModel,
    onSaveConfig: (String, Boolean, Boolean) -> Unit
) {
    var vpsHostInput by remember { mutableStateOf(userIdentity?.vpsHost ?: "wss://vps01.hostinger.snns.net") }
    var absolutePrivacyToggle by remember { mutableStateOf(userIdentity?.absolutePrivacyMode ?: true) }
    var supabaseSyncToggle by remember { mutableStateOf(userIdentity?.supabaseSyncEnabled ?: false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "CENTRAL HOSTINGER SECURE DAEMON",
                    color = GoldNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Manage remote VPS (Socket.io Signaling, PM2 Process Manager, Nginx reverse proxy routing)",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        // Host Input Panel
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "VPS SERVER DETAILS",
                        color = GoldNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    OutlinedTextField(
                        value = vpsHostInput,
                        onValueChange = { vpsHostInput = it },
                        label = { Text("VPS Signaling Endpoint Host", color = GoldNeon.copy(alpha = 0.6f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GoldNeon,
                            unfocusedBorderColor = GoldNeon.copy(alpha = 0.4f),
                            cursorColor = GoldNeon
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vps_host_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Nginx PM2 SSL configuration is automatically validated during handshake.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Security Switches
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "ADVANCED PRIVACY RULES",
                        color = GoldNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Absolute Privacy Mode",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Communicate with pseudo handles; never request phone/email.",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = absolutePrivacyToggle,
                            onCheckedChange = { absolutePrivacyToggle = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BlackPitch,
                                checkedTrackColor = GoldNeon,
                                uncheckedThumbColor = GoldNeon.copy(alpha = 0.4f),
                                uncheckedTrackColor = BlackCarbon
                            )
                        )
                    }

                    HorizontalDivider(color = GoldNeon.copy(alpha = 0.15f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Supabase DB Anonymous Sync",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Sync paired nodes strictly with random UUID identifiers to guarantee zero trace.",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = supabaseSyncToggle,
                            onCheckedChange = { supabaseSyncToggle = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BlackPitch,
                                checkedTrackColor = GoldNeon,
                                uncheckedThumbColor = GoldNeon.copy(alpha = 0.4f),
                                uncheckedTrackColor = BlackCarbon
                            )
                        )
                    }
                }
            }
        }

        // Live VPS Node Pulsing Status Card (Styled directly from Tailwind Theme)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldNeon.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = BlackCard.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val pulseAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1200, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "alpha"
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(GreenActive.copy(alpha = pulseAlpha))
                            .border(1.dp, GreenActive, CircleShape)
                    )
                    
                    Column {
                        Text(
                            text = "VPS NODE STATUS",
                            color = GoldNeon.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "HOSTINGER-PRIVATE-720 // ACTIVE",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Save Button (Sleek Theme styling)
        item {
            Button(
                onClick = { onSaveConfig(vpsHostInput, absolutePrivacyToggle, supabaseSyncToggle) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_config_button")
            ) {
                Text(
                    text = "SAVE & SIGNAL DAEMON",
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

// --- SECURE CALLING OVERLAY SCREEN ---
@Composable
fun SecureCallingOverlay(
    callState: CallState,
    onHangup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackPitch)
    ) {
        when (callState) {
            is CallState.Idle -> { /* No-op */ }
            is CallState.Connecting -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = GoldNeon,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ESTABLISHING ENCRYPTED SOCKET",
                            color = GoldNeon,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "SIGNALING HOSTINGER VPS Node...",
                            color = GoldRoyal,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Rotating Gold Wireframes
                    SecureCallPulsarRing()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = callState.peerName,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "ID: ${callState.peerUuid.take(16)}...",
                            color = GoldMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Lower Dial Controls
                    IconButton(
                        onClick = onHangup,
                        modifier = Modifier
                            .size(72.dp)
                            .background(RedAlert, CircleShape)
                            .testTag("cancel_call_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = "Abort Call Sequence",
                            tint = BlackPitch,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            is CallState.Active -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Video Feed background (If video selected) or custom Luxury Gold Shaders on Canvas!
                    if (callState.isVideo) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Flowing dynamic golden energy lines to represent private premium voice calling
                            val t = System.currentTimeMillis() / 800f
                            drawRect(color = Color.Black)
                            for (i in 0 until 5) {
                                val yOffset = (size.height / 2f) + (Math.sin((t + i).toDouble()).toFloat() * 150f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(GoldRoyal.copy(alpha = 0.15f), Color.Transparent),
                                        center = Offset(size.width / 2, yOffset),
                                        radius = 400f
                                    ),
                                    center = Offset(size.width / 2, yOffset),
                                    radius = 400f
                                )
                            }
                        }
                        
                        // Small Local Camera Preview in Gold frame
                        Box(
                            modifier = Modifier
                                .padding(24.dp)
                                .size(90.dp, 130.dp)
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, GoldNeon, RoundedCornerShape(8.dp))
                                .background(BlackCarbon),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SELF",
                                color = GoldNeon,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        // Audio Calling Visuals
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 100.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = GreenActive,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "SECURE END-TO-END LINK",
                                color = GreenActive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // Content overlay
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Empty spacer or top metrics
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp)
                                .background(BlackCarbon.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                                .border(1.dp, GoldRoyal.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "VPS SERVER CONNECTED", color = GoldRoyal, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Text(text = "ENCRYPT: ${callState.secureCodec}", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "LATENCY", color = GoldMuted, fontSize = 9.sp)
                                Text(text = "${callState.pingMs} ms", color = GreenActive, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Peer Metadata
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = callState.peerName,
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            // Format timer: MM:SS
                            val mins = callState.connectedTimeSeconds / 60
                            val secs = callState.connectedTimeSeconds % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                color = GoldNeon,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "BANDWIDTH: ${callState.bytesTransferred / 1024} KB",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }

                        // Call control row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { },
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(BlackCarbon.copy(alpha = 0.8f), CircleShape)
                                    .border(1.dp, GoldRoyal, CircleShape)
                            ) {
                                Icon(imageVector = Icons.Filled.MicOff, contentDescription = "Mute mic", tint = GoldNeon)
                            }

                            IconButton(
                                onClick = onHangup,
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(RedAlert, CircleShape)
                                    .testTag("end_active_call_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "End Call Sequence",
                                    tint = BlackPitch,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            IconButton(
                                onClick = { },
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(BlackCarbon.copy(alpha = 0.8f), CircleShape)
                                    .border(1.dp, GoldRoyal, CircleShape)
                            ) {
                                Icon(imageVector = Icons.Filled.FlipCameraAndroid, contentDescription = "Flip stream", tint = GoldNeon)
                            }
                        }
                    }
                }
            }

            is CallState.Ending -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Filled.PowerSettingsNew, contentDescription = "Ending", tint = RedAlert, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "CLOSING WEBRTC CHANNELS", color = RedAlert, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Socket closed clean on Hostinger VPS", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SecureCallPulsarRing() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulsar")
    val scaleFactor by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    val alphaFactor by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = GoldNeon.copy(alpha = alphaFactor),
                radius = (size.width / 2) * scaleFactor,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = GoldRoyal,
                radius = 30.dp.toPx()
            )
        }
        Icon(
            imageVector = Icons.Filled.PhoneInTalk,
            contentDescription = null,
            tint = BlackPitch,
            modifier = Modifier.size(24.dp)
        )
    }
}

// --- SECURE DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (handle: String, uuid: String, hostUrl: String) -> Unit
) {
    var handleInput by remember { mutableStateOf("") }
    var uuidInput by remember { mutableStateOf("") }
    var vpsHostInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "REGISTER NEW PEER NODE",
                color = GoldNeon,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { handleInput = it },
                    label = { Text("Pseudonymous Codename / Handle", color = GoldMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GoldNeon,
                        unfocusedBorderColor = GoldMuted,
                        cursorColor = GoldNeon
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_handle_input")
                )

                OutlinedTextField(
                    value = uuidInput,
                    onValueChange = { uuidInput = it },
                    label = { Text("Peer UUID (Zero-Trace ID)", color = GoldMuted) },
                    placeholder = { Text("Leave blank for auto-gen", color = Color.Gray, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GoldNeon,
                        unfocusedBorderColor = GoldMuted,
                        cursorColor = GoldNeon
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_uuid_input")
                )

                OutlinedTextField(
                    value = vpsHostInput,
                    onValueChange = { vpsHostInput = it },
                    label = { Text("Alternative VPS node URL", color = GoldMuted) },
                    placeholder = { Text("wss://vps01.hostinger.snns.net", color = Color.Gray, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GoldNeon,
                        unfocusedBorderColor = GoldMuted,
                        cursorColor = GoldNeon
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_vps_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(handleInput, uuidInput, vpsHostInput) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldNeon),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(text = "REGISTER CHANNEL", color = BlackPitch, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldNeon),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(text = "ABORT", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = BlackCarbon,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.border(1.dp, GoldRoyal.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    )
}
