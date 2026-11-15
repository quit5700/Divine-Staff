package cn.quit5700.divinestaff;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.crafting.Ingredient;
public final class VeilArmor {
 public static final ResourceLocation ID=new ResourceLocation("divine_staff","veil_chestplate");
 public static final ArmorMaterial MATERIAL=new ArmorMaterial(){
  public int getDurabilityForType(ArmorItem.Type type){return ArmorMaterials.LEATHER.getDurabilityForType(type);}
  public int getDefenseForType(ArmorItem.Type type){return ArmorMaterials.LEATHER.getDefenseForType(type);}
  public int getEnchantmentValue(){return ArmorMaterials.LEATHER.getEnchantmentValue();}
  public SoundEvent getEquipSound(){return ArmorMaterials.LEATHER.getEquipSound();}
  public Ingredient getRepairIngredient(){return ArmorMaterials.LEATHER.getRepairIngredient();}
  public String getName(){return "divine_staff:veil_chestplate";}
  public float getToughness(){return ArmorMaterials.LEATHER.getToughness();}
  public float getKnockbackResistance(){return ArmorMaterials.LEATHER.getKnockbackResistance();}
 };
 public static final Item CHESTPLATE=Registry.register(BuiltInRegistries.ITEM,ID,new ArmorItem(MATERIAL,ArmorItem.Type.CHESTPLATE,new Item.Properties()));
 public static void initialize(){}
 private VeilArmor(){}
}
