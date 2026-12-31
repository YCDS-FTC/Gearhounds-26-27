package org.firstinspires.ftc.teamcode.Tuners;

import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.GATE_CLOSED_POSITION;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.shift;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.Mechanisms.Flower;
import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Led;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.ShootingSequence;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;
import org.firstinspires.ftc.teamcode.utilities.Shootervalues;
import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
import org.firstinspires.ftc.teamcode.utilities.TurretAiming;

@Config
@Utility(name = "SuperShotTuner")
public class SuperShotTuner extends OpMode {

    // ---- Tune these in Dashboard ----
    public static double TestingshooterRpm = 0;
    public static double hoodAngle = 0.999;
    public static boolean isRedAlliance = false;
    public static double rpmScale = 1; // telemetry only
    public static double transferSpeed = .65;
    public static double cutoff = 7.3;
    private Follower follower;
    private double offsetHeading;
    private double shooterX;
    private double[] aim;
    private double desired_aimX;
    private double desired_aimY;

    Gate gate;
    Transfer transfer;
    Intake intake;
    Turret turret;
    Shooter shooter;
    VoltageSensor voltageSensor;
    Hood hood;
    Flower flower;
    Led led;
    ShootingSequence shootingSequence;
    private Shootervalues shooterValues;

    @Override
    public void init() {
        FtcDashboard.getInstance().setTelemetryTransmissionInterval(25);
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        turret = new Turret(hardwareMap);
        shooter = new Shooter(hardwareMap);
        gate = new Gate(hardwareMap);
        led = new Led(hardwareMap);
        flower = new Flower(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
        hood = new Hood(hardwareMap);
        shootingSequence = new ShootingSequence(gate, transfer, intake);
        follower = Constants.create(hardwareMap);
        shooterValues = new Shootervalues();
    }

    @Override
    public void start() {
        Scheduler.reset();
        Scheduler.schedule(gate.setGate(GATE_CLOSED_POSITION));
        Scheduler.schedule(transfer.periodic(() -> cutoff));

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

        ShotCalculator.ShotCommand testShot = ShotCalculator.calculateShot(
                robotX, robotY,
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                aimX, aimY);

        shooterX = testShot.shooterXInches;

        double turretAngle = testShot.turretAngleDegrees;
        double wheelRpm = testShot.wheelRpm;   // table value, shown for reference
        double servoPos = testShot.servoPosition; // table value, shown for reference
        double distanceToAimPointInches = Math.hypot(aimX - testShot.shooterXInches, aimY - testShot.shooterYInches);


        double shootRpm = shooterValues.getShootPower.get(distanceToAimPointInches);
        double hoodPos = shooterValues.getHoodAngle.get(distanceToAimPointInches);
        // Manual shooter and hood
        shooter.periodic(wheelRpm, voltageSensor.getVoltage());

        if (gamepad2.psWasPressed()) {
            turret.periodic(0);
        } else {
            turret.periodic(turretAngle);
        }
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

        if (gamepad1.dpadUpWasPressed() || gamepad2.dpadUpWasPressed()) {
            Scheduler.schedule(flower.flowerUp);
        }
        if (gamepad1.dpadDownWasPressed() || gamepad2.dpadDownWasPressed()) {
            Scheduler.schedule(flower.flowerDown);
        }
        if (gamepad1.rightBumperWasPressed()) {
            Scheduler.schedule(shootingSequence.shoot());
            Scheduler.schedule(led.ledGreen(0.666));
        }
        if(gamepad1.leftBumperWasPressed()){
            Scheduler.schedule(shootingSequence.shootSlow(transferSpeed));

        }

        if (gamepad1.square || gamepad2.circle) {
            Scheduler.schedule(transfer.setTransfer(-1));
            Scheduler.schedule(intake.setIntake(-1));
        }

        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * shift,
                -gamepad1.left_stick_x * shift,
                -gamepad1.right_stick_x * shift,
                follower.pose().heading() - offsetHeading
        );

        ManualDrive.driveOrHold(follower, powers);

        if (gamepad2.squareWasPressed()) {
            Scheduler.schedule(intake.setIntake(0));
            Scheduler.schedule(transfer.setTransfer(0));
        }
        if (gamepad2.triangleWasPressed()) {
            Scheduler.schedule(intake.setIntake(1));
            Scheduler.schedule(transfer.setTransfer(1));
        }

        if (gamepad1.left_trigger > 0.1) {
            shift = 0.3;
        } else shift = 1;

        Scheduler.execute();
        follower.update();

        double centeredXInches = follower.pose().x() - 70.75;
        double centeredYInches = follower.pose().y() - 70.75;

        TelemetryPacket fieldPacket = new TelemetryPacket();
        fieldPacket.put("Robot x", centeredYInches);
        fieldPacket.put("Robot y", -centeredXInches);
        fieldPacket.put("Robot heading", follower.pose().heading() - Math.PI / 2);
        fieldPacket.put("shooterTarget", TestingshooterRpm);
        fieldPacket.put("shooterRpm", shooter.getRpm());
        FtcDashboard.getInstance().sendTelemetryPacket(fieldPacket);


        // ---- Inputs to the shot calculator ----
        telemetry.addLine("--- Inputs ---");
        telemetry.addData("transferVoltage", transfer.getTransferVoltage());
        telemetry.addData("Robot X (in)", follower.pose().x());
        telemetry.addData("Robot Y (in)", follower.pose().y());
        telemetry.addData("Heading (deg)", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Velocity X (in/s)", follower.velocity().vx);
        telemetry.addData("Velocity Y (in/s)", follower.velocity().vy);
        telemetry.addData("Aim X (in) [used]", aimX);
        telemetry.addData("Aim Y (in) [used]", aimY);
        telemetry.addData("Zone aim X (in) [not used]", desired_aimX);
        telemetry.addData("Zone aim Y (in) [not used]", desired_aimY);
        telemetry.addData("RedAlliance", isRedAlliance);
        telemetry.addData("offsetHeading", Math.toDegrees(offsetHeading));
        telemetry.addData("transferVoltage", transfer.getTransferVoltage());

        // ---- Shooter position (robot pose + offsets) ----
        telemetry.addLine("--- Shooter position ---");
        telemetry.addData("Forward offset (in)", RobotConstants.SHOOTER_FORWARD_OFFSET_INCHES);
        telemetry.addData("Left offset (in)", RobotConstants.SHOOTER_LEFT_OFFSET_INCHES);
        telemetry.addData("Shooter X (in)", testShot.shooterXInches);
        telemetry.addData("Shooter Y (in)", testShot.shooterYInches);
        telemetry.addData("Distance to aim point (in)", distanceToAimPointInches);

        // ---- Moving-shot correction ----
        telemetry.addLine("--- Moving shot ---");
        telemetry.addData("Virtual target X (in)", testShot.virtualTargetXInches);
        telemetry.addData("Virtual target Y (in)", testShot.virtualTargetYInches);
        telemetry.addData("Distance to virtual target (in)", testShot.distanceToVirtualTargetInches);
        telemetry.addData("Flight time (s)", testShot.flightTimeSeconds);
        telemetry.addData("Field aim angle (deg)", testShot.fieldAimAngleDegrees);
        telemetry.addData("Turret zero from front (deg)", RobotConstants.TURRET_ZERO_FROM_FRONT_DEG);

        // ---- Outputs ----
        telemetry.addLine("--- Outputs ---");
        telemetry.addData("Turret angle (deg)", turretAngle);
        telemetry.addData("Wheel RPM (table)", wheelRpm);
        telemetry.addData("RPM scale", rpmScale);
        telemetry.addData("Wheel RPM (commanded)", TestingshooterRpm);
        telemetry.addData("Servo pos", servoPos);
        telemetry.addData("Hood angle (commanded)", hoodAngle);

        // ---- Measured ----
        telemetry.addLine("--- Measured ---");
        telemetry.addData("Measured RPM", shooter.getRpm());
        telemetry.addData("Measured turret angle (deg)", turret.getTurretAngle());
        telemetry.addData("Turret safeTarget (deg)", turret.safeTarget);
        telemetry.addData("Battery voltage", voltageSensor.getVoltage());
        telemetry.update();
    }
}