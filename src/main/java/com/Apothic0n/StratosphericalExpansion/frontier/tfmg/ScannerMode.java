package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.Apothic0n.StratosphericalExpansion.frontier.world.VoidFloor;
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

/** Server settings shared by the sky, falling liquids and optional TFMG scanner. */
public record ScannerMode(boolean islands, int salt, int percent) implements CustomPacketPayload {
    private static final Type<ScannerMode> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("strato", "scanner_mode"));
    private static final StreamCodec<ByteBuf, ScannerMode> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, ScannerMode::islands,
                    ByteBufCodecs.INT, ScannerMode::salt, ByteBufCodecs.VAR_INT, ScannerMode::percent, ScannerMode::new);
    private static volatile ScannerMode current = new ScannerMode(false, 0, 0);

    public static ScannerMode current() { return current; }

    public static boolean enabled() { return current.islands(); }

    @Override public Type<ScannerMode> type() { return TYPE; }

    public static void register(IEventBus bus) {
        bus.addListener(ScannerMode::registerPayload);
        NeoForge.EVENT_BUS.addListener(ScannerMode::onLogin);
    }

    private static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC, (packet, context) -> current = packet);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var world = player.serverLevel().getServer().overworld();
            boolean islands = FrontierWorlds.terrainOf(world.getChunkSource().randomState()) != null;
            PacketDistributor.sendToPlayer(player, new ScannerMode(islands,
                    islands ? VoidFloor.salt(world) : 0, VoidFloor.percent()));
        }
    }
}
