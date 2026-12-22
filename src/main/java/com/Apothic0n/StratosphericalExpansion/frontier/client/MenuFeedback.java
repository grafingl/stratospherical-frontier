package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Client-only cues. Rate limits apply across controls, including when a list scrolls under the pointer. */
public final class MenuFeedback {
    private MenuFeedback() {}
    public enum Cue {
        ENTER(100), LEAVE(120), DOWN(35), UP(50), TOGGLE(95), TAB(65), STEP(72),
        TYPE(58), ERROR(190), SCROLL(90), DRAG(130), OPEN(140), CLOSE(100), RESULT(140);
        final int delay;
        Cue(int delay) { this.delay=delay; }
    }

    static final class Gate {
        private final long[] next=new long[Cue.values().length];
        private long quiet;
        boolean accept(Cue cue,long time) {
            if (time<next[cue.ordinal()]) return false;
            boolean subtle=cue==Cue.ENTER || cue==Cue.LEAVE || cue==Cue.DRAG || cue==Cue.SCROLL || cue==Cue.STEP || cue==Cue.TYPE;
            if (subtle && time<quiet) return false;
            next[cue.ordinal()]=time+cue.delay;
            quiet=time+(subtle?48:65);
            return true;
        }
    }

    private static final Gate GATE=new Gate();

    public static void play(Cue cue,double amount) {
        if (!LocalEffects.SOUNDS.visible() || !GATE.accept(cue,Util.getMillis())) return;
        float v=(float)Math.clamp(amount,0,1);
        switch (cue) {
            case ENTER -> sound(SoundEvents.NOTE_BLOCK_HAT.value(),1.56f,.085f);
            case LEAVE -> sound(SoundEvents.NOTE_BLOCK_HAT.value(),1.05f,.045f);
            case DOWN -> sound(v>.5?SoundEvents.WOODEN_BUTTON_CLICK_ON:SoundEvents.STONE_BUTTON_CLICK_ON,1.08f,.32f);
            case UP -> sound(v>.5?SoundEvents.WOODEN_BUTTON_CLICK_OFF:SoundEvents.STONE_BUTTON_CLICK_OFF,1.26f,.16f);
            case TOGGLE -> sound(SoundEvents.LEVER_CLICK,v>.5?1.34f:.89f,.32f);
            case TAB -> sound(SoundEvents.BOOK_PAGE_TURN,1.35f,.2f);
            case STEP -> sound(SoundEvents.UI_LOOM_SELECT_PATTERN,.78f+.92f*v,.14f);
            case TYPE -> sound(SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON,1.68f,.13f);
            case ERROR -> sound(SoundEvents.NOTE_BLOCK_BASS.value(),.73f,.22f);
            case SCROLL -> sound(SoundEvents.NOTE_BLOCK_HAT.value(),v>.5?1.25f:.94f,.105f);
            case DRAG -> sound(SoundEvents.ITEM_FRAME_ROTATE_ITEM,1.48f,.075f);
            case OPEN -> sound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,1.28f,.22f);
            case CLOSE -> sound(SoundEvents.BOOK_PAGE_TURN,.88f,.18f);
            case RESULT -> sound(SoundEvents.NOTE_BLOCK_PLING.value(),1.6f,.2f);
        }
    }

    private static void sound(SoundEvent event,float pitch,float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event,pitch,volume));
    }

    static boolean wood(AbstractWidget w) {
        return w instanceof TabButton || w.getWidth()<=20 || w.getMessage().getContents() instanceof TranslatableContents t
                && t.getKey().equals("strato.button.reset_all");
    }

    public static boolean replaceClick(AbstractWidget w) {
        var current=Minecraft.getInstance().screen;
        if (!(current instanceof FrontierSettingsScreen || current instanceof EffectsScreen || w instanceof IslandEffectsButton))
            return false;
        if (w instanceof PhysicalSlider) return true; // release handled by the screen
        if (!(w instanceof AbstractButton)) return false;
        if (w instanceof CycleButton<?> c && c.getValue() instanceof Boolean on)
            play(Cue.TOGGLE,on?0:1);
        else play(Cue.DOWN,wood(w)?1:0);
        return true;
    }
}
