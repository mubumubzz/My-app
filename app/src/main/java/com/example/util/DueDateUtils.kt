package com.example.util

import com.example.data.OrderEntity
import com.example.data.OrderStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

object DueDateUtils {

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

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
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis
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

    fun evaluateOrderDue(order: OrderEntity): OrderDueInfo? {
        if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.REFUNDED) {
            return null
        }
        val days = daysUntilDelivery(order.deliveryDate) ?: return null
        val urgency = when {
            days < 0 -> DueUrgency.OVERDUE
            days == 0 -> DueUrgency.DUE_TODAY
            days <= 2 -> DueUrgency.WITHIN_TWO_DAYS
            days == 3 -> DueUrgency.THREE_DAYS
            else -> DueUrgency.UPCOMING
        }
        val badgeText = when {
            days < -1 -> "OVERDUE ${-days}d • Due!"
            days == -1 -> "OVERDUE 1d • Due!"
            days == 0 -> "DUE TODAY • Date Reached!"
            days == 1 -> "1 Day Left • Alert!"
            days == 2 -> "2 Days Left • Alert!"
            days == 3 -> "3 Days Left • Near Due"
            else -> "In $days days"
        }
        return OrderDueInfo(
            order = order,
            daysRemaining = days,
            urgency = urgency,
            badgeText = badgeText,
            formattedDueDate = formatShortDate(order.deliveryDate)
        )
    }

    fun computeOrderProgressStats(orders: List<OrderEntity>): OrderProgressStats {
        val active = orders.filter { it.status != OrderStatus.REFUNDED }
        val completed = active.count { it.status == OrderStatus.DELIVERED }
        val pending = active.count { it.status != OrderStatus.DELIVERED }
        val inCutting = active.count { it.status == OrderStatus.IN_CUTTING }
        val inStitching = active.count { it.status == OrderStatus.IN_STITCHING }
        val ready = active.count { it.status == OrderStatus.READY_FOR_DISPATCH }

        val pendingDueList = active
            .mapNotNull { evaluateOrderDue(it) }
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
}
