package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 获取GCS上传URL的请求
 */
data class GcsUploadRequest(
    @SerializedName("filename")
    val filename: String,
    
    @SerializedName("contentType")
    val contentType: String
)
