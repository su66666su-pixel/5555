package com.example.data

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SupabaseNode(
    @Json(name = "uuid") val uuid: String,
    @Json(name = "handle") val handle: String,
    @Json(name = "vps_host") val vpsHost: String,
    @Json(name = "absolute_privacy") val absolutePrivacy: Boolean,
    @Json(name = "active_status") val activeStatus: String = "Online"
)

interface SupabaseService {
    @GET("active_nodes")
    suspend fun getActiveNodes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*"
    ): List<SupabaseNode>

    @POST("active_nodes")
    suspend fun upsertActiveNode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body node: SupabaseNode
    ): retrofit2.Response<Unit>
}

object SupabaseClient {
    private const val TAG = "SupabaseClient"
    
    // Configured with the user's provided Supabase URL
    private const val BASE_URL = "https://vrdgmvhcybegfwlwxpmr.supabase.co/rest/v1/"
    private const val API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZyZGdtdmhjeWJlZ2Z3bHd4cG1yIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODE2NjI3NjksImV4cCI6MjA5NzIzODc2OX0.ypyfAJV_wUM3l6I7d2OkFoiNgoVmgLf0tb7lujqCBvU"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: SupabaseService = retrofit.create(SupabaseService::class.java)

    /**
     * Helper to insert or update current node's active status.
     * Fails gracefully if the database schema is not yet fully defined or permission is forbidden.
     */
    suspend fun syncIdentityToSupabase(uuid: String, handle: String, vpsHost: String, absolutePrivacy: Boolean): Boolean {
        return try {
            val node = SupabaseNode(
                uuid = uuid,
                handle = handle,
                vpsHost = vpsHost,
                absolutePrivacy = absolutePrivacy,
                activeStatus = "Online"
            )
            Log.d(TAG, "Syncing node to Supabase: $node")
            val authHeader = "Bearer $API_KEY"
            val response = service.upsertActiveNode(
                apiKey = API_KEY,
                authHeader = authHeader,
                node = node
            )
            val success = response.isSuccessful
            Log.d(TAG, "Sync identity response: isSuccessful=$success code=${response.code()}")
            success
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync identity to Supabase: ${e.message}", e)
            false
        }
    }

    /**
     * Helper to fetch active signaling node channels from Supabase rest endpoint.
     */
    suspend fun getActiveNodesFromSupabase(): List<SupabaseNode> {
        return try {
            val authHeader = "Bearer $API_KEY"
            val list = service.getActiveNodes(
                apiKey = API_KEY,
                authHeader = authHeader
            )
            Log.d(TAG, "Successfully fetched ${list.size} active nodes from Supabase.")
            list
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch active nodes from Supabase: ${e.message}", e)
            emptyList()
        }
    }
}
