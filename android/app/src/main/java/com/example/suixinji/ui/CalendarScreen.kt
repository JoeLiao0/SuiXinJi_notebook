package com.example.suixinji.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Close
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
import com.example.suixinji.data.AppDatabase
import com.example.suixinji.data.DailyMood
import com.example.suixinji.data.MoodStats
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarScreen(
    onDateClick: (LocalDate) -> Unit,
    onClose: () -> Unit // Callback to close/back
) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var dailyMoods by remember { mutableStateOf<List<DailyMood>>(emptyList()) }
    var stats by remember { mutableStateOf<List<MoodStats>>(emptyList()) }

    // Fetch data when month changes
    LaunchedEffect(currentMonth) {
        try {
            val formattedMonth = currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM"))
            // Fetch from local DB
            val localMoods = database.dailyMoodDao().getMonthlyMoods("$formattedMonth%")
            dailyMoods = localMoods.map { DailyMood(it.date, it.emoji, it.summary) }
            
            // Calculate stats
            stats = dailyMoods.groupBy { it.emoji }
                .map { (emoji, list) -> MoodStats(emoji, list.size) }
                .sortedByDescending { it.count }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                 Text(
                    text = "心情日历",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Calendar Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Month Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { currentMonth = currentMonth.minusMonths(1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowBackIosNew, 
                                contentDescription = "Prev",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("yyyy年 M月")),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        
                        IconButton(
                            onClick = { currentMonth = currentMonth.plusMonths(1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowForwardIos, 
                                contentDescription = "Next",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Days of Week Header
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        val daysOfWeek = listOf("日", "一", "二", "三", "四", "五", "六")
                        daysOfWeek.forEach { day ->
                            Text(
                                text = day,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            )
                        }
                    }

                    // Calendar Grid
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val firstDayOfMonth = currentMonth.atDay(1).dayOfWeek.value % 7 // 0 for Sunday
                    val daysList = (1..daysInMonth).map { currentMonth.atDay(it) }
                    val emptySlots = (0 until firstDayOfMonth).map { null }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.fillMaxWidth().height(360.dp), // Fixed height estimate
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        userScrollEnabled = false
                    ) {
                        items(emptySlots) {
                            Spacer(modifier = Modifier.aspectRatio(1f))
                        }
                        items(daysList) { date ->
                            val mood = dailyMoods.find { it.date == date.toString() }
                            DayCell(date = date, mood = mood, onClick = { onDateClick(date) })
                        }
                    }
                }
            }
            
            // Stats Section (Display directly)
            Text(
                text = "本月统计",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp)
            )
            
            if (stats.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("本月还没有心情记录哦", color = MaterialTheme.colorScheme.tertiary)
                }
            } else {
                LazyColumn(
                     verticalArrangement = Arrangement.spacedBy(8.dp),
                     modifier = Modifier.fillMaxHeight()
                ) {
                    items(stats) { stat ->
                        StatsItem(stat)
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DayCell(date: LocalDate, mood: DailyMood?, onClick: () -> Unit) {
    val isToday = date == LocalDate.now()
    
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(
                color = Color.Transparent
            )
            .border(
                width = if (isToday) 2.dp else 0.dp,
                color = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // If there is a mood, show it large
            if (mood != null && mood.emoji.isNotEmpty()) {
                Text(
                    text = mood.emoji,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp)
                )
            } else {
                 // Otherwise just the number
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
        
        // Date number overlay if mood is present (small top-left)
        if (mood != null && mood.emoji.isNotEmpty()) {
             Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, color = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.align(Alignment.TopStart).padding(2.dp)
            )
        }
    }
}

@Composable
fun StatsItem(stat: MoodStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
             Text(stat.emoji, style = MaterialTheme.typography.headlineSmall)
             Spacer(modifier = Modifier.width(16.dp))
             // Simple bar visualization
             Box(
                modifier = Modifier
                    .height(8.dp)
                    .width((stat.count * 15).coerceAtMost(200).dp) // Cap width
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            )
        }
        Text("${stat.count} 天", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}
