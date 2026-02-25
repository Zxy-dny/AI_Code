# AI 编程小助手

一个基于 Vue3 的 AI 编程助手前端应用，帮助用户解答编程学习和求职面试相关的问题。

## 功能特性

- 💬 实时聊天对话（基于 SSE）
- 🎨 现代化的聊天室 UI 设计
- 📱 响应式布局
- 🔄 自动生成会话 ID
- ⚡ 实时流式响应

## 技术栈

- Vue 3
- Vite
- Axios
- Server-Sent Events (SSE)

## 安装依赖

```bash
npm install
```

## 开发运行

```bash
npm run dev
```

应用将在 `http://localhost:3000` 启动。

## 构建生产版本

```bash
npm run build
```

## 后端接口配置

默认后端接口地址：`http://localhost:8081/api`

如需修改，请编辑 `src/api/chat.js` 中的 `API_BASE_URL` 常量。

## 项目结构

```
ai-code-helper-frontend/
├── src/
│   ├── api/
│   │   └── chat.js          # API 服务（SSE 连接）
│   ├── components/
│   │   └── ChatRoom.vue     # 聊天室主组件
│   ├── App.vue              # 根组件
│   ├── main.js              # 入口文件
│   └── style.css            # 全局样式
├── index.html               # HTML 模板
├── vite.config.js           # Vite 配置
└── package.json             # 项目配置
```

## 使用说明

1. 启动后端服务（确保运行在 `http://localhost:8081`）
2. 运行 `npm install` 安装依赖
3. 运行 `npm run dev` 启动开发服务器
4. 在浏览器中打开应用，开始与 AI 助手对话

## 注意事项

- 确保后端服务已启动并运行在正确的端口
- 浏览器需要支持 SSE（Server-Sent Events）
- 会话 ID 会在页面加载时自动生成
