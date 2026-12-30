package ml.mypals.lucidity.gui.v2;

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.ConfigButtonBoolean;
import fi.dy.masa.malilib.gui.button.ConfigButtonKeybind;
import fi.dy.masa.malilib.gui.interfaces.IKeybindConfigGui;
import fi.dy.masa.malilib.gui.widgets.WidgetConfigOption;
import fi.dy.masa.malilib.gui.widgets.WidgetHoverInfo;
import fi.dy.masa.malilib.gui.widgets.WidgetKeybindSettings;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.StringUtils;
import ml.mypals.lucidity.LucidityModInfo;
import ml.mypals.lucidity.config.FeatureToggle;
import ml.mypals.lucidity.config.TrajectoryMode;
import ml.mypals.lucidity.selectiverendering.compat.Platform;

final class WidgetFeatureRow extends WidgetConfigOption {
    private static final int GAP = 2;
    private static final int NAME_COLOR = 0xFFFFFFFF;
    private static final int DESCRIPTION_COLOR = 0xFFA8ADB5;

    private final boolean initialEnabled;
    private final TrajectoryMode initialScope;
    private final String initialKeys;
    private final KeybindSettings initialSettings;
    private int textRight;
    private ButtonGeneric toggleButton;
    private ButtonGeneric settingsButton;

    WidgetFeatureRow(int x, int y, int width, int height, FeatureListEntry entry, int listIndex,
                     IKeybindConfigGui host, FeatureConfigList list) {
        super(x, y, width, height, 0, 0, entry, listIndex, host, list);
        FeatureToggle toggle = entry.feature().toggle();
        this.initialEnabled = toggle.getBooleanValue();
        this.initialScope = toggle == FeatureToggle.TRAJECTORY ? TrajectoryMode.enabledScope() : null;
        this.initialKeys = toggle.getKeybind().getStringValue();
        this.initialSettings = toggle.getKeybind().getSettings();
    }

    static String settingsLabel(FeatureEntry feature, boolean open, boolean compact) {
        if (feature.settings().isEmpty()) {
            return "-";
        }
        if (compact) {
            return open ? "▲" : "▼" + feature.settings().size();
        }
        return open ? StringUtils.translate("lucidity.config_gui.settings_open")
                : StringUtils.translate("lucidity.config_gui.settings", feature.settings().size());
    }

