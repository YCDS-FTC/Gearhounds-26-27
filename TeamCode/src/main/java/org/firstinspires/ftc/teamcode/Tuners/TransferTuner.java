package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.robotcontroller.external.samples.UtilityOctoQuadConfigMenu;
import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Teleop;

@Config
@Utility(name = "TransferTuner")
public class TransferTuner extends OpMode {

    Transfer transfer;
    Intake intake;
    public static double position = 0;

    @Override
    public void init() {
        Scheduler.reset();
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        telemetry.addLine("Use this file to tune the position of the gate mechanism");
        telemetry.addLine("-----WARNING----- \n When you activate this file the hood will go to its 0 position");
    }

    @Override
    public void loop() {
        Scheduler.schedule(transfer.setTransfer(position));
        Scheduler.execute();

        telemetry.addData("TransferVoltage", transfer.getTransferVoltage());
        telemetry.addData("intakeVoltage", intake.getIntakeVoltage());
        telemetry.update();

    }

}
