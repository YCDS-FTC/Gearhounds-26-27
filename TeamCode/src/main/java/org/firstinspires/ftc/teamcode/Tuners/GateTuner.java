package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.Mechanisms.Gate;

@Config
@Utility(name = "GateTuner")
public class GateTuner extends OpMode {

    Gate gate;
    public static double position = 0;

    @Override
    public void init() {
        Scheduler.reset();
        gate = new Gate(hardwareMap);
        telemetry.addLine("Use this file to tune the position of the gate mechanism");
        telemetry.addLine("-----WARNING----- \n When you activate this file the hood will go to its 0 position");
    }

    @Override
    public void loop() {
        Scheduler.schedule(gate.setGate(position));
        Scheduler.execute();


    }

}
