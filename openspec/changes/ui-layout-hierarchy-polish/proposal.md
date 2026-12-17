# 核心页面层级和响应式布局

## Why

部分页面把主内容压在多层控件之后，或在窄屏和大字体下挤压关键操作；Settings/About 和桌面导入也缺少适合场景的层级。

## What Changes

- 重排 Library 和 Now Playing 的内容/操作，令引导导航和主要操作保持可达。
- 为 Settings/About 增加宽窗策略，明确桌面文件导入浮层的提示层级。
- 不改变路由、播放行为和导入协议；应用内音量待独立产品决策。

## Capabilities

### New Capabilities

- `ui-adaptive-content-layout`: 核心页面在窄窗、大字体与宽窗下的内容和操作布局。

## Impact

Library、Now Playing、Onboarding、Settings、Shared。草案待批准；边界见 [共同设计](../../../docs/superpowers/specs/2026-12-10-ui-audit-remediation-design.md)。
