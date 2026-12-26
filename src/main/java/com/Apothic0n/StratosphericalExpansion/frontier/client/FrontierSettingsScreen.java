package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.client.preview.PreviewMode;
import com.Apothic0n.StratosphericalExpansion.frontier.client.preview.PreviewPanel;
import com.Apothic0n.StratosphericalExpansion.frontier.client.preview.PreviewWorld;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.SphereConfig;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.IslandGenerationFile;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.SettingsFiles;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.neoforged.fml.loading.FMLPaths;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * "Island generation settings": opened with the Customize button of the world type on the world creation screen.
 * Presets, one tab per group of parameters with a picture and a live preview of the hovered parameter, and an
 * interactive preview of the whole world. The chosen settings go to the world when it is created.
 */
public final class FrontierSettingsScreen extends Screen implements ParamList.Host {
    private static final int PANEL_MIN_WIDTH = 150;
    private static final int LIST_MIN_WIDTH = 230;
    private static final long PREVIEW_DELAY_MS = 250;

    private final CreateWorldScreen parent;
    private final WorldCreationContext context;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private final TabManager tabManager = new TabManager(this::addRenderableWidget, this::removeWidget) {
        @Override public void setCurrentTab(Tab tab,boolean sound) {
            boolean changed=getCurrentTab()!=tab;
            super.setCurrentTab(tab,false);
            if (changed && sound) MenuFeedback.play(MenuFeedback.Cue.TAB,0);
        }
    };
    private final List<ParamTab> paramTabs = new ArrayList<>();
    @Nullable
    private TabNavigationBar tabBar;
    @Nullable
    private PreviewTab previewTab;
    @Nullable
    private PreviewWorld previewWorld;

    private final ParamComparison comparison = new ParamComparison();
    private FrontierSettings settings;
    /** The variant last picked, saved or loaded, and its name: what the reset buttons bring back. */
    private FrontierSettings base;
    private String baseName;
    private String presetName;
    private boolean advanced;
    @Nullable
    private FrontierParam focused;
    private final long seed;
    private boolean seedChosen;
    private static final int MIN_PRESET_PICTURE_HEIGHT = 30;
    private long settingsChangedAt;
    private boolean worldDirty = true;
    @Nullable
    private Component status;
    private long statusUntil;

    public FrontierSettingsScreen(CreateWorldScreen parent, WorldCreationContext context) {
        super(Component.translatable("strato.screen.title"));
        this.parent = parent;
        this.context = context;
        FrontierSettings pending = ActiveSettings.pendingNewWorld();
        this.settings = SphereConfig.forEditor(pending != null ? pending : SettingsFiles.configuredNewWorldSettings());
        this.base = settings;
        this.presetName = FrontierPresets.matching(settings).map(FrontierPresets.Preset::id).orElse("custom");
        this.baseName = presetName;
        OptionalLong typed = WorldOptions.parseSeed(parent.getUiState().getSeed());
        this.seedChosen = typed.isPresent();
        this.seed = typed.orElseGet(() -> context.options().seed());
        FrontierClient.rememberCreationScreen(parent);
    }

