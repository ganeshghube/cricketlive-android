package com.example

import android.app.Application
import com.example.data.local.CricketDatabase
import com.example.data.local.MatchRepository
import com.example.data.local.SettingsRepository
import com.example.data.remote.FirestoreStreamRepository
import com.example.domain.engine.CommentarySpeaker
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

class CricketLiveApp : Application() {
    val database: CricketDatabase by lazy { CricketDatabase.getInstance(this) }
    val matchRepository: MatchRepository by lazy { MatchRepository(database.cricketDao(), this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val commentarySpeaker: CommentarySpeaker by lazy { CommentarySpeaker(this) }

    val firestoreDb: FirebaseFirestore by lazy {
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    }

    val firestoreStreamRepository: FirestoreStreamRepository by lazy {
        FirestoreStreamRepository(firestoreDb)
    }

    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        runCatching { commentarySpeaker.shutdown() }
    }
}
