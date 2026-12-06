package org.firstinspires.ftc.teamcode.utilities;

import com.pedropathing.follower.Follower;

public class TurretAiming {
   public static class Zone{
       final double xMin, xMax, yMin, yMax;
       final double aimX, aimY;
       private Follower follower;
       Zone(double xMin, double xMax, double yMin, double yMax, double aimX, double aimY) {
           this.xMin = xMin; this.xMax = xMax; this.yMin = yMin; this.yMax = yMax;
           this.aimX = aimX; this.aimY = aimY;
       }
   }
    private final Zone[] zones ={
            new Zone(0, 22.75, 0, 40.8, 67, 56.22),
            new Zone(22.75, 46.8, 0, 40.8, 67, 59),
            new Zone(46.8, 70.75, 0, 40.8, 60, 60),
            new Zone(70.75, 94.75, 0 , 40.8,48.8, 59),
            new Zone(94.75, 106.75,0, 40.8,48, 56)

    };


   public double getTurretAngle(double targetX, double targetY, double robotHeading, double robX, double robY){
    }
}
