package com.myai.ui.knowledge.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.ui.knowledge.model.KnowledgeItem
import com.myai.ui.knowledge.model.KnowledgeType

/**
 * 知识项目卡片
 */
@Composable
fun KnowledgeItemCard(
    item: KnowledgeItem,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFEEF0FD) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            
            // 类型图标 - 使用渐变背景
            val iconRes = when (item.type) {
                KnowledgeType.TEXT -> R.drawable.ic_document_text
                KnowledgeType.LINK -> R.drawable.ic_document_link
                KnowledgeType.FILE -> R.drawable.ic_document_file
                KnowledgeType.IMAGE -> R.drawable.ic_document_image
            }
            
            // 为不同类型定义不同的渐变色
            val gradientColors = when (item.type) {
                KnowledgeType.TEXT -> listOf(Color(0xFFFEC644), Color(0xFFFDBB3D))
                KnowledgeType.LINK -> listOf(Color(0xFF60B7D9), Color(0xFF63C6C5))
                KnowledgeType.FILE -> listOf(Color(0xFFEF648D), Color(0xFFF79F6F))
                KnowledgeType.IMAGE -> listOf(Color(0xFF8AFFB5), Color(0xFF8AFFEA))
            }
            
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        brush = Brush.linearGradient(colors = gradientColors)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = "Type Icon",
                    tint = Color.White, // 使用白色图标
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // 内容
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = item.formatTime.toString(),
                    fontSize = 11.sp,
                    color = Color(0xFF666666),
                    maxLines = 1
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun KnowledgeItemCardPreview() {
    Column {
        // Preview with multi-select mode and selected
        KnowledgeItemCard(
            item = KnowledgeItem(
                id = "1",
                title = "Text20250202121",
                content = "10m ago",
                type = KnowledgeType.TEXT,
                formatTime = "2025/5/17 1:18 PM"
            ),
            isSelected = true
        )
        
        // Preview with multi-select mode but not selected
        KnowledgeItemCard(
            item = KnowledgeItem(
                id = "2",
                title = "Image20250202121",
                content = "10m ago",
                type = KnowledgeType.IMAGE,
                formatTime = "2025/5/17 1:18 PM"
            ),
            isSelected = false
        )
        
        // Preview without multi-select mode
        KnowledgeItemCard(
            item = KnowledgeItem(
                id = "3",
                title = "Link20250202121",
                content = "10m ago",
                type = KnowledgeType.LINK,
                formatTime = "2025/5/17 1:18 PM"
            ),
        )
        
        // Preview file type
        KnowledgeItemCard(
            item = KnowledgeItem(
                id = "4",
                title = "File20250202121",
                content = "2025/4/8 7:32 PM",
                type = KnowledgeType.FILE,
                formatTime = "2025/5/17 1:18 PM"
            ),
        )
    }
}
