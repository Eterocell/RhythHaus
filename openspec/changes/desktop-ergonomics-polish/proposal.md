# macOS 桌面输入与密度

## Why

部分桌面列表没有滚动条，常见操作缺少鼠标和键盘反馈，密度政策也未覆盖关键控件。

## What Changes

- 为可用的桌面交互目标提供 hover/指针反馈，引入限定上下文的窗口快捷键。
- 共享现有详情滚动条并覆盖主要列表，统一指定区域桌面密度。
- 不改变触屏目标或键盘可达性，不新增 Windows/Linux 支持。

## Capabilities

### New Capabilities

- `macos-desktop-ui-input`: macOS 指针、键盘、滚动条和密度交互。

## Impact

Core UI、Shared、Desktop、Library、Search、Playlists、Settings。草案待批准；边界见 [共同设计](../../../docs/superpowers/specs/2026-12-10-ui-audit-remediation-design.md)。
