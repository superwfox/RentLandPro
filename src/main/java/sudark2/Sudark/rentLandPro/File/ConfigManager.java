package sudark2.Sudark.rentLandPro.File;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.Set;

import static sudark2.Sudark.rentLandPro.RentLandPro.get;

public class ConfigManager {

    public static String GroupId = "101";
    public static int ChunkPricePerDay = 5;
    public static String wsToken = "";
    public static Set<Long> opUserIds = Set.of();

    public static void loadConfig() {
        get().saveDefaultConfig();
        FileConfiguration config = get().getConfig();

        GroupId = config.getString("QQBot.GroupOpenId", "");
        wsToken = config.getString("QQBot.ws_token", "");
        Set<Long> operators = new HashSet<>();
        for (String value : config.getStringList("QQBot.OpUserIds")) {
            if (value.matches("[1-9][0-9]{0,17}")) operators.add(Long.valueOf(value));
            else get().getLogger().warning("QQBot.OpUserIds 中的无效 user_id 已忽略");
        }
        opUserIds = Set.copyOf(operators);
        ChunkPricePerDay = config.getInt("ChunkPricePerDay", 5);
    }

    public static int calculateRentCost(int chunkCount, int days) {
        return chunkCount * ChunkPricePerDay * days;
    }

    public static int calculateLandPrice(int area) {
        return (int) Math.pow(area, 0.8891);
    }
}
