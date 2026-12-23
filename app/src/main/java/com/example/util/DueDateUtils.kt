package com.example.util

import android.content.Context
import android.os.Build
import com.example.data.AppAccessRecord
import com.example.data.CashSessionRecord
import com.example.data.CustomerCallRecord
import com.example.data.DEFAULT_BOTTOM_CLOTHS
import com.example.data.DEFAULT_GARMENT_CLOTHS
import com.example.data.DEFAULT_SHAWL_CLOTHS
import com.example.data.DEFAULT_WORK_TICK_OPTIONS
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.PaymentModeReport
import com.example.data.RetailSaleEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class DueUrgency {
    OVERDUE,
    DUE_TODAY,
    WITHIN_TWO_DAYS,
    THREE_DAYS,
    UPCOMING
}

data class OrderDueInfo(
    val order: OrderEntity,
    val daysRemaining: Int,
    val urgency: DueUrgency,
    val badgeText: String,
    val formattedDueDate: String
)

data class WeeklyReminderRecord(
    val lastSentMillis: Long,
    val count: Int
)

data class WeeklyPendingOrderInfo(
    val order: OrderEntity,
    val daysWaiting: Int,
    val weeksWaiting: Int,
    val isReadyUncollected: Boolean,
    val lastReminderMillis: Long?,
    val reminderCount: Int,
    val isWeeklyReminderDue: Boolean,
    val formattedDueDate: String
)

data class OrderProgressStats(
    val totalOrders: Int,
    val completedOrders: Int,
    val pendingOrders: Int,
    val inCuttingCount: Int,
    val inStitchingCount: Int,
    val readyCount: Int,
    val urgentTwoDayOrders: List<OrderDueInfo>,
    val nearDueThreeDayOrders: List<OrderDueInfo>,
    val allPendingByDueDate: List<OrderDueInfo>
)

object WeeklyReminderStore {
    private const val PREF_NAME = "kifaf_weekly_reminders"
    private const val KEY_RECORDS = "records_json"

