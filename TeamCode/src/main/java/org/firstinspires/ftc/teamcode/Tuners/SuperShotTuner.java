package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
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

        double[] aim = TurretAiming.getAimPoint(follower.pose().x());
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

        if(gamepad1.crossWasPressed()){
            follower.setPose(new Pose(8.375, 133.5, 0));
        }
        telemetry.addData("turretDistance", ShotCalculator.calculateShooterPosition(follower.pose().x(),follower.pose().y(),Math.toDegrees(follower.pose().heading())));
        telemetry.addData("Turret angle", turretAngle);
        telemetry.addData("Wheel RPM", wheelRpm);
        telemetry.addData("Servo pos", servoPos);
        telemetry.addData("Measured RPM", shooter.getVelocity() * 60 / RobotConstants.SHOOTER_TICKS_PER_REVOLUTION);
        telemetry.addData("Heading deg", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData("Measured turret angle", turret.getTurretAngle());
        telemetry.update();
    }

}
