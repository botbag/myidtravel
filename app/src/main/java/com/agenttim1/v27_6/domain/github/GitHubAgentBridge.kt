package com.agenttim1.v27_6.domain.github

import java.net.HttpURLConnection
import java.net.URL

data class GitHubRepoConfig(
    val owner: String = "botbag",
    val repo: String = "myidtravel",
    val branch: String = "main",
    val workflowFile: String = "build-apk.yml"
)

data class GitHubDispatchResult(
    val accepted: Boolean,
    val httpCode: Int,
    val message: String
)

object GitHubAgentBridge {
    fun triggerWorkflowDispatch(
        config: GitHubRepoConfig,
        bearerToken: String,
        versionTag: String = "v27_6-App",
        triggeringAgent: String = "AGENT-8/SYN+AGENT-9/AND"
    ): GitHubDispatchResult {
        if (config.owner.contains("perludata", true) || config.repo.contains("perludata", true)) {
            return GitHubDispatchResult(
                accepted = false,
                httpCode = 400,
                message = "Owner/Repo GitHub masih [xxxperlu data]; edit data GitHub terlebih dahulu."
            )
        }
        if (bearerToken.isBlank()) {
            return GitHubDispatchResult(
                accepted = false,
                httpCode = 401,
                message = "Token GitHub kosong; pembaruan tetap tersimpan di antrean offline Room."
            )
        }

        val endpoint = "https://api.github.com/repos/${config.owner}/${config.repo}/actions/workflows/${config.workflowFile}/dispatches"
        val payload = "{\"ref\":\"${config.branch}\",\"inputs\":{\"version_tag\":\"$versionTag\",\"trigger_agent\":\"$triggeringAgent\"}}"

        return try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $bearerToken")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                GitHubDispatchResult(true, code, "Build GitHub Actions dipicu langsung dari aplikasi ($versionTag).")
            } else {
                GitHubDispatchResult(false, code, "GitHub API HTTP $code; tersimpan di antrean offline.")
            }
        } catch (ex: Exception) {
            GitHubDispatchResult(
                accepted = false,
                httpCode = -1,
                message = "Offline / belum terhubung (${ex.message}); tersimpan di antrean lokal."
            )
        }
    }
}