    fun getMap(context: Context): Map<String, WeeklyReminderRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val rec = obj.optJSONObject(key) ?: continue
                    val ts = rec.optLong("lastSentMillis", 0L)
                    val cnt = rec.optInt("count", 0)
                    if (ts > 0L || cnt > 0) {
                        put(key, WeeklyReminderRecord(ts, cnt))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveMap(context: Context, map: Map<String, WeeklyReminderRecord>) {
        val obj = JSONObject()
        map.forEach { (inv, rec) ->
            obj.put(
                inv,
                JSONObject().apply {
                    put("lastSentMillis", rec.lastSentMillis)
                    put("count", rec.count)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS, obj.toString())
            .apply()
    }

    fun recordReminderSent(
        context: Context,
        invoiceNo: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, WeeklyReminderRecord> {
        val key = invoiceNo.trim()
        if (key.isEmpty()) return getMap(context)
        val current = getMap(context).toMutableMap()
        val prev = current[key]
        current[key] = WeeklyReminderRecord(
            lastSentMillis = nowMillis,
            count = (prev?.count ?: 0) + 1
        )
        saveMap(context, current)
        return current
    }

    fun exportJsonObject(context: Context): JSONObject {
        val obj = JSONObject()
        getMap(context).forEach { (inv, rec) ->
            obj.put(
                inv,
                JSONObject().apply {
                    put("lastSentMillis", rec.lastSentMillis)
                    put("count", rec.count)
                }
            )
        }
        return obj
    }

    fun importJsonObject(context: Context, obj: JSONObject?) {
        if (obj == null) return
        val merged = getMap(context).toMutableMap()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val rec = obj.optJSONObject(key) ?: continue
            val ts = rec.optLong("lastSentMillis", 0L)
            val cnt = rec.optInt("count", 0)
            val existing = merged[key]
            if (existing == null || ts >= existing.lastSentMillis) {
                merged[key] = WeeklyReminderRecord(
                    lastSentMillis = maxOf(ts, existing?.lastSentMillis ?: 0L),
                    count = maxOf(cnt, existing?.count ?: 0)
                )
            }
        }
        saveMap(context, merged)
    }
}

object WorkTickStore {
    private const val PREF_NAME = "kifaf_work_tick_prefs"
    private const val KEY_CUSTOM = "custom_work_ticks"

    fun getCustomOptions(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList<String> {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() && none { it.equals(v, ignoreCase = true) }) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getAllOptions(context: Context): List<String> {
        val custom = getCustomOptions(context)
        val merged = DEFAULT_WORK_TICK_OPTIONS.toMutableList()
        custom.forEach { c ->
            if (merged.none { it.equals(c, ignoreCase = true) }) merged.add(c)
        }
        return merged
    }

    private fun saveCustomOptions(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM, arr.toString())
            .apply()
    }

    fun addOption(context: Context, rawOption: String): List<String> {
        val clean = rawOption.trim()
        if (clean.isEmpty()) return getAllOptions(context)
        val existingAll = getAllOptions(context)
        if (existingAll.any { it.equals(clean, ignoreCase = true) }) return existingAll
        val updated = getCustomOptions(context).toMutableList().apply { add(clean) }
        saveCustomOptions(context, updated)
        return getAllOptions(context)
    }

    fun removeCustomOption(context: Context, option: String): List<String> {
        val updated = getCustomOptions(context).filterNot { it.equals(option.trim(), ignoreCase = true) }
        saveCustomOptions(context, updated)
        return getAllOptions(context)
    }

    fun exportJsonArray(context: Context): JSONArray {
        return JSONArray().apply {
            getCustomOptions(context).forEach { put(it) }
        }
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val current = getCustomOptions(context).toMutableList()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim()
            if (v.isNotEmpty() &&
                DEFAULT_WORK_TICK_OPTIONS.none { it.equals(v, ignoreCase = true) } &&
                current.none { it.equals(v, ignoreCase = true) }
            ) {
                current.add(v)
            }
        }
        saveCustomOptions(context, current)
    }
}

enum class ClothSlot(val prefKey: String, val jsonKey: String, val defaults: List<String>) {
    GARMENT("cloth_garment", "garment", DEFAULT_GARMENT_CLOTHS),
    BOTTOM("cloth_bottom", "bottom", DEFAULT_BOTTOM_CLOTHS),
    SHAWL("cloth_shawl", "shawl", DEFAULT_SHAWL_CLOTHS)
}

object ClothOptionStore {
    private const val PREF_NAME = "kifaf_cloth_options_prefs"

    fun getCustomOptions(context: Context, slot: ClothSlot): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(slot.prefKey, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList<String> {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() && none { it.equals(v, ignoreCase = true) }) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun deletedPrefKey(slot: ClothSlot) = "${slot.prefKey}_deleted"

    fun getDeletedDefaults(context: Context, slot: ClothSlot): Set<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(deletedPrefKey(slot), null).orEmpty()
        if (raw.isBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v.lowercase(Locale.US))
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun saveDeletedDefaults(context: Context, slot: ClothSlot, set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(deletedPrefKey(slot), arr.toString())
            .apply()
    }

    fun getAllOptions(context: Context, slot: ClothSlot): List<String> {
        val custom = getCustomOptions(context, slot)
        val deleted = getDeletedDefaults(context, slot)
        val merged = slot.defaults
            .filter { it.lowercase(Locale.US) !in deleted }
            .toMutableList()
        custom.forEach { c ->
            if (merged.none { it.equals(c, ignoreCase = true) }) merged.add(c)
        }
        return merged
    }

    private fun saveCustomOptions(context: Context, slot: ClothSlot, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(slot.prefKey, arr.toString())
            .apply()
    }

    fun addOption(context: Context, slot: ClothSlot, rawOption: String): List<String> {
        val clean = rawOption.trim()
        if (clean.isEmpty()) return getAllOptions(context, slot)
        val lower = clean.lowercase(Locale.US)
        val deleted = getDeletedDefaults(context, slot)
        if (lower in deleted) {
            saveDeletedDefaults(context, slot, deleted - lower)
            return getAllOptions(context, slot)
        }
        val existingAll = getAllOptions(context, slot)
        if (existingAll.any { it.equals(clean, ignoreCase = true) }) return existingAll
        val updated = getCustomOptions(context, slot).toMutableList().apply { add(clean) }
        saveCustomOptions(context, slot, updated)
        return getAllOptions(context, slot)
    }

    fun deleteOption(context: Context, slot: ClothSlot, rawOption: String): List<String> {
        val clean = rawOption.trim()
        if (clean.isEmpty()) return getAllOptions(context, slot)
        val lower = clean.lowercase(Locale.US)
        val updatedCustom = getCustomOptions(context, slot).filterNot { it.equals(clean, ignoreCase = true) }
        saveCustomOptions(context, slot, updatedCustom)
        if (slot.defaults.any { it.equals(clean, ignoreCase = true) }) {
            val updatedDeleted = getDeletedDefaults(context, slot) + lower
            saveDeletedDefaults(context, slot, updatedDeleted)
        }
        return getAllOptions(context, slot)
    }

    fun resetDefaults(context: Context, slot: ClothSlot): List<String> {
        saveDeletedDefaults(context, slot, emptySet())
        return getAllOptions(context, slot)
    }

    fun exportJsonObject(context: Context): JSONObject {
        return JSONObject().apply {
            ClothSlot.entries.forEach { slot ->
                put(slot.jsonKey, JSONArray().apply {
                    getCustomOptions(context, slot).forEach { put(it) }
                })
                put("${slot.jsonKey}Deleted", JSONArray().apply {
                    getDeletedDefaults(context, slot).forEach { put(it) }
                })
            }
        }
    }

    fun importJsonObject(context: Context, obj: JSONObject?) {
        if (obj == null) return
        ClothSlot.entries.forEach { slot ->
            obj.optJSONArray(slot.jsonKey)?.let { arr ->
                val current = getCustomOptions(context, slot).toMutableList()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() &&
                        slot.defaults.none { it.equals(v, ignoreCase = true) } &&
                        current.none { it.equals(v, ignoreCase = true) }
                    ) {
                        current.add(v)
                    }
                }
                saveCustomOptions(context, slot, current)
            }
            obj.optJSONArray("${slot.jsonKey}Deleted")?.let { delArr ->
                val delSet = buildSet {
                    for (i in 0 until delArr.length()) {
                        val v = delArr.optString(i).trim().lowercase(Locale.US)
                        if (v.isNotEmpty()) add(v)
                    }
                }
                saveDeletedDefaults(context, slot, delSet)
            }
        }
    }
}

object CustomerCallLogStore {
    private const val PREF_NAME = "kifaf_customer_call_logs"
    private const val KEY_LOGS = "call_logs_json"

    fun normalizeDigits(mobile: String): String {
        val d = mobile.filter { it.isDigit() }
        return if (d.length > 9) d.takeLast(9) else d
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }

