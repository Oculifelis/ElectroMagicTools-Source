package com.electromagictools.item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Energy Ball focus's ball of lightning, run as server-side state and particles rather than an entity: it
 * flies until it hits a block, then sits there for three seconds dealing {@code 8 - distance} magic damage to
 * every creature within eight blocks (the original's numbers). Unlike the original it spares its caster.
 * Balls in flight are not saved; they last a few seconds at most.
 */
public final class EnergyBalls {
    private static final double SPEED = 1.0;
    private static final int FLIGHT_TICKS = 100;
    private static final int STUCK_TICKS = 60;
    private static final double RADIUS = 8;

    private static final List<Ball> BALLS = new ArrayList<>();

    private static final class Ball {
        final ServerLevel level;
        final UUID caster;
        Vec3 pos;
        final Vec3 velocity;
        int age;
        int stuck = -1;

        Ball(ServerLevel level, UUID caster, Vec3 pos, Vec3 velocity) {
            this.level = level;
            this.caster = caster;
            this.pos = pos;
            this.velocity = velocity;
        }
    }

    private EnergyBalls() {
    }

    static void launch(ServerLevel level, Player player) {
        launch(level, player.getUUID(), player.getEyePosition(), player.getLookAngle());
    }

    /** Throws a ball from {@code from} along {@code direction}; it spares {@code caster}. Used by the Energy Ball spell effect. */
    public static void launch(ServerLevel level, UUID caster, Vec3 from, Vec3 direction) {
        BALLS.add(new Ball(level, caster, from, direction.normalize().scale(SPEED)));
        level.playSound(null, net.minecraft.core.BlockPos.containing(from), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4f, 1.8f);
    }

    public static void tick(LevelTickEvent.Post event) {
        if (BALLS.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (Iterator<Ball> it = BALLS.iterator(); it.hasNext(); ) {
            Ball ball = it.next();
            if (ball.level != level) {
                continue;
            }
            if (ball.stuck < 0) {
                Vec3 next = ball.pos.add(ball.velocity);
                HitResult hit = level.clip(new ClipContext(ball.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity) null));
                if (hit.getType() != HitResult.Type.MISS) {
                    ball.pos = hit.getLocation();
                    ball.stuck = 0;
                } else {
                    ball.pos = next;
                }
                if (++ball.age > FLIGHT_TICKS || !level.isLoaded(net.minecraft.core.BlockPos.containing(ball.pos))) {
                    it.remove();
                    continue;
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ball.pos.x, ball.pos.y, ball.pos.z, 4, 0.15, 0.15, 0.15, 0.05);
                continue;
            }
            if (ball.stuck++ >= STUCK_TICKS) {
                it.remove();
                continue;
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ball.pos.x, ball.pos.y, ball.pos.z, 8, 0.4, 0.4, 0.4, 0.2);
            if (ball.stuck % 10 != 0) {
                continue;
            }
            level.playSound(null, net.minecraft.core.BlockPos.containing(ball.pos), SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.6f, 0.5f);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(ball.pos, ball.pos).inflate(RADIUS),
                    e -> e.isAlive() && !e.getUUID().equals(ball.caster))) {
                double dist = e.position().distanceTo(ball.pos);
                if (dist <= RADIUS) {
                    e.hurtServer(level, level.damageSources().magic(), (float) (RADIUS - dist));
                    Vec3 mid = e.getBoundingBox().getCenter();
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mid.x, mid.y, mid.z, 6, 0.2, 0.3, 0.2, 0.1);
                }
            }
        }
    }
}
