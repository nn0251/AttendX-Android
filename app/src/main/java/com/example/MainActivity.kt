package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.calendar.CalendarProviderHelper
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferences
import com.example.data.repository.AttendanceRepository
import com.example.model.ThemeMode
import com.example.ui.AttendanceViewModel
import com.example.ui.AttendanceViewModelFactory
import com.example.ui.MainApp
import com.example.ui.theme.AttendXTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AttendanceViewModel by viewModels {
        val database = AppDatabase.getDatabase(applicationContext)
        val userPreferences = UserPreferences(applicationContext)
        val repository = AttendanceRepository(database, userPreferences)
        val calendarHelper = CalendarProviderHelper(applicationContext)
        AttendanceViewModelFactory(repository, calendarHelper)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)

            AttendXTheme(themeMode = themeMode) {
                MainApp(viewModel = viewModel)
            }
        }
    }
}
