package cn.quit5700.divinestaff;
import net.minecraft.gametest.framework.GameTest;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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

public class YarnGameTests implements FabricGameTest {
    private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private void reject(boolean condition,String message){check(!condition,message);}
    private static net.minecraft.world.inventory.CraftingContainer crafting(java.util.List<ItemStack> stacks, int width, int height) {
        return new net.minecraft.world.inventory.TransientCraftingContainer(
                new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                    public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
                    public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int slot) { return ItemStack.EMPTY; }
                }, width, height, net.minecraft.core.NonNullList.of(ItemStack.EMPTY, stacks.toArray(ItemStack[]::new)));
    }

 private net.minecraft.server.level.ServerPlayer survival(GameTestHelper h){
  var connected=h.makeMockServerPlayerInLevel();
  var p=new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(),h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"staff_verify"),net.minecraft.server.level.ClientInformation.createDefault());p.connection=connected.connection;p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
  p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5,2,0.5)));
  return p;
 }
    @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void recipeWorksInEachColumn(GameTestHelper h){
        for(int column=0;column<3;column++){
            var slots=new java.util.ArrayList<ItemStack>();for(int i=0;i<9;i++)slots.add(ItemStack.EMPTY);
            slots.set(column,new ItemStack(Items.REDSTONE));slots.set(3+column,new ItemStack(Items.STRING));slots.set(6+column,new ItemStack(Items.STRING));
            var input=crafting(slots,3,3);
            var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel());
            check(recipe.isPresent(),"red yarn survival recipe exists in column "+column);
            var result=recipe.orElseThrow().value().assemble(input,h.getLevel().registryAccess());
            check(result.is(RedYarn.ITEM)&&result.getCount()==1,"recipe produces one yarn ball");
        }
        var reversed=crafting(java.util.List.of(new ItemStack(Items.STRING),new ItemStack(Items.STRING),new ItemStack(Items.REDSTONE)),1,3);
        var wrong=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,reversed,h.getLevel());
        reject(wrong.isPresent()&&wrong.orElseThrow().value().assemble(reversed,h.getLevel().registryAccess()).is(RedYarn.ITEM),"order is not reversed");
        h.succeed();
    }
    @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void groundJumpAirAndFluidProjection(GameTestHelper h){
        var p=survival(h);
        h.setBlock(new BlockPos(1,1,1),Blocks.STONE);
        p.setPos(h.absoluteVec(new Vec3(1.5,2,1.5)));
        var ground=RedYarn.sample(p);reject(ground.dashed(),"ground line solid");
        p.setPos(h.absoluteVec(new Vec3(1.5,3.2,1.5)));
        var jump=RedYarn.sample(p);reject(jump.dashed(),"normal jump projects to ground");
        check(jump.point().y()==ground.point().y(),"jump does not draw an aerial arc");
        p.setPos(h.absoluteVec(new Vec3(1.5,6,1.5)));check(RedYarn.sample(p).dashed(),"unsupported line dashed");
        for(var fluid:java.util.List.of(Blocks.WATER,Blocks.LAVA)){
            h.setBlock(new BlockPos(1,2,1),fluid);p.setPos(h.absoluteVec(new Vec3(1.5,2.5,1.5)));
            reject(RedYarn.sample(p).dashed(),"fluid does not replace solid support");
            check(h.getBlockState(new BlockPos(1,2,1)).is(fluid),"sampling does not modify fluid");
        }
        check(h.getBlockState(new BlockPos(1,1,1)).is(Blocks.STONE),"route does not modify ground");
        h.succeed();
    }
    @GameTest(template=FabricGameTest.EMPTY_STRUCTURE) public void noDurabilityAndAttackSuppression(GameTestHelper h){
        var p=survival(h);
        var stack=new ItemStack(RedYarn.ITEM);reject(stack.isDamageableItem(),"user explicitly requested no durability");
        p.setItemSlot(EquipmentSlot.MAINHAND,stack);
        reject(RedYarn.ITEM.canAttackBlock(Blocks.STONE.defaultBlockState(),h.getLevel(),h.absolutePos(BlockPos.ZERO),p),"cannot mine");
        var result=AttackBlockCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,h.absolutePos(BlockPos.ZERO),net.minecraft.core.Direction.UP);
        check(result==InteractionResult.FAIL,"attack block callback blocks survival and creative breaking");
        var zombie=h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE,1,2,1);zombie.setNoAi(true);
        check(AttackEntityCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,zombie,null)==InteractionResult.FAIL,"yarn prevents entity attack");
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STICK));p.setItemSlot(EquipmentSlot.OFFHAND,stack);
        check(RedYarn.holds(p),"offhand protection");
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);reject(RedYarn.holds(p),"ordinary attacks restored after putting away yarn");
        check(AttackEntityCallback.EVENT.invoker().interact(p,h.getLevel(),InteractionHand.MAIN_HAND,zombie,null)==InteractionResult.PASS,"ordinary attack callback restored");
        h.succeed();
    }
}

