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
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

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

@Config
@Utility(name = "SuperShotTuner")
public class SuperShotTuner extends OpMode {
    private Follower follower;

    private FtcDashboard dashboard;
    private double offsetHeading;
    private boolean isRedAlliance = true;
    public static double rpmScale = 1;
    // true: aim at the zone aim point for tunerAlliance and tunerSide.
    // false: aim at the point below, which you can change on FTC Dashboard.
    public static boolean useZones = false;
    public static ShotCalculator.Alliance tunerAlliance = ShotCalculator.Alliance.RED;
    public static ShotCalculator.Side tunerSide = ShotCalculator.Side.AUDIENCE;
    public static double aimX;
    public static double aimY;
    public static double power = 0.65;
    // Must stay inside ShotTableData.HEIGHT_METERS. Outside it, the table's top or bottom row is used.
    public static double aimHeightMeters = 1.513;
    Turret turret;
    Shooter shooter;
    Hood hood;
    VoltageSensor voltageSensor;
    Intake intake;
    Transfer transfer;
    Gate gate;
    ShootingSequence shootingSequence;


    @Override
    public void init() {
        Scheduler.reset();
        dashboard = FtcDashboard.getInstance();
        dashboard.setTelemetryTransmissionInterval(25);
        turret = new Turret(hardwareMap);
        shooter = new Shooter(hardwareMap);
        hood = new Hood(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
        intake = new Intake(hardwareMap);
        transfer = new Transfer(hardwareMap);
        gate = new Gate(hardwareMap);
        shootingSequence = new ShootingSequence(gate, transfer, intake);
        follower = Constants.create(hardwareMap);

    }

    @Override
    public void start() {
        Scheduler.reset();
        Scheduler.schedule(gate.setGate(GATE_CLOSED_POSITION));
        Scheduler.schedule(transfer.periodic());

    }
    @Override
    public void loop() {
        follower.update();

        if(gamepad1.triangleWasPressed()){
            Scheduler.schedule(intake.setIntake(1));
            Scheduler.schedule(transfer.setTransfer(1));
        }
        if(gamepad1.circleWasPressed()){
            Scheduler.schedule(intake.setIntake(0));
            Scheduler.schedule(transfer.setTransfer(0));
        }

        ShotCalculator.AimPoint zoneAimPoint = ShotCalculator.getAimPoint(follower.pose().x(), follower.pose().y(), tunerAlliance, tunerSide);

        ShotCalculator.ShotCommand testShot;
        if (useZones) {
            testShot = ShotCalculator.calculateShot(
                    follower.pose().x(), follower.pose().y(),
                    Math.toDegrees(follower.pose().heading()),
                    follower.velocity().vx, follower.velocity().vy,
                    tunerAlliance, tunerSide);
        } else {
            testShot = ShotCalculator.calculateShot(
                    follower.pose().x(), follower.pose().y(),
                    Math.toDegrees(follower.pose().heading()),
                    follower.velocity().vx, follower.velocity().vy,
                    aimX, aimY, aimHeightMeters);
        }

        double turretAngle = testShot.turretAngleDegrees;
        double wheelRpm = testShot.wheelRpm;
        double servoPos = testShot.servoPosition;


        shooter.periodic(wheelRpm * rpmScale, voltageSensor.getVoltage());
        turret.periodic(turretAngle);
        Scheduler.schedule(hood.setHood(servoPos));
        Scheduler.execute();

        if (gamepad1.shareWasPressed()) {
            if (isRedAlliance) {
                follower.setPose(RobotConstants.redResetPose);
            } else {
                follower.setPose(RobotConstants.blueResetPose);
            }
        }

        if(gamepad1.triangleWasPressed()){
            Scheduler.schedule(intake.setIntake(1));
            Scheduler.schedule(transfer.setTransfer(1));
        }
        if(gamepad1.circleWasPressed()){
            Scheduler.schedule(intake.setIntake(0));
            Scheduler.schedule(transfer.setTransfer(0));
        }
        if (gamepad1.rightBumperWasPressed()) {
            Scheduler.schedule(shootingSequence.shoot());
        }
        if(gamepad1.leftBumperWasPressed()){
            Scheduler.schedule(shootingSequence.shootSlow(power));
        }

        if (gamepad1.options) {
            offsetHeading = follower.pose().heading() - (isRedAlliance? Math.toRadians(180) : 0);
        }
        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * shift,
                -gamepad1.left_stick_x * shift,
                -gamepad1.right_stick_x * shift,
                follower.pose().heading() - offsetHeading
        );


        ManualDrive.driveOrHold(follower, powers);


        double centeredXInches = follower.pose().x() - 70.75;
        double centeredYInches = follower.pose().y() - 70.75;

        TelemetryPacket fieldPacket = new TelemetryPacket();
        fieldPacket.put("Robot x", centeredYInches);
        fieldPacket.put("Robot y", -centeredXInches);
        fieldPacket.put("Robot heading", follower.pose().heading() - Math.PI / 2);
        fieldPacket.put("shooterTarget", wheelRpm);
        fieldPacket.put("shooterVelocity", shooter.getRpm());
        FtcDashboard.getInstance().sendTelemetryPacket(fieldPacket);

        double distanceToAimPointInches = Math.hypot(testShot.aimXInches - testShot.shooterXInches,
                testShot.aimYInches - testShot.shooterYInches);

        // ---- Inputs to the shot calculator ----
        telemetry.addData("intakeVolts", intake.getIntakeVoltage());
        telemetry.addLine("--- Inputs ---");
        telemetry.addData("Robot X (in)", follower.pose().x());
        telemetry.addData("Robot Y (in)", follower.pose().y());
        telemetry.addData("Heading (deg)", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Velocity X (in/s)", follower.velocity().vx);
        telemetry.addData("Velocity Y (in/s)", follower.velocity().vy);
        telemetry.addData("Using zones", useZones);
        telemetry.addData("Aim X (in) [used]", testShot.aimXInches);
        telemetry.addData("Aim Y (in) [used]", testShot.aimYInches);
        telemetry.addData("Aim height (m) [used]", testShot.aimHeightMeters);
        telemetry.addData("Zone aim X (in)", zoneAimPoint.xInches);
        telemetry.addData("Zone aim Y (in)", zoneAimPoint.yInches);
        telemetry.addData("Zone aim height (m)", zoneAimPoint.heightMeters);
        telemetry.addData("Too close (ball goes long)", testShot.tooClose);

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
        telemetry.addData("Wheel RPM (commanded)", wheelRpm * rpmScale);
        telemetry.addData("Servo pos", servoPos);

        // ---- Measured ----
        telemetry.addLine("--- Measured ---");
        telemetry.addData("Measured RPM", shooter.getRpm());
        telemetry.addData("Measured turret angle (deg)", turret.getTurretAngle());
        telemetry.addData("Turret safeTarget (deg)", turret.safeTarget);
        telemetry.addData("Battery voltage", voltageSensor.getVoltage());
        telemetry.update();
    }

}
