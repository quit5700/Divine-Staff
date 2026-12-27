package cn.quit5700.divinestaff;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ModeGapRegressionTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(net.minecraft.data.registries.VanillaRegistries.createWorldLookup()).forEach(net.minecraft.core.component.DataComponentInitializers.PendingComponents::apply); }
    private ItemStack staff() { return new ItemStack(Items.STICK); }

    @Test void quickCycleSkipsEmptyModesAndWrapsWithoutChangingTheirIndices() {
        ItemStack staff = staff();
        DivineStaffData.lockTemplate(staff, 0, new ItemStack(Items.ARROW));
        DivineStaffData.addMode(staff);
        DivineStaffData.cycle(staff);
        assertEquals(0, DivineStaffData.selected(staff));
        DivineStaffData.select(staff, 1);
        DivineStaffData.cycle(staff);
        assertEquals(0, DivineStaffData.selected(staff));
        DivineStaffData.lockTemplate(staff, 1, new ItemStack(Items.SNOWBALL));
        DivineStaffData.addMode(staff);
        DivineStaffData.cycle(staff);
        assertEquals(1, DivineStaffData.selected(staff));
        DivineStaffData.cycle(staff);
        assertEquals(0, DivineStaffData.selected(staff));
        assertEquals(3, DivineStaffData.modes(staff).size());
        assertTrue(DivineStaffData.modes(staff).get(2).isEmpty());
    }

    @Test void allEmptyQuickCycleKeepsSelectionAndSettingsCanStillSelectEmpty() {
        ItemStack staff = staff();
        ListTag encoded = new ListTag();
        encoded.add(new CompoundTag()); encoded.add(new CompoundTag());
        CustomData.update(DataComponents.CUSTOM_DATA, staff, outer -> {
            CompoundTag root = new CompoundTag(); root.put("Modes", encoded); root.putInt("Selected", 1); outer.put("DivineStaff", root);
        });
        DivineStaffData.cycle(staff);
        assertEquals(1, DivineStaffData.selected(staff));
        DivineStaffData.select(staff, 0);
        assertEquals(0, DivineStaffData.selected(staff));
        assertEquals(2, DivineStaffData.modes(staff).size());
    }

    @Test void initialEmptyModeCannotBeSkipped() {
        ItemStack staff = staff();
        assertFalse(DivineStaffData.addMode(staff));
        assertEquals(1, DivineStaffData.modes(staff).size());
    }

    @Test void switchingBackToFilledModeCannotBypassAnEmptyMode() {
        ItemStack staff = staff();
        assertTrue(DivineStaffData.lockTemplate(staff, 0, new ItemStack(Items.ARROW, 12)));
        assertTrue(DivineStaffData.addMode(staff));
        DivineStaffData.select(staff, 0);
        assertFalse(DivineStaffData.addMode(staff));
        assertEquals(2, DivineStaffData.modes(staff).size());
        assertEquals(1, DivineStaffData.modes(staff).get(0).getCount());
        assertTrue(DivineStaffData.modes(staff).get(1).isEmpty());
    }

    @Test void repeatedAddRequestsNeverCreateAdditionalEmptyModes() {
        ItemStack staff = staff();
        DivineStaffData.lockTemplate(staff, 0, new ItemStack(Items.ARROW));
        assertTrue(DivineStaffData.addMode(staff));
        for (int i = 0; i < 20; i++) assertFalse(DivineStaffData.addMode(staff));
        assertEquals(2, DivineStaffData.modes(staff).size());
    }

    @Test void fillingPendingModeAllowsExactlyOneNewModeAndPreservesSavedData() {
        ItemStack staff = staff();
        DivineStaffData.lockTemplate(staff, 0, new ItemStack(Items.ARROW));
        DivineStaffData.addMode(staff);
        DivineStaffData.lockTemplate(staff, 1, new ItemStack(Items.SNOWBALL));
        ItemStack reloaded = staff.copy();
        assertTrue(DivineStaffData.addMode(reloaded));
        assertFalse(DivineStaffData.addMode(reloaded));
        assertEquals(3, DivineStaffData.modes(reloaded).size());
        assertTrue(DivineStaffData.modes(reloaded).get(0).is(Items.ARROW));
        assertTrue(DivineStaffData.modes(reloaded).get(1).is(Items.SNOWBALL));
        assertEquals(2, DivineStaffData.modes(staff).size());
    }

    @Test void legacyGapsAreNotDeletedOrRenumbered() {
        ItemStack staff = staff();
        ListTag encoded = new ListTag();
        for (ItemStack template : new ItemStack[]{new ItemStack(Items.ARROW), ItemStack.EMPTY, new ItemStack(Items.SNOWBALL), ItemStack.EMPTY}) {
            CompoundTag mode = new CompoundTag();
            if (!template.isEmpty()) mode.store("Stack", ItemStack.CODEC, template);
            encoded.add(mode);
        }
        CustomData.update(DataComponents.CUSTOM_DATA, staff, outer -> {
            CompoundTag root = new CompoundTag(); root.put("Modes", encoded); root.putInt("Selected", 2); outer.put("DivineStaff", root);
        });
        assertFalse(DivineStaffData.addMode(staff));
        assertEquals(4, DivineStaffData.modes(staff).size());
        assertEquals(2, DivineStaffData.selected(staff));
        assertTrue(DivineStaffData.modes(staff).get(2).is(Items.SNOWBALL));
    }

    @Test void thirtyTwoFilledModesRemainTheLimit() {
        ItemStack staff = staff();
        for (int index = 0; index < 32; index++) {
            assertTrue(DivineStaffData.lockTemplate(staff, index, new ItemStack(Items.ARROW)));
            assertEquals(index < 31, DivineStaffData.addMode(staff));
        }
        assertEquals(32, DivineStaffData.modes(staff).size());
    }
}
