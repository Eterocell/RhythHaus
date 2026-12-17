# UI 设计系统一致性

## Why

同类菜单、操作图标和文字样式跨页面不一致，Search 歌曲行也缺少 Library 已有的行内信息和操作。

## What Changes

- 将指定菜单、字符图标和相应排版统一到 Haus 语义控件与 token。
- 使 Search 歌曲行提供适用的收藏操作和可用时长。
- 不替换 Material/Miuix 依赖，不做全仓 token 迁移，不改变收藏业务规则。

## Capabilities

### New Capabilities

- `ui-component-consistency`: 关键菜单、行操作与歌曲元数据的一致体验。

## Impact

Core UI、Library、Search、Now Playing、Playlists、Shared。草案待批准；以 [共同设计](../../../docs/superpowers/specs/2026-12-10-ui-audit-remediation-design.md) 为边界，不改变原 Studio 验收状态。
