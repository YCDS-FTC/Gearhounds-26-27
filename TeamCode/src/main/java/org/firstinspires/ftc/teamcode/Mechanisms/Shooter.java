package org.firstinspires.ftc.teamcode.Mechanisms;

import static com.pedropathing.ivy.commands.Commands.instant;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.GATE_CLOSED_POSITION;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOTER_TICKS_PER_REVOLUTION;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_D;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_F;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_I;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_P;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.controller.PIDFController;

public class Shooter {
    private DcMotorEx shooter;
    private final PIDFController shooterController;
    //return false = continue to run
    //return true = stop running

    public Shooter(HardwareMap robotMap) {
        shooter = robotMap.get(DcMotorEx.class, "Shooter");
        shooter.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setDirection(DcMotorSimple.Direction.FORWARD    );
        this.shooterController = new PIDFController(SHOOT_P, SHOOT_I, SHOOT_D, SHOOT_F);
    }


    public void periodic(double rpm, double voltage){
        if (rpm <= 0){
            shooter.setPower(0);
            return;
        }
        shooterController.setPIDF(SHOOT_P,SHOOT_I,SHOOT_D,SHOOT_F);
        double targetTicksPerSecond = rpm * SHOOTER_TICKS_PER_REVOLUTION / 60;
        double power = shooterController.calculate(getVelocity(), targetTicksPerSecond);
        shooter.setPower(power * 12 / voltage);
    }



    public double getVelocity(){
        return shooter.getVelocity();
    }

    public double getRpm(){
        return shooter.getVelocity() * 60 / SHOOTER_TICKS_PER_REVOLUTION;
    }
}