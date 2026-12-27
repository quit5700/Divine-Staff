package cn.quit5700.divinestaff;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;

public final class DivineStaffMod implements ModInitializer {
    public static final String MOD_ID = "divine_staff";
    public static final Identifier DIVINE_STAFF_ID = Identifier.fromNamespaceAndPath(MOD_ID, "divine_staff");
    public static final Item DIVINE_STAFF = Registry.register(
            BuiltInRegistries.ITEM,
            DIVINE_STAFF_ID,
            new DivineStaffItem(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, DIVINE_STAFF_ID))
                    .stacksTo(1)));

    private static final Identifier PET_LOCATOR_ID = Identifier.fromNamespaceAndPath(MOD_ID, "pet_locator");
    public static final Item PET_LOCATOR = Registry.register(BuiltInRegistries.ITEM, PET_LOCATOR_ID, new PetLocator(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, PET_LOCATOR_ID))));

    @Override
    public void onInitialize() {
        PetLocator.initialize();
        VeilArmor.initialize();
        RedYarn.initialize();
        StaffRegistryContext.initialize();
        DivineStaffHelp.register();
        QuickBuildPageCompat.register(MOD_ID, 100, "tools", java.util.List.of(
                "divine_staff:divine_staff", "divine_staff:veil_chestplate", "divine_staff:red_yarn","divine_staff:orange_yarn","divine_staff:white_yarn","divine_staff:yellow_yarn","divine_staff:green_yarn","divine_staff:blue_yarn","divine_staff:cyan_yarn","divine_staff:pet_locator"));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(entries -> { entries.accept(DIVINE_STAFF); entries.accept(PET_LOCATOR); entries.accept(VeilArmor.CHESTPLATE); for(var yarn:RedYarn.ITEMS)entries.accept(yarn); });
        DivineStaffEntities.initialize();
        DivineStaffNetworking.registerServer();
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
                player.getItemInHand(hand).is(DIVINE_STAFF) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                player.getItemInHand(hand).is(DIVINE_STAFF) ? InteractionResult.FAIL : InteractionResult.PASS);
    }
}
