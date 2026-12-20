package sudark2.Sudark.rentLandPro.File;

import org.bukkit.Bukkit;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class CourierCSVLoader {
    public record Bindings(Map<String, String> byName, Map<String, String> byUid) {}

    public static Bindings parse(List<String> lines) {
        var names = new HashMap<String, String>();
        var users = new HashMap<String, String>();
        var conflicts = new HashSet<String>();
        for (String line : lines) {
            String[] row = line.split(",", -1);
            if (row.length < 6 || !row[5].equals("user_id") || !row[2].matches("[1-9][0-9]{0,17}")
                    || !row[1].matches("[A-Za-z0-9_]{1,16}")) continue;
            String key = "uid:" + row[2];
            String previous = names.put(row[1], key);
            if (previous != null && !previous.equals(key)) {
                conflicts.add(previous);
                conflicts.add(key);
            }
            String player = users.put(key, row[1]);
            if (player != null && !player.equals(row[1])) conflicts.add(key);
        }
        names.values().removeAll(conflicts);
        users.keySet().removeAll(conflicts);
        return new Bindings(Map.copyOf(names), Map.copyOf(users));
    }

    public static Bindings refresh() {
        File csvFile = new File(Bukkit.getServer().getPluginsFolder(), "Courier/allowlist.csv");
        try {
            if (csvFile.isFile()) return parse(Files.readAllLines(csvFile.toPath()));
        } catch (java.io.IOException failure) {
            Bukkit.getLogger().warning("无法读取 Courier 白名单，暂停身份识别");
        }
        return new Bindings(Map.of(), Map.of());
    }
}
