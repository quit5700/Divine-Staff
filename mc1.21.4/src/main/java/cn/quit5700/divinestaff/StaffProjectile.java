package cn.quit5700.divinestaff;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;

public final class StaffProjectile extends ThrowableItemProjectile {
    public StaffProjectile(EntityType<? extends StaffProjectile> type, Level level) { super(type, level); }
    public StaffProjectile(LivingEntity owner, Level level, ItemStack stack) {
        super(DivineStaffEntities.STAFF_PROJECTILE, owner, level, stack.copyWithCount(1));
    }

    @Override protected Item getDefaultItem() { return Items.STONE; }

    @Override protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server) {
            hit.getEntity().hurtServer(server, damageSources().thrown(this, getOwner()), 6.0F);
        }
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            if (getItem().is(Items.WATER_BUCKET) || getItem().is(Items.LAVA_BUCKET)) {
                BlockPos pos = hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : blockPosition();
                if (getOwner() instanceof net.minecraft.world.entity.player.Player owner
                        && server.mayInteract(owner, pos) && server.getBlockState(pos).canBeReplaced()) {
                    server.setBlockAndUpdate(pos, getItem().is(Items.LAVA_BUCKET)
                            ? net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()
                            : net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
                }
                discard();
                return;
            }
            ItemStack drop = getItem().copyWithCount(1);
            spawnAtLocation(server, drop);
            discard();
        }
    }
}
