package org.firstinspires.ftc.teamcode.testing;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;

@Config
@Utility(name = "ShooterTester")
public class ShooterTester extends OpMode {
    private FtcDashboard dashboard;
    public static double target = 0;
    public static double hoodTarget = 0.999;
    public static double turretTarget;
    Turret turret;
    VoltageSensor voltageSensor;
    Hood hood;
    Shooter shooter;
    Intake intake;
    Transfer transfer;
    Gate gate;


    @Override
    public void init() {
        dashboard = FtcDashboard.getInstance();
        dashboard.setTelemetryTransmissionInterval(25);
        Scheduler.reset();
        turret = new Turret(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
        hood = new Hood(hardwareMap);
        shooter = new Shooter(hardwareMap);
        intake = new Intake(hardwareMap);
        transfer = new Transfer(hardwareMap);
        gate = new Gate(hardwareMap);
    }

    @Override
    public void loop() {
        TelemetryPacket packet = new TelemetryPacket();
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


        shooter.periodic(target, voltageSensor.getVoltage());
        Scheduler.schedule(hood.setHood(hoodTarget));
        Scheduler.execute();
        packet.put("shooterTarget", target);
        packet.put("shooterVelocity", shooter.getVelocity());
        packet.put("turretTarget", turretTarget);
        packet.put("turretAngle", turret.getTurretAngle());
        dashboard.sendTelemetryPacket(packet);

    }

}
