package cn.quit5700.divinestaff;

public final class ChargeRules {
    public static final long TRIPLE_SHOT_TICKS = 16L;
    private ChargeRules() {}
    public static int requestedShots(long elapsedTicks) { return elapsedTicks >= TRIPLE_SHOT_TICKS ? 3 : 1; }
}
