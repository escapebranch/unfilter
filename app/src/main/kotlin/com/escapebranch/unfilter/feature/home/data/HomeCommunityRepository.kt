package com.escapebranch.unfilter.feature.home.data

import androidx.compose.runtime.Immutable
import com.escapebranch.unfilter.core.logging.LoggingService
import com.escapebranch.unfilter.core.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
@Serializable
data class Contributor(
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String,
    @SerialName("html_url") val profileUrl: String,
    val contributions: Int,
)

@Serializable
private data class RepoStarsDto(
    @SerialName("stargazers_count") val stargazersCount: Int = 0,
)

@Singleton
class HomeCommunityRepository @Inject constructor(
    private val prefs: UserPreferencesRepository,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) {
    companion object {
        private const val REPO_URL = "https://api.github.com/repos/r4khul/unfilter"
        private const val CONTRIBUTORS_URL = "https://api.github.com/repos/r4khul/unfilter/contributors"
        private val BOT_ACCOUNTS = setOf(
            "dependabot",
            "dependabot[bot]",
            "renovate",
            "renovate[bot]",
            "github-actions",
            "github-actions[bot]",
            "bors",
            "bors[bot]",
            "imgbot",
            "imgbot[bot]",
            "stale",
            "stale[bot]",
            "allcontributors",
            "allcontributors[bot]",
            "semantic-release-bot",
            "semantic-release-bot[bot]",
            "netlify",
            "netlify[bot]",
            "vercel",
            "vercel[bot]",
        )
    }

    suspend fun getGithubStars(): Int? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(REPO_URL).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val dto = json.decodeFromString<RepoStarsDto>(body)
                    prefs.set(UserPreferencesRepository.Keys.GITHUB_STARS_CACHE, dto.stargazersCount)
                    return@withContext dto.stargazersCount
                }
            }
        } catch (e: Exception) {
            LoggingService.debug("GitHub stars fetch failed: ${e.message}", tag = "Community")
        }
        prefs.get(UserPreferencesRepository.Keys.GITHUB_STARS_CACHE)
    }

    suspend fun getContributors(): List<Contributor> = fetchContributorsResult().getOrElse { emptyList() }

    suspend fun fetchContributorsResult(): Result<List<Contributor>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(CONTRIBUTORS_URL)
                .header("Accept", "application/vnd.github.v3+json")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val raw = json.decodeFromString<List<Contributor>>(body)
                    val filtered = raw
                        .filter { c ->
                            val lower = c.login.trim().lowercase()
                            lower.isNotEmpty() &&
                                c.avatarUrl.isNotEmpty() &&
                                !BOT_ACCOUNTS.contains(lower) &&
                                !lower.contains("[bot]") &&
                                !lower.contains("bot")
                        }
                        .sortedByDescending { it.contributions }
                    prefs.set(UserPreferencesRepository.Keys.CONTRIBUTORS_CACHE, json.encodeToString(filtered))
                    return@withContext Result.success(filtered)
                }
            }
        } catch (e: Exception) {
            LoggingService.debug("Contributors fetch failed: ${e.message}", tag = "Community")
        }

        val cached = prefs.get(UserPreferencesRepository.Keys.CONTRIBUTORS_CACHE)
        if (!cached.isNullOrBlank()) {
            try {
                return@withContext Result.success(json.decodeFromString<List<Contributor>>(cached))
            } catch (_: Exception) {
            }
        }
        Result.failure(IllegalStateException("Could not load contributors"))
    }
}
