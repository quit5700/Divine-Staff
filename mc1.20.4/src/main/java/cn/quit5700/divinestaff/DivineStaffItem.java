package cn.quit5700.divinestaff;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DivineStaffItem extends Item {
    static final long MODE_SWITCH_COOLDOWN_TICKS = 5L;
    private static final ConcurrentHashMap<UUID, Long> MODE_SWITCH_AT = new ConcurrentHashMap<>();
    public DivineStaffItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResultHolder.success(staff);
        if (player.isShiftKeyDown()) {
            DivineStaffNetworking.open((ServerPlayer) player, hand);
        } else {
            long now = level.getGameTime();
            long last = MODE_SWITCH_AT.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
            if (now - last < MODE_SWITCH_COOLDOWN_TICKS) return InteractionResultHolder.success(staff);
            MODE_SWITCH_AT.put(player.getUUID(), now);
            DivineStaffData.cycle(staff);
            int selected = DivineStaffData.selected(staff) + 1;
            Component modeName = Component.translatable("message.divine_staff.mode_selected", selected);
            ItemStack template = DivineStaffData.selectedTemplate(staff);
            if (!template.isEmpty()) modeName = modeName.copy().append(" ").append(template.getHoverName());
            player.displayClientMessage(modeName, true);
        }
        return InteractionResultHolder.success(staff);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        return false;
    }
}
