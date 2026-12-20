package sudark2.Sudark.rentLandPro.LandLogic;

import org.bukkit.scheduler.BukkitRunnable;
import sudark2.Sudark.rentLandPro.File.BinaryEditor;
import sudark2.Sudark.rentLandPro.File.LandInfoManager;
import sudark2.Sudark.rentLandPro.File.LandMembersManager;
import sudark2.Sudark.rentLandPro.Listener.GeneralListener;
import sudark2.Sudark.rentLandPro.OneBotRelated.OneBotApi;

import java.util.ArrayList;
import java.util.List;

import static sudark2.Sudark.rentLandPro.File.LandInfoManager.landInfoMap;
import static sudark2.Sudark.rentLandPro.RentLandPro.get;

public class Clock {

    public static void startDailyTask() {
        // 每小时 tick 一次，存储单位为小时
        new BukkitRunnable() {
            @Override
            public void run() {
                updateAllLandDurations();
            }
        }.runTaskTimer(get(), 20L * 60, 20L * 60 * 60);
    }

    public static void updateAllLandDurations() {
        List<Long> expiredLands = new ArrayList<>();

        for (var entry : landInfoMap.entrySet()) {
            Long landId = entry.getKey();
            LandInfoManager.LandInfo info = entry.getValue();
            int currentDuration = info.getlandDuration();

            if (currentDuration <= 0) {
                expiredLands.add(landId);
                continue;
            }

            int newDuration = currentDuration - 1;
            info.setLandDuration(newDuration);

            String ownerKey = info.getLandOwnerKey();
            if (newDuration == 120 || newDuration == 48) {
                OneBotApi.rentNotice(ownerKey, info.getLandName(), info.getLandPile().length, newDuration / 24);
            } else if (newDuration == 0) {
                expiredLands.add(landId);
            }
        }

        for (Long landId : expiredLands) {
            var info = landInfoMap.get(landId);
            removeLand(landId);
            OneBotApi.notifyOwner(info.getLandOwnerKey(), "「" + info.getLandName() + "」已到期，保护已停止，领地已删除。");
        }

        BinaryEditor.writeLandInfo();
    }

    public static void removeLand(Long landId) {
        LandInfoManager.LandInfo info = landInfoMap.get(landId);
        Long[] chunkKeys = null;

        if (info != null) {
            chunkKeys = info.getLandPile();
        }

        landInfoMap.remove(landId);
        LandMembersManager.landMembers.remove(landId);
        sudark2.Sudark.rentLandPro.File.LandFunctionsManager.landFunctionFlags.remove(landId);

        if (chunkKeys != null) {
            GeneralListener.updateDenyChunksForLand(landId, chunkKeys);
        }

        BinaryEditor.saveAll();
        sudark2.Sudark.rentLandPro.File.LandFunctionsManager.rebuildWorldSets();
    }
}
