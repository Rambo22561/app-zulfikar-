package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ssoDataStore: DataStore<Preferences> by preferencesDataStore(name = "sso_session_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val SIGNED_IN_FACULTY_ID = stringPreferencesKey("signed_in_faculty_id")
        val ACTIVE_SEMESTER = stringPreferencesKey("active_semester")
    }

    private companion object {
        const val SIGNED_OUT_SENTINEL = "__SIGNED_OUT__"
        const val DEFAULT_SSO_FACULTY_ID = "fac_vance"
    }

    val signedInFacultyId: Flow<String?> = context.ssoDataStore.data.map { prefs ->
        when (val stored = prefs[Keys.SIGNED_IN_FACULTY_ID]) {
            null -> DEFAULT_SSO_FACULTY_ID
            SIGNED_OUT_SENTINEL -> null
            else -> stored
        }
    }

    val activeSemester: Flow<String> = context.ssoDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SEMESTER] ?: "Fall 2026"
    }

    suspend fun setSignedInFaculty(facultyId: String?) {
        context.ssoDataStore.edit { prefs ->
            prefs[Keys.SIGNED_IN_FACULTY_ID] = facultyId ?: SIGNED_OUT_SENTINEL
        }
    }

    suspend fun setActiveSemester(semester: String) {
        context.ssoDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SEMESTER] = semester
        }
    }
}
