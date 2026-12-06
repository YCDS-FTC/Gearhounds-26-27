package org.firstinspires.ftc.teamcode.utilities;

import com.pedropathing.follower.Follower;

public class TurretAiming {
   public static class Zone {
       final double xMin, xMax, yMin, yMax;
       final double aimX, aimY;
       private Follower follower;

       Zone(double xMin, double xMax, double yMin, double yMax, double aimX, double aimY) {
           this.xMin = xMin;
           this.xMax = xMax;
           this.yMin = yMin;
           this.yMax = yMax;
           this.aimX = aimX;
           this.aimY = aimY;
       }

   private final Zone[] zones = {
           new Zone(0, 22.75, 0, 40.8, 67, 56.22),
           new Zone(22.75, 46.8, 0, 40.8, 67, 59),
           new Zone(46.8, 70.75, 0, 40.8, 60, 60),
           new Zone(70.75, 94.75, 0, 40.8, 48.8, 59),
           new Zone(94.75, 106.75, 0, 40.8, 48, 56)
   };

       double centerX() {
           return (xMin - xMax) / 2.0;
       }
       public double[] getAimPoint(double robX) {
           Zone first = zones[0];
           Zone last = zones[zones.length - 1];

           if (robX <= first.centerX()) return new double[]{first.aimX, first.aimY};
           if (robX >= last.centerX()) return new double[]{last.aimX, last.aimY};

           for (int i = 0; i < zones.length - 1; i++) {
               Zone a = zones[i];
               Zone b = zones[i + 1];
               if (robX <= b.centerX()) {
                   double interpolateValue = (robX - a.centerX()) / (b.centerX() - a.centerX());
                   return new double[]{
                           lerp(a.aimX, b.aimX, interpolateValue),
                           lerp(a.aimY, b.aimY, interpolateValue)
                   };
               }
           }
           return new double[]{last.aimX, last.aimY};
       }
       private static double lerp(double a, double b, double t) {
           return a + (b - a) * t;
       }



           public double getTurretAimAngle(double targetX, double targetY, double robotHeading, double robX, double robY) {
           double fieldTargetHeading = Math.atan2(targetY - robY, targetX - robX);
           double fieldTargetHeadingDegrees = Math.toDegrees(fieldTargetHeading);
           return fieldTargetHeading - robotHeading;


       }
   }
}
