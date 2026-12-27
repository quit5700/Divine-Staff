package cn.quit5700.divinestaff;
import java.util.List;

public final class DivineStaffHelp {
    private DivineStaffHelp() {}
    public static boolean register() {
        boolean staff=QuickBuildHelpCompat.register("divine_staff",100,"divine_staff",
            "divine_staff:divine_staff","help.divine_staff.staff.title",List.of(
                List.of("help.divine_staff.staff.craft","help.divine_staff.staff.open","help.divine_staff.staff.lock","help.divine_staff.staff.switch"),
                List.of("help.divine_staff.staff.fire","help.divine_staff.staff.charge","help.divine_staff.staff.ammo","help.divine_staff.staff.bucket")));
        boolean armor=QuickBuildHelpCompat.register("divine_staff",110,"veil_chestplate",
            "divine_staff:veil_chestplate","help.divine_staff.armor.title",List.of(
                List.of("help.divine_staff.armor.craft","help.divine_staff.armor.stats","help.divine_staff.armor.enchant"),
                List.of("help.divine_staff.armor.wear","help.divine_staff.armor.remove","help.divine_staff.armor.damage")));
        boolean yarn=true;
        for(var color:YarnColor.values())yarn &= QuickBuildHelpCompat.register("divine_staff",120+color.ordinal(),color.itemId(),
            "divine_staff:"+color.itemId(),"help.divine_staff.yarn."+color.name+".title",List.of(
                List.of("help.divine_staff.yarn."+color.name+".craft","help.divine_staff.yarn.start","help.divine_staff.yarn.record"),
                List.of("help.divine_staff.yarn.stop","help.divine_staff.yarn.recover","help.divine_staff.yarn.visibility")));
        boolean locator=QuickBuildHelpCompat.register("divine_staff",130,"pet_locator",
            "divine_staff:pet_locator","item.divine_staff.pet_locator",List.of(
                List.of("locator.divine_staff.craft","locator.divine_staff.register"),
                List.of("locator.divine_staff.help")));
        return staff && armor && yarn && locator;
    }
}
