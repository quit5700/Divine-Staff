package cn.quit5700.divinestaff;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

final class DivineStaffContractTest {
    private static String source(String relative) throws Exception {
        return Files.readString(Path.of("src", relative), StandardCharsets.UTF_8);
    }

    @Test void modesAreLimitedLockedAndPersistedOnStaff() throws Exception {
        String data = source("main/java/cn/quit5700/divinestaff/DivineStaffData.java");
        assertTrue(data.contains("MAX_MODES = 32"));
        assertTrue(data.contains("!modes.get(index).isEmpty()"));
        assertTrue(data.contains("DataComponents.CUSTOM_DATA"));
        assertTrue(data.contains("template.copyWithCount(1)"));
    }

    @Test void firingConsumesInventoryButNeverTemplate() throws Exception {
        String firing = source("main/java/cn/quit5700/divinestaff/DivineStaffFiring.java");
        assertTrue(firing.contains("countMatching(player, template)"));
        assertTrue(firing.contains("consumeMatching(player, template, fired)"));
        assertTrue(firing.contains("player.isCreative() ? requested"));
        assertFalse(firing.contains("selectedTemplate(staff).shrink"));
        assertTrue(firing.contains("new ItemStack(Items.BUCKET, amount)"));
    }

    @Test void attackIsReservedForChargingAndCannotBreakBlocks() throws Exception {
        String mod = source("main/java/cn/quit5700/divinestaff/DivineStaffMod.java");
        String item = source("main/java/cn/quit5700/divinestaff/DivineStaffItem.java");
        assertTrue(mod.contains("AttackBlockCallback.EVENT"));
        assertTrue(mod.contains("AttackEntityCallback.EVENT"));
        assertTrue(item.contains("canDestroyBlock") || item.contains("mineBlock"));
        assertTrue(item.contains("return false"));
    }

    @Test void allLanguagesHaveSameKeys() throws Exception {
        Path lang = Path.of("src/main/resources/assets/divine_staff/lang");
        Set<String> baseline = null;
        try (var files = Files.list(lang)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                Set<String> keys = text.lines().filter(line -> line.stripLeading().startsWith("\"")).map(line -> line.split("\"")[1]).collect(java.util.stream.Collectors.toSet());
                if (baseline == null) baseline = keys;
                else assertEquals(baseline, keys, file.toString());
            }
        }
        assertNotNull(baseline);
        assertEquals(107, baseline.size());
    }

    @Test void arrowsUseTheVanillaArrowItemFactoryWithTheStaffAsWeapon() throws Exception {
        String firing = source("main/java/cn/quit5700/divinestaff/DivineStaffFiring.java");
        assertTrue(firing.contains("ArrowItem"));
        assertTrue(firing.contains("createArrow(level, template.copyWithCount(1), player, staff)"));
        assertFalse(firing.contains("new Arrow(level, player"));
    }

    @Test void modeSwitchCooldownIsIndependentFromFiringCooldown() throws Exception {
        String item = source("main/java/cn/quit5700/divinestaff/DivineStaffItem.java");
        assertTrue(item.contains("MODE_SWITCH_COOLDOWN_TICKS = 5L"));
        assertTrue(item.contains("MODE_SWITCH_AT"));
        assertFalse(item.contains("getCooldowns().addCooldown"));
    }

    @Test void emptyModeCannotAddAndSuccessfulAddSelectsTheNewMode() throws Exception {
        String screen = source("client/java/cn/quit5700/divinestaff/DivineStaffScreen.java");
        String networking = source("main/java/cn/quit5700/divinestaff/DivineStaffNetworking.java");
        assertFalse(screen.contains("new StringWidget"));
        assertFalse(screen.contains("screen.divine_staff.delete"));
        assertTrue(screen.contains("!modes.get(selected).isEmpty()"));
        assertTrue(networking.contains("DivineStaffData.select(staff, DivineStaffData.modes(staff).size() - 1)"));
    }

    @Test void tntUsesItsYawOffsetForEveryShot() throws Exception {
        String firing = source("main/java/cn/quit5700/divinestaff/DivineStaffFiring.java");
        assertTrue(firing.contains("player.getYRot() + yawOffset"));
        assertTrue(firing.contains("ShotDirections.fromRotation"));
        assertFalse(firing.contains("tnt.setDeltaMovement(player.getLookAngle().scale(3.0D))"));
    }

    @Test void modeNamesIncludeTheirConfiguredItemAndFitTheButton() throws Exception {
        String screen = source("client/java/cn/quit5700/divinestaff/DivineStaffScreen.java");
        assertTrue(screen.contains("template.getHoverName()"));
        assertTrue(screen.contains("plainSubstrByWidth"));
        assertTrue(screen.contains("screen.divine_staff.mode"));
    }
}
