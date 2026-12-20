package sudark2.Sudark.rentLandPro.OneBotRelated;

import sudark2.Sudark.rentLandPro.File.LandInfoManager;
import sudark2.Sudark.rentLandPro.File.LandMembersManager;
import sudark2.Sudark.rentLandPro.Util.IdentityUtil;

import static sudark2.Sudark.rentLandPro.OneBotRelated.OneBotApi.bold;
import static sudark2.Sudark.rentLandPro.File.LandInfoManager.landInfoMap;
import static sudark2.Sudark.rentLandPro.File.LandMembersManager.landMembers;

public class GroupCommandHandler {

    public static void handle(String userKey, String msg) {
        msg = msg.trim();

        if (msg.equals("我的领地")) {
            handleMyLands(userKey);
        } else if (msg.equals("领地列表")) {
            handleLandList();
        } else if (msg.startsWith("查询领地 ")) {
            handleQueryLand(msg.substring(5));
        } else if (msg.startsWith("同意 ") || msg.equals("领地总览")) {
            GroupManagement.handle(userKey, msg);
        }
    }

    private static void handleMyLands(String userKey) {
        String playerName = userKey.isBlank() ? null : IdentityUtil.getPlayerName(userKey);
        if (playerName == null) {
            OneBotApi.sendG("未找到绑定的游戏账号");
            return;
        }

        StringBuilder sb = new StringBuilder();

        int count = 0;

        for (var entry : landMembers.entrySet()) {
            Long landId = entry.getKey();
            LandMembersManager.LandMembership m = entry.getValue();

            if (!m.operators().contains(userKey) && !m.members().contains(userKey)) continue;

            LandInfoManager.LandInfo info = landInfoMap.get(landId);
            if (info == null) continue;

            String role = m.operators().contains(userKey) ? "地主" : "成员";
            sb.append("\n\n").append(bold(info.getLandName())).append("　").append(role)
                    .append("  \n").append(info.getLandPile().length).append(" 区块 · 剩余 ")
                    .append(info.getDurationDaysDisplay()).append(" 天");
            count++;
        }

        if (count == 0) sb.append("暂无领地");
        OneBotApi.markdown("## 我的领地\n\n" + bold(playerName) + " · 共 " + bold(count + " 个领地")
                + (count == 0 ? "\n\n" : "") + sb);
    }

    private static void handleLandList() {
        if (landInfoMap.isEmpty()) {
            OneBotApi.sendG("[领地列表]\n暂无领地");
            return;
        }

        StringBuilder sb = new StringBuilder("## 领地列表\n\n共 " + bold(landInfoMap.size() + " 个领地"));
        int i = 0;
        for (var info : landInfoMap.values()) {
            if (i >= 20) {
                sb.append("\n\n仅展示前 20 个领地");
                break;
            }
            String ownerName = IdentityUtil.getPlayerName(info.getLandOwnerKey());
            sb.append("\n\n").append(bold(String.format("%02d　%s", i + 1, info.getLandName())))
                    .append("  \n").append(ownerName == null ? "未知地主" : bold(ownerName))
                    .append(" · ").append(info.getLandPile().length).append(" 区块 · 剩余 ")
                    .append(info.getDurationDaysDisplay()).append(" 天");
            i++;
        }
        OneBotApi.markdown(sb.toString());
    }

    private static void handleQueryLand(String landName) {
        landName = landName.trim();
        for (var info : landInfoMap.values()) {
            if (info.getLandName().equals(landName)) {
                String ownerName = IdentityUtil.getPlayerName(info.getLandOwnerKey());
                OneBotApi.markdown("## 领地信息\n\n" + bold(info.getLandName())
                        + "\n\n地主　" + bold(ownerName == null ? "未知地主" : ownerName)
                        + "\n\n面积　" + bold(info.getLandPile().length + " 区块")
                        + "\n\n租期　剩余 " + bold(info.getDurationDaysDisplay() + " 天"));
                return;
            }
        }
        OneBotApi.sendG("未找到名为 " + landName + " 的领地");
    }
}
