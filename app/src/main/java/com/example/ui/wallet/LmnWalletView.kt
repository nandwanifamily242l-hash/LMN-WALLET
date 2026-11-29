package com.example.ui.wallet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LmnWallet
import com.example.data.model.LmnWalletEntry
import com.example.data.model.WalletConfig
import com.example.ui.components.ShareUtils
import com.example.viewmodel.TaskViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private fun formatLmnAmount(amount: Double, symbol: String): String {
    val formatter = DecimalFormat("#,##0.##")
    return "$symbol${formatter.format(abs(amount))}"
}

private fun formatBubbleTime(millis: Long, fallbackSeconds: Long?): String {
    val ts = if (millis > 0L) millis else (fallbackSeconds ?: 0L) * 1000L
    if (ts <= 0L) return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(ts))
}

@Composable
fun LmnWalletView(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser = Firebase.auth.currentUser
    val currentUid = currentUser?.uid.orEmpty()
    val defaultUserName = remember(currentUser) {
        currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Me"
    }

    val wallets by viewModel.lmnWalletsState.collectAsState()
    val activeWallet by viewModel.activeLmnWallet.collectAsState()
    val entriesState by viewModel.activeLmnWalletEntriesState.collectAsState()
    val justCreatedWallet by viewModel.justCreatedLmnWallet.collectAsState()
    val isCreating by viewModel.isCreatingLmnWallet.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<LmnWalletEntry?>(null) }

    val currentEntries = (entriesState as? UiState.Success)?.data ?: emptyList()

    // Auto-show Share Link popup right after creating a new LMN Wallet
    justCreatedWallet?.let { created ->
        LmnShareWalletDialog(
            wallet = created,
            onDismiss = { viewModel.dismissJustCreatedLmnWallet() },
            onShareWhatsApp = { savedPagesUrl ->
                val msg = ShareUtils.formatLmnWalletShareMessage(
                    title = created.title,
                    ownerName = created.ownerName,
                    partnerName = created.partnerName,
                    shareCode = created.shareCode,
                    gitHubPagesBaseUrl = savedPagesUrl
                )
                ShareUtils.shareTextViaWhatsApp(context, msg, "Share LMN Wallet")
            },
            onShareHtmlCard = {
                ShareUtils.shareLmnWalletAsInteractiveHtml(context, created, emptyList(), currentUid)
            },
            onCopyLink = { savedPagesUrl ->
                copyText(
                    context,
                    ShareUtils.formatLmnWalletShareMessage(
                        title = created.title,
                        ownerName = created.ownerName,
                        partnerName = created.partnerName,
                        shareCode = created.shareCode,
                        gitHubPagesBaseUrl = savedPagesUrl
                    ),
                    "LMN Wallet invite & code copied!"
                )
            }
        )
    }

    if (showCreateDialog) {
        CreateLmnWalletDialog(
            defaultOwnerName = defaultUserName,
            isCreating = isCreating,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, ownerName, partnerName, currency ->
                showCreateDialog = false
                viewModel.createLmnWallet(title, ownerName, partnerName, currency)
            }
        )
    }

    if (showJoinDialog) {
        JoinLmnWalletDialog(
            onDismiss = { showJoinDialog = false },
            onJoin = { rawInput ->
                showJoinDialog = false
                viewModel.openLmnWalletByCode(rawInput)
            }
        )
    }

    val wallet = activeWallet
    if (showShareDialog && wallet != null) {
        LmnShareWalletDialog(
            wallet = wallet,
            onDismiss = { showShareDialog = false },
            onShareWhatsApp = { savedPagesUrl ->
                val msg = ShareUtils.formatLmnWalletShareMessage(
                    title = wallet.title,
                    ownerName = wallet.ownerName,
                    partnerName = wallet.partnerName,
                    shareCode = wallet.shareCode,
                    gitHubPagesBaseUrl = savedPagesUrl
                )
                ShareUtils.shareTextViaWhatsApp(context, msg, "Share LMN Wallet")
            },
            onShareHtmlCard = {
                ShareUtils.shareLmnWalletAsInteractiveHtml(context, wallet, currentEntries, currentUid)
            },
            onCopyLink = { savedPagesUrl ->
                copyText(
                    context,
                    ShareUtils.formatLmnWalletShareMessage(
                        title = wallet.title,
                        ownerName = wallet.ownerName,
                        partnerName = wallet.partnerName,
                        shareCode = wallet.shareCode,
                        gitHubPagesBaseUrl = savedPagesUrl
                    ),
                    "LMN Wallet invite & code copied!"
                )
            }
        )
    }

    if (showSettingsDialog && wallet != null) {
        LmnWalletSettingsDialog(
            wallet = wallet,
            isOwner = wallet.ownerId == currentUid,
            onDismiss = { showSettingsDialog = false },
            onSave = { title, ownerName, partnerName, currency, linkEnabled ->
                showSettingsDialog = false
                viewModel.updateLmnWalletSettings(wallet.id, title, ownerName, partnerName, currency, linkEnabled)
            },
            onLeave = {
                showSettingsDialog = false
                viewModel.leaveLmnWallet(wallet.id)
            },
            onDelete = {
                showSettingsDialog = false
                viewModel.deleteLmnWallet(wallet.id)
            }
        )
    }

    entryToEdit?.let { editing ->
        if (wallet != null) {
            val amIOwner = wallet.ownerId == currentUid
            val myName = if (amIOwner) wallet.ownerName else wallet.partnerName
            val otherName = if (amIOwner) wallet.partnerName else wallet.ownerName
            EditLmnEntryDialog(
                entry = editing,
                amIOwner = amIOwner,
                myName = myName,
                otherName = otherName,
                currencySymbol = wallet.currencySymbol,
                onDismiss = { entryToEdit = null },
                onSave = { newRole, newAmount, newNote ->
                    entryToEdit = null
                    viewModel.updateLmnWalletEntry(wallet.id, editing.id, newRole, newAmount, newNote)
                },
                onDelete = {
                    entryToEdit = null
                    viewModel.deleteLmnWalletEntry(wallet.id, editing.id)
                }
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Wallet Switcher + Join/New Strip
        if (wallets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                wallets.forEach { w ->
                    val selected = w.id == wallet?.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectLmnWallet(w.id) },
                        leadingIcon = {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = "${w.title} (${w.ownerName} & ${w.partnerName})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                OutlinedButton(
                    onClick = { showJoinDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("btn_join_lmn_wallet")
                ) {
                    Icon(Icons.Default.Link, contentDescription = "Join partner link", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Join Link", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("btn_new_lmn_wallet")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create new LMN wallet", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (wallet == null) {
            // Clean First-Time Onboarding Card
            LmnWalletOnboardingView(
                defaultOwnerName = defaultUserName,
                isCreating = isCreating,
                onQuickCreate = { ownerName, partnerName, currency ->
                    viewModel.createLmnWallet("LMN Wallet", ownerName, partnerName, currency)
                },
                onOpenJoinDialog = { showJoinDialog = true }
            )
        } else {
            val amIOwner = wallet.ownerId == currentUid
            val myRole = if (amIOwner) LmnWalletEntry.ROLE_OWNER else LmnWalletEntry.ROLE_PARTNER
            val partnerRole = if (amIOwner) LmnWalletEntry.ROLE_PARTNER else LmnWalletEntry.ROLE_OWNER
            val myName = if (amIOwner) wallet.ownerName else wallet.partnerName
            val otherName = if (amIOwner) wallet.partnerName else wallet.ownerName
            val currency = wallet.currencySymbol.ifBlank { "₹" }

            val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
            val iGaveTotal = remember(entries, myRole) {
                entries.filter { it.payerRole == myRole }.sumOf { it.amount }
            }
            val otherGaveTotal = remember(entries, partnerRole) {
                entries.filter { it.payerRole == partnerRole }.sumOf { it.amount }
            }
            val netDiff = iGaveTotal - otherGaveTotal

            // Sticky Header Summary Card (like WhatsApp pinned ledger bar)
            LmnWalletSummaryHeader(
                wallet = wallet,
                myName = myName,
                otherName = otherName,
                iGaveTotal = iGaveTotal,
                otherGaveTotal = otherGaveTotal,
                netDiff = netDiff,
                currency = currency,
                onShareLink = { showShareDialog = true },
                onShareSummaryWhatsApp = {
                    val summaryText = buildString {
                        append("💑 *${wallet.title}* ($myName & $otherName)\n")
                        append("• $myName gave: ${formatLmnAmount(iGaveTotal, currency)}\n")
                        append("• $otherName gave: ${formatLmnAmount(otherGaveTotal, currency)}\n")
                        when {
                            netDiff > 0.0 -> append("➡️ Net: $myName gave ${formatLmnAmount(netDiff, currency)} more\n")
                            netDiff < 0.0 -> append("⬅️ Net: $otherName gave ${formatLmnAmount(abs(netDiff), currency)} more\n")
                            else -> append("✅ All Settled!\n")
                        }
                        if (entries.isNotEmpty()) {
                            append("\nRecent entries:\n")
                            entries.takeLast(5).forEach { e ->
                                val giver = if (e.payerRole == myRole) myName else otherName
                                val noteSuffix = if (e.note.isNotBlank()) " (${e.note})" else ""
                                append("• $giver gave ${formatLmnAmount(e.amount, currency)}$noteSuffix\n")
                            }
                        }
                        append("\n🔑 Wallet Code: ${wallet.shareCode}")
                    }
                    ShareUtils.shareTextViaWhatsApp(context, summaryText, "Share LMN Wallet Summary")
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            // WhatsApp-style Chat Stream of Given/Received Entries
            val listState = rememberLazyListState()
            LaunchedEffect(entries.size) {
                if (entries.isNotEmpty()) {
                    listState.animateScrollToItem(entries.size - 1)
                }
            }

            val isDark = isSystemInDarkTheme()
            val chatBg = if (isDark) Color(0xFF0B141A) else Color(0xFFEFEAE2)
            val myBubbleColor = if (isDark) Color(0xFF005C4B) else Color(0xFFD9FDD3)
            val otherBubbleColor = if (isDark) Color(0xFF202C33) else Color(0xFFFFFFFF)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(chatBg)
            ) {
                if (entriesState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (entries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Just like WhatsApp! 💬",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Type an amount below and tap \"I Gave →\" or \"← $otherName Gave\". Share the link above so $otherName can add or delete anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            val isMine = entry.payerRole == myRole
                            LmnWhatsAppBubble(
                                entry = entry,
                                isMine = isMine,
                                myName = myName,
                                otherName = otherName,
                                currency = currency,
                                bubbleColor = if (isMine) myBubbleColor else otherBubbleColor,
                                isDark = isDark,
                                onEdit = { entryToEdit = entry },
                                onDelete = { viewModel.deleteLmnWalletEntry(wallet.id, entry.id) },
                                onWhatsAppSingle = {
                                    val giver = if (isMine) myName else otherName
                                    val receiver = if (isMine) otherName else myName
                                    val notePart = if (entry.note.isNotBlank()) "\n📝 Note: ${entry.note}" else ""
                                    ShareUtils.shareTextViaWhatsApp(
                                        context,
                                        "💸 *LMN Wallet Entry*\n$giver gave $receiver: ${formatLmnAmount(entry.amount, currency)}$notePart",
                                        "Send Entry on WhatsApp"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // WhatsApp-style Bottom Composer Bar
            LmnWhatsAppComposerBar(
                otherName = otherName,
                currency = currency,
                onSendEntry = { role, amount, note ->
                    viewModel.addLmnWalletEntry(
                        walletId = wallet.id,
                        ownerId = wallet.ownerId,
                        payerRole = role,
                        amount = amount,
                        note = note
                    )
                },
                myRole = myRole,
                partnerRole = partnerRole
            )
        }
    }
}

@Composable
private fun LmnWalletOnboardingView(
    defaultOwnerName: String,
    isCreating: Boolean,
    onQuickCreate: (ownerName: String, partnerName: String, currency: String) -> Unit,
    onOpenJoinDialog: () -> Unit
) {
    var ownerName by remember(defaultOwnerName) { mutableStateOf(defaultOwnerName) }
    var partnerName by remember { mutableStateOf("Wife") }
    var currency by remember { mutableStateOf("₹") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF128C7E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "LMN Wallet",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Mine & My Wife's Shared Ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Track what you gave her & what she gave you — as simple as sending a WhatsApp message. Share the link with her so she can add or delete entries too.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("My Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = partnerName,
                        onValueChange = { partnerName = it },
                        label = { Text("Wife / Partner") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Currency:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    WalletConfig.CURRENCY_OPTIONS.forEach { sym ->
                        FilterChip(
                            selected = currency == sym,
                            onClick = { currency = sym },
                            label = { Text(sym, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Button(
                    onClick = { onQuickCreate(ownerName, partnerName, currency) },
                    enabled = !isCreating,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_create_lmn_wallet")
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Shared LMN Wallet", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onOpenJoinDialog,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("btn_open_join_lmn_dialog")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Join Partner's Link / Code", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LmnWalletSummaryHeader(
    wallet: LmnWallet,
    myName: String,
    otherName: String,
    iGaveTotal: Double,
    otherGaveTotal: Double,
    netDiff: Double,
    currency: String,
    onShareLink: () -> Unit,
    onShareSummaryWhatsApp: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = Color(0xFF075E54),
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lmn_wallet_summary_header")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${wallet.title} • $myName & $otherName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            netDiff > 0.0 -> "You gave ${formatLmnAmount(netDiff, currency)} more"
                            netDiff < 0.0 -> "$otherName gave ${formatLmnAmount(abs(netDiff), currency)} more"
                            else -> "Account is settled ✓"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFD9FDD3)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onShareLink,
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF25D366),
                        modifier = Modifier.testTag("btn_share_lmn_whatsapp")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Wallet Link", tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share Link", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    IconButton(
                        onClick = onShareSummaryWhatsApp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Summary on WhatsApp", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_lmn_wallet_settings")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "LMN Wallet Settings", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("I Gave", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                        Text(
                            text = formatLmnAmount(iGaveTotal, currency),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD9FDD3)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$otherName Gave", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatLmnAmount(otherGaveTotal, currency),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LmnWhatsAppBubble(
    entry: LmnWalletEntry,
    isMine: Boolean,
    myName: String,
    otherName: String,
    currency: String,
    bubbleColor: Color,
    isDark: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWhatsAppSingle: () -> Unit
) {
    val primaryText = if (isDark) Color(0xFFE9EDEF) else Color(0xFF111B21)
    val secondaryText = if (isDark) Color(0xFFAEBAC1) else Color(0xFF667781)
    val accentTint = if (isMine) Color(0xFF128C7E) else Color(0xFF0284C7)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = bubbleColor,
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(min = 175.dp, max = 305.dp)
                .clickable(onClick = onEdit)
                .testTag("lmn_entry_bubble_${entry.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isMine) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isMine) "You gave $otherName" else "$otherName gave you",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentTint
                    )
                }

                Text(
                    text = formatLmnAmount(entry.amount, currency),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText
                )

                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        fontSize = 13.sp,
                        color = primaryText
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val addedBy = entry.createdByName.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                    Text(
                        text = "${formatBubbleTime(entry.entryTimeMillis, entry.createdAt?.seconds)}$addedBy",
                        fontSize = 10.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onWhatsAppSingle,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share entry on WhatsApp",
                                tint = secondaryText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit entry",
                                tint = secondaryText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("delete_lmn_entry_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete entry",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LmnWhatsAppComposerBar(
    otherName: String,
    currency: String,
    myRole: String,
    partnerRole: String,
    onSendEntry: (payerRole: String, amount: Double, note: String) -> Unit
) {
    val context = LocalContext.current
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    fun submit(role: String) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0 || amount > 1_000_000_000.0) {
            Toast.makeText(context, "Enter amount greater than 0", Toast.LENGTH_SHORT).show()
            return
        }
        onSendEntry(role, amount, noteText.trim())
        amountText = ""
        noteText = ""
    }

    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currency)") },
                    placeholder = { Text("500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("input_lmn_amount")
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Vegetables, cash...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("input_lmn_note")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { submit(partnerRole) },
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_lmn_partner_gave")
                ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$otherName Gave",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { submit(myRole) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_lmn_i_gave")
                ) {
                    Text(
                        text = "I Gave",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CreateLmnWalletDialog(
    defaultOwnerName: String,
    isCreating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, ownerName: String, partnerName: String, currency: String) -> Unit
) {
    var title by remember { mutableStateOf("LMN Wallet") }
    var ownerName by remember(defaultOwnerName) { mutableStateOf(defaultOwnerName) }
    var partnerName by remember { mutableStateOf("Wife") }
    var currency by remember { mutableStateOf("₹") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New LMN Wallet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Wallet Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("My Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { partnerName = it },
                    label = { Text("Wife / Partner Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WalletConfig.CURRENCY_OPTIONS.forEach { sym ->
                        FilterChip(
                            selected = currency == sym,
                            onClick = { currency = sym },
                            label = { Text(sym, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, ownerName, partnerName, currency) },
                enabled = !isCreating
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun JoinLmnWalletDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var rawInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join Shared LMN Wallet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste the WhatsApp invite message, link, or LMN Wallet code sent by your partner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = { Text("Link or Wallet Code (e.g. LMN...)") },
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_join_lmn_code")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(rawInput) },
                enabled = rawInput.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_join_lmn")
            ) {
                Text("Open Wallet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LmnShareWalletDialog(
    wallet: LmnWallet,
    onDismiss: () -> Unit,
    onShareWhatsApp: (gitHubPagesBaseUrl: String) -> Unit,
    onShareHtmlCard: () -> Unit,
    onCopyLink: (gitHubPagesBaseUrl: String) -> Unit
) {
    val context = LocalContext.current
    var gitHubPagesUrl by remember { mutableStateOf(ShareUtils.getGitHubPagesBaseUrl(context)) }
    var showPagesGuide by remember { mutableStateOf(false) }

    val normalizedPagesUrl = ShareUtils.normalizeGitHubPagesBaseUrl(gitHubPagesUrl)
    val previewLink = if (normalizedPagesUrl.isNotBlank()) {
        ShareUtils.buildLmnWalletWebLink(wallet.shareCode, normalizedPagesUrl)
    } else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF128C7E))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share LMN Wallet", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Share with ${wallet.partnerName} so she can open the shared wallet, add what she gave, or edit/delete entries live!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wallet Code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(wallet.shareCode, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                        }
                        IconButton(
                            onClick = { copyText(context, wallet.shareCode, "Copied ${wallet.shareCode}") }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Wallet Code")
                        }
                    }
                }

                OutlinedTextField(
                    value = gitHubPagesUrl,
                    onValueChange = {
                        gitHubPagesUrl = it
                        ShareUtils.saveGitHubPagesBaseUrl(context, it)
                    },
                    label = { Text("GitHub Pages Link URL (Optional)") },
                    placeholder = { Text("https://username.github.io/HomeKeep") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_github_pages_url")
                )

                if (previewLink.isNotBlank()) {
                    Text(
                        text = "Clickable Link: $previewLink",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF128C7E),
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Tip: Paste your GitHub Pages URL above for a clickable web link, or send the openable .html card below right now.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = { showPagesGuide = !showPagesGuide },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (showPagesGuide) "Hide GitHub Pages setup ▲" else "How to enable GitHub Pages (1 min) ▼",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showPagesGuide) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "1. Push this project to GitHub.\n" +
                                "2. Open GitHub Repo → Settings → Pages.\n" +
                                "3. Set Source = Deploy from branch (main), Folder = /docs.\n" +
                                "4. Paste your https://username.github.io/repo URL above!",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val saved = ShareUtils.saveGitHubPagesBaseUrl(context, gitHubPagesUrl)
                        onShareWhatsApp(saved)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_dialog_share_lmn_whatsapp")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (previewLink.isNotBlank()) "Send GitHub Pages Link on WhatsApp" else "Send Invite on WhatsApp",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onShareHtmlCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_dialog_share_lmn_html")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Openable Card (.html)")
                }

                OutlinedButton(
                    onClick = {
                        val saved = ShareUtils.saveGitHubPagesBaseUrl(context, gitHubPagesUrl)
                        onCopyLink(saved)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Invite & Code")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun LmnWalletSettingsDialog(
    wallet: LmnWallet,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, ownerName: String, partnerName: String, currency: String, linkEnabled: Boolean) -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(wallet.id) { mutableStateOf(wallet.title) }
    var ownerName by remember(wallet.id) { mutableStateOf(wallet.ownerName) }
    var partnerName by remember(wallet.id) { mutableStateOf(wallet.partnerName) }
    var currency by remember(wallet.id) { mutableStateOf(wallet.currencySymbol) }
    var linkEnabled by remember(wallet.id) { mutableStateOf(wallet.linkEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("LMN Wallet Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Wallet Title") },
                    enabled = isOwner,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Creator Name") },
                    enabled = isOwner,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { partnerName = it },
                    label = { Text("Partner Name (Wife)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalletConfig.CURRENCY_OPTIONS.forEach { sym ->
                            FilterChip(
                                selected = currency == sym,
                                onClick = { currency = sym },
                                label = { Text(sym, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share Link Active", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Allow partner to join & edit", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = linkEnabled, onCheckedChange = { linkEnabled = it })
                    }
                }

                HorizontalDivider()

                if (isOwner) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete LMN Wallet")
                    }
                } else {
                    OutlinedButton(
                        onClick = onLeave,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Leave Shared LMN Wallet")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, ownerName, partnerName, currency, linkEnabled) },
                enabled = partnerName.isNotBlank() && (!isOwner || (title.isNotBlank() && ownerName.isNotBlank()))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditLmnEntryDialog(
    entry: LmnWalletEntry,
    amIOwner: Boolean,
    myName: String,
    otherName: String,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (payerRole: String, amount: Double, note: String) -> Unit,
    onDelete: () -> Unit
) {
    val myRole = if (amIOwner) LmnWalletEntry.ROLE_OWNER else LmnWalletEntry.ROLE_PARTNER
    val partnerRole = if (amIOwner) LmnWalletEntry.ROLE_PARTNER else LmnWalletEntry.ROLE_OWNER

    var selectedRole by remember(entry.id) { mutableStateOf(entry.payerRole) }
    var amountText by remember(entry.id) { mutableStateOf(DecimalFormat("#.##").format(entry.amount)) }
    var noteText by remember(entry.id) { mutableStateOf(entry.note) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Entry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedRole == myRole,
                        onClick = { selectedRole = myRole },
                        label = { Text("$myName Gave") }
                    )
                    FilterChip(
                        selected = selectedRole == partnerRole,
                        onClick = { selectedRole = partnerRole },
                        label = { Text("$otherName Gave") }
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { { Text(it) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Entry")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0 || amt > 1_000_000_000.0) {
                        errorMsg = "Enter a valid amount > 0"
                        return@Button
                    }
                    onSave(selectedRole, amt, noteText.trim())
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun copyText(context: Context, text: String, toastMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("LMN Wallet", text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
