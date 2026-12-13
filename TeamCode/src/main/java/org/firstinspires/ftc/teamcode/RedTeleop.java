package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "RedTele", group = "Example")
public class RedTeleop extends Teleop {

    @Override
    public void init() {
        super.init();          // runs all of Teleop's hardware setup
        isRedAlliance = true;

    }
    @Override
    public void loop(){
        super.loop();
    }
}