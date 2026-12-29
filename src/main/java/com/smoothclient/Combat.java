package com.smoothclient;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Remembers your last hit. Only reads information; never attacks for you. */
public class Combat {
    static LivingEntity target;
    static long lastHit;
    static int combo;
    static double reach;

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity living) {
                if (living != target || System.currentTimeMillis() - lastHit > 3000) combo = 0;
                target = living;
                lastHit = System.currentTimeMillis();
                combo++;
                reach = Math.sqrt(living.getBoundingBox().distanceToSqr(player.getEyePosition()));
            }
            return InteractionResult.PASS;
        });
    }

    static boolean recent() {
        return target != null && System.currentTimeMillis() - lastHit < 3000;
    }
}
