package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "BlueTeleop", group = "Example")
public class BlueTeleop extends Teleop {

    @Override
    public void init() {
        super.init();          // runs all of Teleop's hardware setup
        isRedAlliance = false;

    }
    @Override
    public void loop(){
        super.loop();
    }
}