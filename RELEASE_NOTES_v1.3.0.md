# v1.3.0 · 应用内登录取 Cookie + Nightmare 本地 API

## 图片调用软件
- 新增「打开豆包 / 夸克登录页，自动获取」：应用内 WebView 打开官网，登录完一键从 CookieManager 读取整段 Cookie，自动保存并立刻探测额度。不用抓包工具，也不用开发者工具手抄。
- 已有 Cookie 仍可手动粘贴；端点、额外请求头、字段路径都可改，命中后记住。

## Nightmare 连接（适配 AbrahamPaulJ/nightmare-mobile）
- 默认地址 `http://127.0.0.1:8820`，默认包名 `com.abrah.nightmare`（Play 测试版 `com.abrah.nightmare.play` 也自动识别）。
- `GET /info` 免 token 判断是否在线；`GET /sdapi/v1/sd-models` 列出已装模型；`GET /sdapi/v1/progress` 读进度；`POST /run` 出图；`POST /cancel` 停止。
- 在 Nightmare 里打开 Settings → Advanced → API → Listen on the local network，把页面上的 token 填进来即可。

## 修复
- 登录页顶栏被 WebView 顶出屏幕：改为 Box 叠层，顶栏与底部操作条各自带底色。
- Nightmare 页缺 `viewModel` 导入导致编译失败。

## 安装
覆盖安装，签名与 1.0.0 / 1.1.x / 1.2.x 一致。
