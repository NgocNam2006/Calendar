package com.app.lichngansach

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val VCB_ACCOUNT_NUMBER = "1070305973"
private const val VCB_ACCOUNT_NAME = "HO NGOC NAM"
private const val VCB_PACKAGE_NAME = "com.VCB"
private const val VIETQR_IMAGE_URL =
    "https://img.vietqr.io/image/VCB-1070305973-qr_only.png?accountName=HO%20NGOC%20NAM"

@Composable
fun DonateScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var qrBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingQr by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        qrBitmap = withContext(Dispatchers.IO) {
            val file = ensureQrCached(context)
            if (file != null && file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else {
                null
            }
        }
        isLoadingQr = false
    }

    PastelScreenContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Donate", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Ủng hộ phát triển ứng dụng", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_vcb),
                            contentDescription = "Logo Vietcombank",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                    Toast.makeText(
                                        context,
                                        "Đã sao chép STK: $VCB_ACCOUNT_NUMBER",
                                        Toast.LENGTH_SHORT
                                    ).show()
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

                    Spacer(Modifier.height(16.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(SoftRowBg)
                            .border(1.dp, Color(0xFFE2E5F0), RoundedCornerShape(20.dp))
                            .padding(12.dp)
                    ) {
                        when {
                            qrBitmap != null -> {
                                Image(
                                    bitmap = qrBitmap!!,
                                    contentDescription = "Mã QR Vietcombank",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            isLoadingQr -> {
                                CircularProgressIndicator(
                                    color = AccentPurple,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            else -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Cần mạng lần đầu để tải mã QR",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Quét mã VietQR để tự động điền Ngân hàng & STK",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(16.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PrimaryGradient)
                            .clickable {
                                clipboard.setText(AnnotatedString(VCB_ACCOUNT_NUMBER))
                                scope.launch {
                                    val qrFile = withContext(Dispatchers.IO) {
                                        ensureQrCached(context)?.also { saveQrToGallery(context, it) }
                                    }
                                    transferViaVietcombank(context, qrFile)
                                }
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

            Spacer(Modifier.height(100.dp))
        }
    }
}

private fun ensureQrCached(context: Context): File? {
    val cacheFile = File(context.cacheDir, "vietqr_vcb_1070305973.png")
    if (cacheFile.exists() && cacheFile.length() > 0L) return cacheFile
    return runCatching {
        val conn = (URL(VIETQR_IMAGE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
        }
        val bytes = conn.inputStream.use { it.readBytes() }
        cacheFile.writeBytes(bytes)
        cacheFile
    }.getOrNull()
}

private fun saveQrToGallery(context: Context, qrFile: File) {
    runCatching {
        val fileName = "VietQR_VCB_1070305973.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} = ?"
            val exists = resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                arrayOf(fileName),
                null
            )?.use { it.count > 0 } ?: false

            if (!exists) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                }
                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                    resolver.openOutputStream(uri)?.use { out ->
                        qrFile.inputStream().use { input -> input.copyTo(out) }
                    }
                }
            }
        }
    }
}

private fun transferViaVietcombank(context: Context, qrFile: File?) {
    // Ưu tiên 1: Gửi trực tiếp ảnh VietQR vào màn hình Quét QR của VCB Digibank
    if (qrFile != null && qrFile.exists()) {
        runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "com.app.lichngansach.fileprovider",
                qrFile
            )
            val shareToVcb = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                setPackage(VCB_PACKAGE_NAME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (shareToVcb.resolveActivity(context.packageManager) != null) {
                context.startActivity(shareToVcb)
                return
            }
        }
    }

    // Ưu tiên 2: Mở VCB Digibank + đã lưu sẵn ảnh QR vào Thư viện & chép STK
    val launchIntent = context.packageManager.getLaunchIntentForPackage(VCB_PACKAGE_NAME)
    if (launchIntent != null) {
        Toast.makeText(
            context,
            "Đã lưu mã QR vào Thư viện & chép STK $VCB_ACCOUNT_NUMBER. Bấm Quét QR → Chọn ảnh để tự điền",
            Toast.LENGTH_LONG
        ).show()
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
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
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$VCB_PACKAGE_NAME")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
