package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.CommunityOil;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.SphereMath;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.SphereConfig;
import com.Apothic0n.StratosphericalExpansion.core.objects.StratoBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("strato")
@PrefixGameTestTemplate(false)
public final class OilGameTest {
    @GameTest(template = "oil_lab")
    public static void oilLifecycle(GameTestHelper helper) {
        var level = helper.getLevel();
        if ("rock".equals(System.getenv("STRATO_OIL_PHASE"))) {
            int[] counts = new int[3];
            int crossed = 0;
            var shell = StratoBlocks.COMPRESSED_CRUDE.get();
            var oil = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("tfmg:crude_oil")).orElseThrow();
            for (int x=-9; x<=9; x++) for (int z=-9; z<=9; z++) {
                var chunk = level.getChunk(x,z);
                int amount = CommunityOil.reserves(chunk);
                if (amount == 0) continue;
                var center = chunk.getPos().getBlockAt(8,level.getMinBuildHeight(),8);
                while (center.getY() < level.getMaxBuildHeight() && !level.getBlockState(center).is(IslandOil.DEPOSIT))
                    center = center.above();
                if (center.getY() >= level.getMaxBuildHeight()) throw new AssertionError("Missing core");
                int r=0;
                for (int i=1;i<=10;i++) {
                    var state=level.getBlockState(center.above(i));
                    if (!state.is(shell) && !state.is(oil)) break;
                    r=i;
                }
                if (r<2) throw new AssertionError("Missing shell at "+center);
                int tier=SphereMath.tier(r);
                int inner=SphereMath.inside(r, SphereConfig.LAYERS[tier].get());
                int fluid=0;
                for (int a=-r;a<=r;a++) for (int b=-r;b<=r;b++) for (int c=-r;c<=r;c++) {
                    int d=a*a+b*b+c*c;
                    if (d==0 || d>r*(r+1)) continue;
                    var state=level.getBlockState(center.offset(a,b,c));
                    if (SphereMath.liquid(inner,SphereConfig.FILL.get(),d,b)) {
                        if (!state.is(oil) || !state.getFluidState().isSource()) throw new AssertionError("Missing source "+center.offset(a,b,c)+" "+state);
                        fluid++;
                    } else if (!state.is(shell)) throw new AssertionError("Hole in shell "+center.offset(a,b,c));
                }
                if (fluid==0 || amount<1 || amount>100) throw new AssertionError("Empty or invalid sphere");
                if (counts[tier]++ == 0) checkHammer(level,center,amount);
                if (r>=8) crossed++;
            }
            System.out.println("Sphere verification "+java.util.Arrays.toString(counts)+" crossing borders "+crossed);
            if (counts[0]*counts[1]*counts[2]==0 || crossed==0) throw new AssertionError("Missing sphere type");
            helper.succeed();
            return;
        }
        if ("islands".equals(System.getenv("STRATO_OIL_PHASE"))) {
            if (com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds.terrainOf(level.getChunkSource().randomState()) == null) throw new AssertionError("Island generator inactive");
            int found = 0, eligible = 0;
            for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
                var candidate = level.getChunk(x, z);
                int amount = CommunityOil.reserves(candidate);
                if (amount > 100) throw new AssertionError("Out of range");
                for (var section : candidate.getSections()) {
                    if (section.maybeHas(s -> s.is(Blocks.BEDROCK) || s.is(IslandOil.DEPOSIT))) {
                        eligible++;
                        break;
                    }
                }
                if (amount == 0) continue;
                if (found++ == 0) checkHammer(level, candidate.getPos().getMiddleBlockPosition(64), amount);
            }
            System.out.println("Oil survey, 625 chunks, bedrock or deposit palettes " + eligible + ", reservoirs " + found);
            if (found == 0) throw new AssertionError("No oil in sample");
            helper.succeed();
            return;
        }
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        var chunk = level.getChunkAt(base);
        if (CommunityOil.reserves(chunk) != 0) throw new AssertionError("Use a fresh flat test world");
        var scanner = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("tfmg:surface_scanner")).orElseThrow();
        level.setBlockAndUpdate(base.above(2), scanner.defaultBlockState());
        var entity = level.getBlockEntity(base.above(2));
        level.setBlockAndUpdate(base, IslandOil.DEPOSIT.defaultBlockState());
        int amount = CommunityOil.reserves(chunk);
        if (amount < 1 || amount > 100) throw new AssertionError("Invalid reserve " + amount);
        checkGrid(entity, true);
        checkHammer(level, base, amount);
        var saved = chunk.getAttachmentHolder().serializeAttachments(level.registryAccess());
        if (saved == null || !saved.contains("tfmg:fluid_reservoir")) throw new AssertionError("No persisted reservoir");
        level.setBlockAndUpdate(base.above(), IslandOil.DEPOSIT.defaultBlockState());
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        if (CommunityOil.reserves(chunk) != amount) throw new AssertionError("Partial removal changed reserves");
        level.destroyBlock(base.above(), false);
        if (CommunityOil.reserves(chunk) != 0) throw new AssertionError("Stale deposit");
        checkGrid(entity, false);
        checkHammer(level, base, 0);
        chunk.getAttachmentHolder().deserializeInternal(level.registryAccess(), saved);
        CommunityOil.reconcile(chunk, level.getRandom());
        var tag = chunk.getAttachmentHolder().serializeAttachments(level.registryAccess());
        if (tag != null && tag.contains("tfmg:fluid_reservoir")) throw new AssertionError("Stale attachment survived load");
        level.setBlockAndUpdate(base, IslandOil.DEPOSIT.defaultBlockState());
        checkGrid(entity, true);
        level.setBlockAndUpdate(base, Blocks.BEDROCK.defaultBlockState());
        checkGrid(entity, false);
        level.removeBlock(base.above(2),false);
        level.setBlockAndUpdate(base, IslandOil.DEPOSIT.defaultBlockState());
        var pipe=BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("tfmg:industrial_pipe")).orElseThrow();
        var pump=BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("tfmg:pumpjack_base")).orElseThrow();
        level.setBlockAndUpdate(base.above(),pipe.defaultBlockState());
        level.setBlockAndUpdate(base.above(2),pump.defaultBlockState());
        try {
            var be=level.getBlockEntity(base.above(2));
            var type=be.getClass();
            type.getMethod("findDeposit").invoke(be);
            if (!base.equals(type.getField("deposit").get(be))) throw new AssertionError("Pump missed deposit");
            type.getField("miningRate").setInt(be, 16);
            type.getMethod("process").invoke(be);
            var tank=type.getField("tank").get(be);
            if ((int)tank.getClass().getMethod("getFluidAmount").invoke(tank)!=16) throw new AssertionError("Tank did not fill");
            level.removeBlock(base,false);
            type.getMethod("process").invoke(be);
            if ((int)tank.getClass().getMethod("getFluidAmount").invoke(tank)!=16) throw new AssertionError("Phantom pumping");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        // Two separate launches in the same flat GameTest world. Keep the fixture
        // outside the structure that the framework clears between test runs.
        String phase = System.getenv("STRATO_OIL_PHASE");
        if (phase != null) {
            var savedPos = new BlockPos(72, 90, 72);
            var other = level.getChunkAt(savedPos);
            if ("create".equals(phase)) {
                if (amount != 1) throw new AssertionError("Expected configured maximum 1");
                level.setBlockAndUpdate(savedPos, IslandOil.DEPOSIT.defaultBlockState());
                if (CommunityOil.reserves(other) != 1) throw new AssertionError("Missing persistent fixture");
            } else if ("reload".equals(phase)) {
                if (!level.getBlockState(savedPos).is(IslandOil.DEPOSIT) || CommunityOil.reserves(other) != 1)
                    throw new AssertionError("Incorrect reserve after restart");
                checkHammer(level, savedPos, 1);
                level.setBlockAndUpdate(savedPos, Blocks.STONE.defaultBlockState());
                checkHammer(level, savedPos, 0);
            } else throw new AssertionError("Use create or reload");
        }
        helper.succeed();
    }

    private static void checkHammer(ServerLevel level, BlockPos pos, int expected) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "OilTester")) {
            int reported = -1;
            @Override public void displayClientMessage(Component message, boolean overlay) {
                if (overlay && message.getContents() instanceof TranslatableContents text
                        && text.getKey().equals("tfmg.oil_hammer.reserves"))
                    reported = Integer.parseInt(text.getArgs()[0].toString());
            }
        };
        var hammer = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("tfmg:oil_hammer")).orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer.getDefaultInstance());
        hammer.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false)));
        if (player.reported != expected) throw new AssertionError("Hammer reported " + player.reported);
    }

    // The optional mod is supplied in run-gametest/mods only.
    private static void checkGrid(Object scanner, boolean expected) {
        try {
            scanner.getClass().getMethod("findDeposits").invoke(scanner);
            boolean[][] grid = (boolean[][]) scanner.getClass().getField("grid").get(scanner);
            if (grid[3][3] != expected) throw new AssertionError("Incorrect scanner center");
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }
}
