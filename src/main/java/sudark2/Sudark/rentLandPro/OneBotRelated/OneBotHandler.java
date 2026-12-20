package sudark2.Sudark.rentLandPro.OneBotRelated;

import org.bukkit.Bukkit;
import sudark2.Sudark.rentLandPro.File.ConfigManager;
import sudark2.Sudark.rentLandPro.RentLandPro;

public class OneBotHandler {
    public static void handle(QQProtocol.Message message) {
        if (message.scene().equals("group") && !message.target().equals(ConfigManager.GroupId)) return;
        Bukkit.getScheduler().runTask(RentLandPro.get(), () -> {
            if (!RentLandPro.get().isEnabled()) return;
            var prompt = QQProtocol.identityPrompt(message);
            if (prompt != null) {
                var client = RentLandPro.client;
                if (client != null) client.sendRequest(prompt);
                return;
            }
            OneBotApi.withReply(message, () -> {
                String identity = message.userId() == null ? "" : "uid:" + message.userId();
                if (message.scene().equals("private")) {
                    PrivateCommandHandler.handle(identity, message.content());
                } else {
                    GroupCommandHandler.handle(identity, message.content());
                }
            });
        });
    }
}
