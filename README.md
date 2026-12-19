# 抖音热点榜看板

EEGO P4 Pro 墨水屏专用 Android WebView 应用，黑白高对比，实时显示抖音热点榜。

## 特性

- 黑白高对比 UI，适配 E-ink 墨水屏（无彩色、无渐变、无动画）
- 纯 ES5 JavaScript 兼容 WebView 83（Chromium 83）
- 原生 HTTP 拦截请求：先访问首页播种 cookie，再带完整设备参数请求热榜，无需 PC 代理
- 显示前 30 条热点，前 3 条加粗，带 [热]/[新] 标签
- 置顶条标「置顶」，热度值自动转「万」单位
- 右上角显示更新时间，每 5 分钟自动刷新，底部手动刷新按钮
- 552×768 竖屏布局

## 设备要求

- EEGO P4 Pro（4 英寸 E-ink，552×768，Android 8+）
- WiFi 连接

## 构建

```bash
# 需要 JDK 17 + Android SDK (compileSdk 34)
gradle assembleDebug
# APK 输出在 app/build/outputs/apk/debug/app-debug.apk
```

## 安装

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.eego.douyinhot/.MainActivity
```

## 技术要点

- `WebViewClient.shouldInterceptRequest` 拦截 `http://localhost/hotsearch`
- 第一步 GET `https://www.douyin.com/`，从 `Set-Cookie` 收集 cookie 复用
- 第二步带 cookie + 设备参数请求 `https://www.douyin.com/aweme/v1/web/hot/search/list/`，列表在 `data.word_list[]`
- 响应体先完整读进字节数组再断开连接，避免 WebView 异步读流时 socket 已被关闭
- `setAllowUniversalAccessFromFileURLs(true)` 允许 file:// 跨域
- 所有点击用 `addEventListener` 绑定，只绑 click、不绑 touchstart 避免双触发

## 备注

- 热榜接口的 `version_code`/`version_name` 会随版本轮换，若榜单空白需更新这两个参数
- 接口带风控，部分网络或时段可能拉取失败，页面会提示加载失败，手动刷新即可
