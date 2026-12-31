package org.firstinspires.ftc.teamcode;

import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.GATE_CYCLE_TIME_MS;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.shift;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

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

@TeleOp(name = "Teleop", group = "Example")
public class Teleop extends OpMode {

    public static Pose startingPose; //See ExampleAuto to understand how to use this
    protected boolean isRedAlliance;
    protected ShotCalculator.Side targetSide = ShotCalculator.Side.AUDIENCE;
    Gate gate;
    Transfer transfer;
    Intake intake;
    Turret turret;
    Shooter shooter;
    VoltageSensor voltageSensor;
    Hood hood;
    ShootingSequence shootingSequence;
    private Follower follower;
    private double offsetHeading;
    private double gamepad1RbTime;

    @Override
    public void init() {
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        turret = new Turret(hardwareMap);
        shooter = new Shooter(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
        hood = new Hood(hardwareMap);
        shootingSequence = new ShootingSequence(gate,transfer,intake);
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

        // Gamepad 2 dpad picks which hive to shoot at: up = scoring side (top), down = audience side (bottom)
        if (gamepad2.dpadUpWasPressed()) {
            targetSide = ShotCalculator.Side.SCORING;
        }
        if (gamepad2.dpadDownWasPressed()) {
            targetSide = ShotCalculator.Side.AUDIENCE;
        }

        ShotCalculator.ShotCommand bestShot = ShotCalculator.calculateShot(
                follower.pose().x(), follower.pose().y(),
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                isRedAlliance ? ShotCalculator.Alliance.RED : ShotCalculator.Alliance.BLUE,
                targetSide);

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

//        if (gamepad1.right_bumper){
//            gamepad1RbTime = ElapsedTime.MILLIS_IN_NANO;
//        }
//        if(gamepad1RbTime < GATE_CYCLE_TIME_MS){
//            shootingSequence.shoot();
//
//        }


        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * shift,
                -gamepad1.left_stick_x * shift,
                -gamepad1.right_stick_x * shift,
                follower.pose().heading() - offsetHeading
        );


        ManualDrive.driveOrHold(follower, powers);

        if (gamepad2.squareWasPressed()) {
            if (intake.getIntakePower() == 0) {
                intake.setIntake(1);
                transfer.setTransfer(1);
            } else {
                intake.setIntake(0);
                transfer.setTransfer(0);
            }
        }

        if (gamepad2.triangleWasPressed()) {
            intake.setIntake(-1);
            intake.setIntake(-1);
        }


        if (gamepad1.left_trigger > 0.1) {
            shift = 0.3;
        } else shift = 1;


        intake.periodic();
        transfer.periodic();
        Scheduler.execute();
        follower.update();

        telemetry.addData("RedAlliance", isRedAlliance);
        telemetry.addData("Target side", targetSide);
        telemetry.addData("Too close to shoot", bestShot.tooClose);
        telemetry.addData("followerHeading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("offsetHeading", Math.toDegrees(offsetHeading));
        telemetry.update();

    }

}
