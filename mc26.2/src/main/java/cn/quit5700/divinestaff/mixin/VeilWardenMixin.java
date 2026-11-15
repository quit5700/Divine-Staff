package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
@Mixin(Warden.class)
abstract class VeilWardenMixin {
    @Inject(method="canTargetEntity", at=@At("HEAD"), cancellable=true)
    private void veil$warden(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (VeilProtection.ignores(target)) cir.setReturnValue(false);
    }
}
