package cn.quit5700.divinestaff.mixin;

import cn.quit5700.divinestaff.PetLocator;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class PetLocatorDeathMixin {
    @Inject(method = "die", at = @At("TAIL"))
    private void locator$recordDeath(DamageSource source, CallbackInfo ci) {
        PetLocator.onDeath((LivingEntity) (Object) this);
    }
}
