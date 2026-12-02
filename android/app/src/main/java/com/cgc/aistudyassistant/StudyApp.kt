package com.cgc.aistudyassistant

import android.app.Application
import androidx.room.Room
import com.cgc.aistudyassistant.data.ApiFactory
import com.cgc.aistudyassistant.data.AttemptDatabase
import com.cgc.aistudyassistant.data.Session
import com.cgc.aistudyassistant.data.StudyRepository

class StudyApp : Application() {
    lateinit var repository: StudyRepository
        private set
    lateinit var session: Session
        private set

    override fun onCreate() {
        super.onCreate()
        session = Session(this)
        val database = Room.databaseBuilder(this, AttemptDatabase::class.java, "study_history.db").build()
        repository = StudyRepository(ApiFactory.create(session), database.attemptDao(), session)
    }
}
