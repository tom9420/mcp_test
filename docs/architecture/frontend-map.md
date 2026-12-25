# 前端地图

- 基线：`main` = `b914e80e81f3f5e45fe4d56920a04733b4c8e4f2`，加上本任务两套空脚手架。
- 本仓库前端尚未接入业务接口。`need_api=no`。

## 应用

| 应用 | 路径 | 定位 | UI | 本地存储命名空间 |
|---|---|---|---|---|
| C 端 H5 | `frontend/web-h5` | 移动端空壳 | Vant 4 | `c_app_token` |
| B 端管理台 | `frontend/admin-web` | 桌面管理台空壳 | Element Plus | `admin_app_token` |

两端独立安装、独立构建、独立 CI，不共享 Bundle。

## 技术栈

| 项 | web-h5 | admin-web |
|---|---|---|
| Vue | 3.5.48 | 3.5.48 |
| TypeScript | 5.9.3 `strict` | 5.9.3 `strict` |
| Vite | 7.3.8 | 7.3.8 |
| Vue Router | 5.7.7 | 5.7.7 |
| Pinia | 4.1.1 | 4.1.1 |
| HTTP | Axios 1.23.0 骨架 | Axios 1.23.0 骨架 |
| 测试 | Vitest | Vitest |
| 适配 | viewport + safe-area + pxtorem/rem | 桌面布局 |

## 路由

| 应用 | 路径 | 页面 |
|---|---|---|
| web-h5 | `/` | `HomeView` 空壳 |
| admin-web | `/` | `AdminLayout` + `HomeView` 空壳 |

## 目录约定

两端均使用：

`src/{views,components,composables,api,stores,types,constants,utils,styles,router,assets}`

- `src/api/http.ts`：唯一 Axios 实例。页面不直接请求。
- `src/stores/app.ts`：应用就绪状态。
- `VITE_API_BASE_URL`：公开基址，默认空字符串。禁止写入内部路径或密钥。

## CI

- `.github/workflows/frontend-web-h5-ci.yml`：仅 `frontend/web-h5/**` 或该 workflow 变更触发。
- `.github/workflows/frontend-admin-web-ci.yml`：仅 `frontend/admin-web/**` 或该 workflow 变更触发。
- 步骤：`npm ci`、ESLint、Stylelint、`vue-tsc --noEmit`、Vitest、`vite build`。
