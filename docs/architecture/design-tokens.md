# Design Tokens

全项目只沉淀一次。业务样式引用 CSS 变量，不在组件内散落硬编码色值。

## C 端 H5（`frontend/web-h5/src/styles/tokens.css`）

| Token | 值 | 用途 |
|---|---|---|
| `--color-primary` | `#1989fa` | 主色，对齐 Vant 默认主色 |
| `--color-bg-page` | `#f7f8fa` | 页面底 |
| `--color-bg-surface` | `#ffffff` | 表面 |
| `--color-text-primary` | `#323233` | 主文字 |
| `--color-text-secondary` | `#969799` | 次文字 |
| `--color-border-subtle` | `#ebedf0` | 分割线 |
| `--color-success` | `#07c160` | 成功 |
| `--color-warning` | `#ff976a` | 警告 |
| `--color-danger` | `#ee0a24` | 危险 |
| `--space-1` … `--space-5` | 4 / 8 / 12 / 16 / 24px | 4px 栅格 |
| `--font-size-sm/md/lg` | 12 / 14 / 16px | 字号层级 |

移动端基线：`viewport-fit=cover`、安全区 padding、`postcss-pxtorem`（`rootValue: 37.5`）与根字体随视口宽度缩放。

## B 端管理台（`frontend/admin-web/src/styles/tokens.css`）

| Token | 值 | 用途 |
|---|---|---|
| `--color-primary` | `#409eff` | 主色，对齐 Element Plus 默认主色 |
| `--color-bg-page` | `#f5f7fa` | 页面底 |
| `--color-bg-surface` | `#ffffff` | 表面 |
| `--color-text-primary` | `#303133` | 主文字 |
| `--color-text-secondary` | `#909399` | 次文字 |
| `--color-border-subtle` | `#e4e7ed` | 分割线 |
| `--color-success` | `#67c23a` | 成功 |
| `--color-warning` | `#e6a23c` | 警告 |
| `--color-danger` | `#f56c6c` | 危险 |
| `--space-1` … `--space-5` | 4 / 8 / 12 / 16 / 24px | 4px 栅格 |
| `--font-size-sm/md/lg` | 12 / 14 / 18px | 字号层级 |

布局骨架：左侧品牌栏 + 顶栏 + 主内容区。
