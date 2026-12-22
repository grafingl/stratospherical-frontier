package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class FrontierFontTest {
    @Test public void menuAtlasCoversBothAlphabetsAndDigits() throws Exception {
        try(var json=getClass().getResourceAsStream("/assets/strato/font/frontier.json");
            var bitmap=getClass().getResourceAsStream("/assets/strato/textures/font/frontier.png")) {
            var providers=JsonParser.parseReader(new InputStreamReader(json,StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("providers");
            var face=providers.get(0).getAsJsonObject();
            assertEquals("strato:font/frontier.png",face.get("file").getAsString());
            assertEquals("minecraft:default",providers.get(1).getAsJsonObject().get("id").getAsString());
            var rows=face.getAsJsonArray("chars");
            var img=ImageIO.read(bitmap);
            assertEquals(rows.size()*8,img.getHeight());
            var glyphs=new HashSet<Character>();
            for(int y=0;y<rows.size();y++) {
                String row=rows.get(y).getAsString();
                assertEquals(row.length()*8,img.getWidth());
                for(int x=0;x<row.length();x++) {
                    char ch=row.charAt(x);
                    if(ch==0) continue;
                    assertTrue(glyphs.add(ch));
                    if ("руpqygдцщ".indexOf(ch)>=0) {
                        int mask=0;
                        for(int i=0;i<8;i++) for(int j=0;j<8;j++)
                            if(img.getRGB(x*8+i,y*8+j)>>>24!=0) mask|=1<<j;
                        assertEquals("Descender "+ch,0xfc,mask);
                    }
                    boolean visible=false;
                    for(int i=0;i<8;i++) for(int j=0;j<8;j++)
                        visible|=img.getRGB(x*8+i,y*8+j)>>>24!=0;
                    assertTrue(String.valueOf(ch),visible);
                }
            }
            for(char ch:"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя0123456789%".toCharArray())
                assertTrue(String.valueOf(ch),glyphs.contains(ch));
        }
    }
}
