package com.app.lichngansach

import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalTime
import java.util.UUID

private val DayLabels = listOf(
    1 to "T2",
    2 to "T3",
    3 to "T4",
    4 to "T5",
    5 to "T6",
    6 to "T7",
    7 to "CN"
)

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

private fun formatRepeatSummary(days: List<Int>): String = when {
    days.isEmpty() -> "Một lần"
    days.size == 7 -> "Hàng ngày"
    days.sorted() == listOf(1, 2, 3, 4, 5) -> "Thứ 2 – Thứ 6"
    days.sorted() == listOf(6, 7) -> "Cuối tuần"
    else -> days.sorted().mapNotNull { d -> DayLabels.find { it.first == d }?.second }.joinToString(", ")
}

private fun resolveAudioDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "Nhạc tùy chỉnh"
}

private fun copyAudioToInternal(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "ringtones").apply { mkdirs() }
    val destFile = File(dir, "alarm_${System.currentTimeMillis()}.audio")
    context.contentResolver.openInputStream(uri)?.use { input ->
        destFile.outputStream().use { output ->
            input.copyTo(output)
        }
    }
    if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
}.getOrNull()

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val opened = runCatching {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess

        if (!opened) {
            runCatching {
                val fallback = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    alarms: List<AlarmItem>,
    onSaveAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit
) {
    val context = LocalContext.current
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var hasExactPermission by remember { mutableStateOf(AlarmScheduler.canScheduleExact(context)) }

    // Tự động kiểm tra lại quyền khi quay về từ Cài đặt hệ thống
    DisposableEffect(context, alarms) {
        val activity = context.findComponentActivity()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = AlarmScheduler.canScheduleExact(context)
                hasExactPermission = granted
                if (granted) {
                    alarms.filter { it.enabled }.forEach { AlarmScheduler.schedule(context, it) }
                }
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
        }
    }

    val sortedAlarms = remember(alarms) {
        alarms.sortedWith(compareBy({ it.hour }, { it.minute }))
    }
    val nextActive = remember(sortedAlarms) {
        sortedAlarms.filter { it.enabled }.minByOrNull { AlarmScheduler.nextTriggerTime(it) }
    }

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Báo thức", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = nextActive?.let { AlarmScheduler.remainingText(it) } ?: "Không có báo thức đang bật",
                        fontSize = 13.5.sp,
                        color = if (nextActive != null) AccentPurple else TextSecondary,
                        fontWeight = if (nextActive != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFECEBFA),
                    modifier = Modifier.clickable {
                        AlarmReceiver.stopAlert(context)
                        Toast.makeText(context, "Đã tắt chuông báo thức", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.NotificationsOff,
                            contentDescription = "Tắt chuông",
                            tint = AccentPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Tắt chuông", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentPurple)
                    }
                }
            }

            if (!hasExactPermission) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFF3CD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openExactAlarmSettings(context) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cần bật quyền Báo thức & lời nhắc để chuông reo đúng giờ.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF7C4A03),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Cấp quyền",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentPurple
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (sortedAlarms.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 90.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFFE7E6FA), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Alarm,
                            contentDescription = null,
                            tint = AccentPurple,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Chưa có báo thức nào.\nBấm nút + để tạo báo thức mới.",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sortedAlarms, key = { it.id }) { alarm ->
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingAlarm = alarm
                                    showSheet = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format("%02d:%02d", alarm.hour, alarm.minute),
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.enabled) TextPrimary else TextSecondary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${alarm.label} • ${formatRepeatSummary(alarm.repeatDays)}",
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (alarm.ringtonePath != null) {
                                        Text(
                                            text = "♪ ${alarm.ringtoneName}",
                                            fontSize = 12.sp,
                                            color = AccentPurple,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { checked ->
                                        onToggleAlarm(alarm, checked)
                                        hasExactPermission = AlarmScheduler.canScheduleExact(context)
                                        if (checked) {
                                            Toast.makeText(
                                                context,
                                                AlarmScheduler.remainingText(alarm.copy(enabled = true)),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                IconButton(onClick = { onDeleteAlarm(alarm.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Xóa báo thức",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 96.dp)
                .size(54.dp)
                .shadow(8.dp, CircleShape)
                .background(PrimaryGradient, CircleShape)
                .clip(CircleShape)
                .clickable {
                    editingAlarm = null
                    showSheet = true
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Thêm báo thức", tint = Color.White, modifier = Modifier.size(25.dp))
        }

        if (showSheet) {
            AlarmEditorBottomSheet(
                existing = editingAlarm,
                onDismiss = { showSheet = false },
                onSave = { saved ->
                    onSaveAlarm(saved)
                    hasExactPermission = AlarmScheduler.canScheduleExact(context)
                    if (!hasExactPermission) {
                        Toast.makeText(
                            context,
                            "Đã lưu báo thức. Hãy bật quyền Báo thức & lời nhắc để kêu chính xác từng giây",
                            Toast.LENGTH_LONG
                        ).show()
                        openExactAlarmSettings(context)
                    } else {
                        Toast.makeText(context, AlarmScheduler.remainingText(saved), Toast.LENGTH_SHORT).show()
                    }
                    showSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorBottomSheet(
    existing: AlarmItem?,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = remember { LocalTime.now().plusMinutes(5) }

    var hour by remember { mutableIntStateOf(existing?.hour ?: now.hour) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: now.minute) }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var selectedDays by remember { mutableStateOf(existing?.repeatDays?.toSet() ?: emptySet()) }
    var vibrate by remember { mutableStateOf(existing?.vibrate ?: true) }
    var ringtonePath by remember { mutableStateOf(existing?.ringtonePath) }
    var ringtoneName by remember { mutableStateOf(existing?.ringtoneName ?: "Mặc định") }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val displayName = withContext(Dispatchers.IO) { resolveAudioDisplayName(context, uri) }
                val savedPath = withContext(Dispatchers.IO) { copyAudioToInternal(context, uri) }
                if (savedPath != null) {
                    ringtonePath = savedPath
                    ringtoneName = displayName
                } else {
                    Toast.makeText(context, "Không thể đọc tệp âm thanh này", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (existing == null) "Thêm báo thức" else "Chỉnh sửa báo thức",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.height(14.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SoftRowBg)
                    .clickable {
                        runCatching {
                            TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                        }
                    }
                    .padding(vertical = 16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%02d : %02d", hour, minute),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentPurple
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bấm vào đây để đổi giờ", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftRowBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        runCatching { audioPickerLauncher.launch(arrayOf("audio/*")) }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nhạc chuông",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = ringtoneName,
                        fontSize = 13.sp,
                        color = if (ringtonePath != null) AccentPurple else TextSecondary,
                        fontWeight = if (ringtonePath != null) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    if (ringtonePath != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đặt lại mặc định",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable {
                                    ringtonePath = null
                                    ringtoneName = "Mặc định"
                                }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Lặp lại theo ngày", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DayLabels.forEach { (dayVal, dayText) ->
                    val active = selectedDays.contains(dayVal)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .then(if (active) Modifier.background(PrimaryGradient) else Modifier.background(SoftRowBg))
                            .clickable {
                                selectedDays = if (active) selectedDays - dayVal else selectedDays + dayVal
                            }
                    ) {
                        Text(
                            text = dayText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftRowBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Rung khi báo thức", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
            }

            Spacer(Modifier.height(14.dp))
            TextField(
                value = label,
                onValueChange = { label = it },
                placeholder = { Text("Nhãn báo thức (vd: Thức dậy, Đi làm)", color = Color.LightGray) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = DarkInputBg,
                    unfocusedContainerColor = DarkInputBg,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PrimaryGradient)
                    .clickable {
                        val item = AlarmItem(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            hour = hour,
                            minute = minute,
                            label = label.trim().ifBlank { "Báo thức" },
                            enabled = true,
                            repeatDays = selectedDays.toList().sorted(),
                            vibrate = vibrate,
                            ringtonePath = ringtonePath,
                            ringtoneName = ringtoneName
                        )
                        onSave(item)
                    }
            ) {
                Text("Lưu báo thức", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
