@file:OptIn(ExperimentalMaterial3Api::class)

package com.myai.ui.knowledge.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 图片选择底部表单
 */
@Composable
fun ImagePickerBottomSheet(
    onDismiss: () -> Unit = {},
    onSelectFromGallery: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 从相册选择
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectFromGallery)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Select from the mobile phone album",
                    fontSize = 14.sp,
                    color = Color(0xFF3D4A8E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Divider(color = Color(0xFFDDDDDD), thickness = 0.5.dp)
            
            // 拍照
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTakePhoto)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Shoot",
                    fontSize = 14.sp,
                    color = Color(0xFF3D4A8E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Divider(color = Color(0xFFF7F7FA), thickness = 4.dp)
            
            // 取消
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Cancel",
                    fontSize = 13.sp,
                    color = Color(0xFF666666),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            // 底部安全区域
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}


@Preview
@Composable
fun ImagePickerBottomSheetPreview() {
    ImagePickerBottomSheet()
}
