# QQBotUtil 迁移

本项目使用 QQBotUtil 的 JSON 文本帧协议，连接 ws://127.0.0.1:3001/。OneBotRelated 类名仅为兼容现有业务引用。

## 配置与身份

在 plugins/RentLandPro/config.yml 的 QQBot 下设置 GroupOpenId 和 OpUserIds。前者是目标群的 group_openid，后者是允许群内管理的数字 user_id 列表。旧版连接密钥配置已忽略，可删除。

业务身份使用 QQBotUtil 的数字 user_id，不是 QQ 号或 OpenID。RentLandPro 从 Courier 的 allowlist.csv 读取第 2 列玩家名、第 3 列数字 user_id 和第 6 列 user_id 标记，使用 uid:<user_id> 作为领主、成员和申请身份；冲突或无效绑定不会用于权限判断。

旧 QQGroupId 和 OpQQ 仅保留兼容，不用于开放平台身份或路由。QQBotUtil 的身份合并或解绑可能改变关联；已有 uid 记录不会自动同步，需核对 Courier 和 QQBotUtil 的绑定并人工处理。此次按无历史数据处理，不自动转换旧 QQ 号。

## 行为与限制

使用本机免鉴权模式。握手成功后记录连接成功日志并立即收发业务消息。断线后等待 5 秒重连，插件停用时停止重连。请将 QQBotUtil 监听地址限制在本机回环接口。
命令在 Bukkit 主线程处理，回复带原 data.id 和递增 msg_seq，
引用框仅使用 msg_idx。只处理配置群的消息。地主可在群内发送「同意 编号」，领地总览仅允许已绑定的管理员发起，回复只含汇总数量。
创建、收回、租期和申请通知发到指定群，以游戏名标识玩家。游客提醒仅在游戏内发送给在线地主。
主动通知受 QQ 权限、额度约束，
失败或超时不重发。没有历史回放或离线消息队列。
本插件不处理 cf/查服；该协议的三秒超时逻辑继续由 QQBotUtil 管理。
创建书、租期提醒、加入申请和领地查询使用原生 Markdown，需平台授权。简短结果使用纯文本。

## 验证与后续项目

本次免鉴权改动仅做静态检查。
ProtocolChecks 为无新增测试依赖的 main 断言测试，须显式运行；
Maven Surefire 不会自动执行它。尚未验证真实服务器生命周期、重连握手、
QQ 平台权限、真实身份绑定、实际投递与引用框显示；没有连接真实 QQ 或部署。

同级 Java 源码检索发现后续项目：Courier（直接绑定依赖，优先）、MornsixQQBot、
EightBot、Dekurs、PoisonTone、QQBot、RentLand、DailyNews。
此列表是源码命中结果，不代表服务器实际安装清单；其他项目的状态需各自核实。