    @Override
    protected void addConfigOption(int x, int y, int labelWidth, int configWidth, IConfigBase config) {
        FeatureListEntry entry = (FeatureListEntry) this.wrapper;
        FeatureEntry feature = entry.feature();
        FeatureToggle toggle = feature.toggle();
        IKeybind keybind = toggle.getKeybind();
        boolean compact = this.width < 340;

        int buttonY = y + (this.height - 20) / 2;
        int settingsWidth = compact ? this.getStringWidth("▼88") + 8
                : Math.max(this.getStringWidth(settingsLabel(feature, true, false)),
                this.getStringWidth(StringUtils.translate("lucidity.config_gui.settings", 88))) + 10;
        int keyWidth = compact ? 50 : 84;
        int toggleWidth = compact ? 34 : 44;
        boolean modeButton = LucidityModInfo.IS_26_1_2 && toggle == FeatureToggle.TRAJECTORY;
        if (modeButton) {
            for (TrajectoryMode mode : TrajectoryMode.values()) {
                toggleWidth = Math.max(toggleWidth, this.getStringWidth(mode.displayName()) + 10);
            }
        }

        int settingsX = x + this.width - 2 - settingsWidth;
        int keySettingsX = settingsX - GAP - 20;
        int keyX = keySettingsX - GAP - keyWidth;
        int toggleX = keyX - GAP - toggleWidth;
        this.textRight = toggleX - 6;

        if (modeButton) {
            this.toggleButton = new ButtonGeneric(toggleX, buttonY, toggleWidth, 20, trajectoryLabel(),
                    StringUtils.translate("lucidity.trajectory.mode.hint"));
            this.addButton(this.toggleButton, (button, mouseButton) -> {
                if (mouseButton != Platform.MOUSE_LEFT && mouseButton != Platform.MOUSE_RIGHT) return;
                TrajectoryMode.set(TrajectoryMode.get().cycle(mouseButton == Platform.MOUSE_LEFT));
                button.setDisplayString(trajectoryLabel());
                this.host.getButtonPressListener().actionPerformedWithButton(button, mouseButton);
            });
        } else {
            this.toggleButton = new ConfigButtonBoolean(toggleX, buttonY, toggleWidth, 20, toggle);
            this.addButton(this.toggleButton, this.host.getButtonPressListener());
        }

        ConfigButtonKeybind keyButton = new ConfigButtonKeybind(keyX, buttonY, keyWidth, 20, keybind, this.host);
        this.addButton(keyButton, this.host.getButtonPressListener());
        this.host.addKeybindChangeListener(keyButton::updateDisplayString);
        this.addWidget(new WidgetKeybindSettings(keySettingsX, buttonY, 20, 20, keybind, toggle.getName(), this.parent, this.host.getDialogHandler()));

        this.settingsButton = new ButtonGeneric(settingsX, buttonY, settingsWidth, 20, settingsLabel(feature, entry.open(), compact));
        this.settingsButton.setEnabled(!feature.settings().isEmpty());
        this.addButton(this.settingsButton, (button, mouseButton) -> {
            FeatureListState.toggleExpanded(toggle);
            this.parent.refreshEntries();
        });

        String comment = toggle.getComment();
        if (comment != null && !comment.isEmpty()) {
            this.addWidget(new WidgetHoverInfo(x + 2, y, this.textRight - x - 2, this.height, comment));
        }
    }

    FeatureToggle toggle() {
        return ((FeatureListEntry) this.wrapper).feature().toggle();
    }

    private static String trajectoryLabel() {
        TrajectoryMode mode = TrajectoryMode.get();
        return (mode == TrajectoryMode.DISABLED ? GuiBase.TXT_RED : GuiBase.TXT_GREEN) + mode.displayName() + GuiBase.TXT_RST;
    }

    int[] toggleButtonCenter() {
        return new int[]{this.toggleButton.getX() + this.toggleButton.getWidth() / 2, this.toggleButton.getY() + 10};
    }

    int[] settingsButtonCenter() {
        return new int[]{this.settingsButton.getX() + this.settingsButton.getWidth() / 2, this.settingsButton.getY() + 10};
    }

    @Override
    public boolean wasConfigModified() {
        FeatureToggle toggle = ((FeatureListEntry) this.wrapper).feature().toggle();
        IKeybind keybind = toggle.getKeybind();
        return this.initialEnabled != toggle.getBooleanValue()
                || (this.initialScope != null && this.initialScope != TrajectoryMode.enabledScope())
                || !this.initialKeys.equals(keybind.getStringValue())
                || !this.initialSettings.equals(keybind.getSettings());
    }

    @Override
    public void render(GuiContext ctx, int mouseX, int mouseY, boolean selected) {
        FeatureListEntry entry = (FeatureListEntry) this.wrapper;
        FeatureToggle toggle = entry.feature().toggle();
        ((FeatureConfigList) this.parent).drawGroup(ctx, entry, this.listIndex, this.y, this.height, this.isMouseOver(mouseX, mouseY));

        int textWidth = this.textRight - this.x - 6;
        String comment = toggle.getComment();
        String description = comment == null ? "" : comment.split("\n", 2)[0];
        this.drawStringWithShadow(ctx, this.x + 6, this.y + 4, NAME_COLOR, FeatureConfigList.clip(this.textRenderer, toggle.getTranslatedName(), textWidth));
        this.drawString(ctx, this.x + 6, this.y + 15, DESCRIPTION_COLOR, FeatureConfigList.clip(this.textRenderer, description, textWidth));

        super.render(ctx, mouseX, mouseY, selected);
    }
}
