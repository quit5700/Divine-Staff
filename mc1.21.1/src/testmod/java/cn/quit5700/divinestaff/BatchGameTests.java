package cn.quit5700.divinestaff;
import net.minecraft.gametest.framework.GameTest;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import java.util.*;
public class BatchGameTests implements FabricGameTest {
 private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private Player player(GameTestHelper h){return h.makeMockPlayer(GameType.SURVIVAL);}
 private void equip(Player p){p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(VeilArmor.CHESTPLATE));}
 private net.minecraft.server.level.ServerPlayer survival(GameTestHelper h){
  var connected=h.makeMockServerPlayerInLevel();
  var p=new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(),h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"staff_verify"),net.minecraft.server.level.ClientInformation.createDefault());p.connection=connected.connection;p.setGameMode(GameType.SURVIVAL);
  p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5,2,0.5)));
  check(!p.isCreative(),"survival fixture");return p;
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void survivalRecipes(GameTestHelper h){
  var manager=h.getLevel().getServer().getRecipeManager();
  var staffInput=net.minecraft.world.item.crafting.CraftingInput.of(1,3,List.of(new ItemStack(Items.OBSIDIAN),new ItemStack(Items.NETHERITE_INGOT),new ItemStack(Items.NETHERITE_INGOT)));
  var staffRecipe=manager.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,staffInput,h.getLevel());
  check(staffRecipe.isPresent()&&staffRecipe.get().value().assemble(staffInput,h.getLevel().registryAccess()).is(DivineStaffMod.DIVINE_STAFF),"staff survival crafting matches");
  var armorInput=net.minecraft.world.item.crafting.CraftingInput.of(3,1,List.of(new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.ENDER_PEARL),new ItemStack(Items.LEATHER_CHESTPLATE)));
  var armorRecipe=manager.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,armorInput,h.getLevel());
  check(armorRecipe.isPresent()&&armorRecipe.get().value().assemble(armorInput,h.getLevel().registryAccess()).is(VeilArmor.CHESTPLATE),"armor survival crafting matches");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void armorParity(GameTestHelper h){
  var veil=new ItemStack(VeilArmor.CHESTPLATE);var leather=new ItemStack(Items.LEATHER_CHESTPLATE);
  check(veil.getMaxDamage()==leather.getMaxDamage(),"leather durability");
  var a=(ArmorItem)VeilArmor.CHESTPLATE;var normal=(ArmorItem)Items.LEATHER_CHESTPLATE;check(a.getDefense()==normal.getDefense()&&a.getEnchantmentValue()==normal.getEnchantmentValue(),"leather defense and enchantability");check(a.isValidRepairItem(veil,new ItemStack(Items.LEATHER)),"leather repair");
  h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void wearingScope(GameTestHelper h){
  var p=player(h);check(!VeilProtection.ignores(p),"bare player");
  p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(VeilArmor.CHESTPLATE));check(!VeilProtection.ignores(p),"held armor has no effect");
  equip(p);check(VeilProtection.ignores(p),"worn chestplate");check(!p.canBeSeenAsEnemy(),"enemy visibility");
  check(!p.isCreative()&&!p.getAbilities().invulnerable&&!p.isInvisible(),"no creative or invulnerability flags");
  p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);check(!VeilProtection.ignores(p)&&p.canBeSeenAsEnemy(),"removal restores target eligibility");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void targetsAndRetaliation(GameTestHelper h){
  var p=player(h);var z=h.spawn(EntityType.ZOMBIE,0,2,0);z.setNoAi(true);z.setTarget(p);check(z.getTarget()==p,"normal target before equip");
  equip(p);check(z.getTarget()==null&&!z.canAttack(p),"protected target filtered");z.setTarget(p);check(z.getTarget()==null,"reacquisition blocked");
  z.setLastHurtByMob(p);VeilProtection.clearPursuit(z);check(z.getLastHurtByMob()==null,"retaliation cleared");
  p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);z.setTarget(p);check(z.getTarget()==p,"normal target after removal");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void brainAndWarden(GameTestHelper h){
  var p=player(h);equip(p);var pig=h.spawn(EntityType.PIGLIN,0,2,0);pig.setNoAi(true);
  pig.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET,p);pig.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(p,1,0));
  VeilProtection.clearPursuit(pig);check(!pig.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)&&!pig.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET),"brain pursuit cleared");
  var w=h.spawn(EntityType.WARDEN,0,2,0);w.setNoAi(true);check(!w.canTargetEntity(p),"warden targeting filtered");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void automaticCleanup(GameTestHelper h){
  var p=player(h);var z=h.spawn(EntityType.ZOMBIE,0,2,0);z.setTarget(p);z.setLastHurtByMob(p);equip(p);
  h.runAtTickTime(5,()->{try{var field=net.minecraft.world.entity.Mob.class.getDeclaredField("target");field.setAccessible(true);check(field.get(z)==null,"stored target cleared by server tick");}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}check(z.getLastHurtByMob()==null,"stored revenge cleared");h.succeed();});
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void bossTargets(GameTestHelper h){
  var p=h.makeMockServerPlayerInLevel();var w=h.spawn(EntityType.WITHER,0,2,0);w.setNoAi(true);w.setAlternativeTarget(1,p.getId());
  check(w.getAlternativeTarget(1)==p.getId(),"side head stored before equip");equip(p);check(w.getAlternativeTarget(1)==0,"wither side head filtered");
  var d=h.spawn(EntityType.ENDER_DRAGON,0,2,0);d.setNoAi(true);d.getPhaseManager().setPhase(EnderDragonPhase.STRAFE_PLAYER);d.getPhaseManager().getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(p);
  check(d.getPhaseManager().getCurrentPhase().getPhase()==EnderDragonPhase.HOLDING_PATTERN,"dragon target rejected");p.discard();h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void optionalPages(GameTestHelper h){
  boolean loaded=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("quick_build");
  check(DivineStaffHelp.register()==loaded,"help optional presence");
  check(QuickBuildPageCompat.register("divine_staff",100,"tools",List.of("divine_staff:divine_staff","divine_staff:veil_chestplate","divine_staff:red_yarn","divine_staff:orange_yarn","divine_staff:white_yarn","divine_staff:yellow_yarn","divine_staff:green_yarn","divine_staff:blue_yarn","divine_staff:cyan_yarn","divine_staff:pet_locator"))==loaded,"items optional presence");
  if(loaded)try{
   var api=Class.forName("cn.quit5700.quickbuild.api.Q5HelpPage");var entries=(List<?>)api.getMethod("entries").invoke(null);int count=0;
   for(var e:entries)if(e.getClass().getMethod("modId").invoke(e).equals("divine_staff")){count++;check(((List<?>)e.getClass().getMethod("pages").invoke(e)).size()==2,"two help pages");}
   check(count==10,"all ten items have help");
   var itemApi=Class.forName("cn.quit5700.quickbuild.api.Q5ItemPage");List<Item> items=new ArrayList<>();
   itemApi.getMethod("appendTo",List.class,java.util.function.Consumer.class).invoke(null,List.of(),(java.util.function.Consumer<Item>)items::add);
   var ours=items.stream().filter(i->i==DivineStaffMod.DIVINE_STAFF||i==VeilArmor.CHESTPLATE||RedYarn.ITEMS.contains(i)||i==DivineStaffMod.PET_LOCATOR).toList();check(ours.equals(java.util.stream.Stream.concat(java.util.stream.Stream.of(DivineStaffMod.DIVINE_STAFF,VeilArmor.CHESTPLATE),java.util.stream.Stream.concat(RedYarn.ITEMS.stream(),java.util.stream.Stream.of(DivineStaffMod.PET_LOCATOR))).toList()),"real item order and no duplicates");
  }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
  h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void exactEnchantedTemplate(GameTestHelper h){
  var ammo=new ItemStack(Items.BOW);ammo.enchant(h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),1);
  var staff=new ItemStack(DivineStaffMod.DIVINE_STAFF);check(DivineStaffData.lockTemplate(staff,0,ammo),"template accepted");
  var restored=DivineStaffData.selectedTemplate(staff);check(ItemStack.isSameItemSameComponents(ammo,restored),"enchantments and item data preserved");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void arrowAmmo(GameTestHelper h){
  var p=survival(h);var staff=new ItemStack(DivineStaffMod.DIVINE_STAFF);DivineStaffData.lockTemplate(staff,0,new ItemStack(Items.ARROW));p.setItemSlot(EquipmentSlot.MAINHAND,staff);p.getInventory().setItem(1,new ItemStack(Items.ARROW,3));DivineStaffFiring.fire(p,3);
  check(p.getInventory().getItem(1).isEmpty(),"three actual arrows consumed");check(DivineStaffData.selectedTemplate(staff).getCount()==1,"template never consumed");h.succeed();
 }
 @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void bucketReturn(GameTestHelper h){
  var p=survival(h);var staff=new ItemStack(DivineStaffMod.DIVINE_STAFF);DivineStaffData.lockTemplate(staff,0,new ItemStack(Items.WATER_BUCKET));p.setItemSlot(EquipmentSlot.MAINHAND,staff);p.getInventory().setItem(1,new ItemStack(Items.WATER_BUCKET));DivineStaffFiring.fire(p,1);
  int empty=0,full=0;for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(s.is(Items.BUCKET))empty+=s.getCount();if(s.is(Items.WATER_BUCKET))full+=s.getCount();}
  check(empty==1&&full==0,"one water bucket consumed and one empty returned");h.succeed();
 }

    @GameTest(template=FabricGameTest.EMPTY_STRUCTURE)
    public void staffFireworkStartsGlidingFromAirAndHover(GameTestHelper h) {
        var p = survival(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 12, 1.5)));
        p.setOnGround(false);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        var rocketItem = new ItemStack(Items.FIREWORK_ROCKET);
        var staff = new ItemStack(DivineStaffMod.DIVINE_STAFF);
        h.assertTrue(DivineStaffData.lockTemplate(staff, 0, rocketItem), "template saved");
        p.setItemSlot(EquipmentSlot.MAINHAND, staff);
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        var levitation = net.minecraft.world.effect.MobEffects.LEVITATION;
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(levitation, 100));
        DivineStaffFiring.fire(p, 1);
        h.assertTrue(!p.isFallFlying() && p.getAbilities().flying && p.hasEffect(levitation),
                "missing ammunition preserves flight state and effect");
        p.getInventory().setItem(1, rocketItem.copy());
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        DivineStaffFiring.fire(p, 1);
        h.assertTrue(p.isFallFlying(), "airborne shot starts gliding");
        h.assertTrue(!p.getAbilities().flying && p.getAbilities().mayfly, "hover ends, flight permission remains");
        h.assertTrue(!p.hasEffect(levitation), "levitation removed on successful boost");
        h.assertTrue(p.getInventory().getItem(1).isEmpty(), "matching ammunition consumed");
        var rockets = h.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.projectile.FireworkRocketEntity.class,
                p.getBoundingBox().inflate(5), rocket -> rocket.getOwner() == p);
        h.assertTrue(rockets.size() == 1, "one native rocket spawned");
        var booster = rockets.get(0);
        booster.tick();
        h.assertTrue(p.getDeltaMovement().dot(p.getLookAngle()) > 0.1, "native rocket pushes gliding player");
        booster.discard();
        h.succeed();
    }
}
