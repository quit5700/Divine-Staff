package cn.quit5700.divinestaff;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.*;

public class YarnGameTests {
 private net.minecraft.server.level.ServerPlayer survival(GameTestHelper h){
  var connected=h.makeMockServerPlayerInLevel();
  var p=new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(),h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"staff_verify"),net.minecraft.server.level.ClientInformation.createDefault());p.connection=connected.connection;p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
  p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5,2,0.5)));
  return p;
 }
    @GameTest public void recipeWorksInEachColumn(GameTestHelper h){
        for(int column=0;column<3;column++){
            var slots=new java.util.ArrayList<ItemStack>();for(int i=0;i<9;i++)slots.add(ItemStack.EMPTY);
            slots.set(column,new ItemStack(Items.REDSTONE));slots.set(3+column,new ItemStack(Items.STRING));slots.set(6+column,new ItemStack(Items.STRING));
            var input=CraftingInput.of(3,3,slots);
            var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel());
            h.assertTrue(recipe.isPresent(),net.minecraft.network.chat.Component.literal("red yarn survival recipe exists in column "+column));
            var result=recipe.orElseThrow().value().assemble(input,h.getLevel().registryAccess());
            h.assertTrue(result.is(RedYarn.ITEM)&&result.getCount()==1,net.minecraft.network.chat.Component.literal("recipe produces one yarn ball"));
        }
        var reversed=CraftingInput.of(1,3,java.util.List.of(new ItemStack(Items.STRING),new ItemStack(Items.STRING),new ItemStack(Items.REDSTONE)));
        var wrong=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,reversed,h.getLevel());
        h.assertFalse(wrong.isPresent()&&wrong.orElseThrow().value().assemble(reversed,h.getLevel().registryAccess()).is(RedYarn.ITEM),net.minecraft.network.chat.Component.literal("order is not reversed"));
        h.succeed();
    }
    @GameTest public void groundJumpAirAndFluidProjection(GameTestHelper h){
        var p=survival(h);
        h.setBlock(new BlockPos(1,1,1),Blocks.STONE);
        p.setPos(h.absoluteVec(new Vec3(1.5,2,1.5)));
        var ground=RedYarn.sample(p);h.assertFalse(ground.dashed(),net.minecraft.network.chat.Component.literal("ground line solid"));
        p.setPos(h.absoluteVec(new Vec3(1.5,3.2,1.5)));
        var jump=RedYarn.sample(p);h.assertFalse(jump.dashed(),net.minecraft.network.chat.Component.literal("normal jump projects to ground"));
        h.assertValueEqual(jump.point().y(),ground.point().y(),net.minecraft.network.chat.Component.literal("jump does not draw an aerial arc"));
        p.setPos(h.absoluteVec(new Vec3(1.5,6,1.5)));h.assertTrue(RedYarn.sample(p).dashed(),net.minecraft.network.chat.Component.literal("unsupported line dashed"));
        for(var fluid:java.util.List.of(Blocks.WATER,Blocks.LAVA)){
            h.setBlock(new BlockPos(1,2,1),fluid);p.setPos(h.absoluteVec(new Vec3(1.5,2.5,1.5)));
            h.assertFalse(RedYarn.sample(p).dashed(),net.minecraft.network.chat.Component.literal("fluid does not replace solid support"));
            h.assertTrue(h.getBlockState(new BlockPos(1,2,1)).is(fluid),net.minecraft.network.chat.Component.literal("sampling does not modify fluid"));
        }
        h.assertTrue(h.getBlockState(new BlockPos(1,1,1)).is(Blocks.STONE),net.minecraft.network.chat.Component.literal("route does not modify ground"));
        h.succeed();
    }
    @GameTest public void noDurabilityAndAttackSuppression(GameTestHelper h){
        var p=survival(h);
        var stack=new ItemStack(RedYarn.ITEM);h.assertFalse(stack.isDamageableItem(),net.minecraft.network.chat.Component.literal("user explicitly requested no durability"));
        p.setItemSlot(EquipmentSlot.MAINHAND,stack);
        h.assertFalse(RedYarn.ITEM.canDestroyBlock(stack,Blocks.STONE.defaultBlockState(),h.getLevel(),h.absolutePos(BlockPos.ZERO),p),net.minecraft.network.chat.Component.literal("cannot mine"));
        var result=AttackBlockCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,h.absolutePos(BlockPos.ZERO),net.minecraft.core.Direction.UP);
        h.assertValueEqual(result,InteractionResult.FAIL,net.minecraft.network.chat.Component.literal("attack block callback blocks survival and creative breaking"));
        var zombie=h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE,1,2,1);zombie.setNoAi(true);
        h.assertValueEqual(AttackEntityCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,zombie,null),InteractionResult.FAIL,net.minecraft.network.chat.Component.literal("yarn prevents entity attack"));
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STICK));p.setItemSlot(EquipmentSlot.OFFHAND,stack);
        h.assertTrue(RedYarn.holds(p),net.minecraft.network.chat.Component.literal("offhand protection"));
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);h.assertFalse(RedYarn.holds(p),net.minecraft.network.chat.Component.literal("ordinary attacks restored after putting away yarn"));
        h.assertValueEqual(AttackEntityCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,zombie,null),InteractionResult.PASS,net.minecraft.network.chat.Component.literal("ordinary attack callback restored"));
        h.succeed();
    }
}


