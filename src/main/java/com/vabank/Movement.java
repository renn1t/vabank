package com.vabank;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Вода = камешек, лава = перемотка. */
public final class Movement {
    private Movement() {}

    private static final double LAVA_REWIND_CHANCE = 0.35;

    private static final Set<UUID> inWater = new HashSet<>();
    private static final Set<UUID> inLava = new HashSet<>();
    private static final Map<UUID, Vec3d> lastSafe = new HashMap<>();
    private static final Map<UUID, Integer> cooldown = new HashMap<>();

    public static void tick(MinecraftServer server) {
        int now = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            UUID id = p.getUuid();

            boolean water = p.isTouchingWater();
            boolean lava = p.isInLava();

            if (water) {
                if (inWater.add(id)) skip(p, now);
            } else {
                inWater.remove(id);
            }

            if (lava) {
                if (inLava.add(id)) rewind(p);
            } else {
                inLava.remove(id);
            }

            if (!water && !lava && p.isOnGround()) lastSafe.put(id, p.getPos());
        }
    }

    private static void skip(ServerPlayerEntity p, int now) {
        if (p.isSneaking()) return; // присел = плывёшь нормально
        Integer last = cooldown.get(p.getUuid());
        if (last != null && now - last < 30) return;
        cooldown.put(p.getUuid(), now);

        int m = OddsManager.roll(p);
        if (m == 0) {
            p.sendMessage(Text.literal("§9Камешек x0... булька."), true);
            return;
        }
        Vec3d look = p.getRotationVec(1.0f);
        Vec3d h = new Vec3d(look.x, 0, look.z);
        h = h.lengthSquared() < 1.0E-4 ? new Vec3d(0, 0, 1) : h.normalize();

        double speed = Math.min(0.25 + m * 0.02, 3.0);
        double up = m >= 1000 ? 3.0 : (m >= 100 ? 1.2 : 0.45);

        p.setVelocity(h.x * speed, up, h.z * speed);
        p.velocityModified = true;
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
        if (m >= 100) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300));
        p.sendMessage(Text.literal("§bКамешек §l x" + m), true);
    }

    private static void rewind(ServerPlayerEntity p) {
        Vec3d pos = lastSafe.get(p.getUuid());
        if (pos != null && ThreadLocalRandom.current().nextDouble() < LAVA_REWIND_CHANCE) {
            p.requestTeleport(pos.x, pos.y, pos.z);
            p.extinguish();
            p.setFireTicks(0);
            p.fallDistance = 0;
            p.sendMessage(Text.literal("§aПеремотка! Лава тебя выплюнула"), true);
        } else {
            p.sendMessage(Text.literal("§cЛава победила"), true);
        }
    }
}
