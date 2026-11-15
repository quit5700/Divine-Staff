package cn.quit5700.divinestaff;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
public final class VeilArmor {
 public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("divine_staff","veil_chestplate");
 public static final Holder<ArmorMaterial> MATERIAL=Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,ID,createMaterial());
 private static ArmorMaterial createMaterial(){var m=ArmorMaterials.LEATHER.value();return new ArmorMaterial(m.defense(),m.enchantmentValue(),m.equipSound(),m.repairIngredient(),java.util.List.of(new ArmorMaterial.Layer(ID)),m.toughness(),m.knockbackResistance());}
 public static final Item CHESTPLATE=Registry.register(BuiltInRegistries.ITEM,ID,new ArmorItem(MATERIAL,ArmorItem.Type.CHESTPLATE,new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(5))));
 public static void initialize(){}
 private VeilArmor(){}
}
