## Context

`LocalHausDesktopDensity` 已由 Shared 提供给部分页面；Library 详情有 `DrillDownScrollbar`；scrubber 有自己的按键处理。桌面指针能力、密度和当前交互所有权是不同输入。

## Decisions

- 只给可交互的目标提供 hover/指针；以已有主题角色表达 hover，不覆盖焦点、选中与禁用态。紧凑/触屏目标仍保持现有大小要求。
- Shared 让活动窗口经已有导航/播放动作执行快捷键；通过焦点与现有遮挡/选择状态拒绝不适用命令。若 macOS 平台菜单已有相同绑定，使用唯一分派源，不重复触发。
- 将 `DrillDownScrollbar` 移为 `HausVerticalScrollbar`，按各实际滚动容器接状态，保留原详情拖动与挂载行为。拇指主题色、悬停加宽及拖拽仅在可滚动且鼠标可用时启用，不挡内容或覆盖触屏手势。
