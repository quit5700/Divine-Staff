package cn.quit5700.divinestaff;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class VeilArmor {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("divine_staff", "veil_chestplate");
    public static final ArmorMaterial MATERIAL = createMaterial();
    public static final Item CHESTPLATE = Registry.register(BuiltInRegistries.ITEM, ID,
        new net.minecraft.world.item.ArmorItem(MATERIAL, ArmorType.CHESTPLATE, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID))));

    private static ArmorMaterial createMaterial() {
        ArmorMaterial leather = ArmorMaterials.LEATHER;
        return new ArmorMaterial(leather.durability(), leather.defense(), leather.enchantmentValue(),
            leather.equipSound(), leather.toughness(), leather.knockbackResistance(),
            leather.repairIngredient(), ResourceKey.create(EquipmentAssets.ROOT_ID, ID));
    }
    public static void initialize() {}
    private VeilArmor() {}
}
