package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.boss.wither.WitherBoss;
@Mixin(WitherBoss.class)
abstract class VeilWitherMixin {
    @Inject(method="getAlternativeTarget", at=@At("RETURN"), cancellable=true)
    private void veil$sideHead(int head, CallbackInfoReturnable<Integer> cir) {
        WitherBoss self = (WitherBoss)(Object)this;
        if (cir.getReturnValueI() != 0 && VeilProtection.ignores(self.level().getEntity(cir.getReturnValueI()))) {
            if (self.level() instanceof net.minecraft.server.level.ServerLevel) self.setAlternativeTarget(head, 0);
            cir.setReturnValue(0);
        }
    }
}
