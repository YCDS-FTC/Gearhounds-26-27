package org.firstinspires.ftc.teamcode.Mechanisms;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import static com.pedropathing.ivy.commands.Commands.infinite;
import static com.pedropathing.ivy.commands.Commands.instant;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

import java.util.function.DoubleSupplier;

public class Transfer {
    private DcMotorEx transfer;
    //return false = continue to run
    //return true = stop running

    private final double transferReverse = -1;
    private final double transferOn = 1;
    private final double transferOff = 0;
    public Transfer(HardwareMap robotMap) {
        transfer = robotMap.get(DcMotorEx.class, "Transfer");
        transfer.setDirection(DcMotorSimple.Direction.REVERSE);
    }

    public Command setTransfer(double power) {
        return instant(() -> {
            transfer.setPower(power);
        });
    }

    public double getTransferVoltage(){
        return transfer.getCurrent(CurrentUnit.AMPS);
    }


    public Command periodic(DoubleSupplier cutoff) {
        return infinite(() -> {
            if (transfer.getCurrent(CurrentUnit.AMPS) > cutoff.getAsDouble()) {
                transfer.setPower(0);
            }
        });
    }



//
//    public Command periodic() {
//        return infinite(() ->{
//            switch (transferMode){
//                case transferOn:
//                    transfer.setPower(transferOn);
//                    break;
//                case transferOff:
//                    transfer.setPower(transferOff);
//                    break;
//                case transferReverse:
//                    transfer.setPower(transferReverse);
//                    break;
//            }
//        });
//    }


//    public enum transferState{
//        transferOn,
//        transferOff,
//        transferReverse
//    }



}