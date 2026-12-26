package tz.mtanav.util

import tz.mtanav.model.JobDto
import tz.mtanav.model.PromotionDto
import kotlin.math.*

enum class UrgencyLevel {
    URGENT,
    NORMAL,
    EXPIRED
}

data class UrgencyTag(
    val label: String,
    val level: UrgencyLevel
)

data class JobStatusInfo(
    val isExpired: Boolean,
    val urgencyTag: UrgencyTag?,
    val isUrgent: Boolean,
    val startsToday: Boolean
)

object FormattingUtils {

    private const val EAT_OFFSET_MILLIS = 3L * 3_600_000L
    private const val MILLIS_PER_DAY = 86_400_000L

    /**
     * Current civil day number in East Africa Time (UTC+3).
     */
    private fun currentEatEpochDay(): Long {
        return (currentEpochMillis() + EAT_OFFSET_MILLIS) / MILLIS_PER_DAY
    }

    /**
     * Converts a civil epoch day back to (year, month, day) using Howard Hinnant's algorithm.
     */
    private fun civilFromDays(days: Long): ParsedDate {
        val z = days + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = (z - era * 146097L).toInt()
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + (era * 400L).toInt()
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        if (m <= 2) y += 1
        return ParsedDate(y, m, d)
    }

    /**
     * Returns an ISO date string (YYYY-MM-DD) relative to today in EAT.
     */
    fun formatIsoDateDaysFromNow(daysFromNow: Long): String {
        val date = civilFromDays(currentEatEpochDay() + daysFromNow)
        val mm = date.month.toString().padStart(2, '0')
        val dd = date.day.toString().padStart(2, '0')
        return "${date.year}-$mm-$dd"
    }

