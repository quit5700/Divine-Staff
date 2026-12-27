package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.server.level.ServerLevel;
@Mixin(DragonStrafePlayerPhase.class)
abstract class VeilDragonMixin extends AbstractDragonPhaseInstance {
    @org.spongepowered.asm.mixin.Shadow private LivingEntity attackTarget;
    protected VeilDragonMixin(EnderDragon dragon) { super(dragon); }
    @Inject(method="setTarget", at=@At("HEAD"), cancellable=true)
    private void veil$newTarget(LivingEntity target, CallbackInfo ci) {
        if (VeilProtection.ignores(target)) { veil$stop(); ci.cancel(); }
    }
    @Inject(method="doServerTick", at=@At("HEAD"), cancellable=true)
    private void veil$oldTarget(ServerLevel level, CallbackInfo ci) {
        if (VeilProtection.ignores(attackTarget)) { veil$stop(); ci.cancel(); }
    }
    private void veil$stop() {
        attackTarget = null;
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
    }
}
