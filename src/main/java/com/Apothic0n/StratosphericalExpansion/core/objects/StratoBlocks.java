package com.Apothic0n.StratosphericalExpansion.core.objects;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import static net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER;

public final class StratoBlocks {
    private StratoBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StratosphericalExpansion.MODID);

    // Stable registry IDs keep existing chunks readable if Numismatics is removed.
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StratosphericalExpansion.MODID);
    public static final DeferredBlock<Block> COIN_ORE = BLOCKS.registerSimpleBlock("coin_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
    public static final DeferredBlock<Block> DEEPSLATE_COIN_ORE = BLOCKS.registerSimpleBlock("deepslate_coin_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));

    public static final DeferredBlock<Block> COMPRESSED_CRUDE = BLOCKS.registerSimpleBlock("compressed_crude",
            BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());

    static {
        ITEMS.registerSimpleBlockItem(COMPRESSED_CRUDE);
        ITEMS.registerSimpleBlockItem(COIN_ORE);
        ITEMS.registerSimpleBlockItem(DEEPSLATE_COIN_ORE);
    }

    public static final DeferredBlock<AmethystVinesBlock> AMETHYST_VINES = BLOCKS.register("amethyst_vines", () ->
            new AmethystVinesBlock(BlockBehaviour.Properties.ofFullCopy(AMETHYST_CLUSTER)
                    .randomTicks().strength(0.2F).noCollission().sound(SoundType.MEDIUM_AMETHYST_BUD)));

    public static final DeferredBlock<AmethystVinesBlock> AMETHYST_VINES_PLANT = BLOCKS.register("amethyst_vines_plant", () ->
            new AmethystVinesBlock(BlockBehaviour.Properties.ofFullCopy(AMETHYST_CLUSTER)
                    .noCollission().strength(0.2F).sound(SoundType.LARGE_AMETHYST_BUD)));

    public static final DeferredBlock<GlowingAmethystBlock> GLOWING_AMETHYST = BLOCKS.register("glowing_amethyst", () ->
            new GlowingAmethystBlock(3, 4, BlockBehaviour.Properties.ofFullCopy(AMETHYST_CLUSTER)
                    .lightLevel(brightness -> {return 11;})));

    public static void fixBlockRenderLayers() {
            ItemBlockRenderTypes.setRenderLayer(AMETHYST_VINES.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AMETHYST_VINES_PLANT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(GLOWING_AMETHYST.get(), RenderType.cutout());
    }
}
