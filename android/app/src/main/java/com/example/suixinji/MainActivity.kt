package com.example.suixinji

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.suixinji.ui.CalendarScreen
import com.example.suixinji.ui.TimelineScreen
import com.example.suixinji.ui.theme.SuixinjiTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SuixinjiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppContent() {
    val navController = rememberNavController()
    
    NavHost(
        navController = navController,
        startDestination = "timeline"
    ) {
        composable(
            route = "timeline",
            enterTransition = {
                // Return from calendar: Slide in from left (parallax)
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            },
            exitTransition = {
                // Go to calendar: Slide out to left (parallax)
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            }
        ) { backStackEntry ->
            // Handle date selection from Calendar
            val selectedDateStr = backStackEntry.savedStateHandle.get<String>("selected_date")
            val currentDisplayDate = remember { mutableStateOf(LocalDate.now()) }
            
            LaunchedEffect(selectedDateStr) {
                if (selectedDateStr != null) {
                    currentDisplayDate.value = LocalDate.parse(selectedDateStr)
                    backStackEntry.savedStateHandle.remove<String>("selected_date")
                }
            }

            TimelineScreen(
                date = currentDisplayDate.value,
                onOpenCalendar = { 
                    navController.navigate("calendar") 
                }
            )
        }
        
        composable(
            route = "calendar",
            enterTransition = {
                // Enter: Slide in from right
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            },
            exitTransition = {
                // Exit: Slide out to right
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            }
        ) {
            // Wrap CalendarScreen to add shadow on the left edge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = 16.dp)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                CalendarScreen(
                    onDateClick = { date ->
                        navController.previousBackStackEntry?.savedStateHandle?.set("selected_date", date.toString())
                        navController.popBackStack()
                    },
                    onClose = {
                        // Just go back without changing date (or default to today if needed, but usually just back)
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
