package cn.quit5700.divinestaff;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class ChargeRulesTest {
    @Test void fifteenTicksIsSingleShot() { assertEquals(1, ChargeRules.requestedShots(15)); }
    @Test void sixteenTicksIsTripleShot() { assertEquals(3, ChargeRules.requestedShots(16)); }
    @Test void everyLongerChargeRemainsTripleShot() {
        assertEquals(3, ChargeRules.requestedShots(17));
        assertEquals(3, ChargeRules.requestedShots(20));
        assertEquals(3, ChargeRules.requestedShots(100));
        assertEquals(3, ChargeRules.requestedShots(Long.MAX_VALUE));
    }
}
