package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 通知后端处理已上传到GCS的文件的请求
 */
data class ImportFromGcsRequest(
    @SerializedName("filename")
    val filename: String,
    
    @SerializedName("contentType")
    val contentType: String,
    
    @SerializedName("mimeType")
    val mimeType: String,
    
    @SerializedName("size")
    val size: Long,
    
    @SerializedName("blobName")
    val blobName: String,
    
    @SerializedName("bucketName")
    val bucketName: String,
    
    @SerializedName("title")
    val title: String,
    
    @SerializedName("description")
    val description: String?
)
