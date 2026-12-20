# Sudark 代码风格与设计规则

基于项目开发过程中的交流总结，用于 AI 辅助编程时的规则参考。

---

## 颜色格式化

仅使用以下 Minecraft 颜色代码：

| 代码 | 用途 |
|------|------|
| `§b` | 重要信息、领地名称、成功提示 |
| `§e` | 警告、数值、玩家名 |
| `§f` | 普通文本 |
| `§7` | 次要信息、灰色提示 |
| `§l` | 粗体强调 |

**示例：**
```java
pl.sendMessage("§b领地创建成功！§f再次点击其他区块可扩展领地");
pl.sendMessage("§e该区块已被领地 §b" + landName + " §e占用");
pl.sendMessage("§7当前: §e" + duration + " §7天");
```

---

## 项目结构

```
src/main/java/sudark2/Sudark/rentLandPro/
├── Command/          # 命令执行器
├── File/             # 数据管理（二进制读写、配置、Manager类）
├── InventoryMenu/    # GUI菜单（只负责构建UI）
├── LandLogic/        # 领地业务逻辑（权限判断、定时任务）
├── Listener/         # 事件监听器（只负责事件响应）
├── OneBotRelated/    # QQ机器人相关
└── Util/             # 工具类（无状态、纯函数）
```

---

## 单文件设计原则

### Manager 类（数据层）
- 持有 `ConcurrentHashMap` 存储运行时数据
- 提供 CRUD 方法
- 不包含 Bukkit 事件逻辑
- 文件名以 `Manager` 结尾

```java
public class LandInfoManager {
    public static final ConcurrentHashMap<Long, LandInfo> landInfoMap = new ConcurrentHashMap<>();
    
    public static LandInfo get(Long id) { ... }
    public static void put(Long id, LandInfo info) { ... }
    public static void remove(Long id) { ... }
}
```

### Menu 类（UI层）
- 只负责构建 Inventory UI
- 维护临时状态的 `ConcurrentHashMap`（如 `editingLandId`）
- 静态方法 `openXxxMenu(Player, ...)`
- 不处理点击逻辑

```java
public class LandFunctionsMenu {
    public static final String landFunctionsMenuTitle = "领地功能设置 §7| §lFunctions";
    public static final ConcurrentHashMap<String, Long> editingLandId = new ConcurrentHashMap<>();
    
    public static void openLandFunctionsMenu(Player pl, Long landId) {
        editingLandId.put(pl.getName(), landId);
        Inventory inv = Bukkit.createInventory(null, 27, landFunctionsMenuTitle);
        // 构建UI
        pl.openInventory(inv);
    }
}
```

### Listener 类（事件层）
- 通过菜单标题判断是否处理
- 从 Menu 类的 Map 中获取临时状态
- 事件处理后调用 Manager 或 BinaryEditor 持久化

```java
public class LandFunctionsMenuListener implements Listener {
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(landFunctionsMenuTitle)) return;
        event.setCancelled(true);
        
        Long landId = editingLandId.get(pl.getName());
        // 处理逻辑
    }
}
```

---

## 抽象层级

### 权限判断：预计算 Set

不要在事件触发时遍历所有领地判断权限。使用预计算的拒绝集合：

```java
// 玩家加入时生成
public record DenyChunkSets(
    Set<Long> denyBreak,
    Set<Long> denyPlace,
    Set<Long> denyInteract,
    Set<Long> denyExplode
) {}

// 事件触发时 O(1) 判断
if (sets.denyBreak.contains(chunkKey)) {
    event.setCancelled(true);
}
```

**更新时机：**
- 玩家加入 → `rebuildPlayerDenyChunks(playerName)`
- 领地创建 → `rebuildAllPlayersDenyChunks()`
- 领地扩展/功能修改 → `updateDenyChunksForLand(landId, chunkKeys)`
- 领地删除 → `updateDenyChunksForLand(landId, chunkKeys)`

### 数据存储：二进制文件

使用 `DataOutputStream` / `DataInputStream` 进行紧凑存储：

```java
// 写入
dos.writeInt(recordCount);
dos.writeLong(landId);
dos.writeUTF(landName);

// 读取（顺序必须完全一致）
int recordCount = dis.readInt();
long landId = dis.readLong();
String landName = dis.readUTF();
```

### 功能开关：Bitfield

使用位掩码存储多个布尔值：

```java
public static final int FLAG_BREAK    = 1;
public static final int FLAG_PLACE    = 1 << 1;
public static final int FLAG_INTERACT = 1 << 2;
public static final int FLAG_EXPLODE  = 1 << 3;

// 判断
boolean canBreak = (flags & FLAG_BREAK) != 0;

// 开启
flags |= FLAG_BREAK;

// 关闭
flags &= ~FLAG_BREAK;
```

---

## 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 类名 | PascalCase | `LandHomeMenu`, `BinaryEditor` |
| 方法名 | camelCase | `openLandHomeMenu`, `writeLandInfo` |
| 常量 | UPPER_SNAKE_CASE | `FLAG_BREAK`, `VISITOR_ALERT_COOLDOWN` |
| 变量 | camelCase | `landInfo`, `chunkKey` |
| 静态 Map | camelCase | `landInfoMap`, `editingLandId` |
| 菜单标题 | 中文 + 分隔符 + 英文 | `"领地功能设置 §7| §lFunctions"` |

---

## 静态导入

优先使用静态导入减少冗余：

```java
import static sudark2.Sudark.rentLandPro.File.LandInfoManager.landInfoMap;
import static sudark2.Sudark.rentLandPro.File.LandFunctionsManager.*;
import static sudark2.Sudark.rentLandPro.Util.ItemUtil.createOption;
```

---

## 注释规范

- 关键逻辑添加 **简短中文注释**
- 不使用 Javadoc，除非是公共 API
- 复杂算法添加步骤说明
- 文件头部可添加布局图示（如 BinaryEditor）

```java
// =====================================================================
//  landInfo.dat —— 领地基本信息
// =====================================================================
//  文件布局：
//  ┌────────────────────────────────────────────┐
//  │ [int]  recordCount        领地总数          │
//  │ [long] landId             领地ID            │
//  │ ...                                         │
//  └────────────────────────────────────────────┘
```

---

## Record 优于 Pair

使用 Java Record 替代 `Pair<A, B>`：

```java
// ❌ 不推荐
Pair<List<String>, List<String>> membership;

// ✅ 推荐
public record LandMembership(Set<String> operators, Set<String> members) {}
```

---

## 错误处理

- 使用返回值而非异常传递业务错误
- 返回中文提示字符串

```java
public static String addLandMember(Long landId, String memberQQ, boolean isOperator) {
    if (!landMembers.containsKey(landId)) {
        return "该领地不存在";
    }
    // ...
    return "添加成功";
}
```

---

## 不做的事

- ❌ 不在 Listener 中直接操作数据结构
- ❌ 不在 Menu 中处理事件逻辑
- ❌ 不使用 YAML 存储大量结构化数据
- ❌ 不在事件触发时遍历全量数据
- ❌ 不使用 Unicode 符号作为列表项（用 `-`）
- ❌ 不添加多余的 emoji
