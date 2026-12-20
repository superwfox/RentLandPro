package sudark2.Sudark.rentLandPro.OneBotRelated;

import sudark2.Sudark.rentLandPro.File.ConfigManager;
import sudark2.Sudark.rentLandPro.Util.IdentityUtil;
import static sudark2.Sudark.rentLandPro.RentLandPro.client;

public class OneBotApi {
    private static final ThreadLocal<QQProtocol.Message> reply = new ThreadLocal<>();
    private static final ThreadLocal<Integer> sequence = new ThreadLocal<>();

    public static void withReply(QQProtocol.Message message, Runnable action) {
        reply.set(message);
        sequence.set(0);
        try {
            action.run();
        } finally {
            reply.remove();
            sequence.remove();
        }
    }

    public static boolean isOperator() {
        QQProtocol.Message message = reply.get();
        return message != null && message.isOperator(ConfigManager.opUserIds);
    }

    private static void send(String content, boolean markdown) {
        if (client == null || ConfigManager.GroupId.isBlank()) return;
        QQProtocol.Message context = reply.get();
        int next = context == null ? 1 : sequence.get() + 1;
        if (context != null) sequence.set(next);
        var request = QQProtocol.send("group", ConfigManager.GroupId, content, context, next);
        if (markdown) request.addProperty("type", "markdown");
        client.sendRequest(request);
    }

    public static void sendG(String text) {
        send(text, false);
    }

    static void markdown(String text) {
        send(text, true);
    }

    static String bold(String value) {
        String clean = value.replaceAll("(?i)§[0-9a-fk-or]", "").replaceAll("[\\p{Cc}\\p{Zl}\\p{Zp}]", " ")
                .replace("<", "＜").replace(">", "＞").strip();
        return "**" + clean.replaceAll("([\\\\*_~`\\[\\]|])", "\\\\$1") + "**";
    }

    static String display(String identity) {
        String name = IdentityUtil.getPlayerName(identity);
        return name == null ? "未绑定玩家" : name;
    }

    public static void sendLandCreatedNotice(String player, String land, int chunks, int days) {
        String time = java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        int width = land.codePoints().map(c -> c < 128 ? 1 : 2).sum();
        String line = "─".repeat(Math.max(0, Math.min(6, (26 - width) / 4)));
        String banner = line.isEmpty() ? bold(land) : line + " " + bold(land) + " " + line;
        markdown("# ⚑ 领地创建书\n\n---\n\n"
                + "♙ 地主：" + bold(player) + "\n\n"
                + "领地面积：" + bold(chunks + " 区块") + "\n\n"
                + "占地大小：" + bold(String.format(java.util.Locale.ROOT, "%,d 平方格", chunks * 256L)) + "\n\n"
                + "初始租期：" + bold(days + " 天") + "\n\n---\n\n"
                + "> ✦ " + banner + " ✦\n>\n"
                + "> 恭喜 " + bold(player) + " 成功建立了属于自己的领地！  \n"
                + "> 从今天起，这片土地有了自己的名字。  \n"
                + "> 领地保护已生效。\n\n"
                + "◷ 创建时间：**`" + time + "`**");
    }

    public static void requestNotice(String owner, String applicant, String land, int index) {
        markdown("## 领地加入申请\n\n" + bold(display(owner)) + "，你收到了一条新的加入申请。\n\n"
                + "申请玩家　" + bold(applicant) + "\n\n目标领地　" + bold(land)
                + "\n\n发送 " + bold("同意 " + index) + " 批准申请，**2 分钟**后自动失效。");
    }

    public static void rentNotice(String owner, String land, int chunks, int days) {
        String title = days == 2 ? "⚠ 领地即将到期" : "领地续租提醒";
        markdown("## " + title + "\n\n" + bold(display(owner)) + "，你的领地「" + bold(land)
                + "」还剩 " + bold(days + " 天") + " 租期。\n\n领地面积　" + bold(chunks + " 区块")
                + "\n\n请及时在游戏内续租，到期后领地将被删除。");
    }

    public static void notifyOwner(String owner, String text) {
        sendG("[领地] " + display(owner) + "，" + text);
    }

    public static void sendLandReturnNotice(String owner, String land) {
        notifyOwner(owner, "「" + land + "」已被管理员收回，请联系管理员了解详情。");
    }
}
