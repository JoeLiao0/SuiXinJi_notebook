package com.example.suixinji.ui

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.suixinji.data.AppDatabase
import com.example.suixinji.data.LocalDailyMood
import com.example.suixinji.data.LocalMoment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun TimelineScreen(date: LocalDate, onOpenCalendar: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    
    var moments by remember { mutableStateOf<List<LocalMoment>>(emptyList()) }
    var todayEmoji by remember { mutableStateOf<String?>(null) }
    
    // Input state
    var inputText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    // Helper to persist image
    suspend fun saveImageToInternalStorage(uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val fileName = "img_${UUID.randomUUID()}.jpg"
                val file = File(context.filesDir, fileName)
                val outputStream = FileOutputStream(file)
                
                inputStream?.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
                // Return internal URI string or path
                // Using Uri.fromFile(file).toString() is safer for Coil to load later
                Uri.fromFile(file).toString()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    // Initial Fetch & Subscribe
    LaunchedEffect(date) {
        launch {
            // Watch moments for this specific date
            val dateStr = date.toString()
            database.momentDao().getMomentsByDate("$dateStr%").collectLatest { list ->
                moments = list
            }
        }
        
        launch {
             // Watch mood for this date
             database.dailyMoodDao().getDailyMood(date.toString()).collectLatest { mood ->
                 todayEmoji = mood?.emoji
             }
        }
    }

    fun sendMoment() {
        if (inputText.isBlank() && selectedImageUri == null) return
        
        scope.launch {
            try {
                val now = LocalDateTime.now()
                val timestamp = if (date == LocalDate.now()) {
                    now.toString()
                } else {
                    date.atTime(now.toLocalTime()).toString()
                }
                
                // Save image locally if selected
                val savedImagePath = selectedImageUri?.let { saveImageToInternalStorage(it) }

                val newMoment = LocalMoment(
                    content = inputText,
                    imageUrl = savedImagePath, // Persisted path
                    emoji = null,
                    createdAt = timestamp
                )
                
                database.momentDao().insertMoment(newMoment)
                
                inputText = ""
                selectedImageUri = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun setMood(emoji: String) {
        val newMood = if (todayEmoji == emoji) null else emoji
        if (newMood != null) {
            scope.launch {
                try {
                     database.dailyMoodDao().insertDailyMood(
                         LocalDailyMood(date = date.toString(), emoji = newMood, summary = null)
                     )
                } catch(e: Exception) { e.printStackTrace() }
            }
        }
    }
    
    fun deleteMoment(moment: LocalMoment) {
        scope.launch {
            database.momentDao().deleteMoment(moment.id)
            // Optionally delete the image file from internal storage if it exists
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
             Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // App Name
                Text(
                    text = "随心记",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                // Date Button
                TextButton(onClick = onOpenCalendar) {
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("yyyy年M月d日")),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold, 
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Default.CalendarMonth, 
                        contentDescription = "Calendar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        bottomBar = {
            InputArea(
                text = inputText,
                onTextChanged = { inputText = it },
                selectedImageUri = selectedImageUri,
                onImageSelect = { imagePickerLauncher.launch("image/*") },
                onImageRemove = { selectedImageUri = null },
                onSend = { sendMoment() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Spacer for top
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // Mood Section
            item {
                MoodSelectorCard(
                    selectedMood = todayEmoji,
                    onMoodSelected = { setMood(it) }
                )
            }

            // Timeline Section
            if (moments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp), 
                        contentAlignment = Alignment.Center
                    ) {
                        Text("今天还没有记录想法哦~", color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            } else {
                items(moments) { moment ->
                    MomentItem(moment, onDelete = { deleteMoment(moment) })
                }
            }
        }
    }
}

@Composable
fun MoodSelectorCard(selectedMood: String?, onMoodSelected: (String) -> Unit) {
    val moods = listOf("😄", "😊", "😊", "🥳", "😐", "😔", "😡", "😴", "🤔", "😒", "🤣", "😅")
    
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "今日心情",
                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(moods) { mood ->
                    val isSelected = mood == selectedMood
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent)
                            .border(
                                width = 1.dp, 
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, 
                                shape = CircleShape
                            )
                            .clickable { onMoodSelected(mood) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = mood, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MomentItem(moment: LocalMoment, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Time
            val timeStr = try {
                val dt = LocalDateTime.parse(moment.createdAt)
                dt.format(DateTimeFormatter.ofPattern("HH:mm"))
            } catch (e: Exception) {
                moment.createdAt
            }
            
            Text(
                text = timeStr,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Text
            if (!moment.content.isNullOrEmpty()) {
                Text(
                    text = moment.content,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface, 
                        lineHeight = 24.sp
                    )
                )
            }
            
            // Image
            if (moment.imageUrl != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = Uri.parse(moment.imageUrl),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.FillWidth
                )
            }
            
            // Delete
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = onDelete) {
                     Text("删除", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun InputArea(
    text: String,
    onTextChanged: (String) -> Unit,
    selectedImageUri: Uri?,
    onImageSelect: () -> Unit,
    onImageRemove: () -> Unit,
    onSend: () -> Unit
) {
    // 移除外部容器的阴影和背景，只在有内容时显示预览
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        // Image Preview
        if (selectedImageUri != null) {
            Box(modifier = Modifier.padding(bottom = 8.dp)) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = null,
                    modifier = Modifier
                        .height(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                )
                IconButton(
                    onClick = onImageRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(20.dp)
                        .background(Color.Red, CircleShape)
                ) {
                    Icon(
                        Icons.Outlined.Close, 
                        contentDescription = "Remove", 
                        tint = Color.White, 
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically, // 改为CenterVertically对齐
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 图片选择图标
            IconButton(
                onClick = onImageSelect,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Outlined.Image, 
                    contentDescription = "Add Image", 
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
            
            TextField(
                value = text,
                onValueChange = onTextChanged,
                placeholder = { Text("记录当下的想法...", fontSize = 14.sp) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp),
                shape = RoundedCornerShape(20.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), // 加一点背景色以便看到输入框
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                maxLines = 4
            )
            
            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (text.isNotBlank() || selectedImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        CircleShape
                    ),
                enabled = text.isNotBlank() || selectedImageUri != null
            ) {
                 Icon(
                     Icons.Default.Send, 
                     contentDescription = "Send", 
                     tint = Color.White, 
                     modifier = Modifier.size(20.dp)
                 )
            }
        }
    }
}
