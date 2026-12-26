package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;
import javax.annotation.Nullable;

/**
 * A scrolling list of parameters. Each row has the name, a slider showing the value with its unit, a field for an
 * exact value and a button that puts the value back; on/off parameters get a switch instead.
 */
public final class ParamList extends ContainerObjectSelectionList<ParamList.Row> {
    private static final int ROW_HEIGHT = 24;
    private static final int FIELD_WIDTH = 40;
    private static final int RESET_WIDTH = 16;
    private static final int GAP = 3;
    private static final int MIN_SLIDER_WIDTH = 64;
    /** Most of a row the slider may take, so that the names, which explain the setting, keep their room. */
    private static final double MAX_SLIDER_SHARE = 0.42;
    private static final int VALID_COLOR = 0xE0E0E0;
    private static final int INVALID_COLOR = 0xFF5555;

    /** What the rows need from the screen. */
    public interface Host {
        double value(FrontierParam param);

        double resetValue(FrontierParam param);

        void setValue(FrontierParam param, double value);

        void focusParam(FrontierParam param);

        Component label(FrontierParam param);

        /** Everything the player needs to know about the parameter, for its tooltip. */
        Component help(FrontierParam param);
    }

    private final Host host;
    private double scrollGoal, speed;
    private long wheelTime;
    private boolean gliding;

    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical) {
        if (vertical!=0) MenuFeedback.play(MenuFeedback.Cue.SCROLL,vertical>0?1:0);
        if (LocalEffects.still()) return super.mouseScrolled(x,y,horizontal,vertical);
        if (!gliding) {
            scrollGoal=getScrollAmount();
            wheelTime=net.minecraft.Util.getMillis();
        }
        scrollGoal=Mth.clamp(scrollGoal-vertical*ROW_HEIGHT/2,0,getMaxScroll());
        gliding=true;
        return true;
    }

    // Keyboard focus, direct scrollbar motion and preset resets always win over inertia.
    @Override public void setScrollAmount(double amount) {
        gliding=false;
        speed=0;
        super.setScrollAmount(amount);
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        setScrollAmount(getScrollAmount());
        return super.mouseClicked(x,y,button);
    }

    @Override public void renderWidget(GuiGraphics g,int mx,int my,float partial) {
        if (gliding) {
            long now=net.minecraft.Util.getMillis();
            double dt=Math.max(0,now-wheelTime)/1000.0;
            wheelTime=now;
            double offset=getScrollAmount()-scrollGoal;
            double k=speed+35*offset, decay=Math.exp(-35*dt);
            speed=(speed-35*k*dt)*decay;
            double next=scrollGoal+(offset+k*dt)*decay;
            if (Math.abs(next-scrollGoal)<.02 && Math.abs(speed)<1) setScrollAmount(scrollGoal);
            else super.setScrollAmount(next);
        }
        super.renderWidget(g,mx,my,partial);
    }

    public ParamList(Minecraft minecraft, Host host, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.host = host;
    }

    @Override protected void renderListBackground(GuiGraphics g) {
        g.fill(getX(),getY(),getRight(),getBottom(),0xb415130f);
        g.fill(getRight()-1,getY(),getRight(),getBottom(),0xff796449);
    }

    @Override protected void renderListSeparators(GuiGraphics g) {
        g.fill(getX(),getY(),getRight(),getY()+1,0xff796449);
    }

    private static void row(GuiGraphics g,int left,int top,int width,int height,boolean hovered,int index) {
        g.fill(left-2,top-1,left+width+1,top+height+1,hovered?0x70527234:index%2==0?0x38615040:0x2410110e);
        if (hovered) g.fill(left-2,top,left,top+height,0xffb7e668);
    }

    public void addParam(FrontierParam param) {
        addEntry(param.kind() == FrontierParam.Kind.TOGGLE ? new ToggleRow(param) : new SliderRow(param));
    }

    public void addHeader(Component title) {
        addEntry(new HeaderRow(title));
    }

    public void clear() {
        clearEntries();
        setScrollAmount(0);
    }

    void syncFileToggle() {
        for (Row row : children()) if (row instanceof ParamRow control && control.param.id().equals("sphere.file")) row.sync();
    }

    /** Brings every row back in line with the settings, after a preset or reset changed many values at once. */
    public void syncAll() {
        children().forEach(Row::sync);
    }

    public boolean contains(FrontierParam param) {
        return children().stream().anyMatch(row -> row.param() == param);
    }

    @Nullable
    public FrontierParam hoveredParam(double mouseX, double mouseY) {
        Row row = getEntryAtPosition(mouseX, mouseY);
        return row == null ? null : row.param();
    }

    @Override
    public int getRowWidth() {
        return width - 14;
    }

    @Override
    protected int getScrollbarPosition() {
        return getX() + width - 6;
    }

    public abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        @Nullable
        abstract FrontierParam param();

        void sync() {}
    }

    private final class HeaderRow extends Row {
        private final Component title;

        HeaderRow(Component title) {
            this.title = FrontierText.pixel(title).withStyle(ChatFormatting.BOLD);
        }

        @Override
        FrontierParam param() {
            return null;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
            Font font = minecraft.font;
            graphics.drawString(font, title, left + 2, top + (height - font.lineHeight) / 2 + 1, 0xFFFFD84A);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    private abstract class ParamRow extends Row {
        final FrontierParam param;
        final Component label;
        final Button reset;
        final ControlArt.Spring slide=new ControlArt.Spring(0);
        final ControlArt.Spring bump=new ControlArt.Spring(0);
        long lastDraw;
        double previousValue=Double.NaN;

        ParamRow(FrontierParam param) {
            this.param = param;
            this.label = FrontierText.pixel(host.label(param));
            this.reset = Button.builder(Component.literal("\u00AB"), button -> {
                        host.setValue(param, host.resetValue(param));
                        sync();
                    })
                    .size(RESET_WIDTH, 20)
                    .tooltip(Tooltip.create(Component.translatable("strato.button.reset_param")))
                    .build();
        }

        @Override
        FrontierParam param() {
            return param;
        }

        /**
         * Keeps the tooltip of the hovered or keyboard-selected control current, as its text names values and
         * switches that change while the screen is open, and points the side panel at this parameter.
         */
        void refreshHelp(AbstractWidget... controls) {
            for (AbstractWidget control : controls) {
                if (control.isHovered() || control.isFocused()) {
                    control.setTooltip(net.minecraft.client.gui.screens.Screen.hasShiftDown() ? Tooltip.create(host.help(param)) : null);
                    host.focusParam(param);
                }
            }
        }

        void layout(AbstractWidget widget, int x, int top, int width) {
            widget.setX(x);
            widget.setY(top + 2);
            widget.setWidth(width);
        }

        /** The name on one line, or on two when it is too long; only a name too long even for two lines is cut. */
        void renderLabel(GuiGraphics graphics, int left, int top, int labelWidth, int height, int mouseX, int mouseY) {
            Font font = minecraft.font;
            double value=host.value(param);
            boolean changed=Math.abs(value-host.resetValue(param))>1.0E-9;
            long time=net.minecraft.Util.getMillis();
            boolean hot=mouseY>=top && mouseY<top+height && mouseX>=left && mouseX<getRight();
            double elapsed=Math.max(0,time-lastDraw)*.001;
            slide.step(hot?1:0,elapsed);
            if(value!=previousValue && elapsed<.15) bump.velocity=-45;
            bump.step(0,elapsed);
            previousValue=value;
            lastDraw=time;
            graphics.pose().pushPose();
            if(!LocalEffects.still()) {
                graphics.pose().translate(Math.round(slide.x*2),Math.round(Math.clamp(bump.x,-1.2,1.2)),0);
            }
            int color = changed ? 0xFFFFFFA0 : 0xFFFFFFFF;
            int width = labelWidth - 2;
            List<FormattedCharSequence> lines = font.split(label, width);
            if (lines.size() == 1) {
                graphics.drawString(font, lines.get(0), left + 2, top + (height - font.lineHeight) / 2 + 1, color);
            } else {
                FormattedCharSequence second = lines.size() == 2 ? lines.get(1)
                        : Language.getInstance().getVisualOrder(FormattedText.of(font.plainSubstrByWidth(
                        label.getString().substring(lineLength(lines.get(0))).trim(), width - font.width("\u2026")) + "\u2026"));
                int y = top + (height - 2 * font.lineHeight) / 2 + 1;
                graphics.drawString(font, lines.get(0), left + 2, y, color);
                graphics.drawString(font, second, left + 2, y + font.lineHeight, color);
            }
            graphics.pose().popPose();
            if (mouseX >= left && mouseX < left + labelWidth && mouseY >= top && mouseY < top + height) {
                host.focusParam(param);
            }
        }

        /** How many characters of the name the first line shows, so the second line goes on from there. */
        private int lineLength(FormattedCharSequence line) {
            StringBuilder text = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                text.appendCodePoint(codePoint);
                return true;
            });
            return Math.min(label.getString().length(), text.length());
        }
    }

    private final class SliderRow extends ParamRow {
        private final ParamSlider slider;
        private final EditBox field;
        private boolean syncing;
        private boolean invalid;

        SliderRow(FrontierParam param) {
            super(param);
            slider = new ParamSlider(param);
            field = new EditBox(minecraft.font, 0, 0, FIELD_WIDTH, 20, label);
            field.setMaxLength(9);
            field.setFormatter((value,offset) -> field.isFocused()
                    ? Component.literal(value).getVisualOrderText()
                    : FrontierText.pixel(Component.literal(value)).getVisualOrderText());
            field.setTooltip(Tooltip.create(Component.translatable("strato.tooltip.exact_value",
                    ValueFormat.withUnit(param, param.min()), ValueFormat.withUnit(param, param.max()))));
            field.setValue(ValueFormat.number(param, host.value(param)));
            field.setResponder(this::typed);
        }

        private void typed(String text) {
            if (syncing) {
                return;
            }
            double value = ValueFormat.parse(text);
            boolean valid = param.isValid(value);
            if (!valid && !invalid && !text.isBlank() && !text.equals("-")) MenuFeedback.play(MenuFeedback.Cue.ERROR,0);
            invalid = !valid;
            field.setTextColor(valid ? VALID_COLOR : INVALID_COLOR);
            if (valid) {
                host.setValue(param, value);
                host.focusParam(param);
                syncing = true;
                slider.show(host.value(param));
                syncing = false;
            }
        }

        @Override
        void sync() {
            syncing = true;
            double value = host.value(param);
            slider.show(value);
            if (!field.isFocused()) {
                field.setValue(ValueFormat.number(param, value));
                field.setTextColor(VALID_COLOR);
                invalid = false;
            }
            syncing = false;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
            row(graphics,left,top,width,height,hovered,index);
            int controls = width - RESET_WIDTH - FIELD_WIDTH - 2 * GAP;
            int sliderWidth = Math.max(MIN_SLIDER_WIDTH, controls - minecraft.font.width(label) - 2 * GAP - 4);
            sliderWidth = Math.min(sliderWidth, (int) (controls * MAX_SLIDER_SHARE));
            int labelWidth = controls - sliderWidth - GAP;
            renderLabel(graphics, left, top, labelWidth, height, mouseX, mouseY);
            layout(slider, left + labelWidth + GAP, top, sliderWidth);
            layout(field, left + labelWidth + GAP + sliderWidth + GAP, top, FIELD_WIDTH);
            field.setY(top + 2);
            layout(reset, left + width - RESET_WIDTH, top, RESET_WIDTH);
            if (invalid && !field.isFocused()) {
                sync();
            }
            slider.render(graphics, mouseX, mouseY, partialTick);
            graphics.pose().pushPose();
            if (!field.isFocused() && !LocalEffects.still()) {
                graphics.pose().translate(0,Math.round(Math.clamp(-bump.x,-1,1)),0);
            }
            field.render(graphics, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
            refreshHelp(slider);
            if (field.isFocused()) {
                host.focusParam(param);
            }
            reset.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(slider, field, reset);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(slider, field, reset);
        }

        /** Slider over the parameter range in its own steps. */
        private final class ParamSlider extends PhysicalSlider {
            private final FrontierParam param;

            ParamSlider(FrontierParam param) {
                super(0, 0, 100, 20, Component.empty(), 0);
                this.param = param;
                show(host.value(param));
            }

            void show(double value) {
                this.value = Mth.clamp((value - param.min()) / (param.max() - param.min()), 0, 1);
                if (param.id().startsWith("sphere.") && param.id().endsWith("_weight"))
                    this.value = value <= 100 ? value * .008 : .8 + (value-100)/49500;
                updateMessage();
            }

            private double current() {
                if (param.id().startsWith("sphere.") && param.id().endsWith("_weight"))
                    return param.clamp(value <= .8 ? value * 125 : 100 + (value-.8)*49500);
                return param.clamp(param.min() + value * (param.max() - param.min()));
            }

            @Override
            protected void updateMessage() {
                setMessage(ValueFormat.withUnit(param, current()));
            }

            @Override
            protected void applyValue() {
                if (syncing) {
                    return;
                }
                host.setValue(param, current());
                host.focusParam(param);
                syncing = true;
                field.setValue(ValueFormat.number(param, host.value(param)));
                field.setTextColor(VALID_COLOR);
                invalid = false;
                syncing = false;
            }
        }
    }

    private final class ToggleRow extends ParamRow {
        private final CycleButton<Boolean> toggle;

        ToggleRow(FrontierParam param) {
            super(param);
            toggle = CycleButton.onOffBuilder(host.value(param) >= 0.5).displayOnlyValue()
                    .create(0, 0, 100, 20, label, (button, on) -> {
                        host.setValue(param, on ? 1 : 0);
                        host.focusParam(param);
                    });
        }

        @Override
        void sync() {
            toggle.setValue(host.value(param) >= 0.5);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
            row(graphics,left,top,width,height,hovered,index);
            int controls = width - RESET_WIDTH - GAP;
            int labelWidth = Math.max(40, Math.min(minecraft.font.width(label) + 6, (int) (controls * 0.55)));
            renderLabel(graphics, left, top, labelWidth, height, mouseX, mouseY);
            layout(toggle, left + labelWidth + GAP, top, controls - labelWidth - GAP);
            layout(reset, left + width - RESET_WIDTH, top, RESET_WIDTH);
            toggle.render(graphics, mouseX, mouseY, partialTick);
            reset.render(graphics, mouseX, mouseY, partialTick);
            refreshHelp(toggle);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(toggle, reset);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(toggle, reset);
        }
    }
}
