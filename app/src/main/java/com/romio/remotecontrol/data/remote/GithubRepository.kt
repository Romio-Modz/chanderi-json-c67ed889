// language: Kotlin, file: data/remote/GithubRepository.kt, target: GitHub REST API
package com.romio.remotecontrol.data.remote

import android.util.Base64
import com.romio.remotecontrol.BuildConfig
import com.romio.remotecontrol.data.SettingsStore
import com.romio.remotecontrol.data.model.GithubUser
import com.romio.remotecontrol.data.model.PublishResult
import com.romio.remotecontrol.data.model.RemoteProject
import com.romio.remotecontrol.data.model.UrlTestResult
import com.romio.remotecontrol.security.TokenVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real GitHub Contents API integration. Raw URLs are derived from the actual
 * owner/repo/branch/path after a successful commit — never fabricated.
 */
class GithubRepository(
    private val api: GithubApi,
    private val settings: SettingsStore,
    private val vault: TokenVault,
    private val http: OkHttpClient
) {

    val hasToken: Boolean get() = vault.hasToken()

    private val liveTag = "romio-live"

    suspend fun connect(token: String): Result<GithubUser> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            require(clean.isNotBlank()) { "Token is empty" }
            vault.save(clean)
            val me = api.me()
            val login = me.login?.trim().orEmpty()
            check(login.isNotBlank()) {
                "GitHub did not return an account. The token may be invalid or the response was blocked."
            }
            settings.update { it.copy(githubLogin = login, owner = login) }
            GithubUser(login, me.name, me.avatarUrl)
        }.onFailure {
            vault.clear()
            settings.update { it.copy(githubLogin = "") }
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        vault.clear()
        settings.update { it.copy(githubLogin = "") }
    }

    suspend fun repos(): Result<List<RepoDto>> = withContext(Dispatchers.IO) {
        runCatching { api.repos() }
    }

    /** Loads every repository owned by or shared with the account, page by page. */
    suspend fun allRepos(): Result<List<RepoDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val all = mutableListOf<RepoDto>()
            var page = 1
            while (page <= 20) {
                val batch = api.repos(perPage = 100, page = page)
                all += batch
                if (batch.size < 100) break
                page++
            }
            all
        }
    }

    /**
     * Deletes a repository from GitHub. Only repositories the app created for
     * projects should be removed; the UI requires an explicit confirmation and
     * respects the local lock flag.
     */
    suspend fun deleteRepo(owner: String, repo: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(owner.isNotBlank() && repo.isNotBlank()) {
                    "Owner and repository are required"
                }
                val response = api.deleteRepo(owner, repo)
                if (!response.isSuccessful) {
                    when (response.code()) {
                        401, 403 -> throw IllegalStateException(
                            "GitHub token cannot delete repositories. Add the 'delete_repo' " +
                                "scope to your classic token."
                        )
                        404 -> throw IllegalStateException("Repository not found or already deleted")
                        else -> throw IllegalStateException(
                            "Delete failed: HTTP ${response.code()} ${response.message()}"
                        )
                    }
                }
            }
        }

    suspend fun ensureRepo(login: String, name: String): Result<RepoDto> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = name.trim().ifBlank { "romio-project" }
                val owner = login.trim()
                require(owner.isNotBlank()) { "Connect GitHub first" }
                try {
                    api.repo(owner, clean)
                } catch (e: HttpException) {
                    if (e.code() != 404) throw e
                    try {
                        api.createRepo(
                            CreateRepoRequest(
                                name = clean,
                                description = "Remote config project published by ROMIO Remote Control"
                            )
                        )
                    } catch (createError: HttpException) {
                        when (createError.code()) {
                            401, 403 -> throw IllegalStateException(
                                "GitHub token cannot create repositories. Add 'Administration: " +
                                    "Read and write' (or the classic 'repo' scope) and reconnect."
                            )
                            422 -> throw IllegalStateException(
                                "Repository name '$clean' is not allowed by GitHub. " +
                                    "Rename the project and try again."
                            )
                            else -> throw createError
                        }
                    }
                }
            }
        }

    suspend fun branches(owner: String, repo: String): Result<List<BranchDto>> =
        withContext(Dispatchers.IO) {
            runCatching { api.branches(owner, repo) }
        }

    suspend fun listFiles(
        owner: String,
        repo: String,
        branch: String,
        path: String = ""
    ): Result<List<ContentDto>> = withContext(Dispatchers.IO) {
        runCatching {
            api.contentList(owner, repo, encodePath(path), branch.ifBlank { null })
        }
    }

    suspend fun downloadJson(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(url).header("Accept", "application/vnd.github.raw").build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                res.body?.string() ?: error("Empty response")
            }
        }
    }

    /**
     * Rebuilds projects from the user's GitHub repositories after the app data
     * is cleared. Only repositories this app manages are returned: they either
     * carry the `romio-live` release or use the app's unique repo-name suffix.
     */
    suspend fun restoreProjects(login: String): Result<List<RemoteProject>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val owner = login.trim()
                require(owner.isNotBlank()) { "Connect GitHub first" }
                val repos = allRepos().getOrThrow()
                val out = mutableListOf<RemoteProject>()
                for (repo in repos) {
                    val name = repo.name?.trim().orEmpty()
                    if (name.isBlank()) continue
                    val repoOwner = repo.owner?.login?.trim().orEmpty().ifBlank { owner }
                    if (!repoOwner.equals(owner, ignoreCase = true)) continue
                    val branch = repo.defaultBranch?.trim().orEmpty().ifBlank { "main" }
                    val files = runCatching {
                        api.contentList(repoOwner, name, "", branch)
                    }.getOrNull().orEmpty()
                    val candidates = files.filter { item ->
                        item.type == "file" && isProjectFileName(item.name.orEmpty())
                    }
                    if (candidates.isEmpty()) continue
                    val release = try {
                        api.releaseByTag(repoOwner, name, liveTag)
                    } catch (e: HttpException) {
                        null
                    }
                    val suffixMatch = Regex("-[0-9a-f]{8}$").containsMatchIn(name.lowercase())
                    if (release == null && !suffixMatch) continue
                    val releaseAssets = release?.assets.orEmpty().mapNotNull { it.name }
                    for (file in candidates) {
                        val fileName = file.name?.trim().orEmpty()
                        val path = file.path?.trim().orEmpty().ifBlank { fileName }
                        if (fileName.isBlank() || path.isBlank()) continue
                        val content = runCatching {
                            readFile(repoOwner, name, branch, path)
                        }.getOrNull().orEmpty()
                        if (content.isBlank()) continue
                        val hasAsset = releaseAssets.any { it.equals(fileName, ignoreCase = true) }
                        val raw = if (hasAsset) {
                            releaseUrl(repoOwner, name, fileName)
                        } else {
                            rawUrl(repoOwner, name, branch, path)
                        }
                        out += RemoteProject(
                            owner = repoOwner,
                            repo = name,
                            branch = branch,
                            path = path,
                            name = fileName.substringBeforeLast('.', fileName),
                            extension = fileName.substringAfterLast('.', "").lowercase(),
                            content = content,
                            rawUrl = raw
                        )
                    }
                }
                out
            }
        }

    private suspend fun readFile(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): String {
        val dto = api.content(owner, repo, encodePath(path.trimStart('/')), branch)
        val encoded = dto.content
        if (encoded.isNullOrBlank()) {
            val url = dto.downloadUrl ?: return ""
            return downloadJson(url).getOrThrow()
        }
        val clean = encoded.replace("\n", "").replace("\r", "")
        return String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
    }

    private fun isProjectFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext !in setOf("json", "cpp", "dex", "txt")) return false
        return !name.equals("README.md", ignoreCase = true)
    }

    /** True only when the file already exists on the selected branch. */
    suspend fun fileExists(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            try {
                api.content(owner, repo, encodePath(path.trimStart('/')), branch)
                true
            } catch (e: HttpException) {
                if (e.code() == 404) false else throw e
            }
        }
    }

    suspend fun publish(
        owner: String,
        repo: String,
        branch: String,
        path: String,
        json: String,
        message: String,
        version: Int
    ): Result<PublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(owner.isNotBlank() && repo.isNotBlank() && path.isNotBlank()) {
                "Owner, repository and file path are required"
            }
            val cleanPath = path.trimStart('/')
            val sha = try {
                api.content(owner, repo, encodePath(cleanPath), branch).sha
            } catch (e: HttpException) {
                if (e.code() == 404) null else throw e
            }
            val encoded = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val body = PutContentRequest(
                message = message,
                content = encoded,
                branch = branch,
                sha = sha
            )
            // GitHub occasionally returns 409/422 while the previous commit is
            // still settling. Re-read the file SHA and retry a few times so a
            // simple JSON update never fails with a raw HTTP 4xx.
            var shaToUse = sha
            var response: PutContentResponse? = null
            var lastError: HttpException? = null
            for (attempt in 0 until 4) {
                try {
                    response = api.putContent(
                        owner,
                        repo,
                        encodePath(cleanPath),
                        body.copy(sha = shaToUse)
                    )
                    break
                } catch (e: HttpException) {
                    lastError = e
                    when (e.code()) {
                        409, 422, 500, 502, 503, 504 -> {
                            shaToUse = try {
                                api.content(owner, repo, encodePath(cleanPath), branch).sha
                            } catch (missing: HttpException) {
                                if (missing.code() == 404) null else throw missing
                            }
                            if (e.code() == 422 && attempt >= 1) shaToUse = null
                            if (attempt < 3) Thread.sleep(700L * (attempt + 1))
                        }
                        404 -> throw IllegalStateException(
                            "Repository '$owner/$repo' or branch '$branch' not found. " +
                                "Open GitHub Manager and pick your repository from the list."
                        )
                        401, 403 -> throw IllegalStateException(
                            "GitHub rejected this token. Use a classic token with the 'repo' scope " +
                                "on '$owner/$repo' (and 'delete_repo' for deleting repositories)."
                        )
                        else -> throw e
                    }
                }
            }
            val finalResponse = response ?: throw (lastError
                ?: IllegalStateException("Publish failed with an unknown GitHub error"))
            val commitSha = finalResponse.commit?.sha ?: error("GitHub returned no commit")
            val fileUrl = rawUrl(owner, repo, branch, cleanPath)
            val cdn = cdnUrl(owner, repo, branch, cleanPath)
            // raw.githubusercontent.com caches files for up to 5 minutes. The
            // release download URL resolves via a no-cache redirect to a fresh
            // signed asset, so config changes show up immediately on the same
            // link. Fall back to the plain raw URL if the release upload fails.
            var live = runCatching {
                publishLiveAsset(owner, repo, cleanPath.substringAfterLast('/'), json)
            }.getOrNull()
            // A freshly created release can take a moment before its download
            // URL serves the uploaded bytes (this caused the first "Generate
            // Raw Link" link to look dead). Verify it and retry once if needed.
            if (live != null && !liveLinkServes(live, json)) {
                live = runCatching {
                    publishLiveAsset(owner, repo, cleanPath.substringAfterLast('/'), json)
                }.getOrNull()
            }
            val sharedUrl = live ?: fileUrl
            settings.update {
                it.copy(
                    owner = owner,
                    repo = repo,
                    branch = branch,
                    jsonPath = cleanPath,
                    lastRawUrl = sharedUrl,
                    configVersion = version
                )
            }
            PublishResult(sharedUrl, commitSha, version, cleanPath, cdn, fileUrl)
        }
    }

    /**
     * Keeps one release (`romio-live`) per repository whose asset is replaced on
     * every publish. The public URL never changes but always serves the newest
     * content because GitHub's release redirect is `no-cache`.
     */
    private suspend fun publishLiveAsset(
        owner: String,
        repo: String,
        assetName: String,
        json: String
    ): String {
        var lastError: Exception? = null
        for (attempt in 0 until 3) {
            try {
                return uploadLiveAssetOnce(owner, repo, assetName, json)
            } catch (t: Exception) {
                lastError = t
                if (attempt < 2) Thread.sleep(1200L * (attempt + 1))
            }
        }
        throw lastError ?: IllegalStateException("Live link upload failed")
    }

    private suspend fun uploadLiveAssetOnce(
        owner: String,
        repo: String,
        assetName: String,
        json: String
    ): String {
        val release = try {
            api.releaseByTag(owner, repo, liveTag)
        } catch (e: HttpException) {
            if (e.code() != 404) throw e
            try {
                api.createRelease(
                    owner,
                    repo,
                    CreateReleaseRequest(
                        tagName = liveTag,
                        name = "ROMIO Live Config",
                        body = "Updated automatically by ROMIO Remote Control. Do not delete this release."
                    )
                )
            } catch (createError: HttpException) {
                // 422 = release/tag already exists (race); read it again.
                if (createError.code() == 422) api.releaseByTag(owner, repo, liveTag)
                else throw createError
            }
        }
        val releaseId = release.id ?: error("GitHub returned no release id")
        val assets = runCatching { api.releaseAssets(owner, repo, releaseId) }
            .getOrElse { release.assets.orEmpty() }
        assets.filter { it.name == assetName }.forEach { asset ->
            asset.id?.let { id -> runCatching { api.deleteReleaseAsset(owner, repo, id) } }
        }

        val uploadBase = (release.uploadUrl ?: error("Release has no upload URL"))
            .substringBefore("{")
        val uploadUrl = uploadBase.toHttpUrl().newBuilder()
            .addQueryParameter("name", assetName)
            .build()
        val body = json.toByteArray(Charsets.UTF_8)
            .toRequestBody("application/octet-stream".toMediaTypeOrNull())
        val request = Request.Builder().url(uploadUrl).post(body).build()
        http.newCall(request).execute().use { res ->
            if (!res.isSuccessful) {
                error("Live link upload failed: HTTP ${res.code} ${res.message}")
            }
            res.body?.string()
        }
        return releaseUrl(owner, repo, assetName)
    }

    /** Confirms a freshly uploaded release URL really serves the new bytes. */
    private fun liveLinkServes(url: String, expected: String): Boolean {
        val wanted = expected.trim()
        repeat(4) { attempt ->
            val ok = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
                    .build()
                http.newCall(req).execute().use { res ->
                    res.isSuccessful && res.body?.string()?.trim() == wanted
                }
            }.getOrDefault(false)
            if (ok) return true
            if (attempt < 3) Thread.sleep(1200)
        }
        return false
    }

    fun releaseUrl(owner: String, repo: String, assetName: String): String =
        "https://github.com/${encodeSegment(owner)}/${encodeSegment(repo)}" +
            "/releases/download/$liveTag/${encodeSegment(assetName)}"

    suspend fun testUrl(url: String): UrlTestResult = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
                .build()
            http.newCall(req).execute().use { res ->
                val body = res.body?.string()
                UrlTestResult(
                    ok = res.isSuccessful,
                    statusCode = res.code,
                    message = if (res.isSuccessful) "Connected" else "HTTP ${res.code} ${res.message}",
                    body = body
                )
            }
        }.getOrElse {
            UrlTestResult(false, null, it.message ?: "Connection failed")
        }
    }

    fun rawUrl(owner: String, repo: String, branch: String, path: String): String {
        val safeBranch = encodeSegment(branch)
        val safePath = path.trimStart('/').split('/').joinToString("/") { encodeSegment(it) }
        return "https://raw.githubusercontent.com/${encodeSegment(owner)}/${encodeSegment(repo)}/$safeBranch/$safePath"
    }

    /**
     * jsDelivr mirrors any public GitHub file and is reachable on networks where
     * raw.githubusercontent.com is blocked (common on Indian mobile ISPs).
     * `@branch` is used so the newest commit is served after a short cache TTL.
     */
    fun cdnUrl(owner: String, repo: String, branch: String, path: String): String {
        val safeBranch = encodeSegment(branch)
        val safePath = path.trimStart('/').split('/').joinToString("/") { encodeSegment(it) }
        return "https://cdn.jsdelivr.net/gh/${encodeSegment(owner)}/${encodeSegment(repo)}@$safeBranch/$safePath"
    }

    fun parseRepoFullName(url: String): Pair<String, String>? {
        val u = runCatching { URI(url) }.getOrNull() ?: return null
        val parts = u.path?.trim('/')?.split('/') ?: return null
        return if (parts.size >= 2) parts[0] to parts[1] else null
    }

    private fun encodePath(path: String): String =
        path.trimStart('/').split('/').joinToString("/") { encodeSegment(it) }

    private fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    companion object {
        fun create(vault: TokenVault): Pair<GithubApi, OkHttpClient> {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                else HttpLoggingInterceptor.Level.NONE
                redactHeader("Authorization")
            }
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val token = vault.load()
                    val host = chain.request().url.host
                    val isGithubApi = host == "api.github.com" || host == "uploads.github.com"
                    val request = if (isGithubApi && !token.isNullOrBlank()) {
                        chain.request().newBuilder()
                            .header("Authorization", "Bearer $token")
                            .header("Accept", "application/vnd.github+json")
                            .header("X-GitHub-Api-Version", "2022-11-28")
                            .build()
                    } else chain.request()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()

            val api = Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GithubApi::class.java)
            return api to client
        }
    }
}
