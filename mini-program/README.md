# 微信小程序本地配置

小程序使用 uni-app + Vue 3，开发工具导入目录为 `dist/build/mp-weixin`。先运行：

```powershell
npm install
npm run build:mp-weixin
```

开发者工具中 AppID 可填写测试号。需要真机联调时，在运行或构建前设置手机能访问的 API 地址，例如 `VITE_API_BASE_URL=https://<你的局域网域名或测试 HTTPS 域名>`。微信开发者工具与小程序后台需将该 HTTPS 域名加入 request 合法域名；`127.0.0.1` 仅适用于同机 H5/开发测试，手机不能用它访问电脑。

首次启动脚本会为 DCloud uni-app runtime 中未从 Vue 公共入口导出的两个内部符号作兼容处理；此模块是普通客户端构建，没有 SSR。升级 `@dcloudio/uni-app` 后，若内部代码变化，postinstall 会明确失败，要求重新核对兼容方式。