    /**
     * Formats a number rounded to the nearest integer with comma separators (e.g. 350000 -> "350,000").
     * Tanzanian Shillings are never displayed with decimal places.
     */
    fun formatAmount(amount: Double?): String {
        if (amount == null || amount.isNaN()) return "0"
        val roundedSigned = amount.roundToLong()
        val isNegative = roundedSigned < 0L
        val str = abs(roundedSigned).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in str.length - 1 downTo 0) {
            sb.append(str[i])
            count++
            if (count % 3 == 0 && i != 0) {
                sb.append(',')
            }
        }
        val formattedInt = sb.reverse().toString()
        return (if (isNegative) "-" else "") + formattedInt
    }

    /**
     * Formats currency string with TSh prefix and comma separators (e.g. "TSh 350,000").
     */
    fun formatTsh(amount: Double?): String {
        if (amount == null || amount.isNaN()) return "TSh 0"
        return "TSh ${formatAmount(amount)}"
    }

    /**
     * Normalizes a Tanzanian / international phone number to digits only without '+' or spaces
     * (e.g. "0711 000 001" or "+255711000001" -> "255711000001").
     */
    fun normalizePhoneDigits(raw: String?): String {
        val digits = raw.orEmpty().filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "255" + digits.drop(1)
            digits.length == 9 -> "255$digits"
            else -> digits
        }
    }

    /**
     * Formats job compensation display cleanly (e.g., "TSh 20,000 - 30,000 / DAILY").
     */
    fun formatJobCompensation(job: JobDto): String {
        val rawFreq = (job.payFrequency ?: job.payType ?: "MONTHLY").trim().uppercase()
        val freq = when (rawFreq) {
            "ONE_TIME", "FIXED" -> "FIXED"
            "DAY", "DAILY" -> "DAILY"
            "MONTH", "MONTHLY" -> "MONTHLY"
            "WEEK", "WEEKLY" -> "WEEKLY"
            "HOUR", "HOURLY" -> "HOURLY"
            else -> rawFreq
        }
        return when {
            job.payAmountMin != null && job.payAmountMax != null && job.payAmountMin > 0 && job.payAmountMax > 0 -> {
                if (job.payAmountMin == job.payAmountMax) {
                    "TSh ${formatAmount(job.payAmountMin)} / $freq"
                } else {
                    "TSh ${formatAmount(job.payAmountMin)} - ${formatAmount(job.payAmountMax)} / $freq"
                }
            }
            job.payAmountMin != null && job.payAmountMin > 0 ->
                "From TSh ${formatAmount(job.payAmountMin)} / $freq"
            job.budgetAmount > 0 ->
                "TSh ${formatAmount(job.budgetAmount)} / $freq"
            else -> "Negotiable"
        }
    }

    private data class ParsedDate(val year: Int, val month: Int, val day: Int)

    private fun parseIsoDate(dateStr: String?): ParsedDate? {
        if (dateStr.isNullOrBlank()) return null
        val cleanStr = dateStr.trim()
        val regex = Regex("""^(\d{4})-(\d{2})-(\d{2})""")
        val match = regex.find(cleanStr) ?: return null
        val (y, m, d) = match.destructured
        return ParsedDate(y.toInt(), m.toInt(), d.toInt())
    }

    private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /**
     * Converts raw ISO timestamp/date string (e.g., 2026-12-04T15:50:05.057796Z or 2026-12-04)
     * to human-readable date format (e.g., "Dec 4, 2026").
     */
    fun formatDateReadable(dateStr: String?, fallback: String = "Open until filled"): String {
        val parsed = parseIsoDate(dateStr) ?: return dateStr?.takeIf { it.isNotBlank() } ?: fallback
        if (parsed.month !in 1..12) return dateStr ?: fallback
        val monthName = MONTH_NAMES[parsed.month - 1]
        return "$monthName ${parsed.day}, ${parsed.year}"
    }

    /**
     * Calculates civil epoch days from year, month, day.
     */
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m - 3) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    /**
     * Computes an urgency tag for deadlines or offer expiry dates using the real device clock (EAT).
     */
    fun getUrgencyTag(dateStr: String?, isDeadline: Boolean = true): UrgencyTag? {
        val parsed = parseIsoDate(dateStr) ?: return null
        val targetDays = daysFromCivil(parsed.year, parsed.month, parsed.day)
        val currentDays = currentEatEpochDay()
        val diffDays = targetDays - currentDays

        val verb = if (isDeadline) "Closes" else "Ends"
        return when {
            diffDays < 0 -> UrgencyTag("Expired", UrgencyLevel.EXPIRED)
            diffDays == 0L -> UrgencyTag("$verb today", UrgencyLevel.URGENT)
            diffDays == 1L -> UrgencyTag("$verb tomorrow", UrgencyLevel.URGENT)
            diffDays in 2..3 -> UrgencyTag("$verb in $diffDays days", UrgencyLevel.URGENT)
            diffDays in 4..60 -> UrgencyTag("$verb in $diffDays days", UrgencyLevel.NORMAL)
            else -> UrgencyTag(formatDateReadable(dateStr), UrgencyLevel.NORMAL)
        }
    }

    /**
     * Single source of truth for job status (expired vs active, urgent, starts today).
     * Never emits a conflicting "Closes in X days" tag when a job is expired/closed.
     */
    fun getJobStatusInfo(job: JobDto): JobStatusInfo {
        val statusClosed = job.status.equals("CLOSED", ignoreCase = true) ||
            job.publicationStatus.equals("CLOSED", ignoreCase = true)
        val rawTag = getUrgencyTag(job.applicationDeadline, isDeadline = true)
        val deadlineExpired = rawTag?.level == UrgencyLevel.EXPIRED
        val isExpired = job.expired || statusClosed || deadlineExpired

        if (isExpired) {
            return JobStatusInfo(
                isExpired = true,
                urgencyTag = UrgencyTag(if (statusClosed && !deadlineExpired) "Closed" else "Expired", UrgencyLevel.EXPIRED),
                isUrgent = false,
                startsToday = false
            )
        }

        val startsToday = job.startsToday
        val isUrgent = job.isUrgent || startsToday || rawTag?.level == UrgencyLevel.URGENT
        return JobStatusInfo(
            isExpired = false,
            urgencyTag = rawTag,
            isUrgent = isUrgent,
            startsToday = startsToday
        )
    }

    /**
     * Single source of truth for whether a promotion/offer is expired or inactive.
     */
    fun isPromotionExpired(promo: PromotionDto): Boolean {
        val statusUpper = promo.status.trim().uppercase()
        if (statusUpper == "EXPIRED" || statusUpper == "REJECTED" || statusUpper == "PAUSED") {
            return true
        }
        val tag = getUrgencyTag(promo.expiryDate, isDeadline = false)
        return tag?.level == UrgencyLevel.EXPIRED
    }

    /**
     * Haversine distance in kilometers between two GPS coordinates.
     */
    fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = (lat2 - lat1) * (PI / 180.0)
        val dLon = (lon2 - lon1) * (PI / 180.0)
        val a = sin(dLat / 2).pow(2.0) +
            cos(lat1 * (PI / 180.0)) * cos(lat2 * (PI / 180.0)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Formats distance cleanly for local commute estimation (e.g., "2.4 km away", "450 m away").
     */
    fun formatDistanceAway(distanceKm: Double, isSwahili: Boolean = false): String {
        return if (distanceKm < 1.0) {
            val meters = (distanceKm * 1000.0).roundToInt().coerceAtLeast(50)
            if (isSwahili) "m $meters kutoka hapa" else "$meters m away"
        } else {
            val roundedTenths = (distanceKm * 10.0).roundToInt() / 10.0
            val str = if (roundedTenths % 1.0 == 0.0) {
                "${roundedTenths.toInt()}.0"
            } else {
                roundedTenths.toString()
            }
            if (isSwahili) "km $str kutoka hapa" else "$str km away"
        }
    }
}
