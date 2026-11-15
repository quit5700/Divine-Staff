package cn.quit5700.divinestaff;

import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;

public final class RedYarnItem extends Item {
    public RedYarnItem(Properties properties){super(properties);}
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
    @Override public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player){return false;}
}