    fun getAllCalls(context: Context): List<CustomerCallRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ts = o.optLong("calledAtMillis", 0L)
                    val mob = o.optString("mobile")
                    add(
                        CustomerCallRecord(
                            id = o.optString("id").ifBlank { "call_$ts" },
                            customerName = o.optString("customerName").ifBlank { "Customer" },
                            mobile = mob,
                            normalizedDigits = o.optString("normalizedDigits").ifBlank { normalizeDigits(mob) },
                            invoiceNo = o.optString("invoiceNo"),
                            calledBy = o.optString("calledBy"),
                            calledAtMillis = ts,
                            dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank {
                                if (ts > 0L) formatDateTime(ts) else "-"
                            }
                        )
                    )
                }
            }.sortedByDescending { it.calledAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveCalls(context: Context, list: List<CustomerCallRecord>) {
        val arr = JSONArray()
        list.take(300).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("customerName", c.customerName)
                    put("mobile", c.mobile)
                    put("normalizedDigits", c.normalizedDigits)
                    put("invoiceNo", c.invoiceNo)
                    put("calledBy", c.calledBy)
                    put("calledAtMillis", c.calledAtMillis)
                    put("dateTimeDisplay", c.dateTimeDisplay)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, arr.toString())
            .apply()
    }

    fun recordCallWithEntry(
        context: Context,
        customerName: String,
        mobile: String,
        invoiceNo: String = "",
        calledBy: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<CustomerCallRecord?, List<CustomerCallRecord>> {
        val cleanMob = mobile.trim()
        if (cleanMob.isEmpty()) return null to getAllCalls(context)
        val entry = CustomerCallRecord(
            id = "call_${nowMillis}_${(100..999).random()}",
            customerName = customerName.trim().ifBlank { "Customer" },
            mobile = cleanMob,
            normalizedDigits = normalizeDigits(cleanMob),
            invoiceNo = invoiceNo.trim(),
            calledBy = calledBy.trim(),
            calledAtMillis = nowMillis,
            dateTimeDisplay = formatDateTime(nowMillis)
        )
        val updated = (listOf(entry) + getAllCalls(context))
            .distinctBy { it.id }
            .sortedByDescending { it.calledAtMillis }
        saveCalls(context, updated)
        return entry to getAllCalls(context)
    }

    fun recordCall(
        context: Context,
        customerName: String,
        mobile: String,
        invoiceNo: String = "",
        calledBy: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<CustomerCallRecord> {
        return recordCallWithEntry(context, customerName, mobile, invoiceNo, calledBy, nowMillis).second
    }

    fun mergeRemoteCalls(
        context: Context,
        remoteCalls: List<CustomerCallRecord>
    ): List<CustomerCallRecord> {
        if (remoteCalls.isEmpty()) return getAllCalls(context)
        val merged = getAllCalls(context).associateBy { it.id }.toMutableMap()
        remoteCalls.forEach { rc ->
            if (rc.mobile.isNotBlank()) {
                merged[rc.id] = rc
            }
        }
        val sorted = merged.values.sortedByDescending { it.calledAtMillis }
        saveCalls(context, sorted)
        return sorted.take(300)
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        getAllCalls(context).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("customerName", c.customerName)
                    put("mobile", c.mobile)
                    put("normalizedDigits", c.normalizedDigits)
                    put("invoiceNo", c.invoiceNo)
                    put("calledBy", c.calledBy)
                    put("calledAtMillis", c.calledAtMillis)
                    put("dateTimeDisplay", c.dateTimeDisplay)
                }
            )
        }
        return arr
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val merged = getAllCalls(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ts = o.optLong("calledAtMillis", System.currentTimeMillis())
            val id = o.optString("id").ifBlank { "call_${ts}_$i" }
            val mob = o.optString("mobile")
            if (mob.isBlank()) continue
            merged[id] = CustomerCallRecord(
                id = id,
                customerName = o.optString("customerName").ifBlank { "Customer" },
                mobile = mob,
                normalizedDigits = o.optString("normalizedDigits").ifBlank { normalizeDigits(mob) },
                invoiceNo = o.optString("invoiceNo"),
                calledBy = o.optString("calledBy"),
                calledAtMillis = ts,
                dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank { formatDateTime(ts) }
            )
        }
        saveCalls(context, merged.values.sortedByDescending { it.calledAtMillis })
    }
}

object AppAccessLogStore {
    private const val PREF_NAME = "kifaf_app_access_logs"
    private const val KEY_LOGS = "app_open_logs_json"

    fun defaultDeviceName(): String {
        val mfg = Build.MANUFACTURER?.trim().orEmpty()
        val mdl = Build.MODEL?.trim().orEmpty()
        val combined = listOf(mfg, mdl).filter { it.isNotBlank() }.distinct().joinToString(" ")
        return combined.ifBlank { "Android Device" }.take(32)
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }

    fun getAllLogs(context: Context): List<AppAccessRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ts = o.optLong("openedAtMillis", 0L)
                    add(
                        AppAccessRecord(
                            id = o.optString("id").ifBlank { "open_${ts}_$i" },
                            staffName = o.optString("staffName").ifBlank { "Staff" },
                            roleLabel = o.optString("roleLabel"),
                            deviceName = o.optString("deviceName").ifBlank { "Device" },
                            openedAtMillis = ts,
                            dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank {
                                if (ts > 0L) formatDateTime(ts) else "-"
                            }
                        )
                    )
                }
            }.sortedByDescending { it.openedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveLogs(context: Context, list: List<AppAccessRecord>) {
        val arr = JSONArray()
        list.take(60).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("staffName", r.staffName)
                    put("roleLabel", r.roleLabel)
                    put("deviceName", r.deviceName)
                    put("openedAtMillis", r.openedAtMillis)
                    put("dateTimeDisplay", r.dateTimeDisplay)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, arr.toString())
            .apply()
    }

    fun recordOpen(
        context: Context,
        staffName: String,
        roleLabel: String = "",
        deviceName: String = defaultDeviceName(),
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<AppAccessRecord, List<AppAccessRecord>> {
        val entry = AppAccessRecord(
            id = "open_${nowMillis}_${(100..999).random()}",
            staffName = staffName.trim().ifBlank { "Staff" },
            roleLabel = roleLabel.trim(),
            deviceName = deviceName.trim().ifBlank { defaultDeviceName() },
            openedAtMillis = nowMillis,
            dateTimeDisplay = formatDateTime(nowMillis)
        )
        val updated = (listOf(entry) + getAllLogs(context))
            .distinctBy { it.id }
            .sortedByDescending { it.openedAtMillis }
        saveLogs(context, updated)
        return entry to updated.take(60)
    }

    fun mergeRemoteLogs(
        context: Context,
        remoteLogs: List<AppAccessRecord>
    ): List<AppAccessRecord> {
        if (remoteLogs.isEmpty()) return getAllLogs(context)
        val merged = getAllLogs(context).associateBy { it.id }.toMutableMap()
        remoteLogs.forEach { rec ->
            if (rec.staffName.isNotBlank()) {
                merged[rec.id] = rec
            }
        }
        val sorted = merged.values.sortedByDescending { it.openedAtMillis }.take(60)
        saveLogs(context, sorted)
        return sorted
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        getAllLogs(context).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("staffName", r.staffName)
                    put("roleLabel", r.roleLabel)
                    put("deviceName", r.deviceName)
                    put("openedAtMillis", r.openedAtMillis)
                    put("dateTimeDisplay", r.dateTimeDisplay)
                }
            )
        }
        return arr
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val merged = getAllLogs(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ts = o.optLong("openedAtMillis", System.currentTimeMillis())
            val id = o.optString("id").ifBlank { "open_${ts}_$i" }
            val name = o.optString("staffName")
            if (name.isBlank()) continue
            merged[id] = AppAccessRecord(
                id = id,
                staffName = name,
                roleLabel = o.optString("roleLabel"),
                deviceName = o.optString("deviceName").ifBlank { "Device" },
                openedAtMillis = ts,
                dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank { formatDateTime(ts) }
            )
        }
        saveLogs(context, merged.values.sortedByDescending { it.openedAtMillis }.take(60))
    }
}

object OrderAdvancePaymentStore {
    private const val PREF_NAME = "kifaf_order_advance_modes"
    private const val KEY_MAP = "advance_modes_json"

    private fun readMap(context: Context): MutableMap<String, String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MAP, null).orEmpty()
        val out = mutableMapOf<String, String>()
        if (raw.isNotBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { k ->
                    val v = obj.optString(k).trim()
                    if (v.isNotEmpty()) out[k.uppercase()] = v
                }
            }
        }
        return out
    }

    private fun saveMap(context: Context, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP, obj.toString())
            .apply()
    }

    fun setMode(context: Context, invoiceNo: String, mode: String) {
        val key = invoiceNo.trim().uppercase()
        if (key.isEmpty() || mode.isBlank()) return
        val map = readMap(context)
        map[key] = mode.trim()
        saveMap(context, map)
    }

    fun getMode(context: Context, invoiceNo: String): String {
        val key = invoiceNo.trim().uppercase()
        if (key.isEmpty()) return "Cash"
        return readMap(context)[key] ?: "Cash"
    }

    fun exportJsonObject(context: Context): JSONObject {
        val obj = JSONObject()
        readMap(context).forEach { (k, v) -> obj.put(k, v) }
        return obj
    }

    fun importJsonObject(context: Context, obj: JSONObject?) {
        if (obj == null) return
        val map = readMap(context)
        obj.keys().forEach { k ->
            val v = obj.optString(k).trim()
            if (v.isNotEmpty()) map[k.uppercase()] = v
        }
        saveMap(context, map)
    }
}

object ResurrectedBillStore {
    private const val PREF_NAME = "kifaf_resurrected_bills"
    private const val KEY_MAP = "resurrected_times_json"

    private fun readMap(context: Context): MutableMap<String, Long> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MAP, null).orEmpty()
        val out = mutableMapOf<String, Long>()
        if (raw.isNotBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { k ->
                    val v = obj.optLong(k, 0L)
                    if (v > 0L) out[k.trim().uppercase()] = v
                }
            }
        }
        return out
    }

    private fun saveMap(context: Context, map: Map<String, Long>) {
        val obj = JSONObject()
        map.entries.sortedByDescending { it.value }.take(300).forEach { (k, v) ->
            obj.put(k, v)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP, obj.toString())
            .apply()
    }

    fun markCreated(context: Context, invoiceNo: String, createdAtMillis: Long) {
        val key = invoiceNo.removePrefix("#").trim().uppercase()
        if (key.isEmpty()) return
        val ts = if (createdAtMillis > 0L) createdAtMillis else System.currentTimeMillis()
        val map = readMap(context)
        val prev = map[key] ?: 0L
        if (ts >= prev) {
            map[key] = ts
            saveMap(context, map)
        }
    }

    fun getCreatedAt(context: Context, invoiceNo: String): Long {
        val key = invoiceNo.removePrefix("#").trim().uppercase()
        if (key.isEmpty()) return 0L
        return readMap(context)[key] ?: 0L
    }

    fun clear(context: Context, invoiceNo: String) {
        val key = invoiceNo.removePrefix("#").trim().uppercase()
        if (key.isEmpty()) return
        val map = readMap(context)
        if (map.remove(key) != null) {
            saveMap(context, map)
        }
    }
}

object CashDrawerStore {
    private const val PREF_NAME = "kifaf_cash_drawer_sessions"
    private const val KEY_SESSIONS = "cash_sessions_json"

