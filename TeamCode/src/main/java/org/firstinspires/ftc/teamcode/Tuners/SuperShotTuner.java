package org.firstinspires.ftc.teamcode.Tuners;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Mechanisms.Flower;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
import org.firstinspires.ftc.teamcode.utilities.TurretAiming;

@TeleOp(name = "SuperShotTuner", group = "Example")
public class SuperShotTuner extends OpMode {
    private Follower follower;


    @Override
    public void init() {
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




        telemetry.addData("Turret angle", turretAngle);
        telemetry.addData("Wheel RPM", wheelRpm);
        telemetry.addData("Servo pos", servoPos);
        telemetry.update();
    }

}
