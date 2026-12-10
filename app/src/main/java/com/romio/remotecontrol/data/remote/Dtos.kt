// language: Kotlin, file: data/remote/Dtos.kt, target: GitHub REST API
package com.romio.remotecontrol.data.remote

import com.google.gson.annotations.SerializedName

data class GithubUserDto(
    @SerializedName("login") val login: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("avatar_url") val avatarUrl: String?
)

data class OwnerDto(
    @SerializedName("login") val login: String?
)

data class RepoDto(
    @SerializedName("name") val name: String?,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("default_branch") val defaultBranch: String?,
    @SerializedName("private") val private: Boolean?,
    @SerializedName("owner") val owner: OwnerDto?
)

data class CreateRepoRequest(
    @SerializedName("name") val name: String,
    @SerializedName("private") val isPrivate: Boolean = false,
    @SerializedName("auto_init") val autoInit: Boolean = true,
    @SerializedName("description") val description: String? = null
)

data class BranchDto(
    @SerializedName("name") val name: String?
)

data class ContentDto(
    @SerializedName("name") val name: String?,
    @SerializedName("path") val path: String?,
    @SerializedName("sha") val sha: String?,
    @SerializedName("content") val content: String?,
    @SerializedName("encoding") val encoding: String?,
    @SerializedName("download_url") val downloadUrl: String?,
    @SerializedName("type") val type: String?
)

data class PutContentRequest(
    @SerializedName("message") val message: String,
    @SerializedName("content") val content: String,
    @SerializedName("branch") val branch: String,
    @SerializedName("sha") val sha: String?
)

data class CommitDto(
    @SerializedName("sha") val sha: String?
)

data class PutContentResponse(
    @SerializedName("content") val content: ContentDto?,
    @SerializedName("commit") val commit: CommitDto?
)

data class CreateReleaseRequest(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("name") val name: String,
    @SerializedName("body") val body: String = "",
    @SerializedName("draft") val draft: Boolean = false,
    @SerializedName("prerelease") val prerelease: Boolean = false
)

data class ReleaseAssetDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?
)

data class ReleaseDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("tag_name") val tagName: String?,
    @SerializedName("upload_url") val uploadUrl: String?,
    @SerializedName("assets") val assets: List<ReleaseAssetDto>? = null
)
