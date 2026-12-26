package com.example

import android.app.Application
import com.example.data.HoldOnRepository
import com.example.data.cloud.CloudBackupRepository
import com.example.data.local.HoldOnDatabase
import com.example.data.local.SessionPreferences
import com.example.data.ocr.MlKitTextRecognizerEngine
import com.example.data.ocr.TextRecognizerEngine
import com.example.data.reminder.ReminderNotificationHelper

class AppContainer(application: Application) {
    private val database: HoldOnDatabase by lazy { HoldOnDatabase.getInstance(application) }
    val repository: HoldOnRepository by lazy { HoldOnRepository(database.holdOnDao()) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }
    val cloudBackupRepository: CloudBackupRepository by lazy { CloudBackupRepository(application) }
    val textRecognizerEngine: TextRecognizerEngine by lazy { MlKitTextRecognizerEngine(application) }
}

class HoldOnApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.ensureChannel(this)
        container = AppContainer(this)
    }
}
