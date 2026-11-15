package cn.quit5700.divinestaff;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

public final class DivineStaffData {
    public static final int MAX_MODES = 32;
    private static final String ROOT = "DivineStaff";
    private static final String MODES = "Modes";
    private static final String SELECTED = "Selected";

    private DivineStaffData() {}

    public static List<ItemStack> modes(ItemStack staff) {
        CompoundTag root = root(staff);
        ListTag encoded = root.getList(MODES, Tag.TAG_COMPOUND);
        ArrayList<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < encoded.size() && i < MAX_MODES; i++) {
            Tag stackTag = encoded.getCompound(i).get("Stack");
            result.add(stackTag == null ? ItemStack.EMPTY
                    : ItemStack.CODEC.parse(StaffRegistryContext.ops(), stackTag).result().orElse(ItemStack.EMPTY));
        }
        if (result.isEmpty()) result.add(ItemStack.EMPTY);
        return result;
    }

    public static int selected(ItemStack staff) {
        List<ItemStack> modes = modes(staff);
        return Math.clamp(root(staff).getInt(SELECTED), 0, modes.size() - 1);
    }

    public static ItemStack selectedTemplate(ItemStack staff) {
        return modes(staff).get(selected(staff));
    }

    public static void select(ItemStack staff, int index) {
        write(staff, modes(staff), Math.clamp(index, 0, modes(staff).size() - 1));
    }

    public static void cycle(ItemStack staff) {
        List<ItemStack> modes = modes(staff);
        int current = selected(staff);
        for (int offset = 1; offset <= modes.size(); offset++) {
            int next = (current + offset) % modes.size();
            if (!modes.get(next).isEmpty()) {
                if (next != current) write(staff, modes, next);
                return;
            }
        }
    }

    public static boolean addMode(ItemStack staff) {
        List<ItemStack> modes = modes(staff);
        if (modes.size() >= MAX_MODES || firstEmptyMode(modes) >= 0) return false;
        modes.add(ItemStack.EMPTY);
        write(staff, modes, selected(staff));
        return true;
    }

    public static boolean deleteEmptyMode(ItemStack staff, int index) {
        List<ItemStack> modes = modes(staff);
        if (index <= 0 || index >= modes.size() || !modes.get(index).isEmpty()) return false;
        modes.remove(index);
        write(staff, modes, Math.min(selected(staff), modes.size() - 1));
        return true;
    }

    public static boolean lockTemplate(ItemStack staff, int index, ItemStack template) {
        List<ItemStack> modes = modes(staff);
        if (index < 0 || index >= modes.size() || !modes.get(index).isEmpty() || template.isEmpty()) return false;
        modes.set(index, template.copyWithCount(1));
        write(staff, modes, selected(staff));
        return true;
    }

    public static int firstEmptyMode(List<ItemStack> modes) {
        for (int i = 0; i < modes.size(); i++) if (modes.get(i).isEmpty()) return i;
        return -1;
    }
    private static CompoundTag root(ItemStack staff) {
        CustomData data = staff.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getCompound(ROOT);
    }

    private static void write(ItemStack staff, List<ItemStack> modes, int selected) {
        CustomData.update(DataComponents.CUSTOM_DATA, staff, outer -> {
            CompoundTag root = new CompoundTag();
            ListTag list = new ListTag();
            for (ItemStack mode : modes) {
                CompoundTag entry = new CompoundTag();
                if (!mode.isEmpty()) {
                    ItemStack.CODEC.encodeStart(StaffRegistryContext.ops(), mode.copyWithCount(1))
                            .result().ifPresent(tag -> entry.put("Stack", tag));
                }
                list.add(entry);
            }
            root.put(MODES, list);
            root.putInt(SELECTED, Math.clamp(selected, 0, Math.max(0, modes.size() - 1)));
            outer.put(ROOT, root);
        });
    }
}
