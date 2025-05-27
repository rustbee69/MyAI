package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 删除账户响应数据类
 */
data class DeleteAccountResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)
