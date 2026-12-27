package cn.quit5700.divinestaff;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LocatorLandingReadinessTest {
    @Test void waitingForAdjacentChunkIsNotAnUnsafeLanding() {
        assertEquals("landing_wait", LocatorLandingReadiness.failure(15, 0, (x, z) -> x <= 0));
        assertEquals("unsafe", LocatorLandingReadiness.failure(15, 0, (x, z) -> true));
    }

    @Test void negativeChunkBoundaryUsesTheDestinationNeighborhood() {
        assertEquals("landing_wait", LocatorLandingReadiness.failure(-16, -16, (x, z) -> x != -2 || z != -2));
        assertEquals("unsafe", LocatorLandingReadiness.failure(-16, -16, (x, z) -> true));
    }
}
