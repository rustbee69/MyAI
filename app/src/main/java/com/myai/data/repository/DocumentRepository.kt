package com.myai.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.myai.data.api.DocumentApi
import com.myai.data.model.Document
import com.myai.data.model.DocumentDeleteRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import retrofit2.HttpException
import java.io.File
import java.io.IOException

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
    
    // 从 Uri 上传文件（适合 Android 应用）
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
            val mediaType = mimeType.toMediaTypeOrNull()
            
            // 创建 RequestBody
            val titleBody = title.toRequestBody("text/plain".toMediaTypeOrNull())
            val descriptionBody = description?.toRequestBody("text/plain".toMediaTypeOrNull())
            
            val requestFile = object : RequestBody() {
                override fun contentType(): MediaType? = mediaType
                
                // 尝试获取内容长度
                override fun contentLength(): Long {
                    return try {
                        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                            ?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                                    if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                                        return cursor.getLong(sizeIndex)
                                    }
                                }
                            }
                        contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: -1L
                    } catch (e: Exception) {
                        -1L
                    }
                }
                
                override fun writeTo(sink: BufferedSink) {
                    contentResolver.openInputStream(uri)?.source()?.use { source ->
                        sink.writeAll(source)
                    } ?: throw IOException("Failed to open input stream for URI $uri")
                }
            }
            
            // 创建 MultipartBody.Part
            val filePart =
                MultipartBody.Part.createFormData("file", fileName, requestFile)
            
            // 执行API调用
            val response = documentApi.uploadFileDocument(
                contentType = contentType.toRequestBody("text/plain".toMediaTypeOrNull()),
                title = titleBody,
                description = descriptionBody,
                file = filePart
            )
            
            // 处理响应
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true && body.document != null) {
                    Result.success(body.document)
                } else {
                    Result.failure(
                        Exception(
                            body?.message
                                ?: "Upload successful but document data missing or error reported by server"
                        )
                    )
                }
            } else {
                // 尝试解析 errorBody 获取更详细错误
                val errorMsg = response.errorBody()?.string()?.let {
                    // 尝试解析为你的错误JSON结构，如果不是JSON，则直接使用
                    // e.g., try { JSONObject(it).getString("detail") } catch (e: JSONException) { it }
                    it
                } ?: response.message() ?: "Unknown error occurred (HTTP ${response.code()})"
                Result.failure(Exception("Upload failed: $errorMsg"))
            }
            
        } catch (e: IOException) { // Specific catch for IO issues
            Result.failure(Exception("File operation failed: ${e.message}", e))
        } catch (e: Exception) { // General catch
            Result.failure(e)
        }
    }
}
