package com.Apothic0n.StratosphericalExpansion.frontier.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;

/** Keep the vanilla packets used by 2.0. Only recognise our exact burst patterns. */
public enum FallBurst {
    SPRAY(9,.65,.48,.018,-.35), SPLASH(12,.43,.18,.06,0),
    COOLING(8,.35,.3,.025,0), TIP(4,.2,.1,.02,0);

    private final int count;
    private final double width, height, speed, offset;

    FallBurst(int count, double width, double height, double speed, double offset) {
        this.count=count;
        this.width=width;
        this.height=height;
        this.speed=speed;
        this.offset=offset;
    }

    void send(ServerLevel level, BlockPos pos, ParticleOptions type) {
        level.sendParticles(type,pos.getX()+.5,pos.getY()+offset,pos.getZ()+.5,count,width,height,width,speed);
    }

    public boolean matches(ClientboundLevelParticlesPacket packet) {
        return !packet.isOverrideLimiter() && matches(packet.getCount(),packet.getX(),packet.getY(),packet.getZ(),
                packet.getXDist(),packet.getYDist(),packet.getZDist(),packet.getMaxSpeed());
    }

    boolean matches(int n,double x,double y,double z,float dx,float dy,float dz,float velocity) {
        return count==n && dx==(float)width && dz==dx && dy==(float)height && velocity==(float)speed
                && x-Math.floor(x)==.5 && z-Math.floor(z)==.5 && Math.abs(y-offset-Math.rint(y-offset))<1e-6;
    }
}
