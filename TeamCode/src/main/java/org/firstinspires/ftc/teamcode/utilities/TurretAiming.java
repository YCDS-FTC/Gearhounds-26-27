package org.firstinspires.ftc.teamcode.utilities;

public class TurretAiming {

    public static class Zone {
        final double xMin, xMax, yMin, yMax;
        final double aimX, aimY;

        Zone(double xMin, double xMax, double yMin, double yMax, double aimX, double aimY) {
            this.xMin = xMin;
            this.xMax = xMax;
            this.yMin = yMin;
            this.yMax = yMax;
            this.aimX = aimX;
            this.aimY = aimY;
        }

        double centerX() {
            return (xMin + xMax) / 2.0;
        }
    }

    // Audience side is the bottom of the field (low y), scoring side is the top (high y).
    // Every array must stay in ascending x order for getAimPoint to work.

    // Measured. Lower red hive tilted up, robot on the audience side.
    public static final Zone[] redAudienceZones = {
            new Zone(0, 22.75, 0, 40.8, 57.8, 51.19),
            new Zone(22.75, 46.8, 0, 40.8, 57.8, 51.19),
            new Zone(46.8, 70.75, 0, 40.8, 57.8, 51.19),
            new Zone(70.75, 94.75, 0, 40.8, 57.8, 51.199),
            new Zone(94.75, 106.75, 0, 40.8, 57.8, 51.19)
    };
//       new Zone(0, 22.75, 0, 40.8, 67, 56.22),
//            new Zone(22.75, 46.8, 0, 40.8, 67, 59),
//            new Zone(46.8, 70.75, 0, 40.8, 60, 60),
//            new Zone(70.75, 94.75, 0, 40.8, 48.8, 59),
//            new Zone(94.75, 106.75, 0, 40.8, 48, 56)

    // Red audience mirrored across the seesaw pivot (y = 72). Upper red hive tilted up.
    public static final Zone[] redScoringZones = {
            new Zone(0, 22.75, 103.2, 144, 67, 87.78),
            new Zone(22.75, 46.8, 103.2, 144, 67, 85),
            new Zone(46.8, 70.75, 103.2, 144, 60, 84),
            new Zone(70.75, 94.75, 103.2, 144, 48.8, 85),
            new Zone(94.75, 106.75, 103.2, 144, 48, 88)
    };

    // Red audience mirrored across x = 72. Lower blue hive tilted up.
    public static final Zone[] blueAudienceZones = {
            new Zone(37.25, 49.25, 0, 40.8, 96, 56),
            new Zone(49.25, 73.25, 0, 40.8, 95.2, 59),
            new Zone(73.25, 97.2, 0, 40.8, 84, 60),
            new Zone(97.2, 121.25, 0, 40.8, 77, 59),
            new Zone(121.25, 144, 0, 40.8, 77, 56.22)
    };

    // Red audience rotated 180 degrees around (72, 72). Upper blue hive tilted up.
    public static final Zone[] blueScoringZones = {
            new Zone(37.25, 49.25, 103.2, 144, 96, 88),
            new Zone(49.25, 73.25, 103.2, 144, 95.2, 85),
            new Zone(73.25, 97.2, 103.2, 144, 84, 84),
            new Zone(97.2, 121.25, 103.2, 144, 77, 85),
            new Zone(121.25, 144, 103.2, 144, 77, 87.78)
    };

    public static double[] getAimPoint(double robX, Zone[] zones) {
        Zone first = zones[0];
        Zone last = zones[zones.length - 1];

        if (robX <= first.centerX()) return new double[]{first.aimX, first.aimY};
        if (robX >= last.centerX()) return new double[]{last.aimX, last.aimY};

        for (int i = 0; i < zones.length - 1; i++) {
            Zone a = zones[i];
            Zone b = zones[i + 1];
            if (robX <= b.centerX()) {
                double t = (robX - a.centerX()) / (b.centerX() - a.centerX());
                return new double[]{
                        lerp(a.aimX, b.aimX, t),
                        lerp(a.aimY, b.aimY, t)
                };
            }
        }
        return new double[]{last.aimX, last.aimY};
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}