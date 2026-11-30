package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CutListItem
import com.example.model.UnitSystem
import com.example.model.WorkspaceTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "traybend_prefs")

data class UserPreferences(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val darkBlueprint: Boolean = true,
    val cutList: List<CutListItem> = emptyList()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val DARK_BLUEPRINT = booleanPreferencesKey("dark_blueprint")
        val CUT_LIST_JSON = stringPreferencesKey("cut_list_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val unitName = prefs[Keys.UNIT_SYSTEM] ?: UnitSystem.METRIC.name
        val unit = runCatching { UnitSystem.valueOf(unitName) }.getOrDefault(UnitSystem.METRIC)
        val dark = prefs[Keys.DARK_BLUEPRINT] ?: true
        val cutList = decodeCutList(prefs[Keys.CUT_LIST_JSON])
        UserPreferences(unitSystem = unit, darkBlueprint = dark, cutList = cutList)
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        context.dataStore.edit { prefs ->
            prefs[Keys.UNIT_SYSTEM] = unitSystem.name
        }
    }

    suspend fun setDarkBlueprint(dark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_BLUEPRINT] = dark
        }
    }

    suspend fun saveCutList(items: List<CutListItem>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUT_LIST_JSON] = encodeCutList(items)
        }
    }

    private fun encodeCutList(items: List<CutListItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("tab", item.tab.name)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("keyMetrics", item.keyMetrics)
                    put("isDone", item.isDone)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCutList(raw: String?): List<CutListItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tab = runCatching { WorkspaceTab.valueOf(o.getString("tab")) }
                        .getOrDefault(WorkspaceTab.CABLE_TRAY)
                    add(
                        CutListItem(
                            id = o.getLong("id"),
                            tab = tab,
                            title = o.getString("title"),
                            subtitle = o.getString("subtitle"),
                            keyMetrics = o.getString("keyMetrics"),
                            isDone = o.optBoolean("isDone", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
