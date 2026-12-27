package cn.quit5700.divinestaff;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.nio.file.Files;
import java.util.UUID;

public class PetLocatorGameTests {
    @GameTest
    public void saddleOwnerPersistenceAndBothTeleports(GameTestHelper h) throws Exception {
        var player = h.makeMockServerPlayerInLevel();
        var stranger = h.makeMockServerPlayerInLevel();
        stranger.setUUID(UUID.randomUUID());
        var pig = h.spawn(EntityTypes.PIG, 0, 2, 0);
        var strider = h.spawn(EntityTypes.STRIDER, 1, 2, 1);
        BlockPos worldPad = h.absolutePos(new BlockPos(0, 1, 0));
        h.runBeforeTestEnd(player::discard);
        h.runBeforeTestEnd(stranger::discard);
        for (int x = -7; x <= 15; x++) for (int z = -5; z <= 5; z++) {
            h.getLevel().setBlockAndUpdate(worldPad.offset(x, 0, z), Blocks.STONE.defaultBlockState());
            for (int y = 1; y <= 3; y++)
                h.getLevel().setBlockAndUpdate(worldPad.offset(x, y, z), Blocks.AIR.defaultBlockState());
        }
        player.setPos(pig.position().add(5, 0, 0));
        stranger.setPos(pig.position().add(0, 0, 3));
        var directory = Files.createTempDirectory("divine-staff-locator-");
        var file = directory.resolve("pets.json");
        try {
            var store = new PetLocator.Store(file);
            h.assertValueEqual(store.register(player, pig), "needs_saddle", "unsaddled pig rejected");
            pig.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
            strider.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
            h.assertValueEqual(store.register(player, pig), "registered", "saddled pig can be registered");
            h.assertValueEqual(store.register(player, strider), "registered", "saddled strider can be registered");
            h.assertValueEqual(store.register(stranger, pig), "registered", "unowned mount can be recorded by another player");
            var reopened = new PetLocator.Store(file);
            h.assertValueEqual(reopened.forPlayer(player).size(), 2, "both animals survive a storage reload");
            h.assertValueEqual(reopened.forPlayer(stranger).size(), 1, "second user sees only their own registration");
            h.assertValueEqual(reopened.move(player, pig.getUUID(), false), "arrived", "visit original pig");
            h.assertTrue(player.distanceToSqr(pig) < 20, "visit reaches safe point near pig");
            player.setPos(pig.position().add(9, 0, 0));
            h.assertValueEqual(reopened.move(player, pig.getUUID(), true), "recalled", "recall original pig");
            h.assertTrue(player.distanceToSqr(pig) < 20, "recall moves original pig near owner");
            reopened.removeDead(pig.getUUID());
            h.assertValueEqual(reopened.move(player, pig.getUUID(), true), "gone", "confirmed death is distinct from unloaded");
            h.assertValueEqual(reopened.forPlayer(player).size(), 1, "dead pig removed from original user's list");
            h.assertTrue(reopened.forPlayer(stranger).isEmpty(), "dead pig removed from all lists");
            h.assertValueEqual(new PetLocator.Store(file).move(player, pig.getUUID(), false), "gone", "death survives reload");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
        h.succeed();
    }
}
