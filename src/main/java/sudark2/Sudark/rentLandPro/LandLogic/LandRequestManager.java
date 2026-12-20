package sudark2.Sudark.rentLandPro.LandLogic;

import org.bukkit.scheduler.BukkitRunnable;
import sudark2.Sudark.rentLandPro.OneBotRelated.OneBotApi;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static sudark2.Sudark.rentLandPro.RentLandPro.get;

public class LandRequestManager {

    public static final long REQUEST_TIMEOUT_TICKS = 2 * 60 * 20L;
    public static final long COOLDOWN_MS = 2 * 60 * 1000L;

    public static final class PendingRequest {
        public final String requesterKey;
        public final String requesterName;
        public final Long landId;
        public final String landName;
        public final String ownerKey;
        public BukkitRunnable timeoutTask;

        public PendingRequest(String requesterKey, String requesterName, Long landId, String landName, String ownerKey) {
            this.requesterKey = requesterKey;
            this.requesterName = requesterName;
            this.landId = landId;
            this.landName = landName;
            this.ownerKey = ownerKey;
        }
    }

    private static final ConcurrentHashMap<String, List<PendingRequest>> requestsByOwner = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Long> requesterCooldown = new ConcurrentHashMap<>();

    public static boolean isOnCooldown(String requesterKey) {
        Long last = requesterCooldown.get(requesterKey);
        if (last == null) return false;
        if (System.currentTimeMillis() - last >= COOLDOWN_MS) {
            requesterCooldown.remove(requesterKey);
            return false;
        }
        return true;
    }

    public static long cooldownRemainingSec(String requesterKey) {
        Long last = requesterCooldown.get(requesterKey);
        if (last == null) return 0;
        long left = COOLDOWN_MS - (System.currentTimeMillis() - last);
        return Math.max(0, left / 1000);
    }

    public static void markUsed(String requesterKey) {
        requesterCooldown.put(requesterKey, System.currentTimeMillis());
    }

    public static synchronized void addRequest(PendingRequest req) {
        List<PendingRequest> list = requestsByOwner.computeIfAbsent(req.ownerKey, k -> new ArrayList<>());
        list.add(req);

        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                PendingRequest removed = removeRequest(req.ownerKey, req);
                if (removed != null) {
                    OneBotApi.sendP(removed.requesterKey, "[领地] 系统已经拒绝你的领地申请");
                }
            }
        };
        task.runTaskLater(get(), REQUEST_TIMEOUT_TICKS);
        req.timeoutTask = task;
    }

    public static synchronized List<PendingRequest> getRequests(String ownerKey) {
        List<PendingRequest> list = requestsByOwner.get(ownerKey);
        if (list == null) return List.of();
        return new ArrayList<>(list);
    }

    public static synchronized PendingRequest takeByIndex(String ownerKey, int index1Based) {
        List<PendingRequest> list = requestsByOwner.get(ownerKey);
        if (list == null || index1Based < 1 || index1Based > list.size()) return null;
        PendingRequest req = list.remove(index1Based - 1);
        if (list.isEmpty()) requestsByOwner.remove(ownerKey);
        if (req.timeoutTask != null) {
            try { req.timeoutTask.cancel(); } catch (Exception ignored) {}
        }
        return req;
    }

    private static synchronized PendingRequest removeRequest(String ownerKey, PendingRequest target) {
        List<PendingRequest> list = requestsByOwner.get(ownerKey);
        if (list == null) return null;
        if (list.remove(target)) {
            if (list.isEmpty()) requestsByOwner.remove(ownerKey);
            return target;
        }
        return null;
    }
}
