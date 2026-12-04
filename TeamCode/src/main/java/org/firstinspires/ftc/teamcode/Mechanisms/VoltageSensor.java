package org.firstinspires.ftc.teamcode.Mechanisms;

import com.qualcomm.robotcore.hardware.HardwareMap;

public class VoltageSensor {
    public com.qualcomm.robotcore.hardware.VoltageSensor voltageSensor;
    //return false = continue to run
    //return true = stop running

    public VoltageSensor(HardwareMap robotMap) {
        voltageSensor = robotMap.get(com.qualcomm.robotcore.hardware.VoltageSensor.class, "Control Hub");
    }

    public double getVoltage(){
        return voltageSensor.getVoltage();
    }

}