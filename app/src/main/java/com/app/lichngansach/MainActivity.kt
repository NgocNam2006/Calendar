package com.app.lichngansach

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val storage = AppStorage(this)

        setContent {
            MaterialTheme {
                val context = LocalContext.current
                var selectedTab by remember { mutableIntStateOf(0) }
                var appState by remember { mutableStateOf(storage.load()) }

                fun updateState(newState: AppStateData) {
                    appState = newState
                    storage.save(newState)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> CalendarScreen(
                            events = appState.events,
                            onAddEvent = { event ->
                                updateState(appState.copy(events = appState.events + event))
                                ReminderReceiver.schedule(context, event)
                            },
                            onDeleteEvent = { id ->
                                updateState(appState.copy(events = appState.events.filterNot { it.id == id }))
                            }
                        )
                        1 -> BudgetScreen(
                            state = appState,
                            onUpdateTotalFund = { newFund ->
                                updateState(appState.copy(totalFund = newFund))
                            },
                            onUpdateCategoryLimit = { catId, limit ->
                                updateState(appState.copy(
                                    categories = appState.categories.map {
                                        if (it.id == catId) it.copy(allocated = limit) else it
                                    }
                                ))
                            },
                            onAddCategory = { name, limit ->
                                val newCat = BudgetCategory(
                                    id = UUID.randomUUID().toString(),
                                    name = name,
                                    iconKey = "other",
                                    colorHex = 0xFF635BFF,
                                    allocated = limit
                                )
                                updateState(appState.copy(categories = appState.categories + newCat))
                            },
                            onAddExpense = { expense ->
                                updateState(appState.copy(expenses = appState.expenses + expense))
                            },
                            onDeleteExpense = { expId ->
                                updateState(appState.copy(expenses = appState.expenses.filterNot { it.id == expId }))
                            }
                        )
                        2 -> DownloaderScreen()
                        3 -> DonateScreen()
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = CardWhite,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .shadow(10.dp, RoundedCornerShape(28.dp))
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NavPillItem(
                                label = "Lịch",
                                icon = Icons.Default.CalendarMonth,
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 }
                            )
                            NavPillItem(
                                label = "Ngân sách",
                                icon = Icons.Default.AccountBalanceWallet,
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 }
                            )
                            NavPillItem(
                                label = "Tải video",
                                icon = Icons.Default.Download,
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 }
                            )
                            NavPillItem(
                                label = "Donate",
                                icon = Icons.Default.Favorite,
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 34.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(if (selected) Modifier.background(PrimaryGradient) else Modifier)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else TextSecondary,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AccentPurple else TextSecondary
        )
    }
}
