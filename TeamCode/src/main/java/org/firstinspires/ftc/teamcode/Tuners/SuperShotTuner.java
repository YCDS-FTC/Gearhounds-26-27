package org.firstinspires.ftc.teamcode.Tuners;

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

import org.firstinspires.ftc.teamcode.Mechanisms.Flower;
import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;
import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
import org.firstinspires.ftc.teamcode.utilities.TurretAiming;

@Config
@Utility(name = "SuperShotTuner")
public class SuperShotTuner extends OpMode {
    private Follower follower;

    private FtcDashboard dashboard;
    private double offsetHeading;
    private boolean isRedAlliance = true;
    public static double rpmScale = 1;
    public static double aimX;
    public static double aimY;
    Turret turret;
    Shooter shooter;
    Hood hood;
    VoltageSensor voltageSensor;
    Intake intake;
    Transfer transfer;
    Gate gate;
    Flower flower;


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
        flower = new Flower(hardwareMap);
        follower = Constants.create(hardwareMap);

    }

    @Override
    public void start() {
        Scheduler.schedule(flower.flowerUp);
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
        if(gamepad1.rightBumperWasPressed()){
            Scheduler.schedule(gate.cycleGate());
        }

        if (gamepad1.dpadUpWasPressed()){
            Scheduler.schedule(flower.flowerUp);
        }

        if (gamepad1.dpadDownWasPressed()){
            Scheduler.schedule(flower.flowerDown);
        }

        double[] aim = TurretAiming.getAimPoint(follower.pose().x(), TurretAiming.redAudienceZones);
        double desired_aimX = aim[0];
        double desired_aimY = aim[1];

        ShotCalculator.ShotCommand testShot = ShotCalculator.calculateShot(
                follower.pose().x(), follower.pose().y(),
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                aimX, aimY);

        double turretAngle = testShot.turretAngleDegrees;
        double wheelRpm = testShot.wheelRpm;
        double servoPos = testShot.servoPosition;


        shooter.periodic(wheelRpm * rpmScale, voltageSensor.getVoltage());
        turret.periodic(turretAngle);
        Scheduler.schedule(hood.setHood(servoPos));
        Scheduler.execute();

        if(gamepad1.crossWasPressed()){
            follower.setPose(new Pose(7.625, 8.375, Math.toRadians(90)));
        }
        if(gamepad1.triangleWasPressed()){
            Scheduler.schedule(intake.setIntake(1));
            Scheduler.schedule(transfer.setTransfer(1));
        }
        if(gamepad1.circleWasPressed()){
            Scheduler.schedule(intake.setIntake(0));
            Scheduler.schedule(transfer.setTransfer(0));
        }
        if(gamepad1.rightBumperWasPressed()) {
            Scheduler.schedule(gate.cycleGate());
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

        double distanceToAimPointInches = Math.hypot(aimX - testShot.shooterXInches, aimY - testShot.shooterYInches);

        // ---- Inputs to the shot calculator ----
        telemetry.addLine("--- Inputs ---");
        telemetry.addData("Robot X (in)", follower.pose().x());
        telemetry.addData("Robot Y (in)", follower.pose().y());
        telemetry.addData("Heading (deg)", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Velocity X (in/s)", follower.velocity().vx);
        telemetry.addData("Velocity Y (in/s)", follower.velocity().vy);
        telemetry.addData("Aim X (in) [used]", aimX);
        telemetry.addData("Aim Y (in) [used]", aimY);
        telemetry.addData("Zone aim X (in) [not used]", desired_aimX);
        telemetry.addData("Zone aim Y (in) [not used]", desired_aimY);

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
        telemetry.addData("Turret min/max (deg)", "%.1f / %.1f", RobotConstants.MIN_TURRET_DEG, RobotConstants.MAX_TURRET_DEG);
        telemetry.addData("Battery voltage", voltageSensor.getVoltage());
        telemetry.update();
    }

}
