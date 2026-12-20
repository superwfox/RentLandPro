package sudark2.Sudark.rentLandPro.Util;

import sudark2.Sudark.rentLandPro.File.CourierCSVLoader;

public class IdentityUtil {
    public static String getUserKey(String name) {
        return CourierCSVLoader.refresh().byName().get(name);
    }

    public static String getPlayerName(String key) {
        return CourierCSVLoader.refresh().byUid().get(key);
    }
}
