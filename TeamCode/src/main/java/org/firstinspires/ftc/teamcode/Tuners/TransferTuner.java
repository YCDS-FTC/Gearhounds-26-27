package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.robotcontroller.external.samples.UtilityOctoQuadConfigMenu;
import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Teleop;
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;

@Config
@Utility(name = "TransferTuner")
public class TransferTuner extends OpMode {

    Transfer transfer;
    Intake intake;
    Gate gate;
    public static double position = 0;
    public static double transferPos = 0;
    private FtcDashboard dashboard;


    @Override
    public void init() {
        Scheduler.reset();
        dashboard = FtcDashboard.getInstance();
        dashboard.setTelemetryTransmissionInterval(25);
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        gate = new Gate(hardwareMap);
        telemetry.addLine("Use this file to tune the position of the gate mechanism");
        telemetry.addLine("-----WARNING----- \n When you activate this file the hood will go to its 0 position");
    }

    @Override
    public void loop() {
        Scheduler.schedule(transfer.setTransfer(transferPos));
        Scheduler.schedule(intake.setIntake(position));
        Scheduler.schedule(gate.setGate(RobotConstants.GATE_CLOSED_POSITION));
        Scheduler.execute();


        TelemetryPacket packet = new TelemetryPacket();
        packet.put("transferVoltage", transfer.getTransferVoltage());
        packet.put("intakeVoltage ", intake.getIntakeVoltage());
        dashboard.sendTelemetryPacket(packet);

        telemetry.addData("TransferVoltage", transfer.getTransferVoltage());
        telemetry.addData("intakeVoltage", intake.getIntakeVoltage());
        telemetry.update();

    }

}
