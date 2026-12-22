package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

abstract class PhysicalSlider extends AbstractSliderButton {
    PhysicalSlider(int x,int y,int w,int h,Component message,double value) {
        super(x,y,w,h,message,value);
    }

    double fraction() { return value; }
}
