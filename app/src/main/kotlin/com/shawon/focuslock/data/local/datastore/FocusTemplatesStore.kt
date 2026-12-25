package com.shawon.focuslock.data.local.datastore

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class FocusTemplate(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val strictLocked: Boolean = false,
    val intention: String = "",
    val isBuiltIn: Boolean = false,
)

class FocusTemplatesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private val _templates = MutableStateFlow(loadAll())
    val templates: StateFlow<List<FocusTemplate>> = _templates.asStateFlow()

    fun saveCustom(name: String, durationMinutes: Int, strictLocked: Boolean, intention: String) {
        val cleanName = name.trim().take(24)
        if (cleanName.isEmpty()) return
        synchronized(lock) {
            val custom = readCustom().toMutableList()
            custom.add(
                FocusTemplate(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    durationMinutes = durationMinutes.coerceIn(1, 4320),
                    strictLocked = strictLocked,
                    intention = intention.trim().take(60),
                    isBuiltIn = false,
                ),
            )
            writeCustom(custom)
            _templates.value = BUILT_IN + custom
        }
    }

    fun deleteCustom(id: String) {
        synchronized(lock) {
            val custom = readCustom().filterNot { it.id == id }
            writeCustom(custom)
            _templates.value = BUILT_IN + custom
        }
    }

    private fun loadAll(): List<FocusTemplate> = BUILT_IN + readCustom()

    private fun readCustom(): List<FocusTemplate> {
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    add(
                        FocusTemplate(
                            id = id,
                            name = name,
                            durationMinutes = obj.optInt("durationMinutes", 25).coerceIn(1, 4320),
                            strictLocked = obj.optBoolean("strictLocked", false),
                            intention = obj.optString("intention", ""),
                            isBuiltIn = false,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeCustom(list: List<FocusTemplate>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("durationMinutes", t.durationMinutes)
                put("strictLocked", t.strictLocked)
                put("intention", t.intention)
            })
        }
        prefs.edit().putString(KEY_CUSTOM, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "focuslock_templates"
        private const val KEY_CUSTOM = "custom_templates_json"

        val BUILT_IN = listOf(
            FocusTemplate("builtin_deep", "Deep Work", 50, strictLocked = true, isBuiltIn = true),
            FocusTemplate("builtin_study", "Study", 45, strictLocked = false, isBuiltIn = true),
            FocusTemplate("builtin_detox", "Detox", 120, strictLocked = true, isBuiltIn = true),
        )
    }
}
