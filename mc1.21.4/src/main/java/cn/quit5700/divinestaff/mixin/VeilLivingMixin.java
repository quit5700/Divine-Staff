package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntity.class) abstract class VeilLivingMixin {
 @Inject(method="canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z",at=@At("HEAD"),cancellable=true)
 private void veil$canAttack(LivingEntity other,CallbackInfoReturnable<Boolean> cir){if((Object)this instanceof Mob&&VeilProtection.ignores(other))cir.setReturnValue(false);}
}
