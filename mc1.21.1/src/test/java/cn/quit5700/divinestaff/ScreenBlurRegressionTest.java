package cn.quit5700.divinestaff;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
class ScreenBlurRegressionTest {
 private void check(String name) throws Exception {
  String source=Files.readString(Path.of("src/client/java/cn/quit5700/divinestaff",name+".java"),StandardCharsets.UTF_8);
  int background=source.indexOf("public void renderBackground(");
  assertTrue(background>=0,name+" must own its background phase");
  int parent=source.indexOf("super.renderBackground(",background);
  int panel=source.indexOf("StaffUiStyle.sprite(",background);
  assertTrue(parent>background && parent<panel,name+" must blur before drawing the panel");
  int next=source.indexOf("@Override",panel);
  String phase=source.substring(background,next<0?source.length():next);
  assertTrue(phase.contains("StaffUiStyle.label("));
  assertFalse(phase.contains("super.render("));
 }
 @Test void recoveryTextAfterBlur() throws Exception {check("YarnRecoverScreen");}
 @Test void settingsTitleAfterBlur() throws Exception {check("DivineStaffScreen");}
}
