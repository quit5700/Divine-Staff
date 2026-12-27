package cn.quit5700.divinestaff;

import java.util.function.BiPredicate;

final class LocatorLandingReadiness {
    private LocatorLandingReadiness() {}

    static String failure(int centerX, int centerZ, BiPredicate<Integer, Integer> loaded) {
        // Search radius 8, plus the footprint of the largest supported mount.
        int margin = 12;
        for (int x = (centerX - margin) >> 4; x <= (centerX + margin) >> 4; x++) {
            for (int z = (centerZ - margin) >> 4; z <= (centerZ + margin) >> 4; z++) {
                if (!loaded.test(x, z)) return "landing_wait";
            }
        }
        return "unsafe";
    }
}
