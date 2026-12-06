package com.app.lichngansach

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val VCB_ACCOUNT_NUMBER = "1070305973"
private const val VCB_ACCOUNT_NAME = "HO NGOC NAM"
private const val VCB_PACKAGE_NAME = "com.VCB"

@Composable
fun DonateScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Donate", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Ủng hộ phát triển ứng dụng", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Hàng thông tin: Icon VCB bên trái + 3 dòng thông tin bên phải
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VcbLogoIcon(modifier = Modifier.size(66.dp))
                        Spacer(Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Vietcombank",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF006838)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    clipboard.setText(AnnotatedString(VCB_ACCOUNT_NUMBER))
                                    Toast.makeText(context, "Đã sao chép STK: $VCB_ACCOUNT_NUMBER", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text(
                                    text = "STK: $VCB_ACCOUNT_NUMBER",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Sao chép STK",
                                    tint = AccentPurple,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "CTK: $VCB_ACCOUNT_NAME",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Nút Chuyển khoản mở thẳng app Vietcombank
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PrimaryGradient)
                            .clickable {
                                clipboard.setText(AnnotatedString(VCB_ACCOUNT_NUMBER))
                                Toast.makeText(
                                    context,
                                    "Đã sao chép STK $VCB_ACCOUNT_NUMBER, đang mở Vietcombank...",
                                    Toast.LENGTH_SHORT
                                ).show()
                                openVietcombankApp(context)
                            }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Chuyển khoản",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VcbLogoIcon(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF007A3E), Color(0xFF005229))
                )
            )
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val w = size.width
            val h = size.height
            // Nét V cách điệu đặc trưng của Vietcombank
            val leftWing = Path().apply {
                moveTo(w * 0.18f, h * 0.28f)
                quadraticBezierTo(w * 0.36f, h * 0.25f, w * 0.50f, h * 0.76f)
            }
            val rightWing = Path().apply {
                moveTo(w * 0.82f, h * 0.22f)
                quadraticBezierTo(w * 0.62f, h * 0.35f, w * 0.50f, h * 0.76f)
            }
            drawPath(
                path = leftWing,
                color = Color(0xFF8CC63F),
                style = Stroke(width = w * 0.14f, cap = StrokeCap.Round)
            )
            drawPath(
                path = rightWing,
                color = Color.White,
                style = Stroke(width = w * 0.14f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun openVietcombankApp(context: Context) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(VCB_PACKAGE_NAME)
    if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return
    }

    val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vcbdigibank://")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (deepLinkIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(deepLinkIntent)
        return
    }

    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$VCB_PACKAGE_NAME")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.onFailure {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$VCB_PACKAGE_NAME")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
