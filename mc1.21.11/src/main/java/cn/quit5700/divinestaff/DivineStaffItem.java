package cn.quit5700.divinestaff;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DivineStaffItem extends Item {
    static final long MODE_SWITCH_COOLDOWN_TICKS = 5L;
    private static final ConcurrentHashMap<UUID, Long> MODE_SWITCH_AT = new ConcurrentHashMap<>();
    public DivineStaffItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            DivineStaffNetworking.open((ServerPlayer) player, hand);
        } else {
            long now = level.getGameTime();
            long last = MODE_SWITCH_AT.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
            if (now - last < MODE_SWITCH_COOLDOWN_TICKS) return InteractionResult.SUCCESS;
            MODE_SWITCH_AT.put(player.getUUID(), now);
            DivineStaffData.cycle(staff);
            int selected = DivineStaffData.selected(staff) + 1;
            Component modeName = Component.translatable("message.divine_staff.mode_selected", selected);
            ItemStack template = DivineStaffData.selectedTemplate(staff);
            if (!template.isEmpty()) modeName = modeName.copy().append(" ").append(template.getHoverName());
            player.displayClientMessage(modeName, true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, net.minecraft.core.BlockPos pos,
                                   net.minecraft.world.entity.LivingEntity entity) {
        return false;
    }
}
