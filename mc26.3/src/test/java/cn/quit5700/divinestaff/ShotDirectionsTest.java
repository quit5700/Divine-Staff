package cn.quit5700.divinestaff;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ShotDirectionsTest {
    @Test void tripleTntDirectionsAreDistinctAndKeepFullSpeed() {
        var left = ShotDirections.fromRotation(0, -5, 3);
        var center = ShotDirections.fromRotation(0, 0, 3);
        var right = ShotDirections.fromRotation(0, 5, 3);
        assertNotEquals(left, center);
        assertNotEquals(center, right);
        assertTrue(left.x() > center.x());
        assertTrue(right.x() < center.x());
        for (var direction : java.util.List.of(left, center, right)) {
            assertEquals(3.0, Math.sqrt(direction.x() * direction.x() + direction.y() * direction.y() + direction.z() * direction.z()), 0.000001);
        }
    }
}
