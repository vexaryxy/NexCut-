package com.veyrion.nexcut.account

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

class ApiException(val statusCode: Int, override val message: String) : Exception(message)

/**
 * Lightweight HTTPS REST client for NEXCUT's server-validated account, NEXCOINS,
 * store, daily streak, missions, ledger, and admin endpoints.
 */
object NexCutApi {
    private const val TIMEOUT_MS = 12_000

    private fun request(
        baseUrl: String,
        method: String,
        path: String,
        body: JSONObject? = null,
        token: String? = null,
    ): JSONObject {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = URL("$cleanBase/api/v1$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { out ->
                    out.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } } ?: "{}"
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                val msg = json.optString("error").ifBlank { "Error de conexión ($code)." }
                throw ApiException(code, msg)
            }
            json
        } finally {
            conn.disconnect()
        }
    }

    private fun parseUser(o: JSONObject): AccountUser {
        val ownedArr = o.optJSONArray("ownedItemIds") ?: JSONArray()
        val owned = mutableSetOf<String>()
        for (i in 0 until ownedArr.length()) {
            owned += ownedArr.optString(i)
        }
        return AccountUser(
            id = o.optString("id"),
            name = o.optString("name"),
            email = o.optString("email"),
            role = o.optString("role", "user"),
            balance = o.optLong("balance", 0L),
            streakDays = o.optInt("streakDays", 0),
            longestStreak = o.optInt("longestStreak", 0),
            lastDailyClaimDate = o.optString("lastDailyClaimDate").takeIf { it.isNotBlank() && it != "null" },
            canClaimDaily = o.optBoolean("canClaimDaily", false),
            acceptedTermsAt = o.optString("acceptedTermsAt"),
            createdAt = o.optString("createdAt"),
            ownedItemIds = owned,
        )
    }

    private fun parseRewards(o: JSONObject): RewardsStatus {
        val b = o.optJSONObject("bonuses") ?: JSONObject()
        val a = o.optJSONObject("actionRewards") ?: JSONObject()
        val calArr = o.optJSONArray("calendar") ?: JSONArray()
        val cal = buildList {
            for (i in 0 until calArr.length()) {
                val d = calArr.getJSONObject(i)
                add(
                    CalendarDay(
                        day = d.optInt("day"),
                        rewardNc = d.optLong("rewardNc"),
                        bonusNc = d.optLong("bonusNc"),
                        totalNc = d.optLong("totalNc"),
                        claimed = d.optBoolean("claimed"),
                        isToday = d.optBoolean("isToday"),
                        isMilestone = d.optBoolean("isMilestone"),
                    ),
                )
            }
        }
        return RewardsStatus(
            todayUtc = o.optString("todayUtc"),
            claimedToday = o.optBoolean("claimedToday"),
            streakDays = o.optInt("streakDays"),
            longestStreak = o.optInt("longestStreak"),
            nextDayNumber = o.optInt("nextDayNumber", 1),
            dailyRewardNc = o.optLong("dailyRewardNc", 2500L),
            bonusDay7 = b.optLong("day7", 5000L),
            bonusDay15 = b.optLong("day15", 12000L),
            bonusDay30 = b.optLong("day30", 30000L),
            rewardNewProject = a.optLong("newProject", 150L),
            rewardExportVideo = a.optLong("exportVideo", 400L),
            rewardFirstTool = a.optLong("firstTool", 100L),
            rewardShareProject = a.optLong("shareProject", 300L),
            calendar = cal,
        )
    }

    private fun parseStoreItem(o: JSONObject): StoreItem = StoreItem(
        id = o.optString("id"),
        category = o.optString("category"),
        name = o.optString("name"),
        description = o.optString("description"),
        price = o.optLong("price"),
        isActive = o.optBoolean("isActive", true),
        isFeatured = o.optBoolean("isFeatured", false),
        assetKey = o.optString("assetKey"),
        owned = o.optBoolean("owned", false),
        pricePaid = if (o.has("pricePaid") && !o.isNull("pricePaid")) o.optLong("pricePaid") else null,
        purchasedAt = o.optString("purchasedAt").takeIf { it.isNotBlank() && it != "null" },
    )

    private fun parseMission(o: JSONObject): MissionItem = MissionItem(
        id = o.optString("id"),
        title = o.optString("title"),
        description = o.optString("description"),
        kind = o.optString("kind"),
        actionKey = o.optString("actionKey"),
        rewardNc = o.optLong("rewardNc"),
        targetCount = o.optInt("targetCount", 1),
        progress = o.optInt("progress", 0),
        claimed = o.optBoolean("claimed", false),
        canClaim = o.optBoolean("canClaim", false),
        isActive = o.optBoolean("isActive", true),
        expiresAt = o.optString("expiresAt").takeIf { it.isNotBlank() && it != "null" },
    )

    fun adminStatus(baseUrl: String): AdminStatus {
        val o = request(baseUrl, "GET", "/auth/admin-status")
        return AdminStatus(
            email = o.optString("email"),
            configured = o.optBoolean("configured", true),
            envOverride = o.optBoolean("envOverride", false),
        )
    }

    fun adminSetup(baseUrl: String, password: String): Pair<String, AccountUser> {
        val o = request(baseUrl, "POST", "/auth/admin-setup", JSONObject().put("password", password))
        return o.getString("token") to parseUser(o.getJSONObject("user"))
    }

    fun register(baseUrl: String, name: String, email: String, password: String, acceptedTerms: Boolean): Pair<String, AccountUser> {
        val body = JSONObject()
            .put("name", name)
            .put("email", email)
            .put("password", password)
            .put("acceptedTerms", acceptedTerms)
        val o = request(baseUrl, "POST", "/auth/register", body)
        return o.getString("token") to parseUser(o.getJSONObject("user"))
    }

    fun login(baseUrl: String, email: String, password: String): Pair<String, AccountUser> {
        val body = JSONObject().put("email", email).put("password", password)
        val o = request(baseUrl, "POST", "/auth/login", body)
        return o.getString("token") to parseUser(o.getJSONObject("user"))
    }

    fun logout(baseUrl: String, token: String) {
        runCatching { request(baseUrl, "POST", "/auth/logout", JSONObject(), token) }
    }

    fun me(baseUrl: String, token: String): Pair<AccountUser, RewardsStatus> {
        val o = request(baseUrl, "GET", "/auth/me", token = token)
        return parseUser(o.getJSONObject("user")) to parseRewards(o.getJSONObject("rewards"))
    }

    fun forgotPassword(baseUrl: String, email: String): String {
        val o = request(baseUrl, "POST", "/auth/forgot-password", JSONObject().put("email", email))
        return o.optString("message")
    }

    fun resetPassword(baseUrl: String, email: String, code: String, newPassword: String): String {
        val body = JSONObject().put("email", email).put("code", code).put("newPassword", newPassword)
        val o = request(baseUrl, "POST", "/auth/reset-password", body)
        return o.optString("message")
    }

    fun rewardsStatus(baseUrl: String, token: String): RewardsStatus =
        parseRewards(request(baseUrl, "GET", "/rewards/status", token = token))

    fun claimDaily(baseUrl: String, token: String): DailyClaimResult {
        val o = request(baseUrl, "POST", "/rewards/claim-daily", JSONObject(), token)
        return DailyClaimResult(
            grantedNc = o.optLong("grantedNc"),
            bonusNc = o.optLong("bonusNc"),
            totalGrantedNc = o.optLong("totalGrantedNc"),
            streakDays = o.optInt("streakDays"),
            balance = o.optLong("balance"),
            rewards = parseRewards(o.getJSONObject("rewards")),
            user = parseUser(o.getJSONObject("user")),
        )
    }

    fun missions(baseUrl: String, token: String): List<MissionItem> {
        val arr = request(baseUrl, "GET", "/missions", token = token).optJSONArray("missions") ?: JSONArray()
        return buildList { for (i in 0 until arr.length()) add(parseMission(arr.getJSONObject(i))) }
    }

    fun claimMission(baseUrl: String, token: String, missionId: String): Pair<Long, Long> {
        val o = request(baseUrl, "POST", "/missions/$missionId/claim", JSONObject(), token)
        return o.optLong("rewardNc") to o.optLong("balance")
    }

    fun trackEvent(baseUrl: String, token: String, action: String, detail: String?, eventId: String?): TrackResult {
        val body = JSONObject().put("action", action)
        if (!detail.isNullOrBlank()) body.put("detail", detail)
        if (!eventId.isNullOrBlank()) body.put("eventId", eventId)
        val o = request(baseUrl, "POST", "/events/track", body, token)
        return TrackResult(o.optLong("grantedNc"), o.optLong("balance"), o.optString("label"))
    }

    fun storeItems(baseUrl: String, token: String?, category: String? = null): List<StoreItem> {
        val qs = if (!category.isNullOrBlank() && category != "all" && category != "owned") {
            "?category=${URLEncoder.encode(category, "UTF-8")}"
        } else {
            ""
        }
        val arr = request(baseUrl, "GET", "/store/items$qs", token = token).optJSONArray("items") ?: JSONArray()
        return buildList { for (i in 0 until arr.length()) add(parseStoreItem(arr.getJSONObject(i))) }
    }

    fun purchaseItem(baseUrl: String, token: String, itemId: String): AccountUser {
        val o = request(baseUrl, "POST", "/store/purchase", JSONObject().put("itemId", itemId), token)
        return parseUser(o.getJSONObject("user"))
    }

    fun transactions(baseUrl: String, token: String): List<CoinTransaction> {
        val arr = request(baseUrl, "GET", "/transactions?limit=80", token = token).optJSONArray("transactions") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                add(
                    CoinTransaction(
                        id = t.optString("id"),
                        amount = t.optLong("amount"),
                        balanceAfter = t.optLong("balanceAfter"),
                        kind = t.optString("kind"),
                        description = t.optString("description"),
                        createdAt = t.optString("createdAt"),
                    ),
                )
            }
        }
    }

    // ── Admin API ──

    fun adminOverview(baseUrl: String, token: String): AdminOverview {
        val o = request(baseUrl, "GET", "/admin/overview", token = token)
        val s = o.optJSONObject("settings") ?: JSONObject()
        val map = mutableMapOf<String, Int>()
        val keys = s.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = s.optInt(k)
        }
        return AdminOverview(
            users = o.optInt("users"),
            totalCoins = o.optLong("totalCoins"),
            activeStoreItems = o.optInt("activeStoreItems"),
            activeMissions = o.optInt("activeMissions"),
            settings = map,
        )
    }

    fun adminUsers(baseUrl: String, token: String, query: String): List<AdminUser> {
        val qs = if (query.isNotBlank()) "?q=${URLEncoder.encode(query, "UTF-8")}" else ""
        val arr = request(baseUrl, "GET", "/admin/users$qs", token = token).optJSONArray("users") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val u = arr.getJSONObject(i)
                add(
                    AdminUser(
                        id = u.optString("id"),
                        name = u.optString("name"),
                        email = u.optString("email"),
                        role = u.optString("role"),
                        balance = u.optLong("balance"),
                        streakDays = u.optInt("streakDays"),
                        longestStreak = u.optInt("longestStreak"),
                        createdAt = u.optString("createdAt"),
                    ),
                )
            }
        }
    }

    fun adminGrantCoins(baseUrl: String, token: String, userId: String, amount: Int, reason: String): Long {
        val body = JSONObject().put("amount", amount).put("reason", reason)
        return request(baseUrl, "POST", "/admin/users/$userId/grant-coins", body, token).optLong("balance")
    }

    fun adminGenerateResetCode(baseUrl: String, token: String, userId: String): String {
        val o = request(baseUrl, "POST", "/admin/users/$userId/reset-code", JSONObject(), token)
        return o.optString("code")
    }

    fun adminGiftAll(baseUrl: String, token: String, amount: Int, reason: String): Int {
        val body = JSONObject().put("amount", amount).put("reason", reason)
        return request(baseUrl, "POST", "/admin/gift-all", body, token).optInt("recipients")
    }

    fun adminStoreItems(baseUrl: String, token: String): List<StoreItem> {
        val arr = request(baseUrl, "GET", "/admin/store/items", token = token).optJSONArray("items") ?: JSONArray()
        return buildList { for (i in 0 until arr.length()) add(parseStoreItem(arr.getJSONObject(i))) }
    }

    fun adminCreateStoreItem(baseUrl: String, token: String, category: String, name: String, description: String, price: Long, featured: Boolean) {
        val body = JSONObject()
            .put("category", category)
            .put("name", name)
            .put("description", description)
            .put("price", price)
            .put("isFeatured", featured)
        request(baseUrl, "POST", "/admin/store/items", body, token)
    }

    fun adminUpdateStoreItem(baseUrl: String, token: String, itemId: String, price: Long, active: Boolean) {
        val body = JSONObject().put("price", price).put("isActive", active)
        request(baseUrl, "PATCH", "/admin/store/items/$itemId", body, token)
    }

    fun adminMissions(baseUrl: String, token: String): List<MissionItem> {
        val arr = request(baseUrl, "GET", "/admin/missions", token = token).optJSONArray("missions") ?: JSONArray()
        return buildList { for (i in 0 until arr.length()) add(parseMission(arr.getJSONObject(i))) }
    }

    fun adminCreateMission(
        baseUrl: String,
        token: String,
        title: String,
        description: String,
        kind: String,
        actionKey: String,
        rewardNc: Long,
        targetCount: Int,
    ) {
        val body = JSONObject()
            .put("title", title)
            .put("description", description)
            .put("kind", kind)
            .put("actionKey", actionKey)
            .put("rewardNc", rewardNc)
            .put("targetCount", targetCount)
        request(baseUrl, "POST", "/admin/missions", body, token)
    }

    fun adminToggleMission(baseUrl: String, token: String, missionId: String, active: Boolean) {
        request(baseUrl, "PATCH", "/admin/missions/$missionId", JSONObject().put("isActive", active), token)
    }

    fun adminUpdateSettings(baseUrl: String, token: String, settings: Map<String, Int>) {
        val body = JSONObject()
        settings.forEach { (k, v) -> body.put(k, v) }
        request(baseUrl, "PATCH", "/admin/settings", body, token)
    }
}
