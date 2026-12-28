package com.example.data

import android.content.Context
import com.example.data.ai.AutomationAgent
import com.example.data.local.PilotTabDatabase
import com.example.data.local.SecurityPreferencesRepository

class AppContainer(context: Context) {
    val database: PilotTabDatabase = PilotTabDatabase.getInstance(context)
    val dao = database.dao()
    val securityPreferences = SecurityPreferencesRepository(context)
    val automationAgent = AutomationAgent()
}
