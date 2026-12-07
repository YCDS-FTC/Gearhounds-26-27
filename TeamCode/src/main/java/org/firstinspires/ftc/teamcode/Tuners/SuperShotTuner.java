package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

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
@TeleOp(name = "SuperShotTuner", group = "Example")
public class SuperShotTuner extends OpMode {
    private Follower follower;

    private FtcDashboard dashboard;
    Turret turret;
    Shooter shooter;
    Hood hood;
    VoltageSensor voltageSensor;
    Intake intake;
    Transfer transfer;
    Gate gate;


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
        follower = Constants.create(hardwareMap);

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
            Scheduler.schedule(gate.setGate(RobotConstants.GATE_OPEN_POSITION));
        }
        if(gamepad1.leftBumperWasPressed()){
            Scheduler.schedule(gate.setGate(RobotConstants.GATE_CLOSED_POSITION));
        }

        double[] aim = TurretAiming.getAimPoint(follower.pose().x(), TurretAiming.redAudienceZones);
        double aimX = aim[0];
        double aimY = aim[1];

        ShotCalculator.ShotCommand testShot = ShotCalculator.calculateShot(
                follower.pose().x(), follower.pose().y(),
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                aimX, aimY);

        double turretAngle = testShot.turretAngleDegrees;
        double wheelRpm = testShot.wheelRpm;
        double servoPos = testShot.servoPosition;


        shooter.periodic(wheelRpm, voltageSensor.getVoltage());
        turret.periodic(turretAngle);
        Scheduler.schedule(hood.setHood(servoPos));
        Scheduler.execute();

        if(gamepad1.crossWasPressed()){
            follower.setPose(new Pose(8.375, 133.5, 0));
        }



        double centeredXInches = follower.pose().x() - 70.75;
        double centeredYInches = follower.pose().y() - 70.75;

        TelemetryPacket fieldPacket = new TelemetryPacket();
        fieldPacket.put("Robot x", centeredYInches);
        fieldPacket.put("Robot y", -centeredXInches);
        fieldPacket.put("Robot heading", follower.pose().heading() - Math.PI / 2);
        FtcDashboard.getInstance().sendTelemetryPacket(fieldPacket);

        ShotCalculator.ShooterPosition shooterPosition = ShotCalculator.calculateShooterPosition(
                follower.pose().x(), follower.pose().y(), Math.toDegrees(follower.pose().heading()));
        double distanceToAimPointInches = Math.hypot(aimX - shooterPosition.xInches, aimY - shooterPosition.yInches);

        telemetry.addData("Shooter X", shooterPosition.xInches);
        telemetry.addData("Shooter Y", shooterPosition.yInches);
        telemetry.addData("Distance to aim point (in)", distanceToAimPointInches);
        telemetry.addData("aimX", aimX);
        telemetry.addData("aimY", aimY);
        telemetry.addData("Turret angle", turretAngle);
        telemetry.addData("Wheel RPM", wheelRpm);
        telemetry.addData("Servo pos", servoPos);
        telemetry.addData("Measured RPM", shooter.getVelocity() * 60 / RobotConstants.SHOOTER_TICKS_PER_REVOLUTION);
        telemetry.addData("Heading deg", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData("Measured turret angle", turret.getTurretAngle());
        telemetry.addData("safeTarget", turret.safeTarget);
        telemetry.update();
    }

}
