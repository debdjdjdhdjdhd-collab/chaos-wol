package com.chaos.wolf;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;

import java.util.List;

public class WolfExecutioner implements ModInitializer {

    @Override
    public void onInitialize() {
        // Player kisi ko bhi hit kare -> uske tamed wolves pounce karte hain
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            if (world.isClient() || !(world instanceof ServerWorld sw)) return ActionResult.PASS;
            if (!(target instanceof LivingEntity victim)) return ActionResult.PASS;
            if (victim instanceof PlayerEntity) return ActionResult.PASS;
            if (victim instanceof TameableEntity t && t.isTamed()) return ActionResult.PASS;

            List<WolfEntity> wolves = sw.getEntitiesByClass(WolfEntity.class,
                new Box(player.getBlockPos()).expand(25),
                w -> w.isTamed() && w.isOwner(player));

            if (wolves.isEmpty()) return ActionResult.PASS;

            for (WolfEntity wolf : wolves) {
                // Wolf seedha mob ke upar teleport (pounce!)
                wolf.requestTeleport(victim.getX() + 1, victim.getY(), victim.getZ());
                wolf.setTarget(victim);
                wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 6));
                wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 3));
                sw.playSound(null, wolf.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.NEUTRAL, 1f, 1.5f);
            }
            player.sendMessage(Text.literal("§c🐺 WOLF ATTACK!"), true);
            return ActionResult.PASS;
        });

        // Wolf se mob mara -> rip apart effect + head drop
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity.getEntityWorld() instanceof ServerWorld sw)) return;
            if (entity instanceof PlayerEntity) return;
            if (!(source.getAttacker() instanceof WolfEntity wolf) || !wolf.isTamed()) return;

            sw.spawnParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.4, 0.5, 0.4, 0.3);
            sw.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, entity.getX(), entity.getY() + 1, entity.getZ(), 15, 0.4, 0.5, 0.4, 0.1);
            sw.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.NEUTRAL, 1f, 1.2f);
            entity.dropStack(sw, headFor(entity));
        });
    }

    private static ItemStack headFor(LivingEntity e) {
        EntityType<?> t = e.getType();
        Item head = null;
        if (t == EntityType.ZOMBIE) head = Items.ZOMBIE_HEAD;
        else if (t == EntityType.SKELETON) head = Items.SKELETON_SKULL;
        else if (t == EntityType.CREEPER) head = Items.CREEPER_HEAD;
        else if (t == EntityType.WITHER_SKELETON) head = Items.WITHER_SKELETON_SKULL;
        else if (t == EntityType.PIGLIN) head = Items.PIGLIN_HEAD;
        else if (t == EntityType.ENDER_DRAGON) head = Items.DRAGON_HEAD;
        if (head != null) return new ItemStack(head);

        // Baaki sab mobs ke liye: naam wala trophy head
        ItemStack trophy = new ItemStack(Items.PLAYER_HEAD);
        trophy.set(DataComponentTypes.CUSTOM_NAME,
            Text.literal("§c" + e.getName().getString() + " Head §7(Wolf Trophy)"));
        return trophy;
    }
}
