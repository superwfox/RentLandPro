package sudark2.Sudark.rentLandPro.OneBotRelated;

import sudark2.Sudark.rentLandPro.Command.CommandExecutor;
import sudark2.Sudark.rentLandPro.File.LandMembersManager;
import sudark2.Sudark.rentLandPro.LandLogic.LandRequestManager;
import sudark2.Sudark.rentLandPro.Util.IdentityUtil;

import java.util.Set;

import static sudark2.Sudark.rentLandPro.File.LandInfoManager.landInfoMap;
import static sudark2.Sudark.rentLandPro.File.LandMembersManager.landMembers;

final class GroupManagement {

    public static void handle(String userKey, String msg) {
        msg = msg.trim();

        if (msg.startsWith("同意 ")) {
            handleApproval(userKey, msg.substring(3).trim());
            return;
        }

        if (!OneBotApi.isOperator() || IdentityUtil.getPlayerName(userKey) == null) return;

        if (msg.equals("领地总览")) {
            handleOverview();
        }
    }

    private static void handleApproval(String ownerKey, String indexStr) {
        if (ownerKey.isBlank() || IdentityUtil.getPlayerName(ownerKey) == null) {
            OneBotApi.sendG("[领地] 尚未配置已核验的游戏身份关联");
            return;
        }
        int index;
        try {
            index = Integer.parseInt(indexStr);
        } catch (NumberFormatException e) {
            OneBotApi.sendG("[领地] 格式错误，请发送 \"同意 <index>\"");
            return;
        }

        LandRequestManager.PendingRequest req = LandRequestManager.takeByIndex(ownerKey, index);
        if (req == null) {
            OneBotApi.sendG("[领地] 该申请不存在或已过期");
            return;
        }

        if (!CommandExecutor.approveRequest(req)) {
            OneBotApi.sendG("[领地] 领地或地主已变更，申请失效。");
        }
    }

    private static void handleOverview() {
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

        OneBotApi.markdown("## 领地总览\n\n" + OneBotApi.bold(totalLands + " 个领地")
                + " · " + OneBotApi.bold(totalChunks + " 个区块")
                + "\n\n领地管理员　" + OneBotApi.bold(opSet.size() + " 人")
                + "\n\n普通成员　" + OneBotApi.bold(memberSet.size() + " 人"));
    }
}