    fun todayDateIso(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun getAllSessions(context: Context): List<CashSessionRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SESSIONS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val opened = o.optLong("openedAtMillis", 0L)
                    val closingVal = if (o.has("closingCash") && !o.isNull("closingCash")) {
                        o.optDouble("closingCash").takeIf { !it.isNaN() }
                    } else null
                    add(
                        CashSessionRecord(
                            id = o.optString("id").ifBlank { "csh_${opened}_$i" },
                            dateIso = o.optString("dateIso").ifBlank { todayDateIso(opened) },
                            staffName = o.optString("staffName").ifBlank { "Staff" },
                            deviceName = o.optString("deviceName").ifBlank { "Device" },
                            openedAtMillis = opened,
                            closedAtMillis = o.optLong("closedAtMillis", 0L),
                            openingCash = o.optDouble("openingCash", 0.0).let { if (it.isNaN()) 0.0 else it },
                            closingCash = closingVal,
                            expectedCash = o.optDouble("expectedCash", 0.0).let { if (it.isNaN()) 0.0 else it },
                            difference = o.optDouble("difference", 0.0).let { if (it.isNaN()) 0.0 else it },
                            notes = o.optString("notes"),
                            status = o.optString("status").ifBlank { if (closingVal != null) "CLOSED" else "OPEN" }
                        )
                    )
                }
            }.sortedByDescending { it.openedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveSessions(context: Context, list: List<CashSessionRecord>) {
        val arr = JSONArray()
        list.sortedByDescending { it.openedAtMillis }.take(200).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("dateIso", s.dateIso)
                    put("staffName", s.staffName)
                    put("deviceName", s.deviceName)
                    put("openedAtMillis", s.openedAtMillis)
                    put("closedAtMillis", s.closedAtMillis)
                    put("openingCash", s.openingCash)
                    if (s.closingCash != null) put("closingCash", s.closingCash) else put("closingCash", JSONObject.NULL)
                    put("expectedCash", s.expectedCash)
                    put("difference", s.difference)
                    put("notes", s.notes)
                    put("status", s.status)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SESSIONS, arr.toString())
            .apply()
    }

    fun getOpenSession(context: Context): CashSessionRecord? {
        return getAllSessions(context).firstOrNull { it.status == "OPEN" }
    }

    fun openSession(
        context: Context,
        openingCash: Double,
        staffName: String,
        notes: String = "",
        deviceName: String = AppAccessLogStore.defaultDeviceName(),
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<CashSessionRecord, List<CashSessionRecord>> {
        val cleanOpen = openingCash.coerceAtLeast(0.0)
        val entry = CashSessionRecord(
            id = "csh_${nowMillis}_${(100..999).random()}",
            dateIso = todayDateIso(nowMillis),
            staffName = staffName.trim().ifBlank { "Staff" },
            deviceName = deviceName.trim().ifBlank { AppAccessLogStore.defaultDeviceName() },
            openedAtMillis = nowMillis,
            closedAtMillis = 0L,
            openingCash = cleanOpen,
            closingCash = null,
            expectedCash = cleanOpen,
            difference = 0.0,
            notes = notes.trim(),
            status = "OPEN"
        )
        val updated = (listOf(entry) + getAllSessions(context))
            .distinctBy { it.id }
            .sortedByDescending { it.openedAtMillis }
        saveSessions(context, updated)
        return entry to updated.take(200)
    }

    fun closeSession(
        context: Context,
        sessionId: String?,
        closingCash: Double,
        expectedCash: Double,
        staffName: String,
        notes: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<CashSessionRecord, List<CashSessionRecord>> {
        val currentList = getAllSessions(context).toMutableList()
        val targetIdx = if (!sessionId.isNullOrBlank()) {
            currentList.indexOfFirst { it.id == sessionId }
        } else {
            currentList.indexOfFirst { it.status == "OPEN" }
        }
        val cleanClosing = closingCash.coerceAtLeast(0.0)
        val updatedEntry = if (targetIdx >= 0) {
            val prev = currentList[targetIdx]
            val mergedNotes = listOf(prev.notes, notes.trim()).filter { it.isNotBlank() }.distinct().joinToString(" | ")
            prev.copy(
                closedAtMillis = nowMillis,
                closingCash = cleanClosing,
                expectedCash = expectedCash,
                difference = kotlin.math.round((cleanClosing - expectedCash) * 100.0) / 100.0,
                notes = mergedNotes,
                status = "CLOSED"
            ).also { currentList[targetIdx] = it }
        } else {
            CashSessionRecord(
                id = "csh_${nowMillis}_${(100..999).random()}",
                dateIso = todayDateIso(nowMillis),
                staffName = staffName.trim().ifBlank { "Staff" },
                deviceName = AppAccessLogStore.defaultDeviceName(),
                openedAtMillis = nowMillis,
                closedAtMillis = nowMillis,
                openingCash = 0.0,
                closingCash = cleanClosing,
                expectedCash = expectedCash,
                difference = kotlin.math.round((cleanClosing - expectedCash) * 100.0) / 100.0,
                notes = notes.trim(),
                status = "CLOSED"
            ).also { currentList.add(0, it) }
        }
        val sorted = currentList.sortedByDescending { it.openedAtMillis }.take(200)
        saveSessions(context, sorted)
        return updatedEntry to sorted
    }

    fun mergeRemoteSessions(
        context: Context,
        remoteSessions: List<CashSessionRecord>
    ): List<CashSessionRecord> {
        if (remoteSessions.isEmpty()) return getAllSessions(context)
        val merged = getAllSessions(context).associateBy { it.id }.toMutableMap()
        remoteSessions.forEach { rem ->
            val existing = merged[rem.id]
            if (existing == null) {
                merged[rem.id] = rem
            } else if (existing.status == "OPEN" && rem.status == "CLOSED") {
                merged[rem.id] = rem
            } else if (rem.closedAtMillis > existing.closedAtMillis) {
                merged[rem.id] = rem
            }
        }
        val sorted = merged.values.sortedByDescending { it.openedAtMillis }.take(200)
        saveSessions(context, sorted)
        return sorted
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        getAllSessions(context).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("dateIso", s.dateIso)
                    put("staffName", s.staffName)
                    put("deviceName", s.deviceName)
                    put("openedAtMillis", s.openedAtMillis)
                    put("closedAtMillis", s.closedAtMillis)
                    put("openingCash", s.openingCash)
                    if (s.closingCash != null) put("closingCash", s.closingCash) else put("closingCash", JSONObject.NULL)
                    put("expectedCash", s.expectedCash)
                    put("difference", s.difference)
                    put("notes", s.notes)
                    put("status", s.status)
                }
            )
        }
        return arr
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val incoming = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val opened = o.optLong("openedAtMillis", System.currentTimeMillis())
                val closingVal = if (o.has("closingCash") && !o.isNull("closingCash")) {
                    o.optDouble("closingCash").takeIf { !it.isNaN() }
                } else null
                add(
                    CashSessionRecord(
                        id = o.optString("id").ifBlank { "csh_${opened}_$i" },
                        dateIso = o.optString("dateIso").ifBlank { todayDateIso(opened) },
                        staffName = o.optString("staffName").ifBlank { "Staff" },
                        deviceName = o.optString("deviceName").ifBlank { "Device" },
                        openedAtMillis = opened,
                        closedAtMillis = o.optLong("closedAtMillis", 0L),
                        openingCash = o.optDouble("openingCash", 0.0).let { if (it.isNaN()) 0.0 else it },
                        closingCash = closingVal,
                        expectedCash = o.optDouble("expectedCash", 0.0).let { if (it.isNaN()) 0.0 else it },
                        difference = o.optDouble("difference", 0.0).let { if (it.isNaN()) 0.0 else it },
                        notes = o.optString("notes"),
                        status = o.optString("status").ifBlank { if (closingVal != null) "CLOSED" else "OPEN" }
                    )
                )
            }
        }
        mergeRemoteSessions(context, incoming)
    }
}

