package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
@Mixin(Mob.class)
abstract class VeilMobMixin {
    @Inject(method="asValidTarget", at=@At("HEAD"), cancellable=true)
    private void veil$target(LivingEntity target, CallbackInfoReturnable<LivingEntity> cir) {
        if (VeilProtection.ignores(target)) cir.setReturnValue(null);
    }
    @Inject(method="canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at=@At("HEAD"), cancellable=true)
    private void veil$attack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (VeilProtection.ignores(target)) cir.setReturnValue(false);
    }
    @Inject(method="serverAiStep", at=@At("HEAD"))
    private void veil$forget(CallbackInfo ci) { VeilProtection.clearPursuit((Mob)(Object)this); }
}
