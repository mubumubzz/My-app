package com.example.ui.modals

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.StaffEntity
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.IntercomCallDto
import com.example.util.IntercomManager
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntercomDialog(
    activeStaff: StaffEntity?,
    staffList: List<StaffEntity>,
    calls: List<IntercomCallDto>,
    staffPhones: Map<String, String>,
    playingCallId: String?,
    onDismiss: () -> Unit,
    onSendCall: (targetRole: String, targetName: String, message: String, orderRef: String, audioB64: String, isReply: Boolean) -> Unit,
    onSavePhone: (key: String, phone: String) -> Unit,
    onTogglePlayAudio: (IntercomCallDto) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val isMaster = activeStaff?.role == "cutting_master"

    var targetRole by remember(isMaster) {
        mutableStateOf(if (isMaster) "front_desk" else "cutting_master")
    }
    var targetName by remember(isMaster, staffList) {
        mutableStateOf(
            if (isMaster) {
                staffList.firstOrNull { it.role == "front_desk" || it.role == "admin" }?.name ?: "Front Desk / Sales"
            } else {
                staffList.firstOrNull { it.role == "cutting_master" }?.name ?: "Cutting Master"
            }
        )
    }
    var customMsg by remember { mutableStateOf("") }
    var orderRef by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recSeconds by remember { mutableIntStateOf(0) }
    var editingPhoneKey by remember { mutableStateOf<Pair<String, String>?>(null) }

    val targetPhoneKey = remember(targetRole, targetName) {
        if (targetRole == "all") "cutting_master" else targetRole
    }
    val savedTargetPhone = staffPhones[targetPhoneKey].orEmpty()

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recSeconds = 0
            while (isRecording && recSeconds < 10) {
                delay(1000L)
                recSeconds++
            }
            if (isRecording) {
                isRecording = false
                val audioB64 = IntercomManager.stopRecordingToDataUri()
                if (audioB64 != null) {
                    onSendCall(
                        targetRole,
                        targetName,
                        customMsg.trim().ifBlank { "Voice Note (${recSeconds}s)" },
                        orderRef.trim(),
                        audioB64,
                        false
                    )
                    customMsg = ""
                } else {
                    onToast("Voice clip could not be encoded cleanly — try shorter clip")
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            IntercomManager.cancelRecording()
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = IntercomManager.startRecording(context)
            if (started) {
                isRecording = true
            } else {
                onToast("Microphone unavailable on this device")
            }
        } else {
            onToast("Microphone permission is needed for Walkie-Talkie voice calls")
        }
    }

    fun startOrStopVoiceRecording() {
        if (isRecording) {
            isRecording = false
            val audioB64 = IntercomManager.stopRecordingToDataUri()
            if (audioB64 != null) {
                onSendCall(
                    targetRole,
                    targetName,
                    customMsg.trim().ifBlank { "Voice Note (${recSeconds.coerceAtLeast(1)}s)" },
                    orderRef.trim(),
                    audioB64,
                    false
                )
                customMsg = ""
            } else {
                onToast("Recording too short — hold or speak for 1-9 seconds")
            }
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val started = IntercomManager.startRecording(context)
                if (started) {
                    isRecording = true
                } else {
                    onToast("Microphone unavailable on this device")
                }
            } else {
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = BurnishedGold)
                        Column {
                            Text(
                                "Atelier Intercom • Call Staff",
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                            Text(
                                "Salesman ↔ Cutting Master Live Ring & Voice",
                                color = GoldLight,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Intercom", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Target Selection
                    Text(
                        "RING / CALL TARGET",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.blue
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val targets = buildList {
                            add("cutting_master" to "Cutting Master")
                            add("front_desk" to "Front Desk / Sales")
                            add("all" to "All Staff")
                            staffList.filter { it.id != activeStaff?.id }.forEach { st ->
                                add(st.role to st.name)
                            }
                        }.distinctBy { "${it.first}:${it.second}" }

                        targets.forEach { (roleKey, label) ->
                            val selected = targetRole == roleKey && targetName == label
                            OutlinedButton(
                                onClick = {
                                    targetRole = roleKey
                                    targetName = label
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) NavyObsidian else kc.cardBg,
                                    contentColor = if (selected) PureWhite else kc.textPrimary
                                ),
                                border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("intercom_target_$roleKey")
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    // Direct Phone / WhatsApp Bar
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "DIRECT PHONE ($targetName)",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = kc.textMuted
                                )
                                Text(
                                    savedTargetPhone.ifBlank { "Tap Edit to save Master / Staff mobile #" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (savedTargetPhone.isBlank()) kc.textMuted else kc.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingPhoneKey = targetPhoneKey to targetName },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Direct Phone", tint = kc.blue, modifier = Modifier.size(18.dp))
                                }
                                if (savedTargetPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$savedTargetPhone")).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldSuccess)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Dial", fontSize = 11.sp, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            AtelierPrintManager.shareToWhatsApp(
                                                context,
                                                savedTargetPhone,
                                                "🔔 *Atelier Call* (${activeStaff?.name ?: "Staff"} -> $targetName)" +
                                                    if (orderRef.isNotBlank()) " — Order #${orderRef.trim()}" else ""
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("WA", fontSize = 11.sp, color = GoldDark, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }

                    // 1-Tap Quick Call Presets
                    Text(
                        "1-TAP RING PRESETS",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.goldText
                    )
                    val presets = if (isMaster) {
                        listOf(
                            "Coming Now" to "✅ Coming to Front Desk",
                            "Order Ready" to "🛍️ Order Ready for Delivery",
                            "2 Mins Busy" to "⏳ Finishing Cut — 2 Mins",
                            "Need Material" to "🧵 Need Fabric / Trim"
                        )
                    } else {
                        listOf(
                            "Come Front Desk" to "🔔 Come to Front Desk",
                            "Measurement Doubt" to "📏 Measurement Doubt",
                            "Urgent Fitting" to "⚡ Urgent Customer Fitting",
                            "Customer Waiting" to "👩 Customer Waiting at Counter"
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEachIndexed { i, (shortLbl, msgText) ->
                            Button(
                                onClick = {
                                    onSendCall(targetRole, targetName, msgText, orderRef.trim(), "", isMaster)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (i == 0) GoldDark else kc.amberSoft,
                                    contentColor = if (i == 0) PureWhite else kc.amberOnSoft
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp).testTag("intercom_preset_$i")
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(shortLbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    // Walkie-Talkie + Custom Note
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = orderRef,
                            onValueChange = { orderRef = it },
                            label = { Text("Order # (Opt)") },
                            placeholder = { Text("KFF-101") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = customMsg,
                            onValueChange = { customMsg = it },
                            label = { Text("Message to $targetName") },
                            placeholder = { Text("Please check sleeve size...") },
                            singleLine = true,
                            modifier = Modifier.weight(1.6f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { startOrStopVoiceRecording() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) CrimsonError else AtelierBlue,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("intercom_voice_btn")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                if (isRecording) "Stop & Send (${recSeconds}s / 10s)" else "Voice Call (10s)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                val msg = customMsg.trim().ifBlank { "Please come / respond" }
                                onSendCall(targetRole, targetName, msg, orderRef.trim(), "", isMaster)
                                customMsg = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                            modifier = Modifier.weight(0.85f).height(44.dp).testTag("intercom_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Ring & Send", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = kc.sandBorder)

                    // Live Call Feed
                    Text(
                        "RECENT INTERCOM CALLS (${calls.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.textPrimary
                    )

                    if (calls.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = kc.subtleBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            Text(
                                "No intercom calls yet. Tap a Quick Call preset or Voice Call to ring Cutting Master or Salesman.",
                                fontSize = 11.5.sp,
                                color = kc.textMuted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        calls.forEach { call ->
                            val isPlaying = playingCallId == call.id
                            val isReplyCard = call.isReply
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isReplyCard) kc.emeraldSoft else kc.amberSoft,
                                border = BorderStroke(1.dp, if (isReplyCard) kc.emerald else BurnishedGold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${call.senderName} → ${call.targetName}",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp,
                                            color = kc.textPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            AtelierPrintManager.formatDateTime(call.dateIso),
                                            fontSize = 10.sp,
                                            color = kc.textMuted
                                        )
                                    }
                                    Text(
                                        call.message + if (call.orderRef.isNotBlank()) " • Order #${call.orderRef}" else "",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = kc.textPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (call.audioB64.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onTogglePlayAudio(call) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = kc.blue
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    if (isPlaying) "Stop Voice" else "Play Voice",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = kc.blue
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onSendCall(
                                                    call.senderRole,
                                                    call.senderName,
                                                    if (isMaster) "✅ Coming to Desk Now" else "👍 Copy / Received",
                                                    call.orderRef,
                                                    "",
                                                    true
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(14.dp), tint = kc.emerald)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                if (isMaster) "Coming Now" else "Quick Reply",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = kc.emerald
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPhoneKey?.let { (roleKey, label) ->
        var phoneDraft by remember(roleKey) { mutableStateOf(staffPhones[roleKey].orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingPhoneKey = null },
            title = { Text("Direct Mobile for $label", fontWeight = FontWeight.Black, fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = phoneDraft,
                    onValueChange = { phoneDraft = it },
                    label = { Text("UAE Mobile / WhatsApp") },
                    placeholder = { Text("050 123 4567") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePhone(roleKey, phoneDraft)
                        editingPhoneKey = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                ) {
                    Text("Save Number")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPhoneKey = null }) { Text("Cancel") }
            }
        )
    }
}
