package com.app.lichngansach

import android.app.TimePickerDialog
import android.widget.Toast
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    events: List<CalendarEvent>,
    onAddEvent: (CalendarEvent) -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    val context = LocalContext.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddSheet by remember { mutableStateOf(false) }

    val dayEvents = remember(events, selectedDate) {
        events.filter { it.dateIso == selectedDate.toString() }
    }
    val selectedLunar = remember(selectedDate) {
        LunarCalendar.convertSolar2Lunar(selectedDate.dayOfMonth, selectedDate.monthValue, selectedDate.year)
    }

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Lịch", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Sự kiện & lịch âm của bạn", fontSize = 13.sp, color = TextSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFECEBFA),
                    modifier = Modifier.clickable { ReminderReceiver.testNow(context) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = "Thử thông báo",
                            tint = AccentPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Thử thông báo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentPurple)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape)
                                .clickable { currentMonth = currentMonth.minusMonths(1) }
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Tháng trước", tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = "tháng ${currentMonth.monthValue} năm ${currentMonth.year}",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(32.dp).clip(CircleShape)
                                .clickable { currentMonth = currentMonth.plusMonths(1) }
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Tháng sau", tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val weekdays = listOf("CN", "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEachIndexed { idx, label ->
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (idx == 0 || idx == 6) WeekendRed else TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    val firstOfMonth = currentMonth.atDay(1)
                    val startOffset = firstOfMonth.dayOfWeek.value % 7
                    val gridStart = firstOfMonth.minusDays(startOffset.toLong())
                    val weekCount = (startOffset + currentMonth.lengthOfMonth() + 6) / 7

                    for (week in 0 until weekCount) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.5.dp)) {
                            for (dow in 0 until 7) {
                                val cellDate = gridStart.plusDays((week * 7 + dow).toLong())
                                val inMonth = cellDate.month == currentMonth.month
                                val isSelected = cellDate == selectedDate
                                val lunar = LunarCalendar.convertSolar2Lunar(cellDate.dayOfMonth, cellDate.monthValue, cellDate.year)
                                val cellEvents = events.filter { it.dateIso == cellDate.toString() }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedDate = cellDate
                                            if (!inMonth) currentMonth = YearMonth.from(cellDate)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(if (isSelected) AccentPurple else Color.Transparent, CircleShape)
                                    ) {
                                        Text(
                                            text = "${cellDate.dayOfMonth}",
                                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp),
                                            color = when {
                                                isSelected -> Color.White
                                                !inMonth -> Color(0xFFB8BCCB)
                                                dow == 0 -> WeekendRed
                                                else -> TextPrimary
                                            }
                                        )
                                    }
                                    Text(
                                        text = lunar.shortLabel(),
                                        style = TextStyle(fontSize = 9.5.sp, lineHeight = 11.sp),
                                        color = if (!inMonth) Color(0xFFC5C9D6) else TextSecondary
                                    )
                                    if (cellEvents.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier.padding(top = 1.dp).size(4.dp)
                                                .background(Color(cellEvents.first().colorHex), CircleShape)
                                        )
                                    } else {
                                        Spacer(Modifier.height(5.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dowText = when (selectedDate.dayOfWeek) {
                    DayOfWeek.MONDAY -> "Thứ Hai"
                    DayOfWeek.TUESDAY -> "Thứ Ba"
                    DayOfWeek.WEDNESDAY -> "Thứ Tư"
                    DayOfWeek.THURSDAY -> "Thứ Năm"
                    DayOfWeek.FRIDAY -> "Thứ Sáu"
                    DayOfWeek.SATURDAY -> "Thứ Bảy"
                    DayOfWeek.SUNDAY -> "Chủ Nhật"
                }
                val formatted = selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                Text("$dowText, $formatted", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEBECEF)) {
                    Text(
                        text = selectedLunar.fullLabel(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF4B5563)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (dayEvents.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 86.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(54.dp).background(Color(0xFFE7E6FA), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EventNote, contentDescription = null, tint = AccentPurple, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Chưa có sự kiện nào trong ngày này.\nBấm nút + để thêm mới.",
                        textAlign = TextAlign.Center,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(dayEvents, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.width(6.dp).height(40.dp).background(Color(item.colorHex), RoundedCornerShape(4.dp)))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                    if (item.hasSpecificTime || item.reminderEnabled) {
                                        val suffix = if (item.reminderEnabled) " • Có nhắc nhở" else ""
                                        Text(
                                            text = String.format("%02d:%02d%s", item.hour, item.minute, suffix),
                                            fontSize = 12.sp,
                                            color = AccentPurple,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (item.note.isNotBlank()) {
                                        Text(item.note, fontSize = 13.sp, color = TextSecondary)
                                    }
                                }
                                IconButton(onClick = { onDeleteEvent(item.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Xóa", tint = TextSecondary)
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
                .clickable { showAddSheet = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Thêm sự kiện", tint = Color.White, modifier = Modifier.size(25.dp))
        }

        if (showAddSheet) {
            AddEventBottomSheet(
                selectedDate = selectedDate,
                onDismiss = { showAddSheet = false },
                onSave = { event ->
                    onAddEvent(event)
                    if (event.reminderEnabled) {
                        val target = LocalDateTime.of(
                            selectedDate.year,
                            selectedDate.monthValue,
                            selectedDate.dayOfMonth,
                            event.hour,
                            event.minute
                        )
                        if (target.isAfter(LocalDateTime.now())) {
                            Toast.makeText(
                                context,
                                String.format("Đã hẹn thông báo lúc %02d:%02d", event.hour, event.minute),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Giờ đã chọn nằm trong quá khứ nên thông báo không kích hoạt",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    showAddSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEventBottomSheet(
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit
) {
    val context = LocalContext.current
    val defaultTime = remember(selectedDate) {
        if (selectedDate == LocalDate.now()) LocalTime.now().plusMinutes(2) else LocalTime.of(8, 0)
    }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var hasTime by remember { mutableStateOf(false) }
    var hour by remember { mutableIntStateOf(defaultTime.hour) }
    var minute by remember { mutableIntStateOf(defaultTime.minute) }
    var selectedColor by remember { mutableLongStateOf(EventPalette.first()) }
    var reminder by remember { mutableStateOf(false) }

    val darkColors = TextFieldDefaults.colors(
        focusedContainerColor = DarkInputBg,
        unfocusedContainerColor = DarkInputBg,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Thêm sự kiện / đánh dấu ngày", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(14.dp))

            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Tiêu đề", color = Color.LightGray) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = darkColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Ghi chú (không bắt buộc)", color = Color.LightGray) },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = darkColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            Surface(shape = RoundedCornerShape(16.dp), color = SoftRowBg, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Đặt giờ cụ thể", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        if (hasTime) {
                            Text(
                                text = String.format("Giờ đã chọn: %02d:%02d (bấm để đổi)", hour, minute),
                                fontSize = 12.sp,
                                color = AccentPurple,
                                modifier = Modifier.clickable {
                                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                                }
                            )
                        }
                    }
                    Switch(
                        checked = hasTime,
                        onCheckedChange = {
                            hasTime = it
                            if (it) TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Màu đánh dấu", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
            Spacer(Modifier.height(8.dp))

            EventPalette.chunked(8).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    rowColors.forEach { hex ->
                        val active = hex == selectedColor
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(if (active) Modifier.border(2.dp, TextPrimary, CircleShape) else Modifier)
                                .clickable { selectedColor = hex }
                        ) {
                            if (active) Icon(Icons.Default.Check, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = SoftRowBg, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nhắc nhở", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text(
                            text = if (reminder) String.format("Thông báo lúc %02d:%02d", hour, minute)
                            else "Gửi thông báo khi sự kiện diễn ra",
                            fontSize = 12.sp,
                            color = if (reminder) AccentPurple else TextSecondary
                        )
                    }
                    Switch(
                        checked = reminder,
                        onCheckedChange = { checked ->
                            reminder = checked
                            if (checked && !hasTime) {
                                hasTime = true
                                TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PrimaryGradient)
                    .clickable {
                        if (title.isNotBlank()) {
                            onSave(
                                CalendarEvent(
                                    dateIso = selectedDate.toString(),
                                    title = title.trim(),
                                    note = note.trim(),
                                    hasSpecificTime = hasTime || reminder,
                                    hour = hour,
                                    minute = minute,
                                    colorHex = selectedColor,
                                    reminderEnabled = reminder
                                )
                            )
                        }
                    }
            ) {
                Text("Lưu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
