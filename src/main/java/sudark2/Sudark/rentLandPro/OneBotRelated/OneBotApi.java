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

    private static void send(String scene, String target, String content, QQProtocol.Message message) {
        if (client == null || target == null || target.isBlank()) return;
        int next = sequence.get() == null ? 1 : sequence.get() + 1;
        if (message != null) sequence.set(next);
        client.sendRequest(QQProtocol.send(scene, target, content, message, next));
    }

    public static void sendG(String message) {
        QQProtocol.Message context = reply.get();
        if (context != null) send(context.scene(), context.target(), message, context);
        else send("group", ConfigManager.GroupId, message, null);
    }

    public static void sendP(String identity, String message) {
        QQProtocol.Message context = reply.get();
        if (context != null && context.scene().equals("private")
                && (identity.isBlank() || identity.equals("uid:" + context.userId()))) {
            send("private", context.target(), message, context);
            return;
        }
        if (identity.matches("uid:[1-9][0-9]{0,17}")) send("private", identity, message, null);
    }

    public static void sendGroupAt(String identity) {
        sendG("地主：" + display(identity));
    }

    private static String display(String identity) {
        String name = IdentityUtil.getPlayerName(identity);
        return name == null ? "未绑定玩家" : name;
    }

    public static void sendGroupAtWithMessage(String identity, String message) {
        sendG(display(identity) + " " + message);
    }

    public static void sendLandCreatedNotice(String playerName, String owner, int chunks, int days) {
        sendG("[RENTLAND]\n地主：" + playerName + "\n面积：" + chunks + " 区块\n租期：" + days + " 天");
    }

    public static void sendVisitorAlert(String owner, String visitor, String land) {
        sendP(owner, "[领地提醒] 玩家 " + visitor + " 进入了您的领地 " + land);
    }

    public static void sendLandReturnNotice(String owner, String land) {
        sendGroupAtWithMessage(owner, "您的领地「" + land + "」已被管理员收回，详细缘由请进一步咨询");
    }
}