object PaymentBreakdownCalculator {
    enum class ModeKind { CASH, CARD, BANK }

    fun classifyMode(rawMode: String?): ModeKind {
        val m = rawMode?.lowercase().orEmpty()
        return when {
            m.contains("card") || m.contains("visa") || m.contains("master") || m.contains("بطاق") -> ModeKind.CARD
            m.contains("bank") || m.contains("transfer") || m.contains("iban") || m.contains("تحويل") -> ModeKind.BANK
            else -> ModeKind.CASH
        }
    }

    private fun extractDatePrefix(raw: String?, fallbackMillis: Long): String {
        val clean = raw?.trim().orEmpty()
        if (clean.length >= 10 && clean[4] == '-' && clean[7] == '-') {
            return clean.substring(0, 10)
        }
        if (fallbackMillis > 0L) {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fallbackMillis))
        }
        return ""
    }

    fun compute(
        context: Context,
        periodLabel: String,
        orders: List<OrderEntity>,
        retailSales: List<RetailSaleEntity>,
        expenses: List<ExpenseEntity>,
        matches: (dateIso: String?, millis: Long) -> Boolean
    ): PaymentModeReport {
        var cashIn = 0.0
        var cardIn = 0.0
        var bankIn = 0.0
        var cashExp = 0.0
        var cardExp = 0.0
        var bankExp = 0.0
        var refunds = 0.0
        var bespokeCnt = 0
        var posCnt = 0
        var expCnt = 0

        fun addInflow(mode: String?, amount: Double) {
            if (amount <= 0.0) return
            when (classifyMode(mode)) {
                ModeKind.CASH -> cashIn += amount
                ModeKind.CARD -> cardIn += amount
                ModeKind.BANK -> bankIn += amount
            }
        }

        orders.forEach { o ->
            if (OrderStatus.isClosedOut(o.status)) {
                if (matches(o.refundedDateIso ?: o.dateIso, o.createdAtMillis)) {
                    refunds += o.refundAmount
                }
                return@forEach
            }
            val createdMatch = matches(o.dateIso, o.createdAtMillis)
            val settledMatch = !o.deliveredDateIso.isNullOrBlank() && matches(o.deliveredDateIso, 0L)
            if (createdMatch || settledMatch) bespokeCnt++

            val initialAdv = if (o.finalSettlementPaid > 0.0) {
                (o.advancePaid - o.finalSettlementPaid).coerceAtLeast(0.0)
            } else if (o.status == OrderStatus.DELIVERED && !o.deliveredDateIso.isNullOrBlank() && o.deliveredPaymentMethod != null) {
                // Legacy delivered order without separate finalSettlementPaid breakdown: attribute to delivery/order payment
                if (o.deliveredDateIso!!.take(10) == extractDatePrefix(o.dateIso, o.createdAtMillis)) {
                    0.0
                } else {
                    o.advancePaid
                }
            } else {
                o.advancePaid
            }

            if (createdMatch && initialAdv > 0.0) {
                addInflow(OrderAdvancePaymentStore.getMode(context, o.invoiceNo), initialAdv)
            }

            if (o.status == OrderStatus.DELIVERED) {
                val settlementAmt = when {
                    o.finalSettlementPaid > 0.0 -> o.finalSettlementPaid
                    initialAdv == 0.0 -> o.advancePaid
                    else -> 0.0
                }
                if (settledMatch && settlementAmt > 0.0) {
                    addInflow(o.deliveredPaymentMethod, settlementAmt)
                } else if (createdMatch && o.deliveredDateIso.isNullOrBlank() && settlementAmt > 0.0) {
                    addInflow(o.deliveredPaymentMethod, settlementAmt)
                }
            }
        }

        retailSales.forEach { s ->
            if (s.status.equals("Refunded", ignoreCase = true)) {
                if (matches(s.refundedDateIso ?: s.dateIso, s.createdAtMillis)) {
                    refunds += s.refundAmount
                }
                return@forEach
            }
            if (matches(s.dateIso, s.createdAtMillis)) {
                posCnt++
                if (com.example.data.PosPaymentUtils.isSplit(s)) {
                    if (s.cashAmount > 0.0) cashIn += s.cashAmount
                    if (s.cardAmount > 0.0) cardIn += s.cardAmount
                    if (s.transferAmount > 0.0) bankIn += s.transferAmount
                } else {
                    addInflow(s.paymentMode, s.grossTotal)
                }
            }
        }

        expenses.forEach { e ->
            if (matches(e.dateIso, e.createdAtMillis)) {
                expCnt++
                when (classifyMode(e.paymentMode)) {
                    ModeKind.CASH -> cashExp += e.amount
                    ModeKind.CARD -> cardExp += e.amount
                    ModeKind.BANK -> bankExp += e.amount
                }
            }
        }

        return PaymentModeReport(
            periodLabel = periodLabel,
            cashInflow = kotlin.math.round(cashIn * 100.0) / 100.0,
            cardInflow = kotlin.math.round(cardIn * 100.0) / 100.0,
            bankInflow = kotlin.math.round(bankIn * 100.0) / 100.0,
            cashExpenses = kotlin.math.round(cashExp * 100.0) / 100.0,
            cardExpenses = kotlin.math.round(cardExp * 100.0) / 100.0,
            bankExpenses = kotlin.math.round(bankExp * 100.0) / 100.0,
            refundsTotal = kotlin.math.round(refunds * 100.0) / 100.0,
            bespokeCount = bespokeCnt,
            posCount = posCnt,
            expenseCount = expCnt
        )
    }

    fun forDay(
        context: Context,
        dayIso: String,
        orders: List<OrderEntity>,
        retailSales: List<RetailSaleEntity>,
        expenses: List<ExpenseEntity>
    ): PaymentModeReport {
        val target = dayIso.take(10)
        return compute(context, target, orders, retailSales, expenses) { dIso, ms ->
            extractDatePrefix(dIso, ms) == target
        }
    }

    fun forMonth(
        context: Context,
        yearMonth: String,
        orders: List<OrderEntity>,
        retailSales: List<RetailSaleEntity>,
        expenses: List<ExpenseEntity>
    ): PaymentModeReport {
        val target = yearMonth.take(7)
        return compute(context, target, orders, retailSales, expenses) { dIso, ms ->
            extractDatePrefix(dIso, ms).startsWith(target)
        }
    }
}

