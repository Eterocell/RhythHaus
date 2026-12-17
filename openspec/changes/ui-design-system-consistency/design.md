## Context

`RhythHausTheme` 同时提供两套主题；Library、Search 与 Shared header 的现有 Material 菜单是本次迁移目标。此次只收敛用户可见的指定控件。

## Decisions

- Core UI 封装共用菜单/有语义的图标控件，先复用现有原语与矢量资源；功能项、标题及无障碍文案由调用方提供。比较现有菜单与迁移后键盘、焦点、关闭及危险态行为，不仅比较截图。
- 将列表内 `♥/♡`、`⋮`、`▶`、`↑/↓/×` 的现有用法改为相应图标；保留真实的 enabled/selected 状态，非交互标记不能冒充按钮。用现有 Haus 排版 token 迁移改动区域的硬编码字号，盘点其余调用但不扩大范围。
- Search 通过 `LibraryRoutes` 投影已有状态和回调，不依赖 Library 实现或自行保留一份收藏状态。时长缺失不显示为零；标题、选择和菜单入口继续可用。
