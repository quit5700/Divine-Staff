package cn.quit5700.divinestaff;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static org.junit.jupiter.api.Assertions.*;
class ModeRulesRegressionTest {
 @BeforeAll static void bootstrap() throws Exception {
  SharedConstants.tryDetectVersion();Bootstrap.bootStrap();
  try {
   var initializers=net.minecraft.core.registries.BuiltInRegistries.class.getField("DATA_COMPONENT_INITIALIZERS").get(null);
   Class<?> vanilla=Class.forName("net.minecraft.data.registries.VanillaRegistries");
   Object lookup=vanilla.getMethod("createLookup").invoke(null);
   var pending=(java.util.List<?>)initializers.getClass().getMethod("build",Class.forName("net.minecraft.core.HolderLookup$Provider")).invoke(initializers,lookup);
   var apply=Class.forName("net.minecraft.core.component.DataComponentInitializers$PendingComponents").getMethod("apply");
   for(Object entry:pending)apply.invoke(entry);
  } catch(NoSuchFieldException oldEagerComponents) { }
 }
 private ItemStack staff(){return new ItemStack(Items.STICK);}
 @Test void noEmptyModeCanBeSkippedWhenAdding(){var s=staff();assertFalse(DivineStaffData.addMode(s));assertEquals(1,DivineStaffData.modes(s).size());}
 @Test void laterEmptyModeAlsoBlocksAdding(){var s=staff();assertTrue(DivineStaffData.lockTemplate(s,0,new ItemStack(Items.ARROW)));assertTrue(DivineStaffData.addMode(s));DivineStaffData.select(s,0);assertFalse(DivineStaffData.addMode(s));}
 @Test void cyclingSkipsEmptyAndWraps(){var s=staff();DivineStaffData.lockTemplate(s,0,new ItemStack(Items.ARROW));DivineStaffData.addMode(s);DivineStaffData.lockTemplate(s,1,new ItemStack(Items.STONE));DivineStaffData.addMode(s);DivineStaffData.select(s,0);DivineStaffData.cycle(s);assertEquals(1,DivineStaffData.selected(s));DivineStaffData.cycle(s);assertEquals(0,DivineStaffData.selected(s));}
 @Test void settingsCanStillSelectEmptyMode(){var s=staff();DivineStaffData.lockTemplate(s,0,new ItemStack(Items.ARROW));DivineStaffData.addMode(s);DivineStaffData.select(s,1);assertEquals(1,DivineStaffData.selected(s));assertTrue(DivineStaffData.selectedTemplate(s).isEmpty());DivineStaffData.cycle(s);assertEquals(0,DivineStaffData.selected(s));}
 @Test void filledModeIsPermanent(){var s=staff();assertTrue(DivineStaffData.lockTemplate(s,0,new ItemStack(Items.ARROW)));assertFalse(DivineStaffData.lockTemplate(s,0,new ItemStack(Items.STONE)));assertTrue(DivineStaffData.selectedTemplate(s).is(Items.ARROW));}
 @Test void templateIsAnIndependentOneItemCopy(){var s=staff();var ammo=new ItemStack(Items.ARROW,12);DivineStaffData.lockTemplate(s,0,ammo);ammo.shrink(10);assertEquals(1,DivineStaffData.selectedTemplate(s).getCount());assertEquals(2,ammo.getCount());}
 @Test void copiedStaffPreservesModesAndSelection(){var s=staff();DivineStaffData.lockTemplate(s,0,new ItemStack(Items.ARROW));DivineStaffData.addMode(s);DivineStaffData.select(s,1);var copy=s.copy();assertEquals(2,DivineStaffData.modes(copy).size());assertEquals(1,DivineStaffData.selected(copy));}
}
