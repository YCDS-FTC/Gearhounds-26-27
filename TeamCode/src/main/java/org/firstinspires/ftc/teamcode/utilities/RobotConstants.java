package org.firstinspires.ftc.teamcode.utilities;


import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.math.Pose;

@Config
public final class RobotConstants {

    public static double SHOOT_P = 0.0154;
    public static double SHOOT_I = 0.001;
    public static double SHOOT_D = 0;
    public static double SHOOT_F = 0.00044;
    public static final double SHOOTER_TICKS_PER_REVOLUTION = 28;

    public static double TURRET_P = 0.03;
    public static double TURRET_I = 0;
    public static double TURRET_D = 0.0012;
    public static double TURRET_F = 0;

    // Teleop: if the left stick is within this many degrees of the robot's own
    // forward/back/left/right, drive exactly along that axis. 0 turns it off.
    public static double DRIVE_SNAP_DEG = 10;


    /// Turret needs to go counter clockwise when given an increasing angle alue

    //Point the turret forward and put the angle that it returns in here to set that as the zero point
    //TURRET_OFFSET_DEG should be at 0 when you do that lowk
    public static double TURRET_OFFSET_DEG = 177.05;
    public static boolean TURRET_DIRECTION_REVERSED = true;
    // Angle from the robot's front (Pedro heading direction) to where the turret points at 0.
    // Counterclockwise positive, seen from above. Example: turret 0 points out the left side = 90.
    public static double TURRET_ZERO_FROM_FRONT_DEG = 0;
    public static double turretMaxDegees = 170;
    public static double minVoltage = 0.014;
    public static double maxVoltage = 3.257;

    public static double MIN_HOOD_ANGLE = .999;
    public static double MAX_HOOD_ANGLE = 0.38;

    public static double GATE_OPEN_POSITION = 0.12;
    public static double GATE_CLOSED_POSITION = 0.01;
    public static double GATE_CYCLE_TIME_MS = 490;
    public static double GATE_CYCLE_TIME_LONG = 700;

    public static double shift = 1;

    public static double FLOWER_UP_POS = 0.6;
    public static double FLOWER_DOWN_POS = 1.0;


    public static final double SHOOTER_FORWARD_OFFSET_INCHES = -1.3592125984251968; //inches
    public static final double SHOOTER_LEFT_OFFSET_INCHES = 0.25; //inches


    public static final Pose redResetPose = new Pose(8.375, 133.5, 0);
    public static final Pose blueResetPose = new Pose(133.5, 8.375, Math.toRadians(180));

}
