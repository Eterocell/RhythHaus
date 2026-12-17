## ADDED Requirements

### Requirement: 一致的菜单与操作控件

Library 浏览/歌曲、Search 歌曲与应用头部的目标菜单 SHALL 使用一致的语义呈现；迁移范围内的操作 SHALL 使用相应的矢量图标、可访问名称与状态，不以字符外形表达唯一含义。

#### Scenario: 使用键盘浏览并关闭菜单

- **WHEN** 用户从目标菜单触发器打开菜单并使用键盘浏览或关闭
- **THEN** 可用项可发现、可执行，禁用项不可执行，且关闭后焦点回到适当的原控件

### Requirement: Search 歌曲行的收藏和时长

Search 歌曲行 SHALL 展示可用的格式化时长与适用的收藏操作，并与 Library 共享权威收藏状态。

#### Scenario: 收藏后切换到 Library

- **WHEN** 用户从 Search 收藏或取消收藏一首可操作歌曲，然后在 Library 查看同曲
- **THEN** 两处显示相同收藏状态；如果时长不可用，不显示虚构时长，其他行操作仍可用
