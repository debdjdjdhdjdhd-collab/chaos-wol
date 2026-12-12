package com.chaos.wolf;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Random;

public class WolfExecutioner implements ModInitializer {
    private static final Random RNG = new Random();

    // Body parts: {item, naam}
    private static final Object[][] PARTS = {
        {Items.ROTTEN_FLESH, "Torn Arm"},
        {Items.ROTTEN_FLESH, "Torn Leg"},
        {Items.ROTTEN_FLESH, "Stomach"},
        {Items.BONE, "Rib Bone"},
        {Items.BONE, "Spine"},
        {Items.SPIDER_EYE, "Eyeball"},
        {Items.BEEF, "Raw Chunk"}
    };

    @Override
    public void onInitialize() {
        // Hit karo -> wolf pounce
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
                wolf.requestTeleport(victim.getX() + 1, victim.getY(), victim.getZ());
                wolf.setTarget(victim);
                wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 6));
                wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 3));
                // Wolf upar uchhalta hai (rear-up / pounce jaisa)
                wolf.addVelocity(0, 0.6, 0);
                wolf.velocityModified = true;
                sw.playSound(null, wolf.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.NEUTRAL, 1f, 1.5f);
                // Hit par halka blood
                bloodBurst(sw, victim, 15);
            }
            player.sendMessage(Text.literal("§c🐺 WOLF ATTACK!"), true);
            return ActionResult.PASS;
        });

        // Mob mara -> blood + body parts + head
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity.getEntityWorld() instanceof ServerWorld sw)) return;
            if (entity instanceof PlayerEntity) return;
            if (!(source.getAttacker() instanceof WolfEntity wolf) || !wolf.isTamed()) return;

            bloodBurst(sw, entity, 120);
            sw.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, entity.getX(), entity.getY() + 1, entity.getZ(), 15, 0.4, 0.5, 0.4, 0.1);
            sw.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.NEUTRAL, 1f, 1.2f);
            sw.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.NEUTRAL, 2f, 0.6f);

            // Body parts zameen pe gire (random direction mein ud ke)
            int count = 5 + RNG.nextInt(3);
            for (int i = 0; i < count; i++) {
                Object[] p = PARTS[RNG.nextInt(PARTS.length)];
                ItemStack part = new ItemStack((Item) p[0]);
                part.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§4" + entity.getName().getString() + " " + p[1]));
                ItemEntity ie = new ItemEntity(sw, entity.getX(), entity.getY() + 1, entity.getZ(), part,
                    (RNG.nextDouble() - 0.5) * 0.5, 0.25 + RNG.nextDouble() * 0.2, (RNG.nextDouble() - 0.5) * 0.5);
                sw.spawnEntity(ie);
            }

            entity.dropStack(sw, headFor(entity));
        });
    }

    private static void bloodBurst(ServerWorld sw, LivingEntity e, int count) {
        sw.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.getDefaultState()),
            e.getX(), e.getY() + e.getHeight() / 2, e.getZ(), count, 0.4, 0.5, 0.4, 0.15);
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

        ItemStack trophy = new ItemStack(Items.PLAYER_HEAD);
        trophy.set(DataComponentTypes.CUSTOM_NAME,
            Text.literal("§c" + e.getName().getString() + " Head §7(Wolf Trophy)"));
        return trophy;
    }
}
