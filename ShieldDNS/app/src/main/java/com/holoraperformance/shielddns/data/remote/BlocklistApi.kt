package com.holoraperformance.shielddns.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Streaming
import retrofit2.http.Url

/**
 * Retrofit interface used ONLY for blocklist downloads. Streaming so large lists
 * don't all load into memory; the conditional headers let the worker skip a
 * download when the upstream hasn't changed (ETag / Last-Modified).
 */
interface BlocklistApi {
    @Streaming
    @GET
    suspend fun download(
        @Url url: String,
        @Header("If-None-Match") etag: String? = null,
        @Header("If-Modified-Since") lastModified: String? = null,
    ): Response<ResponseBody>
}
