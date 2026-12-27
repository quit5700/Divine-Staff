package cn.quit5700.divinestaff;

public final class ShotDirections {
    private ShotDirections() {}

    public static Direction fromRotation(float pitchDegrees, float yawDegrees, float speed) {
        double pitch = Math.toRadians(pitchDegrees);
        double yaw = Math.toRadians(yawDegrees);
        double horizontal = Math.cos(pitch) * speed;
        return new Direction(-Math.sin(yaw) * horizontal, -Math.sin(pitch) * speed, Math.cos(yaw) * horizontal);
    }

    public record Direction(double x, double y, double z) {}
}
