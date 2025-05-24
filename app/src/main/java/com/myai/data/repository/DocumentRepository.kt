package com.myai.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.myai.data.api.DocumentApi
import com.myai.data.model.Document
import com.myai.data.model.DocumentDeleteRequest
import com.myai.data.model.GcsUploadRequest
import com.myai.data.model.ImportFromGcsRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import com.myai.data.api.NetworkClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class DocumentRepository(private val documentApi: DocumentApi) {
    
    // 获取文档列表
    suspend fun getDocuments(): Result<List<Document>> = withContext(Dispatchers.IO) {
        try {
            val response = documentApi.getDocuments()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.documents)
            } else {
                Result.failure(HttpException(response))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // 删除多个文档
    suspend fun deleteDocuments(documentIds: List<String>): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val request = DocumentDeleteRequest(documentIds)
                val response = documentApi.deleteDocuments(request)
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(HttpException(response))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    // 删除单个文档
    suspend fun deleteDocument(documentId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = documentApi.deleteDocument(documentId)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(HttpException(response))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // 添加文本类型的文档
    suspend fun addTextDocument(
        title: String,
        content: String,
        description: String? = null
    ): Result<Document> =
        withContext(Dispatchers.IO) {
            try {
                val response = documentApi.addTextDocument(
                    title = title,
                    description = description,
                    content = content
                )
                
                if (response.isSuccessful && response.body()?.success == true) {
                    val document = response.body()?.document
                    if (document != null) {
                        Result.success(document)
                    } else {
                        Result.failure(Exception("Document data is missing in response"))
                    }
                } else {
                    val errorMessage = response.body()?.message ?: "Unknown error occurred"
                    Result.failure(Exception(errorMessage))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    // 添加链接类型的文档
    suspend fun addLinkDocument(
        title: String,
        url: String,
        description: String? = null
    ): Result<Document> =
        withContext(Dispatchers.IO) {
            try {
                val response = documentApi.addLinkDocument(
                    title = title,
                    description = description,
                    url = url
                )
                
                if (response.isSuccessful && response.body()?.success == true) {
                    val document = response.body()?.document
                    if (document != null) {
                        Result.success(document)
                    } else {
                        Result.failure(Exception("Document data is missing in response"))
                    }
                } else {
                    val errorMessage = response.body()?.message ?: "Unknown error occurred"
                    Result.failure(Exception(errorMessage))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    // 从 Uri 上传文件（适合 Android 应用）- 使用GCS上传流程
    suspend fun uploadFileFromUri(
        context: Context,
        uri: Uri,
        title: String,
        fileName: String,
        contentType: String,
        description: String? = null,
    ): Result<Document> = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        try {
            val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
            
            // 1. 获取文件大小
            val fileSize = getFileSize(context, uri)
            if (fileSize <= 0) {
                return@withContext Result.failure(Exception("Could not determine file size"))
            }
            
            // 2. 获取GCS上传URL
            val gcsUploadRequest = GcsUploadRequest(
                filename = fileName,
                contentType = mimeType
            )
            
            val gcsUrlResponse = documentApi.getGcsUploadUrl(gcsUploadRequest)
            if (!gcsUrlResponse.isSuccessful) {
                val errorMessage = gcsUrlResponse.errorBody()?.string() ?: "Failed to get upload URL"
                return@withContext Result.failure(Exception(errorMessage))
            }
            
            val gcsData = gcsUrlResponse.body() ?: run {
                return@withContext Result.failure(Exception("Empty response when getting upload URL"))
            }
            
            // 3. 直接上传文件到GCS
            val uploadSuccess = uploadFileToGcs(context, uri, gcsData.uploadUrl, mimeType)
            if (!uploadSuccess) {
                return@withContext Result.failure(Exception("Failed to upload file to cloud storage"))
            }
            
            // 4. 通知后端处理已上传的文件
            val importRequest = ImportFromGcsRequest(
                filename = fileName,
                mimeType = mimeType,
                size = fileSize,
                blobName = gcsData.blobName,
                bucketName = gcsData.bucketName,
                title = title,
                description = description
            )
            
            val importResponse = documentApi.importFromGcs(importRequest)
            
            // 处理响应
            if (importResponse.isSuccessful) {
                val body = importResponse.body()
                if (body?.success == true && body.document != null) {
                    Result.success(body.document)
                } else {
                    Result.failure(
                        Exception(
                            body?.message
                                ?: "Import successful but document data missing or error reported by server"
                        )
                    )
                }
            } else {
                // 尝试解析 errorBody 获取更详细错误
                val errorMessage = importResponse.errorBody()?.string()?.let {
                    // 尝试解析为你的错误JSON结构，如果不是JSON，则直接使用
                    // e.g., try { JSONObject(it).getString("detail") } catch (e: JSONException) { it }
                    it
                } ?: importResponse.message() ?: "Unknown error occurred (HTTP ${importResponse.code()})"
                Result.failure(Exception("Upload failed: $errorMessage"))
            }
            
        } catch (e: IOException) { // Specific catch for IO issues
            Result.failure(Exception("File operation failed: ${e.message}", e))
        } catch (e: Exception) { // General catch
            Result.failure(e)
        }
    }
    
    /**
     * 获取文件大小
     */
    private fun getFileSize(context: Context, uri: Uri): Long {
        val contentResolver = context.contentResolver
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                        return cursor.getLong(sizeIndex)
                    }
                }
                null
            } ?: contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: -1L
        } catch (e: Exception) {
            Log.e("DocumentRepository", "Error getting file size: ${e.message}")
            -1L
        }
    }
    
    /**
     * 直接上传文件到GCS
     * @return 上传是否成功
     */
    private suspend fun uploadFileToGcs(context: Context, uri: Uri, uploadUrl: String, mimeType: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val mediaType = mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()!!
                val contentResolver = context.contentResolver
                
                // 使用NetworkClient中已配置的OkHttpClient
                val client = NetworkClient.getHttpClient()
                
                // 创建RequestBody
                val requestBody = object : RequestBody() {
                    override fun contentType(): MediaType? = mediaType
                    
                    override fun writeTo(sink: BufferedSink) {
                        contentResolver.openInputStream(uri)?.source()?.use { source ->
                            sink.writeAll(source)
                        } ?: throw IOException("Failed to open input stream for URI $uri")
                    }
                }
                
                // 创建PUT请求
                val request = Request.Builder()
                    .url(uploadUrl)
                    .put(requestBody)
                    .header("Content-Type", mimeType)
                    .build()
                
                // 执行请求
                val response = client.newCall(request).execute()
                val success = response.isSuccessful
                
                if (!success) {
                    Log.e("DocumentRepository", "Failed to upload to GCS: ${response.code} - ${response.message}")
                    try {
                        Log.e("DocumentRepository", "Error body: ${response.body?.string()}")
                    } catch (e: Exception) {
                        Log.e("DocumentRepository", "Could not read error body: ${e.message}")
                    }
                }
                
                success
            } catch (e: Exception) {
                Log.e("DocumentRepository", "Exception uploading to GCS: ${e.message}")
                false
            }
        }
    }
}