    @Override
    protected void init() {
        MenuFeedback.play(MenuFeedback.Cue.OPEN,0);
        paramTabs.clear();
        PresetsTab presets = new PresetsTab();
        PreviewTab preview = new PreviewTab();
        previewTab = preview;
        List<Tab> tabs = new ArrayList<>();
        tabs.add(presets);
        for (FrontierParam.Category category : FrontierParam.Category.values()) {
            if (category == FrontierParam.Category.START) {
                // The first island is listed on the islands tab, so the tab names fit at large interface scales.
                continue;
            }
            ParamTab tab = new ParamTab(category);
            paramTabs.add(tab);
            tabs.add(tab);
        }
        tabs.add(preview);
        tabBar = TabNavigationBar.builder(tabManager, width).addTabs(tabs.toArray(Tab[]::new)).build();
        addRenderableWidget(tabBar);

        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(6));
        int buttonWidth = Mth.clamp((width - 40) / 4, 70, 150);
        int advancedWidth = Math.max(buttonWidth, font.width(Component.translatable("strato.button.advanced").getString() + ": " + Component.translatable("options.off").getString()) + 12);
        int otherWidth = Math.min(buttonWidth, (width - 24 - advancedWidth) / 3);
        buttonWidth = otherWidth;
        footer.addChild(CycleButton.onOffBuilder(advanced)
                .create(0, 0, advancedWidth, 20, Component.translatable("strato.button.advanced"), (button, value) -> {
                    advanced = value;
                    paramTabs.forEach(ParamTab::rebuild);
                }));
        footer.addChild(Button.builder(Component.translatable("strato.button.reset_all"), button -> applySettings(base, baseName))
                .width(buttonWidth).tooltip(Tooltip.create(Component.translatable("strato.button.reset_all.desc"))).build());
        footer.addChild(Button.builder(Component.translatable("gui.done"), button -> done()).width(buttonWidth).build());
        footer.addChild(Button.builder(Component.translatable("gui.cancel"), button -> onClose()).width(buttonWidth).build());
        layout.visitWidgets(widget -> {
            widget.setTabOrderGroup(1);
            addRenderableWidget(widget);
        });
        tabBar.selectTab(0, false);
        repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (tabBar == null) {
            return;
        }
        tabBar.setWidth(width);
        tabBar.arrangeElements();
        int top = tabBar.getRectangle().bottom();
        tabManager.setTabArea(new ScreenRectangle(0, top, width, height - layout.getFooterHeight() - top));
        layout.setHeaderHeight(top);
        layout.arrangeElements();
    }

    @Override
    public void tick() {
        super.tick();
        if (worldDirty && Util.getMillis() - settingsChangedAt >= PREVIEW_DELAY_MS) {
            worldDirty = false;
            previewWorld = PreviewWorld.create(context, seed, settings);
            if (tabManager.getCurrentTab() instanceof ParamTab tab) {
                tab.preview.setWorld(previewWorld);
            } else if (tabManager.getCurrentTab() instanceof PreviewTab tab) {
                tab.panel.setWorld(previewWorld);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        controls.begin(mouseX,width);
        painting=true;
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
        } finally {
            painting=false;
            controls.end();
        }
        if (tabManager.getCurrentTab() instanceof ParamTab tab) {
            tab.renderInfo(graphics, mouseX, mouseY);
        } else if (tabManager.getCurrentTab() instanceof PresetsTab tab) {
            tab.renderInfo(graphics);
        }
        if (status != null && Util.getMillis() < statusUntil) {
            graphics.drawCenteredString(font, status, width / 2, height - layout.getFooterHeight() - 12+controls.resultShift(), 0xFFFFFF55);
        }
    }

    private final WorldControls controls=new WorldControls();
    private boolean painting;

    public boolean paintControl(AbstractWidget widget,GuiGraphics graphics) {
        if (!painting) return false;
        boolean selected=tabManager.getCurrentTab() instanceof PresetsTab presets
                && presets.presetButtons.contains(widget) && widget.getMessage().equals(presetTitle(presetName))
                || previewTab!=null && !widget.active && previewTab.modeButtons.contains(widget);
        return controls.paint(widget,graphics,selected);
    }

    @Override public void renderBackground(GuiGraphics g,int mouseX,int mouseY,float partial) {
        controls.background(g,width,height,layout.getHeaderHeight(),layout.getFooterHeight());
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button==0) controls.press(false);
        return super.mouseClicked(x,y,button);
    }

    @Override public boolean keyReleased(int key,int scanCode,int modifiers) {
        if (key==257 || key==335 || key==32) controls.keyboardRelease();
        return super.keyReleased(key,scanCode,modifiers);
    }

    @Override public boolean mouseReleased(double x,double y,int button) {
        if (button==0) controls.release();
        return super.mouseReleased(x,y,button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key==257 || key==335 || key==32) controls.press(true);
        return (tabBar != null && tabBar.keyPressed(key)) || super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        MenuFeedback.play(MenuFeedback.Cue.CLOSE,0);
        closePreviews();
        minecraft.setScreen(parent);
    }

    private void done() {
        ActiveSettings.setPendingNewWorld(settings);
        FrontierClient.rememberCreationScreen(parent);
        onClose();
    }

    private void closePreviews() {
        comparison.close();
        paramTabs.forEach(tab -> tab.preview.close());
        if (previewTab != null) {
            previewTab.panel.close();
        }
    }

    private void showStatus(Component message) {
        String key=message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t?t.getKey():"";
        controls.notifyResult(key.contains("failed") || key.contains("needed") || key.contains("delete_builtin"));
        status = message;
        statusUntil = Util.getMillis() + 3000;
    }

    private void applySettings(FrontierSettings next, String name) {
        settings = SphereConfig.forEditor(next);
        base = settings;
        baseName = name;
        presetName = name;
        paramTabs.forEach(tab -> tab.list.syncAll());
        settingsChanged();
    }

    private void settingsChanged() {
        settingsChangedAt = Util.getMillis();
        worldDirty = true;
        paramTabs.forEach(ParamTab::syncNetherPreset);
    }

    // ParamList.Host

    @Override
    public double value(FrontierParam param) {
        return settings.get(param);
    }

    @Override
    public double resetValue(FrontierParam param) {
        return base.get(param);
    }

    @Override
    public void setValue(FrontierParam param, double value) {
        if (settings.get(param) == param.clamp(value)) {
            return;
        }
        settings = settings.with(param, value);
        if (param == FrontierParams.SPHERE_FILE) {
            settings = SphereConfig.forEditor(settings);
            paramTabs.forEach(tab -> tab.list.syncAll());
        } else if (param.id().startsWith("sphere.") && settings.enabled(FrontierParams.SPHERE_FILE)) {
            settings = settings.with(FrontierParams.SPHERE_FILE, 0);
            paramTabs.forEach(tab -> tab.list.syncFileToggle());
        }
        presetName = FrontierPresets.matching(settings).map(FrontierPresets.Preset::id).orElse("custom");
        settingsChanged();
    }

    @Override
    public void focusParam(FrontierParam param) {
        focused = param;
    }

    @Override
    public Component label(FrontierParam param) {
        if (param.id().startsWith(FrontierParams.MOD_ORE_PREFIX)) {
            ResourceLocation block = ResourceLocation.parse(FrontierParams.modOreKey(param.id()));
            Component name = BuiltInRegistries.BLOCK.get(block).getName();
            return Component.translatable(textKey(param), name);
        }
        return Component.translatable(param.translationKey());
    }

    private Component description(FrontierParam param) {
        return Component.translatable(textKey(param) + ".desc");
    }

    @Override
    public Component help(FrontierParam param) {
        return help(param, label(param));
    }

    private Component help(FrontierParam param, @Nullable Component label) {
        return ParamHelp.of(param, textKey(param), label, description(param), settings, presetTitle(baseName), base.get(param));
    }

    /** Where the texts of a parameter live; ores of other mods share one set of texts per field. */
    private static String textKey(FrontierParam param) {
        if (param.id().startsWith(FrontierParams.MOD_ORE_PREFIX)) {
            return "strato.param.mod_ore" + param.id().substring(param.id().lastIndexOf('.'));
        }
        return param.translationKey();
    }

    private Component presetTitle(String id) {
        return Component.translatable(id.startsWith("user:") ? "strato.preset.user" : "strato.preset." + id, id.startsWith("user:") ? id.substring(5) : "");
    }

    /** Picture, description and live preview of a parameter, drawn to the right of a parameter list. */
    private void renderParamInfo(GuiGraphics graphics, ScreenRectangle area, @Nullable FrontierParam param, PreviewPanel preview) {
        if (area.width() <= 0 || param == null) {
            return;
        }
        int x = area.left(), y = area.top() + 4, w = area.width() - 8;
        MultiLineLabel title = MultiLineLabel.create(font, FrontierText.pixel(label(param)).withStyle(ChatFormatting.BOLD), w);
        title.renderLeftAligned(graphics, x, y+controls.heading(param), font.lineHeight, 0xffffe39b);
        y += title.getLineCount() * font.lineHeight + 3;
        int bottom = preview.visible ? preview.getY() - 4 : area.bottom() - 4;
        int ph = Math.min(w/3, bottom-y-font.lineHeight-7);
        if (ph >= 22) {
            comparison.render(graphics,font,x,y,w,ph,param,settings);
            y += ph + font.lineHeight + 7;
        }
        MultiLineLabel text = MultiLineLabel.create(font, FrontierText.pixel(help(param, null)), w);
        renderLines(graphics, text, x, y, Math.max(0, (bottom-y)/font.lineHeight));
    }

    private void renderLines(GuiGraphics graphics, MultiLineLabel text, int x, int y, int maxLines) {
        if (maxLines <= 0) {
            return;
        }
        graphics.enableScissor(x, y, x + 1000, y + maxLines * font.lineHeight);
        text.renderLeftAligned(graphics, x, y, font.lineHeight, 0xFFC8C8C8);
        graphics.disableScissor();
    }

    /** One group of parameters with its picture panel and a small live preview. */
    private final class ParamTab implements Tab {
        final FrontierParam.Category category;
        final ParamList list;
        final PreviewPanel preview;
        /** Nether presets, on the Nether tab only. */
        @Nullable
        final CycleButton<FrontierPresets.Preset> netherPreset;
        ScreenRectangle panelArea = ScreenRectangle.empty();

        ParamTab(FrontierParam.Category category) {
            this.category = category;
            this.list = new ParamList(minecraft, FrontierSettingsScreen.this, 200, 100, 0);
            this.preview = new PreviewPanel(0, 0, 100, 60);
            this.netherPreset = category == FrontierParam.Category.NETHER
                    ? CycleButton.<FrontierPresets.Preset>builder(preset -> Component.translatable(preset.translationKey()))
                    .withValues(Stream.concat(FrontierPresets.NETHER.stream(), Stream.of(FrontierPresets.NETHER_CUSTOM)).toList())
                    .withInitialValue(FrontierPresets.matchingNether(settings).orElse(FrontierPresets.NETHER_CUSTOM))
                    .create(0, 0, 100, 20, Component.translatable("strato.nether.preset"), (b, preset) -> {
                        if (preset != FrontierPresets.NETHER_CUSTOM) {
                            applySettings(FrontierPresets.apply(preset, settings), presetName);
                        }
                    })
                    : null;
            if (netherPreset != null) {
                netherPreset.setTooltip(Tooltip.create(Component.translatable("strato.nether.preset.desc")));
            }
            preview.setMode(switch (category) {
                case HEIGHT -> PreviewMode.SIDE;
                case BEDROCK, ORES -> PreviewMode.SECTION;
                default -> PreviewMode.TOP;
            });
            rebuild();
        }

        void rebuild() {
            list.clear();
            if (category == FrontierParam.Category.ORES) {
                if (SphereConfig.supported()) {
                    list.addHeader(Component.translatable("strato.oil.spheres"));
                    FrontierParams.all().stream().filter(p -> p.id().startsWith("sphere.")).forEach(list::addParam);
                } else {
                    list.addHeader(Component.translatable("strato.ore.oil"));
                    FrontierParams.all().stream().filter(p -> p == FrontierParams.ISLAND_OIL || p.id().startsWith("oil."))
                            .filter(this::shown).forEach(list::addParam);
                }
                list.addHeader(Component.translatable("strato.ore.common"));
                FrontierParams.all().stream().filter(p -> p.id().startsWith("ores.")).filter(this::shown).forEach(list::addParam);
                for (FrontierParams.OreParams ore : FrontierParams.VANILLA_ORES) {
                    list.addHeader(Component.translatable("strato.ore." + ore.ore()));
                    for (FrontierParam param : List.of(ore.customY(), ore.minY(), ore.maxY(), ore.frequency(), ore.size())) {
                        if (shown(param)) list.addParam(param);
                    }
                }
                List<ResourceLocation> modOres = FrontierClient.modOreBlocks();
                if (!modOres.isEmpty()) {
                    list.addHeader(Component.translatable("strato.ore.mods"));
                    for (ResourceLocation block : modOres) {
                        for (String field : FrontierParams.MOD_FIELDS) {
                            var row = FrontierParams.modOreParam(FrontierParams.modOreId(block.toString(), field));
                            if (shown(row) || field.equals("frequency")) list.addParam(row);
                        }
                    }
                }
            } else {
                addCategory(category);
                if (category == FrontierParam.Category.ISLANDS) {
                    list.addHeader(Component.translatable("strato.header.start"));
                    addCategory(FrontierParam.Category.START);
                }
            }
        }

        void syncNetherPreset() {
            if (netherPreset != null) {
                netherPreset.setValue(FrontierPresets.matchingNether(settings).orElse(FrontierPresets.NETHER_CUSTOM));
            }
        }

        private void addCategory(FrontierParam.Category shownCategory) {
            FrontierParams.all().stream().filter(p -> p.category() == shownCategory && p != FrontierParams.MODE).filter(this::shown).forEach(list::addParam);
        }

        private boolean shown(FrontierParam param) {
            return advanced || !param.advanced();
        }

        @Override
        public Component getTabTitle() {
            return Component.translatable("strato.tab." + category.name().toLowerCase());
        }

        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
            preview.setWorld(previewWorld);
            consumer.accept(list);
            consumer.accept(preview);
            if (netherPreset != null) {
                consumer.accept(netherPreset);
            }
        }

        @Override
        public void doLayout(ScreenRectangle area) {
            int panelWidth = area.width() - LIST_MIN_WIDTH >= PANEL_MIN_WIDTH ? Mth.clamp(area.width() * 9 / 25, PANEL_MIN_WIDTH, 300) : 0;
            int listWidth = area.width() - panelWidth;
            if (netherPreset != null) {
                netherPreset.setRectangle(Math.min(listWidth - 12, 300), 20, area.left() + 6, area.top() + 2);
                area = new ScreenRectangle(area.left(), area.top() + 24, area.width(), area.height() - 24);
            }
            list.updateSizeAndPosition(listWidth, area.height(), area.top());
            list.setX(area.left());
            panelArea = new ScreenRectangle(area.left() + listWidth + 4, area.top(), panelWidth - 4, area.height());
            int previewHeight = Math.min(area.height() / 3, (panelWidth - 8) * 9 / 16);
            // The preview draws the overworld; the Nether has none.
            preview.visible = panelWidth > 0 && category != FrontierParam.Category.NETHER;
            preview.setRectangle(Math.max(1, panelWidth - 12), Math.max(1, previewHeight), panelArea.left(), area.bottom() - previewHeight - 4);
        }

        void renderInfo(GuiGraphics graphics, int mouseX, int mouseY) {
            if (ReadingGuide.draw(FrontierSettingsScreen.this, list, graphics, mouseX, mouseY, panelArea, comparison, settings, base)) return;
            FrontierParam hovered = list.hoveredParam(mouseX, mouseY);
            FrontierParam param = hovered != null ? hovered : focused != null && list.contains(focused) ? focused : null;
            if (param == null) {
                param = FrontierParams.all().stream().filter(p -> p.category() == category && p != FrontierParams.MODE).findFirst().orElse(null);
            }
            if (hovered != null && !Screen.hasShiftDown()
                    && (panelArea.width() <= 0 || panelArea.height() < 130)) {
                int w = Math.min(196, width-12), h = Math.min(w/3, height/2-28);
                int x = (width-w)/2, y = mouseY < height/2 ? height-h-20 : 6;
                graphics.fill(x-4,y-4,x+w+4,y+h+17,0xf0101723);
                comparison.render(graphics,font,x,y,w,h,hovered,settings);
            } else {
                renderParamInfo(graphics, panelArea, param, preview);
            }
        }
    }

    /** Built-in and saved presets, with import, export and saving of the current settings. */
    private final class PresetsTab implements Tab {
        private final List<AbstractWidget> widgets = new ArrayList<>();
        private final Map<String, FrontierSettings> presets = new LinkedHashMap<>();
        private final List<Button> presetButtons = new ArrayList<>();
        private final EditBox nameField;
        private final Button importButton, exportButton, folderButton, serverFileButton, saveButton, deleteButton, seedButton;
        private ScreenRectangle infoArea = ScreenRectangle.empty();

        PresetsTab() {
            nameField = new EditBox(font, 0, 0, 100, 20, Component.translatable("strato.preset.name"));
            nameField.setHint(Component.translatable("strato.preset.name").withStyle(ChatFormatting.DARK_GRAY));
            nameField.setMaxLength(40);
            importButton = Button.builder(Component.translatable("strato.button.import"), b -> importSettings())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.import.desc"))).build();
            exportButton = Button.builder(Component.translatable("strato.button.export"), b -> exportSettings())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.export.desc"))).build();
            folderButton = Button.builder(Component.translatable("strato.button.folder"), b -> openSettingsFolder())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.folder.desc"))).build();
            serverFileButton = Button.builder(Component.translatable("strato.button.server_file"), b -> exportServerFile())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.server_file.desc"))).build();
            saveButton = Button.builder(Component.translatable("strato.button.save_preset"), b -> savePreset())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.save_preset.desc"))).build();
            deleteButton = Button.builder(Component.translatable("strato.button.delete_preset"), b -> deletePreset())
                    .tooltip(Tooltip.create(Component.translatable("strato.button.delete_preset.desc"))).build();
            seedButton = Button.builder(Component.translatable("strato.button.use_seed"), b -> {
                        parent.getUiState().setSeed(Long.toString(seed));
                        seedChosen = true;
                        showStatus(Component.translatable("strato.status.seed_set", seed));
                        b.visible = false;
                    })
                    .tooltip(Tooltip.create(Component.translatable("strato.button.use_seed.desc", seed))).build();
            seedButton.visible = !seedChosen;
            reloadPresets();
        }

        private void reloadPresets() {
            presets.clear();
            FrontierPresets.BUILT_IN.forEach(preset -> presets.put(preset.id(), preset.settings()));
            SettingsFiles.userPresets().forEach((name, value) -> presets.put("user:" + name, value));
            presetButtons.clear();
            for (Map.Entry<String, FrontierSettings> entry : presets.entrySet()) {
                String id = entry.getKey();
                Button button = Button.builder(presetTitle(id), b -> applySettings(id.startsWith("user:")
                                ? entry.getValue() : FrontierPresets.apply(FrontierPresets.byId(id).orElseThrow(), settings), id))
                        .tooltip(Tooltip.create(Component.translatable(id.startsWith("user:") ? "strato.preset.user.desc" : "strato.preset." + id + ".desc")))
                        .build();
                presetButtons.add(button);
            }
            widgets.clear();
            widgets.addAll(presetButtons);
            widgets.addAll(List.of(nameField, saveButton, deleteButton, importButton, exportButton, folderButton, serverFileButton, seedButton));
        }

        private void refreshWidgets() {
            List<AbstractWidget> old = new ArrayList<>(widgets);
            old.forEach(FrontierSettingsScreen.this::removeWidget);
            reloadPresets();
            widgets.forEach(FrontierSettingsScreen.this::addRenderableWidget);
            repositionElements();
        }

        private void importSettings() {
            String chosen = TinyFileDialogs.tinyfd_openFileDialog(Component.translatable("strato.button.import").getString(),
                    SettingsFiles.exportDirectory().resolve(IslandGenerationFile.FILE_NAME).toString(), null, null, false);
            if (chosen == null) {
                return;
            }
            try {
                FrontierSettings imported = IslandGenerationFile.read(Path.of(chosen)).settings();
                applySettings(imported, FrontierPresets.matching(imported).map(FrontierPresets.Preset::id).orElse("custom"));
                showStatus(Component.translatable("strato.status.imported"));
            } catch (IslandGenerationFile.InvalidFileException e) {
                SystemToast.add(minecraft.getToasts(), SystemToast.SystemToastId.PACK_LOAD_FAILURE,
                        Component.translatable("strato.status.import_failed"), e.describe());
            }
        }

        private void exportSettings() {
            Path suggested = SettingsFiles.exportDirectory().resolve(IslandGenerationFile.FILE_NAME);
            String chosen = TinyFileDialogs.tinyfd_saveFileDialog(Component.translatable("strato.button.export").getString(),
                    suggested.toString(), null, null);
            if (chosen == null) {
                return;
            }
            new IslandGenerationFile(settings, exportedSeed()).write(Path.of(chosen));
            showStatus(Component.translatable("strato.status.exported", chosen));
        }

        private void openSettingsFolder() {
            Path folder = SettingsFiles.configDirectory();
            try {
                Files.createDirectories(folder);
            } catch (IOException e) {
                showStatus(Component.translatable("strato.status.folder_failed", folder.toString()));
                return;
            }
            Util.getPlatform().openFile(folder.toFile());
        }

        /** Writes island_generation.json into the export folder and opens it, ready to copy into a server's config. */
        private void exportServerFile() {
            Path file = SettingsFiles.exportForServer(settings, exportedSeed());
            Util.getPlatform().openFile(file.getParent().toFile());
            showStatus(Component.translatable(seedChosen ? "strato.status.server_file_seed" : "strato.status.server_file",
                    FMLPaths.GAMEDIR.get().relativize(file.getParent()).toString().replace('\\', '/'), seed));
        }

        /** The seed typed on the creation screen goes into exported files; a random one does not. */
        private OptionalLong exportedSeed() {
            return seedChosen ? OptionalLong.of(seed) : OptionalLong.empty();
        }

        private void savePreset() {
            String name = nameField.getValue().trim();
            if (name.isEmpty()) {
                showStatus(Component.translatable("strato.status.name_needed"));
                return;
            }
            SettingsFiles.saveUserPreset(name, settings);
            presetName = "user:" + SettingsFiles.safeFileName(name);
            base = settings;
            baseName = presetName;
            showStatus(Component.translatable("strato.status.saved", name));
            refreshWidgets();
        }

        private void deletePreset() {
            if (!presetName.startsWith("user:")) {
                showStatus(Component.translatable("strato.status.delete_builtin"));
                return;
            }
            SettingsFiles.deleteUserPreset(presetName.substring(5));
            showStatus(Component.translatable("strato.status.deleted", presetName.substring(5)));
            presetName = "custom";
            refreshWidgets();
        }

        @Override
        public Component getTabTitle() {
            return Component.translatable("strato.tab.presets");
        }

        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
            widgets.forEach(consumer);
        }

        @Override
        public void doLayout(ScreenRectangle area) {
            int left = area.left() + 6;
            int columnWidth = Mth.clamp(area.width() / 3, 110, 170);
            int y = area.top() + 4;
            int rowHeight = Math.min(22, Math.max(16, (area.height() - 52) / Math.max(1, presetButtons.size())));
            for (Button button : presetButtons) {
                button.setRectangle(columnWidth, rowHeight - 2, left, y);
                y += rowHeight;
            }
            int bottom = area.bottom() - 4;
            serverFileButton.setRectangle(columnWidth, 20, left, bottom - 42);
            layoutByText(List.of(importButton, exportButton, folderButton), left, bottom - 20, columnWidth);
            int infoLeft = left + columnWidth + 8;
            int infoWidth = area.right() - infoLeft - 6;
            int buttonWidth = Math.min(90, (infoWidth - 4) / 3);
            nameField.setRectangle(infoWidth - 2 * buttonWidth - 4, 18, infoLeft, bottom - 19);
            saveButton.setRectangle(buttonWidth, 20, area.right() - 6 - 2 * buttonWidth - 2, bottom - 20);
            deleteButton.setRectangle(buttonWidth, 20, area.right() - 6 - buttonWidth, bottom - 20);
            seedButton.setRectangle(Math.min(infoWidth, 150), 20, infoLeft, bottom - 42);
            infoArea = new ScreenRectangle(infoLeft, area.top() + 4, infoWidth, area.height() - (seedButton.visible ? 54 : 32));
        }

        /** Puts buttons in one row, each as wide as its text needs, sharing out the rest of the width. */
        private void layoutByText(List<Button> buttons, int left, int top, int width) {
            int gaps = 2 * (buttons.size() - 1);
            int needed = buttons.stream().mapToInt(button -> font.width(button.getMessage())).sum();
            int x = left;
            for (int i = 0; i < buttons.size(); i++) {
                Button button = buttons.get(i);
                int buttonWidth = i == buttons.size() - 1 ? left + width - x
                        : (width - gaps) * font.width(button.getMessage()) / Math.max(1, needed);
                button.setRectangle(buttonWidth, 20, x, top);
                x += buttonWidth + 2;
            }
        }

        void renderInfo(GuiGraphics graphics) {
            int x = infoArea.left(), y = infoArea.top(), w = infoArea.width();
            Component title = Component.translatable("strato.screen.current", presetTitle(presetName));
            graphics.drawString(font, FrontierText.pixel(title).withStyle(ChatFormatting.BOLD), x, y+controls.heading(presetName), 0xffffe39b);
            y += 12;
            String descKey = presetName.startsWith("user:") ? "strato.preset.user.desc" : "strato.preset." + presetName + ".desc";
            MultiLineLabel text = MultiLineLabel.create(font, w,
                    FrontierText.pixel(Component.translatable(descKey)),
                    FrontierText.pixel(Component.translatable("strato.screen.existing_worlds")).withStyle(ChatFormatting.GOLD),
                    FrontierText.pixel(Component.translatable(seedChosen ? "strato.screen.seed" : "strato.screen.seed_random", seed)).withStyle(ChatFormatting.GRAY));
            // The text always fits; the picture takes what room is left.
            int space = infoArea.bottom() - y;
            int ph = Math.min(Math.min(w * Illustrations.HEIGHT / Illustrations.WIDTH, space * 2 / 5),
                    space - text.getLineCount() * font.lineHeight - 4);
            if (ph >= MIN_PRESET_PICTURE_HEIGHT) {
                String pictureId = presetName.startsWith("user:") || presetName.equals("custom") ? "custom" : presetName;
                int pw = ph * Illustrations.WIDTH / Illustrations.HEIGHT;
                graphics.blit(Illustrations.forPreset(pictureId), x, y, pw, ph, 0, 0, Illustrations.WIDTH, Illustrations.HEIGHT, Illustrations.WIDTH, Illustrations.HEIGHT);
                graphics.renderOutline(x - 1, y - 1, pw + 2, ph + 2, 0xff9f907c);
                y += ph + 4;
            }
            renderLines(graphics, text, x, y, (infoArea.bottom() - y) / font.lineHeight);
        }
    }

    /** The full interactive preview with its controls. */
    private final class PreviewTab implements Tab {
        final PreviewPanel panel = new PreviewPanel(0, 0, 100, 100);
        private final List<Button> modeButtons = new ArrayList<>();
        private final AbstractSliderButton distanceSlider;
        private final CycleButton<Boolean> autoButton;
        private final Button refreshButton;
        private final CycleButton<FrontierPresets.Preset> presetButton;
        private final List<AbstractWidget> widgets = new ArrayList<>();

        PreviewTab() {
            for (PreviewMode mode : PreviewMode.values()) {
                Button button = Button.builder(Component.translatable(mode.translationKey()), b -> {
                    panel.setMode(mode);
                    updateModeButtons();
                }).tooltip(Tooltip.create(Component.translatable(mode.translationKey() + ".desc"))).build();
                modeButtons.add(button);
            }
            distanceSlider = new PhysicalSlider(0, 0, 100, 20, Component.empty(), panel.distance() / 20000.0) {
                {
                    updateMessage();
                }

                @Override
                protected void updateMessage() {
                    setMessage(Component.translatable("strato.preview.distance", Math.round(value * 200) * 100));
                }

                @Override
                protected void applyValue() {
                    panel.setDistance((int) (Math.round(value * 200) * 100));
                }
            };
            distanceSlider.setTooltip(Tooltip.create(Component.translatable("strato.preview.distance.desc")));
            autoButton = CycleButton.<Boolean>builder(auto -> Component.translatable(auto ? "strato.preview.auto.on" : "strato.preview.auto.off"))
                    .withValues(true, false).displayOnlyValue()
                    .create(0, 0, 100, 20, Component.translatable("strato.preview.auto"), (b, value) -> panel.setAutoUpdate(value));
            autoButton.setTooltip(Tooltip.create(Component.translatable("strato.preview.auto.desc")));
            refreshButton = Button.builder(Component.translatable("strato.preview.refresh"), b -> {
                worldDirty = true;
                settingsChangedAt = 0;
                panel.refresh();
            }).build();
            presetButton = CycleButton.<FrontierPresets.Preset>builder(preset -> Component.translatable(preset.translationKey()))
                    .withValues(FrontierPresets.BUILT_IN)
                    .displayOnlyValue()
                    .withInitialValue(FrontierPresets.byId(presetName).orElse(FrontierPresets.BALANCED))
                    .create(0, 0, 100, 20, Component.translatable("strato.preview.preset"), (b, preset) -> applySettings(FrontierPresets.apply(preset, settings), preset.id()));
            presetButton.setTooltip(Tooltip.create(Component.translatable("strato.preview.preset.desc")));
            widgets.addAll(modeButtons);
            widgets.addAll(List.of(distanceSlider, autoButton, refreshButton, presetButton, panel));
            updateModeButtons();
        }

        private void updateModeButtons() {
            for (int i = 0; i < modeButtons.size(); i++) {
                modeButtons.get(i).active = PreviewMode.values()[i] != panel.mode();
            }
        }

        @Override
        public Component getTabTitle() {
            return Component.translatable("strato.tab.preview");
        }

        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
            panel.setWorld(previewWorld);
            widgets.forEach(consumer);
        }

        @Override
        public void doLayout(ScreenRectangle area) {
            int left = area.left() + 4;
            int full = area.width() - 8;
            int modeWidth = (full - 3 * 2) / 4;
            for (int i = 0; i < modeButtons.size(); i++) {
                modeButtons.get(i).setRectangle(modeWidth, 20, left + i * (modeWidth + 2), area.top() + 2);
            }
            // The variant names are the longest texts of the row, so the variant switch gets the most room.
            int controls = full - 3 * 2;
            int distanceWidth = controls * 26 / 100;
            int presetWidth = controls * 34 / 100;
            int autoWidth = controls * 20 / 100;
            int refreshWidth = controls - distanceWidth - presetWidth - autoWidth;
            int row = area.top() + 24;
            distanceSlider.setRectangle(distanceWidth, 20, left, row);
            presetButton.setRectangle(presetWidth, 20, left + distanceWidth + 2, row);
            autoButton.setRectangle(autoWidth, 20, left + distanceWidth + presetWidth + 4, row);
            refreshButton.setRectangle(refreshWidth, 20, left + distanceWidth + presetWidth + autoWidth + 6, row);
            panel.setRectangle(full, area.bottom() - row - 26, left, row + 22);
        }
    }
}
