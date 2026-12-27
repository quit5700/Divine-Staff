package cn.quit5700.divinestaff;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;

public class VeilGameTests {
    private Player player(GameTestHelper h) { return h.makeMockServerPlayer(GameType.SURVIVAL); }
    private void equip(Player p) { p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(VeilArmor.CHESTPLATE)); }
    @GameTest public void optionalQuickBuildPage(GameTestHelper h) {
        boolean loaded=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("quick_build");
        boolean integrated=QuickBuildPageCompat.register("divine_staff",100,"tools",java.util.List.of(
            "divine_staff:divine_staff","divine_staff:veil_chestplate","divine_staff:red_yarn","divine_staff:orange_yarn","divine_staff:white_yarn","divine_staff:yellow_yarn","divine_staff:green_yarn","divine_staff:blue_yarn","divine_staff:cyan_yarn","divine_staff:pet_locator"));
        h.assertValueEqual(integrated,loaded,"optional integration presence");
        if (loaded) {
            try {
                Class<?> api=Class.forName("cn.quit5700.quickbuild.api.Q5ItemPage");
                java.util.List<Item> listed=new java.util.ArrayList<>();
                api.getMethod("appendTo",java.util.List.class,java.util.function.Consumer.class)
                    .invoke(null,java.util.List.of(),(java.util.function.Consumer<Item>)listed::add);
                h.assertValueEqual(listed,java.util.stream.Stream.concat(java.util.stream.Stream.of(DivineStaffMod.DIVINE_STAFF,VeilArmor.CHESTPLATE),java.util.stream.Stream.concat(RedYarn.ITEMS.stream(),java.util.stream.Stream.of(DivineStaffMod.PET_LOCATOR))).toList(),"real page contents and order");
                java.util.List<Item> duplicate=new java.util.ArrayList<>();
                api.getMethod("appendTo",java.util.List.class,java.util.function.Consumer.class)
                    .invoke(null,java.util.List.of(DivineStaffMod.DIVINE_STAFF),(java.util.function.Consumer<Item>)duplicate::add);
                h.assertValueEqual(duplicate,listed,"real page deduplicates");
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        h.succeed();
    }
    @GameTest public void optionalHelpEntries(GameTestHelper h) {
        boolean loaded=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("quick_build");
        h.assertValueEqual(DivineStaffHelp.register(),loaded,"help optional presence");
        if(loaded) {
            try {
                var api=Class.forName("cn.quit5700.quickbuild.api.Q5HelpPage");
                var all=(java.util.List<?>)api.getMethod("entries").invoke(null);
                var ours=new java.util.ArrayList<Object>();
                for(Object e:all) if(e.getClass().getMethod("modId").invoke(e).equals("divine_staff")) ours.add(e);
                h.assertValueEqual(ours.size(),10,"both created items have help");
                for(int i=0;i<ours.size();i++) {
                    Object e=ours.get(i);Class<?> c=e.getClass();
                    String entry=i==0?"divine_staff":i==1?"veil_chestplate":i==9?"pet_locator":YarnColor.at(i-2).itemId();
                    h.assertValueEqual(c.getMethod("entryId").invoke(e),entry,"entry order");
                    h.assertValueEqual(c.getMethod("iconItemId").invoke(e),"divine_staff:"+entry,"correct icon");
                    h.assertValueEqual(((java.util.List<?>)c.getMethod("pages").invoke(e)).size(),2,"two help pages");
                }
            } catch(ReflectiveOperationException e) {throw new IllegalStateException(e);}
        }
        h.succeed();
    }
    @GameTest public void bucketAmmoReturnsContainers(GameTestHelper h) {
        var connected=h.makeMockServerPlayerInLevel();
        var p=(net.minecraft.server.level.ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.connection=connected.connection;
        h.assertFalse(p.isCreative(),"survival fixture is not creative");
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5,2,0.5)));
        var staff=new ItemStack(DivineStaffMod.DIVINE_STAFF);
        DivineStaffData.lockTemplate(staff,0,new ItemStack(Items.WATER_BUCKET));
        p.setItemSlot(EquipmentSlot.MAINHAND,staff);
        p.getInventory().setItem(1,new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(p.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF),"staff in main hand");
        h.assertTrue(DivineStaffData.selectedTemplate(staff).is(Items.WATER_BUCKET),"template ready");
        DivineStaffFiring.fire(p,1);
        int empty=0,full=0;
        for(int i=0;i<p.getInventory().getContainerSize();i++) {
            var stack=p.getInventory().getItem(i);
            if(stack.is(Items.BUCKET))empty+=stack.getCount();
            if(stack.is(Items.WATER_BUCKET))full+=stack.getCount();
        }
        h.assertValueEqual(full,0,"consumed water bucket");h.assertValueEqual(empty,1,"one returned empty bucket");
        h.assertTrue(DivineStaffData.selectedTemplate(staff).is(Items.WATER_BUCKET),"template retained");
        connected.discard();h.succeed();
    }
    @GameTest public void enchantedTemplateRoundTrip(GameTestHelper h) {
        var ammo=new ItemStack(Items.BOW);
        ammo.enchant(h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),1);
        var staff=new ItemStack(DivineStaffMod.DIVINE_STAFF);
        h.assertTrue(DivineStaffData.lockTemplate(staff,0,ammo),"template stored");
        h.assertTrue(ItemStack.isSameItemSameComponents(ammo,DivineStaffData.selectedTemplate(staff)),"enchantment data survives");
        h.succeed();
    }
    @GameTest public void leatherParity(GameTestHelper h) {
        ItemStack vanilla = new ItemStack(Items.LEATHER_CHESTPLATE);
        ItemStack veil = new ItemStack(VeilArmor.CHESTPLATE);
        h.assertValueEqual(veil.getMaxDamage(), vanilla.getMaxDamage(), "durability");
        h.assertValueEqual(veil.get(DataComponents.ATTRIBUTE_MODIFIERS), vanilla.get(DataComponents.ATTRIBUTE_MODIFIERS), "armor attributes");
        h.assertValueEqual(veil.get(DataComponents.ENCHANTABLE), vanilla.get(DataComponents.ENCHANTABLE), "enchantability");
        h.assertValueEqual(veil.get(DataComponents.REPAIRABLE), vanilla.get(DataComponents.REPAIRABLE), "repair ingredient");
        for (var tag : new net.minecraft.tags.TagKey[]{ItemTags.CHEST_ARMOR, ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE, ItemTags.DURABILITY_ENCHANTABLE, ItemTags.EQUIPPABLE_ENCHANTABLE}) {
            h.assertTrue(veil.is(tag), "vanilla enchantment tag " + tag);
        }
        h.succeed();
    }
    @GameTest public void survivalRecipe(GameTestHelper h) {
        var input=net.minecraft.world.item.crafting.CraftingInput.of(3,1,java.util.List.of(
            new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.LEATHER_CHESTPLATE),new ItemStack(Items.ENDER_PEARL)));
        var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(
            net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,h.getLevel());
        h.assertTrue(recipe.isPresent(),"shapeless survival recipe loads");
        h.assertTrue(recipe.orElseThrow().value().assemble(input).is(VeilArmor.CHESTPLATE),"crafts veil armor");
        h.succeed();
    }
    @GameTest public void equipmentScopeAndRemoval(GameTestHelper h) {
        Player p=player(h);
        h.assertFalse(VeilProtection.ignores(p), "bare survival player");
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(VeilArmor.CHESTPLATE));
        h.assertFalse(VeilProtection.ignores(p), "held armor has no effect");
        equip(p);
        h.assertTrue(VeilProtection.ignores(p), "equipped armor");
        h.assertFalse(p.canBeSeenAsEnemy(), "enemy visibility");
        h.assertFalse(p.isCreative() || p.getAbilities().invulnerable || p.isInvisible(), "does not change abilities or invisibility");
        p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        h.assertFalse(VeilProtection.ignores(p), "removal");
        h.assertTrue(p.canBeSeenAsEnemy(), "restored enemy visibility");
        h.succeed();
    }
    @GameTest public void ordinaryTargetsAndRetaliation(GameTestHelper h) {
        Player p=player(h);
        var mob=h.spawn(EntityTypes.ZOMBIE,0,2,0);mob.setNoAi(true);
        mob.setTarget(p);h.assertTrue(mob.getTarget()==p,"initial target");
        equip(p);
        h.assertFalse(mob.canAttack(p),"attack blocked");
        h.assertTrue(mob.getTarget()==null,"existing target filtered");
        mob.setTarget(p);h.assertTrue(mob.getTargetUnchecked()==null,"cannot reacquire");
        h.assertFalse(TargetingConditions.forCombat().ignoreLineOfSight().test(h.getLevel(),mob,p),"combat selector");
        mob.setLastHurtByMob(p);VeilProtection.clearPursuit(mob);
        h.assertTrue(mob.getLastHurtByMob()==null,"retaliation cleared");
        p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);mob.setTarget(p);
        h.assertTrue(mob.getTarget()==p,"targeting restored");h.succeed();
    }
    @GameTest public void brainAndWarden(GameTestHelper h) {
        Player p=player(h);equip(p);
        var piglin=h.spawn(EntityTypes.PIGLIN,0,2,0);piglin.setNoAi(true);
        var brain=piglin.getBrain();
        brain.setMemory(MemoryModuleType.ATTACK_TARGET,p);
        brain.setMemory(MemoryModuleType.ANGRY_AT,p.getUUID());
        brain.setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(p,1,0));
        brain.setMemory(MemoryModuleType.LOOK_TARGET,new EntityTracker(p,true));
        VeilProtection.clearPursuit(piglin);
        h.assertFalse(brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET),"brain attack removed");
        h.assertFalse(brain.hasMemoryValue(MemoryModuleType.WALK_TARGET),"walk removed");
        h.assertFalse(brain.hasMemoryValue(MemoryModuleType.LOOK_TARGET),"look removed");
        var warden=h.spawn(EntityTypes.WARDEN,0,2,0);warden.setNoAi(true);
        h.assertFalse(warden.canTargetEntity(p),"warden special selector");
        warden.increaseAngerAt(p,150,false);
        h.assertFalse(warden.getEntityAngryAt().filter(e->e==p).isPresent(),"warden anger rejected");
        h.succeed();
    }
    @GameTest public void damageStillApplies(GameTestHelper h) {
        Player p=h.makeMockPlayer(GameType.SURVIVAL);equip(p);
        p.setHealth(20);
        h.assertTrue(p.hurtServer(h.getLevel(),h.getLevel().damageSources().generic(),4),"ambient damage is not cancelled");
        h.assertTrue(p.getHealth()<20,"health decreases");
        h.succeed();
    }
    @GameTest(maxTicks=40) public void automaticPursuitCleanup(GameTestHelper h) {
        Player p=player(h);
        var mob=h.spawn(EntityTypes.ZOMBIE,0,2,0);
        mob.setTarget(p);mob.setLastHurtByMob(p);
        equip(p);
        h.runAtTickTime(5, () -> {
            h.assertTrue(mob.getTargetUnchecked()==null,"server tick drops stored target");
            h.assertTrue(mob.getLastHurtByMob()==null,"server tick removes revenge");
            h.succeed();
        });
    }
    @GameTest public void bossTargets(GameTestHelper h) {
        Player p=h.makeMockServerPlayerInLevel();equip(p);
        var wither=h.spawn(EntityTypes.WITHER,0,2,0);wither.setNoAi(true);
        wither.setAlternativeTarget(1,p.getId());
        h.assertValueEqual(wither.getAlternativeTarget(1),0,"wither side head filtered");
        var dragon=h.spawn(EntityTypes.ENDER_DRAGON,0,2,0);dragon.setNoAi(true);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.STRAFE_PLAYER);
        dragon.getPhaseManager().getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(p);
        h.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase()==EnderDragonPhase.HOLDING_PATTERN,"dragon strafing rejected");
        p.discard();h.succeed();
    }

    @GameTest
    public void staffFireworkStartsGlidingFromAirAndHover(GameTestHelper h) {
        var connected = h.makeMockServerPlayerInLevel();
        var p = (net.minecraft.server.level.ServerPlayer) h.makeMockServerPlayer(GameType.SURVIVAL);
        p.connection = connected.connection;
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
