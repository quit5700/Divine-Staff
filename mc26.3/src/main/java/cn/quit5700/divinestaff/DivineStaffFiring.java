package cn.quit5700.divinestaff;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.gamerules.GameRules;

public final class DivineStaffFiring {
    private DivineStaffFiring() {}

    public static void fire(ServerPlayer player, int requested) {
        ItemStack staff = player.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF)
                ? player.getMainHandItem() : player.getOffhandItem();
        if (player.getCooldowns().isOnCooldown(staff)) return;
        ItemStack template = DivineStaffData.selectedTemplate(staff);
        if (template.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.divine_staff.empty_mode"));
            return;
        }
        int available = player.isCreative() ? requested : countMatching(player, template);
        int shots = Math.min(requested, available);
        if (shots <= 0) {
            player.sendOverlayMessage(Component.translatable("message.divine_staff.missing_ammo"));
            return;
        }
        ServerLevel level = player.level();
        int fired = 0;
        for (int i = 0; i < shots; i++) {
            float yawOffset = shots == 3 ? (i - 1) * 5.0F : 0.0F;
            if (spawn(level, player, staff, template, yawOffset)) fired++;
        }
        if (fired == 0) return;
        if (!player.isCreative()) consumeMatching(player, template, fired);
        player.getCooldowns().addCooldown(staff, requested == 3 || template.is(Items.TNT) || template.is(Items.LAVA_BUCKET) ? 20 : 5);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static boolean spawn(ServerLevel level, ServerPlayer player, ItemStack staff, ItemStack template, float yawOffset) {
        Projectile projectile;
        if (template.getItem() instanceof ArrowItem arrowItem) {
            AbstractArrow arrow = arrowItem.createArrow(level, template.copyWithCount(1), player, staff);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(3.0D);
            arrow.setCritArrow(true);
            projectile = arrow;
        } else if (template.is(Items.ENDER_PEARL)) {
            projectile = new ThrownEnderpearl(level, player, template.copyWithCount(1));
        } else if (template.is(Items.SPLASH_POTION)) {
            projectile = new ThrownSplashPotion(level, player, template.copyWithCount(1));
        } else if (template.is(Items.LINGERING_POTION)) {
            projectile = new ThrownLingeringPotion(level, player, template.copyWithCount(1));
        } else if (template.is(Items.FIREWORK_ROCKET)) {
            ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!player.onGround() && !player.isPassenger() && !player.isSpectator()
                    && !player.isInWater() && !player.isInLava()
                    && wings.is(Items.ELYTRA) && LivingEntity.canGlideUsing(wings, EquipmentSlot.CHEST)) {
                var booster = new FireworkRocketEntity(level, template.copyWithCount(1), player);
                if (!level.addFreshEntity(booster)) return false;
                if (player.getAbilities().flying) {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
                player.removeEffect(MobEffects.LEVITATION);
                if (!player.isFallFlying()) player.startFallFlying();
                return true;
            }
            FireworkRocketEntity rocket = new FireworkRocketEntity(level, template.copyWithCount(1),
                    player.getX(), player.getEyeY(), player.getZ(), true);
            rocket.setOwner(player);
            projectile = rocket;
        } else if (template.is(Items.WIND_CHARGE)) {
            var look = player.getLookAngle();
            projectile = new WindCharge(player, level, player.getX(), player.getEyeY(), player.getZ());
            projectile.setDeltaMovement(look.scale(3.0D));
        } else if (template.is(Items.TNT) && level.getGameRules().get(GameRules.TNT_EXPLODES)) {
            PrimedTnt tnt = new PrimedTnt(level, player.getX(), player.getEyeY() - 0.1D, player.getZ(), player);
            tnt.setFuse(80);
            ShotDirections.Direction direction = ShotDirections.fromRotation(player.getXRot(), player.getYRot() + yawOffset, 3.0F);
            tnt.setDeltaMovement(direction.x(), direction.y(), direction.z());
            return level.addFreshEntity(tnt);
        } else if (template.is(Items.WATER_BUCKET) || template.is(Items.LAVA_BUCKET)
                || template.getItem() instanceof BlockItem || template.has(DataComponents.EQUIPPABLE)
                || template.has(DataComponents.WEAPON) || template.has(DataComponents.TOOL)) {
            projectile = new StaffProjectile(player, level, template);
        } else {
            return false;
        }
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0F, 3.0F, 0.0F);
        return level.addFreshEntity(projectile);
    }

    private static int countMatching(ServerPlayer player, ItemStack template) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack candidate = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(candidate, template)) count += candidate.getCount();
        }
        return count;
    }

    private static void consumeMatching(ServerPlayer player, ItemStack template, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack candidate = player.getInventory().getItem(i);
            if (!ItemStack.isSameItemSameComponents(candidate, template)) continue;
            int take = Math.min(remaining, candidate.getCount()); candidate.shrink(take); remaining -= take;
        }
        if (template.is(Items.WATER_BUCKET) || template.is(Items.LAVA_BUCKET)) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.BUCKET, amount), net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }
}
