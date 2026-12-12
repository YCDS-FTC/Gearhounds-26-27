package org.firstinspires.ftc.teamcode.Mechanisms;

import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_D;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_DIRECTION_REVERSED;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_F;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_I;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_OFFSET_DEG;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_P;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.minVoltage;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.maxVoltage;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.turretMaxDegees;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.controller.PIDFController;

import org.firstinspires.ftc.teamcode.utilities.RobotConstants;

public class Turret {
    private DcMotorEx turret;
    private AnalogInput turretEncoder;
    private final PIDFController turretController;
    public double safeTarget;
    //return false = continue to run
    //return true = stop running

    public Turret(HardwareMap robotMap) {
        turret = robotMap.get(DcMotorEx.class, "Turret");
        turret.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turret.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        turret.setDirection(DcMotorSimple.Direction.FORWARD);
        turretEncoder = robotMap.get(AnalogInput.class, "TurretEncoder");
        this.turretController = new PIDFController(TURRET_P,TURRET_I,TURRET_D,TURRET_F);
    }

    public void periodic(double angle) {
        safeTarget = fold180(angle);
        turretController.setPIDF(TURRET_P,TURRET_I,TURRET_D,TURRET_F);
        if(Math.abs(safeTarget) > turretMaxDegees){
            safeTarget = (getTurretAngle() >= 0 ? 1 : -1) * turretMaxDegees;
        }
        turret.setPower(turretController.calculate(getTurretAngle(), safeTarget));
    }



    public void updatePID(){
        turretController.setPIDF(TURRET_P,TURRET_I,TURRET_D,TURRET_F);
    }


    public void setTurretPower(double power){
        turret.setPower(power);
    }

    public double getEncoderAngle(){
        return ((turretEncoder.getVoltage() - minVoltage)/(maxVoltage-minVoltage) * 360);
    }

    public double getEncoder(){
        return turretEncoder.getVoltage();
    }

//    public double getTurretAngle(){
//        return fold180(getEncoderAngle());
//    }

    public double getTurretAngle(){
        double encoderAngle = getEncoderAngle();
        double rawAngle = TURRET_DIRECTION_REVERSED ? (TURRET_OFFSET_DEG - encoderAngle) : (encoderAngle - TURRET_OFFSET_DEG);
        return fold180(rawAngle);
    }
        /** Fold any angle into [-180, 180). Safe for negatives and multi-turn values. */
        public static double fold180(double a) {
            return ((a + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
        }
        /**
         * Steps 2-6: desired field angle + robot heading + current turret angle
         * -> legal setpoint s in [-140, 140].
//         */
//        public double setpoint(double fieldAngleDeg, double robotHeadingDeg, double thetaDeg) {
//            // Step 2: target relative to turret forward
//            double phi = fold180(fieldAngleDeg - robotHeadingDeg);
//
//            // Step 3: reachable, so go straight there
//            if (Math.abs(phi) <= LIMIT_DEG) return phi;
//
//            // Steps 5-6: target is in the back deadzone, so pick an edge.
//            // Near dead-center of the back, stay on the side the turret is already on
//            // so it doesn't flip 280 deg across the front.
//            double sign;
//            if (180.0 - Math.abs(phi) < FLIP_BAND_DEG) {
//                sign = (thetaDeg >= 0) ? 1.0 : -1.0;
//            } else {
//                sign = (phi >= 0) ? 1.0 : -1.0;
//            }
//            return sign * LIMIT_DEG;
//        }

        /** Step 4: error is plain subtraction. Do NOT wrap it, or it can cut through the deadzone. */
        public static double error(double setpointDeg, double thetaDeg) {
            return setpointDeg - thetaDeg;
        }

}