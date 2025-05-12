package com.myai.ui.knowledge.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.myai.R

/**
 * 自定义弹出菜单位置提供者，计算菜单应位于按钮上方的位置
 */
class AboveButtonPositionProvider : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        // 计算弹出菜单的水平位置，使其居中于按钮
        val x = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        
        // 计算弹出菜单的垂直位置，使其直接在按钮上方显示
        // 只保留箭头的高度(8dp)
        val y = anchorBounds.top - popupContentSize.height - 24
        
        // 确保计算的位置不会超出屏幕边界
        val safeX = x.coerceIn(0, windowSize.width - popupContentSize.width)
        val safeY = y.coerceAtLeast(0)  // 确保不会超出屏幕上边界
        
        return IntOffset(safeX, safeY)
    }
    
    // 获取箭头的水平位置，用于在单独绘制箭头时使用
    fun getArrowXPosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        popupContentSize: IntSize
    ): Float {
        val popupX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val safePopupX = popupX.coerceIn(0, windowSize.width - popupContentSize.width)
        
        // 计算箭头相对于弹出菜单的位置
        val arrowX = anchorBounds.left + anchorBounds.width / 2 - safePopupX
        return arrowX.toFloat()
    }
}

/**
 * 添加内容弹出菜单 - 使用自定义PopupPositionProvider实现
 */
@Composable
fun AddMenuPopup(
    onDismiss: () -> Unit,
    onAddText: () -> Unit,
    onAddLink: () -> Unit,
    onAddFile: () -> Unit,
    onAddImage: () -> Unit
) {
    // 使用自定义的位置提供者
    val positionProvider = AboveButtonPositionProvider()
    
    // 获取激活的窗口大小信息
    val window = LocalDensity.current.let { density ->
        IntSize(
            width = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.roundToPx() },
            height = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.roundToPx() }
        )
    }
    
    val popupBackgroundColor = Color(0xFF252C53) // 根据图片取的深蓝色，请替换为您的实际颜色
    val arrowWidth = 8.dp // 箭头的底部宽度
    val arrowHeight = 4.dp // 箭头的高度
    
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box {
            // 弹出菜单主体
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF252C53),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .width(IntrinsicSize.Max) // 根据内容设置宽度
                    .padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // 添加文本
                    MenuItem(
                        icon = R.drawable.ic_add_text,
                        text = "Add text",
                        onClick = {
                            onDismiss()
                            onAddText()
                        }
                    )
                    
                    // 添加链接
                    MenuItem(
                        icon = R.drawable.ic_add_link,
                        text = "Add a link",
                        onClick = {
                            onDismiss()
                            onAddLink()
                        }
                    )
                    
                    // 添加文件
                    MenuItem(
                        icon = R.drawable.ic_add_file,
                        text = "Add a file",
                        onClick = {
                            onDismiss()
                            onAddFile()
                        }
                    )
                    
                    // 添加图片
                    MenuItem(
                        icon = R.drawable.ic_add_image,
                        text = "Add an image",
                        onClick = {
                            onDismiss()
                            onAddImage()
                        }
                    )
                }
            }
            
            
            Canvas(
                modifier = Modifier
                    .size(width = arrowWidth, height = arrowHeight)
                    .align(Alignment.BottomCenter) // 将箭头对齐到 Box 的底部中心
            ) {
                val path = Path().apply {
                    moveTo(0f, 0f) // 箭头的顶部左点
                    lineTo(size.width, 0f) // 箭头的顶部右点
                    lineTo(size.width / 2f, size.height) // 箭头的底部中心点 (尖端)
                    close() // 闭合路径形成三角形
                }
                drawPath(
                    path = path,
                    color = popupBackgroundColor // 箭头颜色与菜单背景一致
                )
            }
        }
    }
}

/**
 * 菜单项组件
 */
@Composable
private fun MenuItem(
    icon: Int,
    text: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = text,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = text,
                fontSize = 14.sp,
                color = Color.White
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddMenuPopupPreview() {
    Box(
        modifier = Modifier
            .background(Color.Gray)
            .size(300.dp)
    ) {
        AddMenuPopup(
            onDismiss = {},
            onAddText = {},
            onAddLink = {},
            onAddFile = {},
            onAddImage = {}
        )
    }
}
