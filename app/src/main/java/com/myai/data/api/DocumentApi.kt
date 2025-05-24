package com.myai.data.api

import com.myai.data.model.Document
import com.myai.data.model.DocumentDeleteRequest
import com.myai.data.model.DocumentDeleteResponse
import com.myai.data.model.DocumentListResponse
import com.myai.data.model.DocumentUploadResponse
import com.myai.data.model.GcsUploadRequest
import com.myai.data.model.GcsUploadResponse
import com.myai.data.model.ImportFromGcsRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface DocumentApi {
    /**
     * 获取文档列表
     */
    @GET("documents")
    suspend fun getDocuments(): Response<DocumentListResponse>

    /**
     * 获取文档详情
     */
    @GET("documents/{id}")
    suspend fun getDocumentById(@Path("id") documentId: String): Response<Document>
    
    /**
     * 新增文本文档
     */
    @FormUrlEncoded
    @POST("documents")
    suspend fun addTextDocument(
        @Field("contentType") contentType: String = "text",
        @Field("title") title: String,
        @Field("description") description: String?,
        @Field("content") content: String
    ): Response<DocumentUploadResponse>
    
    /**
     * 上传文件或图片文档
     */
    @Multipart
    @POST("documents")
    suspend fun uploadFileDocument(
        @Part("contentType") contentType: RequestBody,
        @Part("title") title: RequestBody?,
        @Part("description") description: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<DocumentUploadResponse>
    
    /**
     * 添加链接文档
     */
    @FormUrlEncoded
    @POST("documents")
    suspend fun addLinkDocument(
        @Field("contentType") contentType: String = "link",
        @Field("title") title: String,
        @Field("description") description: String?,
        @Field("url") url: String
    ): Response<DocumentUploadResponse>

    /**
     * 删除多个文档
     * 使用@HTTP而非@DELETE以支持带请求体的DELETE请求
     */
    @HTTP(method = "DELETE", path = "documents", hasBody = true)
    suspend fun deleteDocuments(@Body request: DocumentDeleteRequest): Response<DocumentDeleteResponse>

    /**
     * 删除单个文档
     */
    @DELETE("documents/{id}")
    suspend fun deleteDocument(@Path("id") documentId: String): Response<DocumentDeleteResponse>
    
    /**
     * 获取GCS签名上传URL
     */
    @POST("gcs/get-upload-url")
    suspend fun getGcsUploadUrl(
        @Body request: GcsUploadRequest
    ): Response<GcsUploadResponse>
    
    /**
     * 通知后端处理已上传到GCS的文件
     */
    @POST("documents/import-from-gcs")
    suspend fun importFromGcs(
        @Body request: ImportFromGcsRequest
    ): Response<DocumentUploadResponse>
}
