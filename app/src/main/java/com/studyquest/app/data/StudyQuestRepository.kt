package com.studyquest.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.studyquest.app.model.CURRENT_SCHEMA_VERSION
import com.studyquest.app.model.StudyQuestState
import java.io.File

/**
 * Schema-versioned local repository so updating the app APK preserves user progress safely.
 */
class StudyQuestRepository(context: Context) {

    private val stateFile = File(context.filesDir, "studyquest_state_v2.json")
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun loadState(): StudyQuestState {
        if (!stateFile.exists()) return StudyQuestState()
        return runCatching {
            val json = stateFile.readText()
            val loaded = gson.fromJson(json, StudyQuestState::class.java) ?: StudyQuestState()
            migrateIfNeeded(loaded)
        }.getOrElse { StudyQuestState() }
    }

    fun saveState(state: StudyQuestState) {
        runCatching {
            val toSave = state.copy(schemaVersion = CURRENT_SCHEMA_VERSION)
            stateFile.writeText(gson.toJson(toSave))
        }
    }

    private fun migrateIfNeeded(state: StudyQuestState): StudyQuestState {
        val mergedBadges = StudyQuestState.defaultBadges().map { defaultBadge ->
            state.badges.firstOrNull { it.id == defaultBadge.id } ?: defaultBadge
        }
        return state.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            badges = mergedBadges
        )
    }
}
