package cn.quit5700.divinestaff;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

final class StaffUiRegressionTest {
    @Test void confirmationFitsItsContentAndRemainsSmallerThanMainPanel() {
        for (int lines = 1; lines <= 8; lines++) {
            var dialog = StaffUiLayout.confirmation(320, 240, lines, 9);
            assertTrue(dialog.panelHeight() < StaffUiLayout.centered(320, 240).panelHeight());
            assertTrue(dialog.panelHeight() - 90 >= lines * 9 - 4);
            assertEquals((240 - dialog.panelHeight()) / 2, dialog.top());
            assertTrue(dialog.top() >= 0 && dialog.top() + dialog.panelHeight() <= 240);
        }
    }

    @Test void allInventoryCellsKeepTheirOriginalJavaSlotsWithoutDuplicates() {
        var layout = StaffUiLayout.centered(320, 240);
        var seen = new HashSet<Integer>();
        for (int cell = 0; cell < 36; cell++) assertTrue(seen.add(layout.inventorySlot(cell)));
        assertEquals(36, seen.size());
        assertEquals(9, layout.inventorySlot(0));
        assertEquals(35, layout.inventorySlot(26));
        assertEquals(0, layout.inventorySlot(27));
        assertEquals(8, layout.inventorySlot(35));
        assertThrows(IllegalArgumentException.class, () -> layout.inventorySlot(-1));
        assertThrows(IllegalArgumentException.class, () -> layout.inventorySlot(36));
    }

    @Test void inventoryAndCloseButtonStayInsideSupportedGuiSizes() {
        for (int[] size : new int[][]{{320,240},{427,240},{640,360},{960,540},{1920,1080},{320,224}}) {
            var layout = StaffUiLayout.centered(size[0], size[1]);
            assertTrue(layout.left() >= 0 && layout.top() >= 0);
            assertTrue(layout.left() + 190 <= size[0]);
            assertTrue(layout.top() + layout.panelHeight() <= size[1]);
            for (int cell = 0; cell < 36; cell++) {
                assertTrue(layout.inventoryX(cell) >= layout.left());
                assertTrue(layout.inventoryX(cell) + 18 <= layout.left() + 190);
                assertTrue(layout.inventoryY(cell) + 18 < layout.closeY());
            }
            assertTrue(layout.top() + 178 < layout.closeY());
            assertTrue(layout.closeY() + 18 <= size[1]);
        }
    }

    @Test void everyModeIsReachableExactlyOnceIncludingTheLastPartialPage() {
        for (int count = 1; count <= 32; count++) {
            var seen = new HashSet<Integer>();
            for (int page = 0; page < StaffUiLayout.pageCount(count); page++) {
                int first = StaffUiLayout.pageStart(page, count);
                for (int i = first; i < Math.min(count, first + StaffUiLayout.MODES_PER_PAGE); i++)
                    assertTrue(seen.add(i));
            }
            assertEquals(count, seen.size());
            assertEquals(0, StaffUiLayout.pageStart(-1, count));
            assertTrue(StaffUiLayout.pageStart(100, count) < count);
        }
    }

    @Test void allEightTranslationsHaveRealTextAndMatchingPlaceholders() throws Exception {
        Path root = Path.of("src/main/resources/assets/divine_staff/lang");
        var baseline = JsonParser.parseString(Files.readString(root.resolve("en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        var placeholders = Pattern.compile("%(?:\\d+\\$)?[sd]");
        for (String language : List.of("en_us","zh_cn","zh_tw","ja_jp","ko_kr","de_de","fr_fr","es_es")) {
            var translated = JsonParser.parseString(Files.readString(root.resolve(language + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(baseline.keySet(), translated.keySet(), language);
            for (String key : baseline.keySet()) {
                String text = translated.get(key).getAsString();
                assertFalse(text.isBlank(), language + ": " + key);
                assertFalse(text.contains("??") || text.contains("\uFFFD"), language + ": " + key);
                assertEquals(placeholders.matcher(baseline.get(key).getAsString()).results().map(m -> m.group()).toList(),
                        placeholders.matcher(text).results().map(m -> m.group()).toList(), language + ": " + key);
            }
        }
        var chinese = JsonParser.parseString(Files.readString(root.resolve("zh_cn.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("神箭法杖", chinese.get("item.divine_staff.divine_staff").getAsString());
        assertEquals("选择模式", chinese.get("screen.divine_staff.mode_menu").getAsString());
    }
}
