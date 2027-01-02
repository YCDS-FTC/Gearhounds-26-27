package org.firstinspires.ftc.teamcode.Mechanisms;

import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOTER_TICKS_PER_REVOLUTION;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_D;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_F;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_I;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.SHOOT_P;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.controller.PIDFController;

@Config
public class Shooter {
    // How far below target before bang-bang kicks in
    public static double BANG_BANG_THRESHOLD_RPM = 100;

    private final PIDFController shooterController;
    private final DcMotorEx shooter;
    //return false = continue to run
    //return true = stop running

    public Shooter(HardwareMap robotMap) {
        shooter = robotMap.get(DcMotorEx.class, "Shooter");
        shooter.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setDirection(DcMotorSimple.Direction.FORWARD);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        this.shooterController = new PIDFController(SHOOT_P, SHOOT_I, SHOOT_D, SHOOT_F);
    }


    public void periodic(double rpm, double voltage) {
        if (rpm <= 0) {
            shooter.setPower(0);
            shooterController.reset();
            return;
        }
        shooterController.setPIDF(SHOOT_P, SHOOT_I, SHOOT_D, SHOOT_F);
        double targetTicksPerSecond = rpm * SHOOTER_TICKS_PER_REVOLUTION / 60;
        double velocity = getVelocity();

        // Calculate every loop so the controller state stays current
        double pidf = shooterController.calculate(velocity, targetTicksPerSecond);

        double thresholdTicks = BANG_BANG_THRESHOLD_RPM * SHOOTER_TICKS_PER_REVOLUTION / 60;

        double power;
        if (targetTicksPerSecond - velocity > thresholdTicks) {
            power = 1.0;                  // bang-bang: spin up / recover
        } else {
            power = pidf * 12 / voltage;  // hold speed
        }

        shooter.setPower(Math.max(0, Math.min(1, power)));
    }


    public double getVelocity() {
        return shooter.getVelocity();
    }

    public double getRpm() {
        return shooter.getVelocity() * 60 / SHOOTER_TICKS_PER_REVOLUTION;
    }
}