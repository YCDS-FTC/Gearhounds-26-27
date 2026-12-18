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
            new Zone(0, 22.75, 0, 40.8, 67, 58),
            new Zone(22.75, 46.8, 0, 40.8, 65,  59),
            new Zone(46.8, 70.75, 0, 40.8, 53.58, 60),
            new Zone(70.75, 94.75, 0, 40.8, 52, 58),
            new Zone(94.75, 106.75, 0, 40.8, 51, 57),
            new Zone (106.25,141.5,0,40.8,55,54)
    };

    // Field is 144 x 144, centered on (72, 72). The three sets below are mirrors of
    // redAudienceZones; re-derive them if the measured red audience values change.

    // Red audience mirrored across y = 72 (y -> 144 - y). Upper red hive tilted up.
    public static final Zone[] redScoringZones = {
            new Zone(0, 22.75, 103.2, 144, 67, 86),
            new Zone(22.75, 46.8, 103.2, 144, 65, 84),
            new Zone(46.8, 70.75, 103.2, 144, 64, 83),
            new Zone(70.75, 94.75, 103.2, 144, 50.6, 85.3),
            new Zone(94.75, 106.75, 103.2, 144, 50, 86),
            new Zone(106.25, 141.5, 103.2, 144, 55, 90)
    };

    // Red audience mirrored across x = 72 (x -> 144 - x), order reversed to keep x ascending.
    // Lower blue hive tilted up.
    public static final Zone[] blueAudienceZones = {
            new Zone(2.5, 37.75, 0, 40.8, 87, 54),
            new Zone(37.25, 49.25, 0, 40.8, 86, 57),
            new Zone(49.25, 73.25, 0, 40.8, 85, 61),
            new Zone(73.25, 97.2, 0, 40.8, 90, 50),
            new Zone(97.2, 121.25, 0, 40.8, 81, 56),
            new Zone(121.25, 144, 0, 40.8, 76, 58)
    };

    // Red audience rotated 180 degrees around (72, 72) (x -> 144 - x, y -> 144 - y).
    // Upper blue hive tilted up.
    public static final Zone[] blueScoringZones = {
            new Zone(2.5, 37.75, 103.2, 144, 89, 90),
            new Zone(37.25, 49.25, 103.2, 144, 95, 87),
            new Zone(49.25, 73.25, 103.2, 144, 93, 83),
            new Zone(73.25, 97.2, 103.2, 144, 84, 80),
            new Zone(97.2, 121.25, 103.2, 144, 82, 81),
            new Zone(121.25, 144, 103.2, 144, 80, 86)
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