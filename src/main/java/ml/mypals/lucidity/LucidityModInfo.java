package ml.mypals.lucidity;

import net.fabricmc.loader.api.FabricLoader;

public class LucidityModInfo {
    public static final String MOD_ID = "lucidity";
    public static final String MOD_NAME = "Lucidity";
    public static final String VERSION = versionOf(MOD_ID);
    public static final String MINECRAFT = versionOf("minecraft");
    public static final boolean IS_26_1_2 = MINECRAFT.equals("26.1.2");

    private static String versionOf(String id) {
        return FabricLoader.getInstance().getModContainer(id).orElseThrow().getMetadata().getVersion().getFriendlyString();
    }
}
