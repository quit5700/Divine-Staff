package cn.quit5700.divinestaff;

import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Exercise the actual firing entry and native rocket tick, not a source-text contract. */
public class FireworkGameTests {
    private static ItemStack ammo() {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        stack.set(DataComponents.FIREWORKS, new Fireworks(2, List.of(new FireworkExplosion(
                FireworkExplosion.Shape.SMALL_BALL, IntList.of(0xFF0000), IntList.of(0x00FF00), true, true))));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("fixture rocket"));
        return stack;
    }

    private static ServerPlayer player(GameTestHelper h, GameType mode, boolean gliding, boolean offhand) {
        ServerPlayer connectionPlayer = h.makeMockServerPlayerInLevel();
        ServerPlayer p = (ServerPlayer) h.makeMockServerPlayer(mode);
        p.connection = connectionPlayer.connection;
        h.assertValueEqual(p.isCreative(), mode == GameType.CREATIVE, "fixture has intended game mode");
        p.setPos(h.absoluteVec(new Vec3(1.5, 12, 1.5)));
        p.setXRot(-15); p.setYRot(0);
        p.setOnGround(false);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        ItemStack staff = new ItemStack(DivineStaffMod.DIVINE_STAFF);
        h.assertTrue(DivineStaffData.lockTemplate(staff, 0, ammo()), "firework template saved");
        p.setItemSlot(offhand ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND, staff);
        p.setItemSlot(offhand ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, new ItemStack(Items.STICK));
        p.setDeltaMovement(Vec3.ZERO);
        if (gliding) p.startFallFlying();
        h.assertValueEqual(p.isFallFlying(), gliding, "fixture has intended gliding state");
        h.runBeforeTestEnd(() -> { p.discard(); connectionPlayer.discard(); });
        return p;
    }

    private static List<FireworkRocketEntity> rockets(ServerPlayer p) {
        return p.level().getEntitiesOfClass(FireworkRocketEntity.class, p.getBoundingBox().inflate(32),
                rocket -> rocket.getOwner() == p);
    }

    @GameTest public void survivalGlidingBoostRetainsDataAndCooldown(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL, true, false);
        p.getInventory().setItem(1, ammo().copyWithCount(3));
        p.getInventory().setItem(2, new ItemStack(Items.FIREWORK_ROCKET, 5));
        DivineStaffFiring.fire(p, 1);
        var fired = rockets(p);
        h.assertValueEqual(fired.size(), 1, "one native rocket spawned");
        FireworkRocketEntity rocket = fired.getFirst();
        h.assertTrue(ItemStack.isSameItemSameComponents(rocket.getItem(), ammo()), "flight duration, stars and name preserved");
        rocket.tick();
        h.assertTrue(p.getDeltaMovement().dot(p.getLookAngle()) > 0.1, "gliding player receives native firework thrust");
        h.assertTrue(rocket.position().distanceTo(p.position()) < 2, "boost rocket follows its player");
        h.assertValueEqual(p.getInventory().getItem(1).getCount(), 2, "one matching rocket consumed");
        h.assertValueEqual(p.getInventory().getItem(2).getCount(), 5, "different rocket components untouched");
        h.assertTrue(ItemStack.isSameItemSameComponents(DivineStaffData.selectedTemplate(p.getMainHandItem()), ammo()), "template retained");
        DivineStaffFiring.fire(p, 1);
        h.assertValueEqual(rockets(p).size(), 1, "cooldown prevents duplicate boost");
        rocket.discard(); h.succeed();
    }

    @GameTest public void equippedOnGroundKeepsFreeShot(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL, false, false);
        p.setOnGround(true);
        p.getInventory().setItem(1, ammo().copyWithCount(2));
        DivineStaffFiring.fire(p, 1);
        var fired = rockets(p);
        h.assertValueEqual(fired.size(), 1, "ordinary firework spawned");
        FireworkRocketEntity rocket = fired.getFirst();
        h.assertTrue(rocket.isShotAtAngle(), "non-gliding firework keeps directional shot mode");
        h.assertTrue(rocket.getDeltaMovement().dot(p.getLookAngle()) > 2.9, "ordinary shot keeps its forward speed");
        rocket.tick();
        h.assertTrue(p.getDeltaMovement().lengthSqr() < 1.0E-12, "wearing elytra alone does not launch the player");
        h.assertFalse(p.isFallFlying(), "staff does not force gliding");
        h.assertValueEqual(p.getInventory().getItem(1).getCount(), 1, "ordinary shot consumes one rocket");
        rocket.discard(); h.succeed();
    }

    @GameTest public void creativeGlidingOffhandBurstNeedsNoAmmo(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.CREATIVE, true, true);
        DivineStaffFiring.fire(p, 3);
        var fired = rockets(p);
        h.assertValueEqual(fired.size(), 3, "creative offhand keeps original three-shot count without ammo");
        for (var rocket : fired) {
            h.assertTrue(ItemStack.isSameItemSameComponents(rocket.getItem(), ammo()), "each creative booster retains components");
            rocket.tick();
        }
        h.assertTrue(p.getDeltaMovement().dot(p.getLookAngle()) > 0.1, "offhand creative gliding boosts player");
        h.assertTrue(ItemStack.isSameItemSameComponents(DivineStaffData.selectedTemplate(p.getOffhandItem()), ammo()), "offhand template retained");
        fired.forEach(FireworkRocketEntity::discard); h.succeed();
    }

    @GameTest public void survivalBurstLimitedByMatchingAmmo(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL, true, false);
        p.getInventory().setItem(1, ammo());
        DivineStaffFiring.fire(p, 3);
        var fired = rockets(p);
        h.assertValueEqual(fired.size(), 1, "three-shot request limited by one available matching rocket");
        fired.getFirst().tick();
        h.assertTrue(p.getDeltaMovement().dot(p.getLookAngle()) > 0.1, "limited burst still boosts");
        h.assertTrue(p.getInventory().getItem(1).isEmpty(), "exact available rocket consumed");
        fired.forEach(FireworkRocketEntity::discard); h.succeed();
    }

    @GameTest public void missingMatchingAmmoDoesNotBoost(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL, true, false);
        p.getInventory().setItem(1, new ItemStack(Items.FIREWORK_ROCKET, 5));
        DivineStaffFiring.fire(p, 1);
        h.assertTrue(rockets(p).isEmpty(), "different rocket properties cannot replace matching ammunition");
        h.assertTrue(p.getDeltaMovement().lengthSqr() < 1.0E-12, "missing ammunition cannot boost");
        h.assertValueEqual(p.getInventory().getItem(1).getCount(), 5, "unmatched ammunition retained");
        h.succeed();
    }
}
