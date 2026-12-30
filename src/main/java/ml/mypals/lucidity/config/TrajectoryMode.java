package ml.mypals.lucidity.config;

import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.util.StringUtils;
import ml.mypals.lucidity.LucidityModInfo;

public enum TrajectoryMode {
    DISABLED("disabled"),
    ALL("all"),
    SELF("self");

    // Keep the original toggle and keybind. The scope survives a hotkey off/on cycle.
    static final ConfigBoolean SELF_ONLY = new ConfigBoolean("trajectory_self_only", false);
    private final String key;

    TrajectoryMode(String key) {
        this.key = key;
    }

    public static TrajectoryMode enabledScope() {
        return LucidityModInfo.IS_26_1_2 && SELF_ONLY.getBooleanValue() ? SELF : ALL;
    }

    public static TrajectoryMode get() {
        return FeatureToggle.TRAJECTORY.getBooleanValue() ? enabledScope() : DISABLED;
    }

    public static void set(TrajectoryMode mode) {
        if (LucidityModInfo.IS_26_1_2 && mode != DISABLED) {
            SELF_ONLY.setBooleanValue(mode == SELF);
        }
        if (FeatureToggle.TRAJECTORY.getBooleanValue() != (mode != DISABLED)) {
            FeatureToggle.TRAJECTORY.toggleBooleanValue();
        }
    }

    public TrajectoryMode cycle(boolean forward) {
        TrajectoryMode[] modes = values();
        return modes[Math.floorMod(ordinal() + (forward ? 1 : -1), modes.length)];
    }

    public String displayName() {
        return StringUtils.translate("lucidity.trajectory.mode." + key);
    }
}
