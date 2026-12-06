package com.app.lichngansach

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun DownloaderScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var link by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<MediaDownloadResult?>(null) }

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Tải video / ảnh", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("TikTok & Douyin — không logo watermark", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Dán link TikTok hoặc Douyin", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Video/ảnh tải về sẽ không có logo watermark.", fontSize = 13.sp, color = TextSecondary)
                    Spacer(Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextField(
                            value = link,
                            onValueChange = { link = it },
                            placeholder = { Text("https://vt.tiktok.com/...", color = Color.LightGray) },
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
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFECEBFA))
                                .clickable {
                                    clipboard.getText()?.text?.let { link = it }
                                }
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Dán", tint = AccentPurple)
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
                            .clickable(enabled = !isLoading) {
                                if (link.isBlank()) {
                                    Toast.makeText(context, "Vui lòng dán link TikTok hoặc Douyin", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isLoading = true
                                result = null
                                scope.launch {
                                    TikTokDownloader.fetchMedia(link)
                                        .onSuccess { result = it }
                                        .onFailure {
                                            Toast.makeText(context, "Lỗi: ${it.message}", Toast.LENGTH_LONG).show()
                                        }
                                    isLoading = false
                                }
                            }
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Lấy video / ảnh", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }

                    result?.let { media ->
                        Spacer(Modifier.height(16.dp))
                        Text(media.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, color = TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        if (media.imageUrls.isNotEmpty()) {
                            Button(
                                onClick = {
                                    media.imageUrls.forEachIndexed { idx, imgUrl ->
                                        TikTokDownloader.enqueueDownload(context, imgUrl, "tiktok_img_${System.currentTimeMillis()}_$idx.jpg")
                                    }
                                    Toast.makeText(context, "Đang tải ${media.imageUrls.size} ảnh về thư mục Download", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Tải toàn bộ ${media.imageUrls.size} ảnh")
                            }
                        } else if (media.videoUrl != null) {
                            Button(
                                onClick = {
                                    TikTokDownloader.enqueueDownload(context, media.videoUrl, "tiktok_${System.currentTimeMillis()}.mp4")
                                    Toast.makeText(context, "Đang tải video về thư mục Download", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Tải Video HD (Không logo)")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFEBECEF),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Lưu ý: tính năng này dùng dịch vụ công khai bên thứ ba để lấy link không watermark, không phải sản phẩm chính thức của TikTok/Douyin nên đôi lúc có thể chậm hoặc lỗi. Vui lòng chỉ tải nội dung cho mục đích cá nhân và tôn trọng bản quyền tác giả.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFF6B7280),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
