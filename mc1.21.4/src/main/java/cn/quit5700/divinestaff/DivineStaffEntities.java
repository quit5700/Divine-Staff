package cn.quit5700.divinestaff;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class DivineStaffEntities {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "staff_projectile");
    public static final EntityType<StaffProjectile> STAFF_PROJECTILE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, ID,
            EntityType.Builder.<StaffProjectile>of(StaffProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, ID)));

    private DivineStaffEntities() {}
    public static void initialize() {}
}
