package com.app.lichngansach

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun categoryIcon(key: String): ImageVector = when (key) {
    "food" -> Icons.Default.Restaurant
    "transport" -> Icons.Default.TwoWheeler
    "shopping" -> Icons.Default.ShoppingBag
    "bills" -> Icons.Default.ReceiptLong
    "entertainment" -> Icons.Default.Movie
    "health" -> Icons.Default.LocalHospital
    "education" -> Icons.Default.School
    else -> Icons.Default.Category
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetScreen(
    state: AppStateData,
    onUpdateTotalFund: (Long) -> Unit,
    onUpdateCategoryLimit: (String, Long) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onAddExpense: (ExpenseItem) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Hạng mục, 1: Lịch sử
    var showFundDialog by remember { mutableStateOf(false) }
    var fundDialogIsAdd by remember { mutableStateOf(true) }
    var editingCategory by remember { mutableStateOf<BudgetCategory?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }

    val totalAllocated = state.categories.sumOf { it.allocated }
    val unallocated = (state.totalFund - totalAllocated).coerceAtLeast(0L)
    val totalSpent = state.expenses.sumOf { it.amount }

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Ngân sách", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Quản lý quỹ & chi tiêu của bạn", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(14.dp))

            // Segmented control Hạng mục / Lịch sử
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE9EBF2), RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                listOf("Hạng mục", "Lịch sử").forEachIndexed { idx, label ->
                    val active = subTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .then(if (active) Modifier.background(PrimaryGradient) else Modifier)
                            .clickable { subTab = idx }
                    ) {
                        Text(
                            text = label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (active) Color.White else TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Thẻ Tổng quỹ gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(PrimaryGradient)
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tổng quỹ của bạn", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                .clickable {
                                    fundDialogIsAdd = false
                                    showFundDialog = true
                                }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa quỹ", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(formatVnd(state.totalFund), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Đã chia", color = Color.White.copy(0.8f), fontSize = 12.sp)
                            Text(formatVnd(totalAllocated), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Chưa chia", color = Color.White.copy(0.8f), fontSize = 12.sp)
                            Text(formatVnd(unallocated), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Đã chi", color = Color.White.copy(0.8f), fontSize = 12.sp)
                            Text(formatVnd(totalSpent), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable {
                                fundDialogIsAdd = true
                                showFundDialog = true
                            }
                    ) {
                        Text("+ Nạp thêm quỹ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (subTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hạng mục của bạn", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = "+ Thêm mục",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentPurple,
                        modifier = Modifier.clickable { showAddCategoryDialog = true }
                    )
                }
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.categories, key = { it.id }) { cat ->
                        val spent = state.expenses.filter { it.categoryId == cat.id }.sumOf { it.amount }
                        val ratio = if (cat.allocated > 0) (spent.toFloat() / cat.allocated).coerceIn(0f, 1f) else 0f

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingCategory = cat }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Color(cat.colorHex).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                ) {
                                    Icon(categoryIcon(cat.iconKey), contentDescription = null, tint = Color(cat.colorHex))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                        Text(formatVnd((cat.allocated - spent).coerceAtLeast(0L)), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        color = Color(cat.colorHex),
                                        trackColor = Color(0xFFECEEF4),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("${formatVnd(spent)} / ${formatVnd(cat.allocated)}", fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.expenses.isEmpty()) {
                        item {
                            Text(
                                "Chưa có khoản chi tiêu nào.",
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 32.dp)
                            )
                        }
                    }
                    items(state.expenses.reversed(), key = { it.id }) { exp ->
                        val cat = state.categories.find { it.id == exp.categoryId }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(cat?.colorHex ?: 0xFF94A3B8).copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                ) {
                                    Icon(categoryIcon(cat?.iconKey ?: "other"), contentDescription = null, tint = Color(cat?.colorHex ?: 0xFF94A3B8))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                    Text("${cat?.name ?: "Khác"} • ${exp.dateIso}", fontSize = 12.sp, color = TextSecondary)
                                }
                                Text("-${formatVnd(exp.amount)}", fontWeight = FontWeight.Bold, color = WeekendRed, fontSize = 14.sp)
                                IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Xóa", tint = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Nút + Ghi chi tiêu
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 96.dp)
                .height(48.dp)
                .shadow(8.dp, CircleShape)
                .background(PrimaryGradient, CircleShape)
                .clip(CircleShape)
                .clickable { showAddExpenseSheet = true }
                .padding(horizontal = 20.dp)
        ) {
            Text("+ Ghi chi tiêu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        // Dialog Nạp / Sửa Tổng quỹ
        if (showFundDialog) {
            AmountInputDialog(
                title = if (fundDialogIsAdd) "Nạp thêm quỹ" else "Chỉnh sửa tổng quỹ",
                initialValue = if (fundDialogIsAdd) "" else state.totalFund.toString(),
                onDismiss = { showFundDialog = false },
                onConfirm = { amount ->
                    onUpdateTotalFund(if (fundDialogIsAdd) state.totalFund + amount else amount)
                    showFundDialog = false
                }
            )
        }

        // Dialog Chia ngân sách cho từng hạng mục
        editingCategory?.let { cat ->
            AmountInputDialog(
                title = "Phân bổ quỹ: ${cat.name}",
                initialValue = if (cat.allocated > 0) cat.allocated.toString() else "",
                onDismiss = { editingCategory = null },
                onConfirm = { amount ->
                    onUpdateCategoryLimit(cat.id, amount)
                    editingCategory = null
                }
            )
        }

        // Dialog Thêm mục mới
        if (showAddCategoryDialog) {
            var newName by remember { mutableStateOf("") }
            var newLimit by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAddCategoryDialog = false },
                title = { Text("Thêm hạng mục mới") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Tên hạng mục") })
                        OutlinedTextField(
                            value = newLimit,
                            onValueChange = { newLimit = it.filter(Char::isDigit) },
                            label = { Text("Hạn mức ngân sách (đ)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newName.isNotBlank()) {
                            onAddCategory(newName.trim(), newLimit.toLongOrNull() ?: 0L)
                            showAddCategoryDialog = false
                        }
                    }) { Text("Thêm") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddCategoryDialog = false }) { Text("Hủy") }
                }
            )
        }

        // BottomSheet Ghi khoản chi tiêu
        if (showAddExpenseSheet) {
            var selectedCatId by remember { mutableStateOf(state.categories.firstOrNull()?.id ?: "food") }
            var expName by remember { mutableStateOf("") }
            var expAmount by remember { mutableStateOf("") }
            var expNote by remember { mutableStateOf("") }
            val today = LocalDate.now()

            ModalBottomSheet(
                onDismissRequest = { showAddExpenseSheet = false },
                containerColor = CardWhite,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                ) {
                    Text("Ghi khoản chi tiêu", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Text("Hạng mục", fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.categories.forEach { cat ->
                            val active = cat.id == selectedCatId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) Color(0xFFF87171) else DarkInputBg)
                                    .clickable { selectedCatId = cat.id }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    categoryIcon(cat.iconKey),
                                    contentDescription = null,
                                    tint = if (active) Color.White else Color(cat.colorHex),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    cat.name,
                                    color = if (active) Color.White else Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    TextField(
                        value = expName,
                        onValueChange = { expName = it },
                        placeholder = { Text("Tên khoản chi (vd: Ăn trưa)", color = Color.LightGray) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = expAmount,
                        onValueChange = { expAmount = it.filter(Char::isDigit) },
                        placeholder = { Text("Số tiền", color = Color.LightGray) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ngày", color = TextSecondary, fontSize = 14.sp)
                        Text(
                            today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                            color = AccentPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    TextField(
                        value = expNote,
                        onValueChange = { expNote = it },
                        placeholder = { Text("Ghi chú (không bắt buộc)", color = Color.LightGray) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = darkFieldColors(),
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
                                val amt = expAmount.toLongOrNull() ?: 0L
                                if (expName.isNotBlank() && amt > 0L) {
                                    onAddExpense(
                                        ExpenseItem(
                                            categoryId = selectedCatId,
                                            title = expName.trim(),
                                            amount = amt,
                                            dateIso = today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                            note = expNote.trim()
                                        )
                                    )
                                    showAddExpenseSheet = false
                                }
                            }
                    ) {
                        Text("Lưu khoản chi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun darkFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = DarkInputBg,
    unfocusedContainerColor = DarkInputBg,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent
)

@Composable
private fun AmountInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var input by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.filter(Char::isDigit) },
                label = { Text("Nhập số tiền (VNĐ)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(input.toLongOrNull() ?: 0L) }) { Text("Xác nhận") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
