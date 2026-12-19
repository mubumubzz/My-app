package com.example.util

import android.content.Context

object CloudEntityMetaStore {
    private const val PREF_NAME = "kifaf_cloud_entity_meta"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun keyFor(type: String, id: String): String =
        "${type.trim().uppercase()}::${id.trim().uppercase()}"

    fun getUpdatedAt(context: Context, type: String, id: String): Long =
        prefs(context).getLong(keyFor(type, id), 0L)

    fun markUpdated(context: Context, type: String, id: String, ts: Long = System.currentTimeMillis()): Long {
        prefs(context).edit().putLong(keyFor(type, id), ts).apply()
        return ts
    }

    fun getShopSettingsUpdatedAt(context: Context): Long =
        prefs(context).getLong("SHOP_SETTINGS::1", 0L)

    fun markShopSettingsUpdated(context: Context, ts: Long = System.currentTimeMillis()): Long {
        prefs(context).edit().putLong("SHOP_SETTINGS::1", ts).apply()
        return ts
    }

    fun markClothOptionsUpdated(context: Context, ts: Long = System.currentTimeMillis()): Long {
        prefs(context).edit().putLong("CLOTH_OPTIONS::ALL", ts).apply()
        return ts
    }

    fun getClothOptionsUpdatedAt(context: Context): Long =
        prefs(context).getLong("CLOTH_OPTIONS::ALL", 0L)
}
