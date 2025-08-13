# 权限请求逻辑修复

## 🚨 问题描述

### 用户反馈
```log
01:09:24.953 VoiceCallPermission D 点击授予权限按钮
01:09:24.954 VoiceCallPermission D 用户已在设置中拒绝权限，显示设置引导对话框
01:09:24.957 VoiceCallPermission D 显示前往设置对话框
```

**问题现象**: 新安装的APK，第一次进入Call页面时弹出权限请求，用户点击"授权"后，系统错误地判断为"用户已在设置中拒绝权限"。

### 问题分析

#### 原始逻辑错误
```kotlin
TextButton(onClick = {
    Log.d(TAG, "点击授予权限按钮")
    showPermissionDialog = false
    coordinator.setAskedForPermission(true)  // ❌ 错误：过早设置标志
    
    // 立即检查权限状态
    if (!ActivityCompat.shouldShowRequestPermissionRationale(...) 
        && coordinator.hasAskedForPermission) {  // ❌ 立即为true
        // 错误判断为用户拒绝权限
        showSettingsDialog = true
    }
    // ...
})
```

#### 时序问题
1. **点击授权按钮** → 立即设置 `hasAskedForPermission = true`
2. **检查权限状态** → 此时权限还未被用户授予/拒绝
3. **错误判断** → 由于 `hasAskedForPermission = true` 且 `shouldShowRequestPermissionRationale = false`，认为用户拒绝了权限

## 🔧 修复方案

### 核心修改

#### 1. 移除过早的标志设置
```kotlin
// 修复前
coordinator.setAskedForPermission(true)  // ❌ 在点击按钮时设置

// 修复后
// coordinator.setAskedForPermission(true) // ✅ 移除这行
```

#### 2. 在权限结果回调中设置标志
```kotlin
val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { isGranted ->
    // 🔧 修复：在权限请求完成后设置hasAskedForPermission标志
    Log.d(TAG, "权限请求结果: $isGranted")
    coordinator.setAskedForPermission(true)  // ✅ 现在才设置标志
    
    coordinator.onPermissionResult(isGranted)
}
```

### 修复后的逻辑流程

#### 正确的权限请求流程
```
用户点击"授权"按钮
    ↓
检查当前权限状态
    ↓
没有权限 → 启动权限请求
    ↓
用户选择授权/拒绝
    ↓
权限结果回调 → 设置 hasAskedForPermission = true
    ↓
处理权限结果
```

#### shouldShowRequestPermissionRationale的正确理解
- **第一次请求**: 返回 `false`（用户从未见过这个权限）
- **用户拒绝但没选"不再询问"**: 返回 `true`
- **用户选择"不再询问"**: 返回 `false`

#### 判断逻辑
```kotlin
if (!shouldShowRequestPermissionRationale && hasAskedForPermission) {
    // 只有当：
    // 1. 不应该显示权限说明（用户选择了"不再询问"）
    // 2. 之前确实请求过权限
    // 才显示设置引导对话框
}
```

## 🎯 预期效果

### 修复前
```
新安装APP → 点击授权 → 立即判断为"拒绝权限" → 显示设置对话框 ❌
```

### 修复后
```
新安装APP → 点击授权 → 启动系统权限请求 → 用户授权 → 正常使用 ✅
```

## 🧪 测试指南

### 测试场景
1. **新安装APK**
   - 进入语音通话页面
   - 点击"Grant Permission"
   - 应该弹出系统权限对话框，而不是设置引导

2. **用户拒绝权限**
   - 拒绝权限但不选"不再询问"
   - 下次应该还能正常请求权限

3. **用户选择"不再询问"**
   - 选择拒绝并勾选"不再询问"
   - 下次应该显示设置引导对话框

### 验证点
- ✅ 新安装不会错误显示设置对话框
- ✅ 权限请求正常工作
- ✅ "不再询问"情况下才显示设置引导

## 📝 总结

这个修复解决了权限请求逻辑中的关键时序问题。通过在正确的时机设置 `hasAskedForPermission` 标志，确保了权限状态判断的准确性，避免了新用户被错误引导到设置页面的问题。
