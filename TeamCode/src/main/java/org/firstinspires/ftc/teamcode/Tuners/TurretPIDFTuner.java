package org.firstinspires.ftc.teamcode.Tuners;

import static org.firstinspires.ftc.teamcode.Mechanisms.Turret.fold180;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_D;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_F;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_I;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.TURRET_P;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.turretDeg;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.seattlesolvers.solverslib.controller.PIDFController;

import org.firstinspires.ftc.teamcode.Mechanisms.Turret;

@Config
@Utility(name = "TurretPIDFTuner", description = "Use this file to tune the constants on the turret")
public class TurretPIDFTuner extends OpMode {

    private FtcDashboard dashboard;
    Turret turret;
    public static double target = 0;
    PIDFController turretController;
    private double safeTarget;

    DcMotorEx turretMotor;
    @Override
    public void init() {
        turretMotor = hardwareMap.get(DcMotorEx.class, "Turret");
        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        turretMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        turret = new Turret(hardwareMap);

        dashboard = FtcDashboard.getInstance();
        dashboard.setTelemetryTransmissionInterval(25);
        turretController = new PIDFController(TURRET_P,TURRET_I,TURRET_D,TURRET_F);
        Scheduler.reset();
        telemetry.addLine("Use this file to tune the constants on the turret");
        telemetry.addLine("-----WARNING----- \n When you activate this file the turret will go to its 0 position \n make sure to use the TurretAngleTuner first");
        telemetry.addData("P", TURRET_P);
        telemetry.addData("I", TURRET_I);
        telemetry.addData("D", TURRET_D);
        telemetry.addData("F", TURRET_F);
    }

    @Override
    public void init_loop(){
//        telemetry.addData( "current turret angle", turret.getTurretAngle());
        Scheduler.reset();
        telemetry.update();
    }

    @Override
    public void loop() {
        TelemetryPacket packet = new TelemetryPacket();
        safeTarget = fold180(target);
        turretController.setPIDF(TURRET_P,TURRET_I,TURRET_D,TURRET_F);
        if (Math.abs(safeTarget) > turretDeg) {
            safeTarget = (turret.getTurretAngle() >= 0 ? 1 : -1) * turretDeg;
        }
        double t = safeTarget;
        turretMotor.setPower(turretController.calculate(turret.getTurretAngle(), t));
//        turret.periodic(target);
//        turret.updatePID();
        packet.put("target", target);
        packet.put("angle", turret.getTurretAngle());
        packet.put("safeTarget", safeTarget);
        Scheduler.execute();
        dashboard.sendTelemetryPacket(packet);
        telemetry.addData("target", target);
        telemetry.addData("angle", turret.getTurretAngle());
        telemetry.addData("safeTarget", safeTarget);
        telemetry.addData("Encoderangle", turret.getEncoderAngle());
    }

}
