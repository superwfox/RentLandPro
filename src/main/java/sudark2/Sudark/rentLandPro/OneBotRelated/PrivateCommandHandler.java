package sudark2.Sudark.rentLandPro.OneBotRelated;

import sudark2.Sudark.rentLandPro.Command.CommandExecutor;
import sudark2.Sudark.rentLandPro.File.LandMembersManager;
import sudark2.Sudark.rentLandPro.LandLogic.LandRequestManager;
import sudark2.Sudark.rentLandPro.Util.IdentityUtil;

import java.util.Set;

import static sudark2.Sudark.rentLandPro.File.LandInfoManager.landInfoMap;
import static sudark2.Sudark.rentLandPro.File.LandMembersManager.landMembers;

public class PrivateCommandHandler {

    public static void handle(String userKey, String msg) {
        msg = msg.trim();

        if (msg.equals("我的领地")) {
            GroupCommandHandler.handle(userKey, msg);
            return;
        }

        if (msg.startsWith("同意 ")) {
            handleApproval(userKey, msg.substring(3).trim());
            return;
        }

        if (!OneBotApi.isOperator()) return;

        if (msg.equals("领地总览")) {
            handleOverview(userKey);
        }
    }

    private static void handleApproval(String ownerKey, String indexStr) {
        if (ownerKey.isBlank()) {
            OneBotApi.sendP(ownerKey, "[领地] 尚未配置已核验的游戏身份关联");
            return;
        }
        int index;
        try {
            index = Integer.parseInt(indexStr);
        } catch (NumberFormatException e) {
            OneBotApi.sendP(ownerKey, "[领地] 格式错误，请发送 \"同意 <index>\"");
            return;
        }

        LandRequestManager.PendingRequest req = LandRequestManager.takeByIndex(ownerKey, index);
        if (req == null) {
            OneBotApi.sendP(ownerKey, "[领地] 该申请不存在或已过期");
            return;
        }

            CommandExecutor.approveRequest(req);
            OneBotApi.sendP(ownerKey, "[领地] 已同意 " + req.requesterName + " 加入领地 " + req.landName);
    }

    private static void handleOverview(String operatorKey) {
        int totalLands = landInfoMap.size();
        int totalChunks = 0;
        Set<String> opSet = new java.util.LinkedHashSet<>();
        Set<String> memberSet = new java.util.LinkedHashSet<>();

        for (var info : landInfoMap.values()) {
            totalChunks += info.getLandPile().length;
        }
        for (LandMembersManager.LandMembership m : landMembers.values()) {
            opSet.addAll(m.operators());
            memberSet.addAll(m.members());
        }

        StringBuilder sb = new StringBuilder("[领地总览]\n");
        sb.append("领地数: ").append(totalLands).append("\n");
        sb.append("总区块: ").append(totalChunks).append("\n");
        sb.append("管理员(").append(opSet.size()).append("):\n");
        for (String userKey : opSet) {
            String name = IdentityUtil.getPlayerName(userKey);
            sb.append(name != null ? name : "?").append("(").append(userKey).append(")\n");
        }
        sb.append("普通成员(").append(memberSet.size()).append("):\n");
        for (String userKey : memberSet) {
            String name = IdentityUtil.getPlayerName(userKey);
            sb.append(name != null ? name : "?").append("(").append(userKey).append(")\n");
        }

        OneBotApi.sendP(operatorKey, sb.toString());
    }
}
