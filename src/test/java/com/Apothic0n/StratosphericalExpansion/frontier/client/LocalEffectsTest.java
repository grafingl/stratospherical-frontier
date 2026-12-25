package com.Apothic0n.StratosphericalExpansion.frontier.client;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.nio.file.Files;
import java.util.EnumSet;
import static org.junit.Assert.*;

public class LocalEffectsTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test public void clearOnlyOwnFirstPersonView() throws Exception {
        var file=folder.newFile().toPath();
        for(int radius:LocalEffects.RADII) {
            for(int mask=0;mask<8;mask++)
                assertEquals(mask==3?radius:0,LocalEffects.viewRadius((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,radius));
            LocalEffects.write(file,EnumSet.of(LocalEffects.SMOKE),LocalEffects.Quality.LOW,radius);
            var result=new java.util.concurrent.atomic.AtomicInteger(-1);
            assertTrue(LocalEffects.read(file,q->assertEquals(LocalEffects.Quality.LOW,q),result::set).contains(LocalEffects.SMOKE));
            assertEquals(radius,result.get());
        }
    }

    @Test public void qualityRoundTrip() throws Exception {
        var file=folder.newFile().toPath();
        var hidden=EnumSet.of(LocalEffects.SPRAY);
        for(var q:LocalEffects.Quality.values()) {
            LocalEffects.write(file,hidden,q);
            var result=new java.util.concurrent.atomic.AtomicReference<LocalEffects.Quality>();
            assertEquals(hidden,LocalEffects.read(file,result::set));
            assertEquals(q,result.get());
            assertEquals(8,q.fogSteps(8));
            assertTrue(q.particles>=4 && q.range>0);
        }
        assertEquals(LocalEffects.Quality.HIGH,LocalEffects.Quality.parse("bad"));
    }

    @Test public void choicesPersistIndependently() throws Exception {
        var file=folder.getRoot().toPath().resolve("nested/effects.properties");
        assertTrue(LocalEffects.read(file).isEmpty());
        for (int mask=0;mask<(1<<LocalEffects.values().length);mask++) {
            var hidden=EnumSet.noneOf(LocalEffects.class);
            for (var effect:LocalEffects.values()) if ((mask & (1<<effect.ordinal()))!=0) hidden.add(effect);
            LocalEffects.write(file,hidden);
            assertEquals(hidden,LocalEffects.read(file));
        }
    }

    @Test public void missingKeysKeepEffectsVisible() throws Exception {
        var file=folder.newFile().toPath();
        Files.writeString(file,"splash=false\nspray=true\nfog=unknown\n");
        assertEquals(EnumSet.of(LocalEffects.SPLASH),LocalEffects.read(file));
    }
}
