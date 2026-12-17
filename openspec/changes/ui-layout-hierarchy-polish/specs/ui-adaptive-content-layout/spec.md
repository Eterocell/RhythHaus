## ADDED Requirements

### Requirement: 紧凑布局的主要内容和操作

Library、Now Playing 和 Onboarding SHALL 在紧凑窗口或放大文字下保留主要内容与操作的可达性，不依赖水平裁切区或滚动到列表两端才能使用引导导航。

#### Scenario: 放大文字并访问会换行的操作

- **WHEN** 用户以 360dp 和 200% 字体查看 Library、触发 Now Playing 错误或阅读长引导页
- **THEN** Library 可访问排序筛选与歌曲列表，播放器可访问可用恢复操作，引导导航与主要操作在滚动说明时仍可达

### Requirement: 宽窗信息页与桌面投放提示

Settings/About SHALL 在宽窗限制正文宽度，桌面导入 SHALL 提供可辨的投放提示且保持现有投放行为。

#### Scenario: 宽窗查看信息并投放文件

- **WHEN** 用户在 1280×800 窗口浏览 Settings/About，再返回支持投放的页面拖入文件
- **THEN** 正文仍能连续阅读，投放时出现明确提示，取消或释放仍按现有导入流程处理
