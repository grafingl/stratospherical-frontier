package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Shared by the sky renderer and optional TFMG scanner. Keep the existing packet ID. */
public record ScannerMode(boolean islands) implements CustomPacketPayload {
    private static final Type<ScannerMode> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("strato", "scanner_mode"));
    private static final StreamCodec<ByteBuf, ScannerMode> CODEC =
            ByteBufCodecs.BOOL.map(ScannerMode::new, ScannerMode::islands);
    private static volatile boolean enabled;

    public static boolean enabled() { return enabled; }

    @Override public Type<ScannerMode> type() { return TYPE; }

    public static void register(IEventBus bus) {
        bus.addListener(ScannerMode::registerPayload);
        NeoForge.EVENT_BUS.addListener(ScannerMode::onLogin);
    }

    private static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (packet, context) -> enabled = packet.islands());
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new ScannerMode(FrontierWorlds.terrainOf(
                    player.serverLevel().getServer().overworld().getChunkSource().randomState()) != null));
        }
    }
}
