package org.firstinspires.ftc.teamcode;

import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.shift;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Mechanisms.Flower;
import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.ShootingSequence;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;
import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
import org.firstinspires.ftc.teamcode.utilities.TurretAiming;

@TeleOp(name = "Teleop", group = "Example")
public class Teleop extends OpMode {

    public static Pose startingPose; //See ExampleAuto to understand how to use this
    protected boolean isRedAlliance;
    Gate gate;
    Transfer transfer;
    Intake intake;
    Turret turret;
    Shooter shooter;
    VoltageSensor voltageSensor;
    Hood hood;
    Flower flower;
    ShootingSequence shootingSequence;
    double[] aim;
    private Follower follower;
    private double offsetHeading;
    private double shooterX;
    private double gamepad1RbTime;

    @Override
    public void init() {
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        turret = new Turret(hardwareMap);
        shooter = new Shooter(hardwareMap);
        gate = new Gate(hardwareMap);
        flower = new Flower(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
        hood = new Hood(hardwareMap);
        shootingSequence = new ShootingSequence(gate, transfer, intake);
        follower = Constants.create(hardwareMap);

//        assert follower != null;
//        follower.setPose(startingPose == null ? new Pose(0,0,0) : startingPose);

    }

    @Override
    public void start() {
        Scheduler.reset();
    }

    @Override
    public void loop() {

        double robotX = follower.pose().x();
        double robotY = follower.pose().y();


        if (isRedAlliance) {
            if (robotY > 72) {
                aim = TurretAiming.getAimPoint(shooterX, TurretAiming.redScoringZones);
            } else {
                aim = TurretAiming.getAimPoint(shooterX, TurretAiming.redAudienceZones);
            }
        } else {
            if (robotY > 72) {
                aim = TurretAiming.getAimPoint(shooterX, TurretAiming.blueScoringZones);
            } else {
                aim = TurretAiming.getAimPoint(shooterX, TurretAiming.blueAudienceZones);
            }
        }
        double aimX = aim[0];
        double aimY = aim[1];

        ShotCalculator.ShotCommand bestShot = ShotCalculator.calculateShot(
                robotX, robotY,
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                aimX, aimY);

        shooterX = bestShot.shooterXInches;


        double turretAngle = bestShot.turretAngleDegrees;
        double wheelRpm = bestShot.wheelRpm;
        double servoPos = bestShot.servoPosition;


        shooter.periodic(wheelRpm, voltageSensor.getVoltage());
        turret.periodic(turretAngle);
        Scheduler.schedule(hood.setHood(servoPos));

        if (gamepad1.options) {
            offsetHeading = follower.pose().heading();
        }


        if (gamepad1.shareWasPressed()) {
            if (isRedAlliance) {
                follower.setPose(RobotConstants.redResetPose);
            } else {
                follower.setPose(RobotConstants.blueResetPose);
            }
        }

        if(gamepad1.dpadUpWasPressed()||gamepad2.dpadUpWasPressed()){
            Scheduler.schedule(flower.flowerUp);
        }
        if(gamepad1.dpadDownWasPressed()||gamepad2.dpadDownWasPressed()){
            Scheduler.schedule(flower.flowerDown);
        }
        if (gamepad1.rightBumperWasPressed()) {
            Scheduler.schedule(gate.cycleGate());
        }


        if (gamepad1.square || gamepad2.triangle) {
            Scheduler.schedule(transfer.setTransfer(-1));
            Scheduler.schedule(intake.setIntake(-1));
        }


        double driverHeading = follower.pose().heading() - offsetHeading;
        double[] drive = snapStick(-gamepad1.left_stick_y, -gamepad1.left_stick_x, driverHeading);

        DrivePowers powers = ManualDrive.fieldCentric(
                drive[0] * shift,
                drive[1] * shift,
                -gamepad1.right_stick_x * shift,
                driverHeading
        );


        ManualDrive.driveOrHold(follower, powers);

        if (gamepad2.squareWasPressed()) {
            if (intake.getIntakePower() == 0) {
                Scheduler.schedule(intake.setIntake(1));
                Scheduler.schedule(transfer.setTransfer(1));
            } else {
                Scheduler.schedule(intake.setIntake(0));
                Scheduler.schedule(transfer.setTransfer(0));
            }
        }


        if (gamepad1.left_trigger > 0.1) {
            shift = 0.3;
        } else shift = 1;

        Scheduler.execute();
        follower.update();

        telemetry.addData("RedAlliance", isRedAlliance);
        telemetry.addData("followerHeading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("offsetHeading", Math.toDegrees(offsetHeading));
        telemetry.update();

    }

    /**
     * Field-centric stick in, field-centric stick out. If the stick points within
     * DRIVE_SNAP_DEG of the ROBOT's own forward/back/left/right (wherever the robot is
     * facing), snap it onto that line so the robot drives purely straight or purely strafes.
     * Keeps the stick's magnitude, so speed doesn't change.
     *
     * @param robotHeading robot heading relative to the driver frame, radians, CCW positive
     */
    private static double[] snapStick(double forward, double strafe, double robotHeading) {
        double magnitude = Math.hypot(forward, strafe);
        if (magnitude < 1e-6 || RobotConstants.DRIVE_SNAP_DEG <= 0) {
            return new double[]{forward, strafe};
        }
        double angle = Math.atan2(strafe, forward);
        // Stick direction measured from the robot's front
        double relative = angle - robotHeading;
        double nearestAxis = Math.round(relative / (Math.PI / 2)) * (Math.PI / 2);
        if (Math.abs(relative - nearestAxis) <= Math.toRadians(RobotConstants.DRIVE_SNAP_DEG)) {
            angle = robotHeading + nearestAxis;
        }
        return new double[]{magnitude * Math.cos(angle), magnitude * Math.sin(angle)};
    }

}
