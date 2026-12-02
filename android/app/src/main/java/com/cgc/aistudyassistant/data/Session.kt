package com.cgc.aistudyassistant.data

import android.content.Context
import com.cgc.aistudyassistant.BuildConfig

/** Demo session storage; use encrypted token storage for production deployments. */
class Session(context: Context) {
    private val prefs = context.getSharedPreferences("student_session", Context.MODE_PRIVATE)
    var token: String?
        get() = prefs.getString("token", null)
        set(value) { prefs.edit().putString("token", value).apply() }

    var userId: Long
        get() = prefs.getLong("user_id", -1L)
        set(value) { prefs.edit().putLong("user_id", value).apply() }

    /** Base URL for the API. For a real phone, point this to the backend's LAN address. */
    var serverUrl: String
        get() = prefs.getString("server_url", BuildConfig.API_BASE_URL) ?: BuildConfig.API_BASE_URL
        set(value) { prefs.edit().putString("server_url", value).apply() }

    var selectedMaterialId: Long
        get() = prefs.getLong("selected_material", -1L)
        set(value) { prefs.edit().putLong("selected_material", value).apply() }

    fun logout() { prefs.edit().clear().apply() }
}
