package org.firstinspires.ftc.teamcode.Mechanisms;

import static com.pedropathing.ivy.commands.Commands.infinite;
import static com.pedropathing.ivy.commands.Commands.instant;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

public class Intake {
    private DcMotorEx intake;
    //return false = continue to run
    //return true = stop running
    public static double intakeOn = 1;
    public static double intakeOff = 0;
    public static double intakeReverse = -1;
    public intakeState intakeMode = intakeState.intakeOff;

    public Intake(HardwareMap robotMap) {
        intake = robotMap.get(DcMotorEx.class, "Intake");
    }

    public Command setIntake(double power) {
        return instant(() -> {
            intake.setPower(power);
        });
    }

    public Command periodic() {
        return infinite(() -> {
            if (intake.getCurrent(CurrentUnit.AMPS) > 5) {
                intake.setPower(0);
            }
        });
    }

//    public double getIntakePower(){
//        return intake.getPower();
//    }
//    public Command periodic() {
//        return infinite(() ->{
//            switch (intakeMode){
//                case intakeOn:
//                    intake.setPower(intakeOn);
//                    break;
//                case intakeOff:
//                    intake.setPower(intakeOff);
//                    break;
//                case intakeReverse:
//                    intake.setPower(intakeReverse);
//                    break;
//            }
//        });
//    }

    public double getIntakeVoltage(){
        return intake.getCurrent(CurrentUnit.AMPS);
    }

    public enum intakeState{
        intakeOn,
        intakeOff,
        intakeReverse
    }
}