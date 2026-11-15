package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Mob.class) abstract class VeilMobMixin {
 @Shadow private LivingEntity target;
 @Inject(method="getTarget",at=@At("RETURN"),cancellable=true) private void veil$get(CallbackInfoReturnable<LivingEntity> cir){if(VeilProtection.ignores(cir.getReturnValue()))cir.setReturnValue(null);}
 @Inject(method="setTarget",at=@At("HEAD"),cancellable=true) private void veil$set(LivingEntity other,CallbackInfo ci){if(VeilProtection.ignores(other)){target=null;ci.cancel();}}
 @Inject(method="serverAiStep",at=@At("HEAD")) private void veil$clear(CallbackInfo ci){Mob self=(Mob)(Object)this;if(VeilProtection.ignores(target)){target=null;self.getNavigation().stop();}VeilProtection.clearPursuit(self);}
}
