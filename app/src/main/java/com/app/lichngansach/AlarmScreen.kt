package com.app.lichngansach

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime

private val DayLabels = listOf(
    1 to "T2",
    2 to "T3",
    3 to "T4",
    4 to "T5",
    5 to "T6",
    6 to "T7",
    7 to "CN"
)

private fun formatRepeatSummary(days: List<Int>): String = when {
    days.isEmpty() -> "Một lần"
    days.size == 7 -> "Hàng ngày"
    days.sorted() == listOf(1, 2, 3, 4, 5) -> "Thứ 2 – Thứ 6"
    days.sorted() == listOf(6, 7) -> "Cuối tuần"
    else -> days.sorted().mapNotNull { d -> DayLabels.find { it.first == d }?.second }.joinToString(", ")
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

                // Nút tắt nhanh nếu chuông đang kêu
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

            Spacer(Modifier.height(16.dp))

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
                                        color = TextSecondary
                                    )
                                }

                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { checked ->
                                        onToggleAlarm(alarm, checked)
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

        // Nút FAB +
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
                    Toast.makeText(context, AlarmScheduler.remainingText(saved), Toast.LENGTH_SHORT).show()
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
    val now = remember { LocalTime.now().plusMinutes(5) }
    var hour by remember { mutableIntStateOf(existing?.hour ?: now.hour) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: now.minute) }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var selectedDays by remember { mutableStateOf(existing?.repeatDays?.toSet() ?: emptySet()) }
    var vibrate by remember { mutableStateOf(existing?.vibrate ?: true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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

            // Khung chọn giờ lớn (bấm vào để mở đồng hồ chọn giờ)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SoftRowBg)
                    .clickable {
                        TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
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
                            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                            hour = hour,
                            minute = minute,
                            label = label.trim().ifBlank { "Báo thức" },
                            enabled = true,
                            repeatDays = selectedDays.toList().sorted(),
                            vibrate = vibrate
                        )
                        onSave(item)
                    }
            ) {
                Text("Lưu báo thức", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
