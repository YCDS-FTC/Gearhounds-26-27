package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.Mechanisms.Flower;

@Config
@Utility(name = "FlowerAngleTuner")
public class FlowerAngleTuner extends OpMode {

    Flower flower;
    public static double position = 0;

    @Override
    public void init() {
        Scheduler.reset();
        flower = new Flower(hardwareMap);
        telemetry.addLine("Use this file to tune the position of the flower mechanism");
        telemetry.addLine("-----WARNING----- \n When you activate this file the flower will go to its 0 position");
    }

    @Override
    public void loop() {
        Scheduler.schedule(flower.setFlower(position));
        Scheduler.execute();

    }

}