object DueDateUtils {

    private fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun startOfTodayMillis(): Long = startOfDayMillis(System.currentTimeMillis())

    fun parseDeliveryDateMillis(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "-") return null

        val datePart = text.substringBefore('T').trim()
        val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(datePart)
            }.getOrNull()
            if (parsed != null) {
                return startOfDayMillis(parsed.time)
            }
        }
        return null
    }

    fun daysUntilDelivery(deliveryDate: String?): Int? {
        val targetMs = parseDeliveryDateMillis(deliveryDate) ?: return null
        val todayMs = startOfTodayMillis()
        val diff = targetMs - todayMs
        return kotlin.math.round(diff.toDouble() / 86_400_000.0).toInt()
    }

    fun formatShortDate(raw: String?): String {
        val ms = parseDeliveryDateMillis(raw) ?: return raw?.ifBlank { "-" } ?: "-"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(ms))
    }

    const val TAILOR_LEAD_DAYS = 2

    fun tailorDueDateMillis(customerDeliveryDate: String?): Long? {
        val baseMs = parseDeliveryDateMillis(customerDeliveryDate) ?: return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseMs
            add(Calendar.DAY_OF_YEAR, -TAILOR_LEAD_DAYS)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun tailorDueDateIso(customerDeliveryDate: String?): String {
        val ms = tailorDueDateMillis(customerDeliveryDate)
            ?: return customerDeliveryDate?.ifBlank { "-" } ?: "-"
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
    }

    fun formatTailorDueDate(customerDeliveryDate: String?): String {
        val ms = tailorDueDateMillis(customerDeliveryDate)
            ?: return customerDeliveryDate?.ifBlank { "-" } ?: "-"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(ms))
    }

    fun daysUntilTailorDue(customerDeliveryDate: String?): Int? {
        val targetMs = tailorDueDateMillis(customerDeliveryDate) ?: return null
        val todayMs = startOfTodayMillis()
        val diff = targetMs - todayMs
        return kotlin.math.round(diff.toDouble() / 86_400_000.0).toInt()
    }

    fun evaluateTailorOrderDue(order: OrderEntity): OrderDueInfo? =
        evaluateOrderDue(order, forTailor = true)

    fun evaluateOrderDue(order: OrderEntity, forTailor: Boolean = false): OrderDueInfo? {
        if (order.status == OrderStatus.DELIVERED ||
            OrderStatus.isClosedOut(order.status) ||
            order.status.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
            order.status.equals("Ready Pickup", ignoreCase = true) ||
            order.status.equals("Ready to Pickup", ignoreCase = true)
        ) {
            return null
        }
        val days = (if (forTailor) daysUntilTailorDue(order.deliveryDate) else daysUntilDelivery(order.deliveryDate))
            ?: return null
        val urgency = when {
            days < 0 -> DueUrgency.OVERDUE
            days == 0 -> DueUrgency.DUE_TODAY
            days <= 2 -> DueUrgency.WITHIN_TWO_DAYS
            days == 3 -> DueUrgency.THREE_DAYS
            else -> DueUrgency.UPCOMING
        }
        val suffix = if (forTailor) "Tailor Due" else "Due"
        val badgeText = when {
            days < -1 -> "OVERDUE ${-days}d • $suffix!"
            days == -1 -> "OVERDUE 1d • $suffix!"
            days == 0 -> "DUE TODAY • ${if (forTailor) "Tailor Deadline!" else "Date Reached!"}"
            days == 1 -> "1 Day Left • ${if (forTailor) "Tailor Alert!" else "Alert!"}"
            days == 2 -> "2 Days Left • ${if (forTailor) "Tailor Alert!" else "Alert!"}"
            days == 3 -> "3 Days Left • Near Due"
            else -> "In $days days"
        }
        return OrderDueInfo(
            order = order,
            daysRemaining = days,
            urgency = urgency,
            badgeText = badgeText,
            formattedDueDate = if (forTailor) formatTailorDueDate(order.deliveryDate) else formatShortDate(order.deliveryDate)
        )
    }

    fun findWeeklyPendingOrders(
        orders: List<OrderEntity>,
        reminderMap: Map<String, WeeklyReminderRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<WeeklyPendingOrderInfo> {
        val todayMs = startOfDayMillis(nowMillis)
        val weekMillis = 7L * 86_400_000L
        return orders
            .asSequence()
            .filter { it.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(it.status) }
            .mapNotNull { order ->
                val dueMs = parseDeliveryDateMillis(order.deliveryDate)
                val daysPastDue = if (dueMs != null) {
                    kotlin.math.round((todayMs - dueMs).toDouble() / 86_400_000.0).toInt()
                } else {
                    0
                }
                val createdDayMs = startOfDayMillis(order.createdAtMillis)
                val daysSinceCreated = kotlin.math.round((todayMs - createdDayMs).toDouble() / 86_400_000.0).toInt()
                val isReadyUncollected = order.status.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
                    order.status.equals("Ready Pickup", ignoreCase = true)

                val qualifies = daysPastDue >= 7 || (isReadyUncollected && daysSinceCreated >= 7)
                if (!qualifies) return@mapNotNull null

                val daysWaiting = if (daysPastDue >= 7) daysPastDue else daysSinceCreated
                val weeksWaiting = (daysWaiting / 7).coerceAtLeast(1)
                val rec = reminderMap[order.invoiceNo]
                val isWeeklyReminderDue = rec == null || (nowMillis - rec.lastSentMillis) >= weekMillis

                WeeklyPendingOrderInfo(
                    order = order,
                    daysWaiting = daysWaiting,
                    weeksWaiting = weeksWaiting,
                    isReadyUncollected = isReadyUncollected,
                    lastReminderMillis = rec?.lastSentMillis,
                    reminderCount = rec?.count ?: 0,
                    isWeeklyReminderDue = isWeeklyReminderDue,
                    formattedDueDate = formatShortDate(order.deliveryDate)
                )
            }
            .sortedWith(
                compareByDescending<WeeklyPendingOrderInfo> { it.daysWaiting }
                    .thenByDescending { it.isReadyUncollected }
            )
            .toList()
    }

    fun computeOrderProgressStats(
        orders: List<OrderEntity>,
        forTailor: Boolean = false
    ): OrderProgressStats {
        val active = orders.filter { !OrderStatus.isClosedOut(it.status) }
        val completed = active.count { it.status == OrderStatus.DELIVERED }
        val pending = active.count { it.status != OrderStatus.DELIVERED }
        val inCutting = active.count { it.status == OrderStatus.IN_CUTTING }
        val inStitching = active.count { it.status == OrderStatus.IN_STITCHING }
        val ready = active.count {
            it.status.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
                it.status.equals("Ready Pickup", ignoreCase = true)
        }

        val pendingDueList = active
            .mapNotNull { evaluateOrderDue(it, forTailor = forTailor) }
            .sortedBy { it.daysRemaining }

        val urgent2Days = pendingDueList.filter { it.daysRemaining <= 2 }
        val nearDue3Days = pendingDueList.filter { it.daysRemaining <= 3 }

        return OrderProgressStats(
            totalOrders = active.size,
            completedOrders = completed,
            pendingOrders = pending,
            inCuttingCount = inCutting,
            inStitchingCount = inStitching,
            readyCount = ready,
            urgentTwoDayOrders = urgent2Days,
            nearDueThreeDayOrders = nearDue3Days,
            allPendingByDueDate = pendingDueList
        )
    }

    private val ffOrNumericRegex = Regex("^(?:FF-\\d{4}-)?(\\d+)$", RegexOption.IGNORE_CASE)
    private val trailingDigitsRegex = Regex("(\\d+)$")

    fun extractBillSeqNumber(invoiceNo: String?): Int {
        val clean = invoiceNo?.trim().orEmpty()
        if (clean.isEmpty()) return -1
        val m1 = ffOrNumericRegex.find(clean)
        if (m1 != null) {
            return m1.groupValues[1].toIntOrNull() ?: -1
        }
        val m2 = trailingDigitsRegex.find(clean)
        return m2?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
    }

    fun formatFfInvoiceNo(
        seqNum: Int,
        year: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): String {
        val safeSeq = seqNum.coerceAtLeast(1)
        return "FF-$year-$safeSeq"
    }

    val orderNewestFirstComparator: Comparator<OrderEntity> = Comparator { a, b ->
        val tsCmp = b.createdAtMillis.compareTo(a.createdAtMillis)
        if (tsCmp != 0) return@Comparator tsCmp
        val seqCmp = extractBillSeqNumber(b.invoiceNo).compareTo(extractBillSeqNumber(a.invoiceNo))
        if (seqCmp != 0) return@Comparator seqCmp
        b.invoiceNo.compareTo(a.invoiceNo, ignoreCase = true)
    }
}

