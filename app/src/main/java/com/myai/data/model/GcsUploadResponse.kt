package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 获取GCS上传URL的响应
 */
data class GcsUploadResponse(
    @SerializedName("uploadUrl")
    val uploadUrl: String,
    
    @SerializedName("blobName")
    val blobName: String,
    
    @SerializedName("bucketName")
    val bucketName: String,
    
    @SerializedName("contentType")
    val contentType: String,
    
    @SerializedName("expiresAt")
    val expiresAt: Long
)
