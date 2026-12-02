package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.Mechanisms.Hood;

@Config
@Utility(name = "HoodTuner")
public class HoodTuner extends OpMode {

    Hood hood = new Hood(hardwareMap);
    public static double position = 0;

    @Override
    public void init() {
        Scheduler.reset();
        telemetry.addLine("Use this file to tune the position of the hood");
        telemetry.addLine("-----WARNING----- \n When you activate this file the hood will go to its 0 position");
    }

    @Override
    public void loop() {
        Scheduler.schedule(hood.setHood(position));
        Scheduler.execute();
    }

}
