package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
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
public record ScannerMode(int flags, int salt, int percent, int fog, int height, int motion) implements CustomPacketPayload {
    private static final Type<ScannerMode> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("strato", "scanner_mode"));
    private static final StreamCodec<ByteBuf, ScannerMode> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ScannerMode::flags,
                    ByteBufCodecs.INT, ScannerMode::salt, ByteBufCodecs.VAR_INT, ScannerMode::percent,
                    ByteBufCodecs.VAR_INT, ScannerMode::fog, ByteBufCodecs.INT, ScannerMode::height,
                    ByteBufCodecs.INT, ScannerMode::motion, ScannerMode::new);
    private static volatile ScannerMode current = new ScannerMode(0, 0, 0, 0, 8, 100 | (24 << 10));

    public static ScannerMode current() { return current; }

    private static final int ISLANDS_FLAG = 1, SKY_FLAG = 2, OIL_FLAG = 4;
    public boolean islands() { return (flags & ISLANDS_FLAG) != 0; }
    public static boolean clearSky() { return (current.flags & SKY_FLAG) != 0; }
    public static boolean oil() { return (current.flags & OIL_FLAG) != 0; }

    public static boolean enabled() { return current.islands(); }

    @Override public Type<ScannerMode> type() { return TYPE; }

    public static void register(IEventBus bus) {
        bus.addListener(ScannerMode::registerPayload);
        NeoForge.EVENT_BUS.addListener(ScannerMode::onLogin);
    }

    private static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("4").playToClient(TYPE, CODEC, (packet, context) -> current = packet);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var world = player.serverLevel().getServer().overworld();
            boolean islands = FrontierWorlds.terrainOf(world.getChunkSource().randomState()) != null;
            int flags = islands ? ISLANDS_FLAG : 0;
            if (islands && ActiveSettings.get().enabled(CLEAR_SKY)) flags |= SKY_FLAG;
            if (islands && ActiveSettings.get().enabled(ISLAND_OIL)) flags |= OIL_FLAG;
            PacketDistributor.sendToPlayer(player, new ScannerMode(flags,
                    islands ? VoidFloor.salt(world) : 0, VoidFloor.percent(), (int) ActiveSettings.get().get(DEPTH_FOG),
                    (int) ActiveSettings.get().get(FOG_HEIGHT), (int) ActiveSettings.get().get(FOG_SPEED)
                    | ((int) ActiveSettings.get().get(FOG_QUALITY) << 10)));
        }
    }
}
