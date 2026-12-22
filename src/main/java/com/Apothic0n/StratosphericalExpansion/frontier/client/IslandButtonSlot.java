package com.Apothic0n.StratosphericalExpansion.frontier.client;

import java.util.List;

record IslandButtonSlot(int x,int y,int width) {
    record Bounds(int left,int top,int right,int bottom) {}

    static IslandButtonSlot find(int width,int height,boolean title,List<Bounds> widgets) {
        int center=width/2, first=height/4+48, limit=height-(title?16:3);
        // Keep the title footer and any extra rows added by other mods clear.
        int below=first;
        for(var b:widgets)
            if(b.left<center+100 && b.right>center-100 && b.top<height-16)
                below=Math.max(below,b.bottom+4);
        if(below+20<=limit) return new IslandButtonSlot(center-100,below,200);
        // Large GUI scale: dock an island icon beside the first available row.
        for(int y=first;y+20<=limit;y+=24)
            for(int x:new int[]{center+104,center-128,width-28,4})
                if(x>=3 && x+24<=width-3 && free(widgets,x,y))
                    return new IslandButtonSlot(x,y,24);
        for(int y=4;y+20<=limit;y+=4)
            for(int x=width-28;x>=4;x-=4)
                if(free(widgets,x,y)) return new IslandButtonSlot(x,y,24);
        return null;
    }

    private static boolean free(List<Bounds> widgets,int x,int y) {
        for(var b:widgets)
            if(b.left<x+27 && b.right>x-3 && b.top<y+23 && b.bottom>y-3) return false;
        return true;
    }
}
