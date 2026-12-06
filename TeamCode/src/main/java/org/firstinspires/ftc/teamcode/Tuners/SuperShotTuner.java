package org.firstinspires.ftc.teamcode.Tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
import org.firstinspires.ftc.teamcode.utilities.TurretAiming;

@Config
@TeleOp(name = "SuperShotTuner", group = "Example")
public class SuperShotTuner extends OpMode {
    private Follower follower;

    Turret turret;
    Shooter shooter;
    Hood hood;
    VoltageSensor voltageSensor;

    @Override
    public void init() {
        turret = new Turret(hardwareMap);
        shooter = new Shooter(hardwareMap);
        hood = new Hood(hardwareMap);
        voltageSensor = new VoltageSensor(hardwareMap);
    }

    @Override
    public void loop() {
        follower.update();

        double[] aim = TurretAiming.getAimPoint(follower.pose().x());
        double aimX = aim[0];
        double aimY = aim[1];

        ShotCalculator.ShotCommand testShot = ShotCalculator.calculateShot(
                follower.pose().x(), follower.pose().y(),
                Math.toDegrees(follower.pose().heading()),
                follower.velocity().vx, follower.velocity().vy,
                aimX, aimY);

        double turretAngle = testShot.turretAngleDegrees;
        double wheelRpm = testShot.wheelRpm;
        double servoPos = testShot.servoPosition;


        shooter.periodic(wheelRpm, voltageSensor.getVoltage());
        turret.periodic(turretAngle);
        hood.setHood(servoPos);


        telemetry.addData("Turret angle", turretAngle);
        telemetry.addData("Wheel RPM", wheelRpm);
        telemetry.addData("Servo pos", servoPos);
        telemetry.update();
    }

}
