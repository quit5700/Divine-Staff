package cn.quit5700.divinestaff.mixin;
import cn.quit5700.divinestaff.VeilProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;
@Mixin(Player.class)
abstract class VeilPlayerMixin {
    @Inject(method="canBeSeenAsEnemy", at=@At("HEAD"), cancellable=true)
    private void veil$notEnemy(CallbackInfoReturnable<Boolean> cir) {
        if (VeilProtection.ignores((Player)(Object)this)) cir.setReturnValue(false);
    }
}
