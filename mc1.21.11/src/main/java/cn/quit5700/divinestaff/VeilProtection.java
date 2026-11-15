package cn.quit5700.divinestaff;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;

public final class VeilProtection {
    public static boolean ignores(Entity entity) {
        return entity instanceof Player player
            && player.getItemBySlot(EquipmentSlot.CHEST).is(VeilArmor.CHESTPLATE);
    }

    /** Remove only memories involving a protected player; retain unrelated AI. */
    public static void clearPursuit(Mob mob) {
        boolean pursuing = ignores(mob.getTarget());
        if (pursuing) mob.setTarget(null);
        var brain = mob.getBrain();
        if (memory(brain, MemoryModuleType.ATTACK_TARGET).filter(VeilProtection::ignores).isPresent()) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            pursuing = true;
        }
        if (memory(brain, MemoryModuleType.WALK_TARGET)
                .filter(t -> t.getTarget() instanceof EntityTracker tracker && ignores(tracker.getEntity())).isPresent()) {
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            pursuing = true;
        }
        if (memory(brain, MemoryModuleType.LOOK_TARGET)
                .filter(t -> t instanceof EntityTracker tracker && ignores(tracker.getEntity())).isPresent()) {
            brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
        }
        if (pursuing) {
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            mob.getNavigation().stop();
        }
        if (ignores(mob.getLastHurtByMob())) mob.setLastHurtByMob(null);
        if (memory(brain, MemoryModuleType.HURT_BY_ENTITY).filter(VeilProtection::ignores).isPresent()) {
            brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
            brain.eraseMemory(MemoryModuleType.HURT_BY);
        }
        memory(brain, MemoryModuleType.ANGRY_AT).ifPresent(id -> {
            if (ignores(mob.level().getPlayerByUUID(id))) brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        });
        if (mob instanceof NeutralMob neutral
                && ignores(EntityReference.getLivingEntity(neutral.getPersistentAngerTarget(), mob.level()))) {
            neutral.stopBeingAngry();
        }
        if (mob instanceof Warden warden) {
            warden.getEntityAngryAt().filter(VeilProtection::ignores).ifPresent(warden::clearAnger);
        }
    }
    private static <T> java.util.Optional<T> memory(net.minecraft.world.entity.ai.Brain<?> brain, MemoryModuleType<T> type) {
        if (!brain.checkMemory(type,net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED)) return java.util.Optional.empty();
        var value = brain.getMemory(type);
        return value == null ? java.util.Optional.empty() : value;
    }
    private VeilProtection() {}
}
