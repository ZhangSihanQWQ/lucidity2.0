package ml.mypals.lucidity;

import net.fabricmc.loader.api.FabricLoader;

public class LucidityModInfo {
    public static final String MOD_ID = "lucidity";
    public static final String MOD_NAME = "Lucidity";
    public static final String VERSION = versionOf(MOD_ID);
    public static final String MINECRAFT = versionOf("minecraft");

    private static String versionOf(String id) {
        return FabricLoader.getInstance().getModContainer(id).orElseThrow().getMetadata().getVersion().getFriendlyString();
    }
}
