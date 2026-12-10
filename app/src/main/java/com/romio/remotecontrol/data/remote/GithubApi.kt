// language: Kotlin, file: data/remote/GithubApi.kt, target: GitHub REST API
package com.romio.remotecontrol.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GithubApi {

    @GET("user")
    suspend fun me(): GithubUserDto

    @GET("user/repos")
    suspend fun repos(
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int = 1,
        @Query("sort") sort: String = "updated"
    ): List<RepoDto>

    @GET("repos/{owner}/{repo}")
    suspend fun repo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): RepoDto

    /** Creates a repository owned by the authenticated account. */
    @POST("user/repos")
    suspend fun createRepo(@Body body: CreateRepoRequest): RepoDto

    @DELETE("repos/{owner}/{repo}")
    suspend fun deleteRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/branches")
    suspend fun branches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): List<BranchDto>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun content(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String?
    ): ContentDto

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun contentList(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String?
    ): List<ContentDto>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body body: PutContentRequest
    ): PutContentResponse

    /** A fixed release/tag that holds the always-fresh downloadable copy. */
    @GET("repos/{owner}/{repo}/releases/tags/{tag}")
    suspend fun releaseByTag(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tag") tag: String
    ): ReleaseDto

    @POST("repos/{owner}/{repo}/releases")
    suspend fun createRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateReleaseRequest
    ): ReleaseDto

    @GET("repos/{owner}/{repo}/releases/{id}/assets")
    suspend fun releaseAssets(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("id") id: Long
    ): List<ReleaseAssetDto>

    @DELETE("repos/{owner}/{repo}/releases/assets/{id}")
    suspend fun deleteReleaseAsset(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("id") id: Long
    ): Response<Unit>
}
