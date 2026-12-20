# QQBotUtil 迁移

本项目使用 QQBotUtil 的 JSON 文本帧协议，连接 ws://127.0.0.1:3001/。OneBotRelated 类名仅为兼容现有业务引用。

## 配置与身份

在 plugins/RentLandPro/config.yml 的 QQBot 下设置 ws_token、GroupOpenId 和 OpUserIds：token 与 QQBotUtil 配置一致，GroupOpenId 是目标群的 group_openid，OpUserIds 是允许私聊管理的数字 user_id 列表。不要公开 token。

业务身份使用 QQBotUtil 的数字 user_id，不是 QQ 号或 OpenID。RentLandPro 从 Courier 的 allowlist.csv 读取第 1 列玩家名、第 2 列数字 user_id 和第 6 列 user_id 标记，使用 uid:<user_id> 作为领主、成员和申请身份；冲突或无效绑定不会用于权限判断。

旧 QQGroupId 和 OpQQ 仅保留兼容，不用于开放平台身份或路由。QQBotUtil 的身份合并或解绑可能改变关联；已有 uid 记录不会自动同步，需核对 Courier 和 QQBotUtil 的绑定并人工处理。此次按无历史数据处理，不自动转换旧 QQ 号。

## 行为与限制

连接后先 auth，成功才发送业务消息；断线重连重新认证，认证失败停止重连。
命令在 Bukkit 主线程处理，回复带原 data.id 和递增 msg_seq，
引用框仅使用 msg_idx；私聊「我的领地」回复私聊。跨会话通知不复用 msg_id。
创建、收回、游客、租期和申请通知沿用原业务入口。
文档无成员 @ 接口，原 @ 通知改为玩家名文本，不发送 CQ 码。
无有效 uid 的主动私聊通知会跳过并记录警告。主动通知受 QQ 权限、额度约束，
失败或超时不重发。没有历史回放或离线消息队列。
本插件不处理 cf/查服；该协议的三秒超时逻辑继续由 QQBotUtil 管理。
未实现图片和 Markdown，因为本项目原业务仅发送文本。

## 验证与后续项目

离线 Maven package 已成功，使用本机 IDEA Maven 和已有 Maven 缓存，未下载软件。
ProtocolChecks 为无新增测试依赖的 main 断言测试，须显式运行；
Maven Surefire 不会自动执行它。尚未验证真实服务器生命周期、重连握手、
QQ 平台权限、真实身份绑定、实际投递与引用框显示；没有连接真实 QQ 或部署。

同级 Java 源码检索发现后续项目：Courier（直接绑定依赖，优先）、MornsixQQBot、
EightBot、Dekurs、PoisonTone、QQBot、RentLand、DailyNews。
此列表是源码命中结果，不代表服务器实际安装清单；其他项目的状态需各自核实。
