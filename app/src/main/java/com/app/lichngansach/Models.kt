package com.app.lichngansach

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val title: String,
    val note: String = "",
    val hasSpecificTime: Boolean = false,
    val hour: Int = 8,
    val minute: Int = 0,
    val colorHex: Long = 0xFFF28B82,
    val reminderEnabled: Boolean = false
)

@Serializable
data class BudgetCategory(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val allocated: Long = 0L
)

@Serializable
data class ExpenseItem(
    val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val title: String,
    val amount: Long,
    val dateIso: String,
    val note: String = ""
)

@Serializable
data class AlarmItem(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int,
    val minute: Int,
    val label: String = "Báo thức",
    val enabled: Boolean = true,
    val repeatDays: List<Int> = emptyList(), // 1 = Thứ 2 ... 7 = Chủ Nhật
    val vibrate: Boolean = true,
    val ringtonePath: String? = null,
    val ringtoneName: String = "Mặc định"
)

@Serializable
data class AppStateData(
    val events: List<CalendarEvent> = emptyList(),
    val totalFund: Long = 0L,
    val categories: List<BudgetCategory> = defaultCategories(),
    val expenses: List<ExpenseItem> = emptyList(),
    val alarms: List<AlarmItem> = emptyList()
)

fun defaultCategories(): List<BudgetCategory> = listOf(
    BudgetCategory("food", "Ăn uống", "food", 0xFFF87171, 0L),
    BudgetCategory("transport", "Di chuyển", "transport", 0xFF60A5FA, 0L),
    BudgetCategory("shopping", "Mua sắm", "shopping", 0xFFF472B6, 0L),
    BudgetCategory("bills", "Hóa đơn", "bills", 0xFF818CF8, 0L),
    BudgetCategory("entertainment", "Giải trí", "entertainment", 0xFF2DD4BF, 0L),
    BudgetCategory("health", "Sức khỏe", "health", 0xFFFB7185, 0L),
    BudgetCategory("education", "Giáo dục", "education", 0xFF38BDF8, 0L),
    BudgetCategory("other", "Khác", "other", 0xFF94A3B8, 0L)
)
