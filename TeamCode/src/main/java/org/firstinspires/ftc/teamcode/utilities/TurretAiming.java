package org.firstinspires.ftc.teamcode.utilities;

public class TurretAiming {

    public static class Zone {
        final double xMin, xMax, yMin, yMax;
        final double aimX, aimY;
        boolean snap = false; // true = never interpolate with this zone

        Zone(double xMin, double xMax, double yMin, double yMax, double aimX, double aimY) {
            this.xMin = xMin;
            this.xMax = xMax;
            this.yMin = yMin;
            this.yMax = yMax;
            this.aimX = aimX;
            this.aimY = aimY;
        }

        // Chainable: new Zone(...).snap()
        Zone snap() {
            this.snap = true;
            return this;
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
            new Zone(22.75, 46.8, 0, 40.8, 65, 59),
            new Zone(46.8, 70.75, 0, 40.8, 53.58, 60).snap(),
            new Zone(70.75, 94.75, 0, 40.8, 48, 59),
            new Zone(94.75, 106.75, 0, 40.8, 49, 60),
            new Zone(106.25, 141.5, 0, 40.8, 48, 55)
    };

    // Field is 141.5 x 141.5, centered on (70.75, 70.75). The three sets below are mirrors of
    // redAudienceZones; re-derive them if the measured red audience values change.
    // The .snap() flag marks the outlier zone, so move it too if the red outlier changes.

    // Red audience mirrored across y = 70.75 (y -> 141.5 - y). Upper red hive tilted up.
    public static final Zone[] redScoringZones = {
            new Zone(0, 22.75, 100.7, 141.5, 67, 83.5),
            new Zone(22.75, 46.8, 100.7, 141.5, 65, 82.5),
            new Zone(46.8, 70.75, 100.7, 141.5, 53.58, 81.5).snap(),
            new Zone(70.75, 94.75, 100.7, 141.5, 48, 82.5),
            new Zone(94.75, 106.75, 100.7, 141.5, 49, 81.5),
            new Zone(106.25, 141.5, 100.7, 141.5, 48, 86.5)
    };

    // Red audience mirrored across x = 70.75 (x -> 141.5 - x), order reversed to keep x ascending.
    // Lower blue hive tilted up.
    public static final Zone[] blueAudienceZones = {
            new Zone(0, 35.25, 0, 40.8, 93.5, 55),
            new Zone(34.75, 46.75, 0, 40.8, 92.5, 60),
            new Zone(46.75, 70.75, 0, 40.8, 93.5, 59),
            new Zone(70.75, 94.7, 0, 40.8, 87.92, 60).snap(),
            new Zone(94.7, 118.75, 0, 40.8, 76.5, 59),
            new Zone(118.75, 141.5, 0, 40.8, 74.5, 58)
    };

    // Red audience rotated 180 degrees around (70.75, 70.75) (x -> 141.5 - x, y -> 141.5 - y),
    // order reversed to keep x ascending. Upper blue hive tilted up.
    public static final Zone[] blueScoringZones = {
            new Zone(0, 35.25, 100.7, 141.5, 93.5, 86.5),
            new Zone(34.75, 46.75, 100.7, 141.5, 92.5, 81.5),
            new Zone(46.75, 70.75, 100.7, 141.5, 93.5, 82.5),
            new Zone(70.75, 94.7, 100.7, 141.5, 87.92, 81.5).snap(),
            new Zone(94.7, 118.75, 100.7, 141.5, 76.5, 82.5),
            new Zone(118.75, 141.5, 100.7, 141.5, 74.5, 83.5)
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
                // Either zone is flagged: snap to whichever center is closer
                if (a.snap || b.snap) {
                    Zone nearest = (robX - a.centerX() <= b.centerX() - robX) ? a : b;
                    return new double[]{nearest.aimX, nearest.aimY};
                }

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