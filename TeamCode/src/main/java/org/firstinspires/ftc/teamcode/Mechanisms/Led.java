package org.firstinspires.ftc.teamcode.Mechanisms;

import static com.pedropathing.ivy.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.GATE_OPEN_POSITION;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

public class Led {
    private Servo led;

    public Led(HardwareMap robotMap) {
        led = robotMap.get(Servo.class, "Led");
    }
    public Command ledGreen(double position){
        return instant(() -> {
            led.setPosition(position);
        });
    }


}
