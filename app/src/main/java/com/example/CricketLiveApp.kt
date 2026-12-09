package com.example

import android.app.Application
import com.example.data.local.CricketDatabase
import com.example.data.local.MatchRepository
import com.example.data.local.SettingsRepository
import com.example.domain.engine.CommentarySpeaker

class CricketLiveApp : Application() {
    val database: CricketDatabase by lazy { CricketDatabase.getInstance(this) }
    val matchRepository: MatchRepository by lazy { MatchRepository(database.cricketDao(), this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val commentarySpeaker: CommentarySpeaker by lazy { CommentarySpeaker(this) }

    override fun onTerminate() {
        super.onTerminate()
        commentarySpeaker.shutdown()
    }
}
