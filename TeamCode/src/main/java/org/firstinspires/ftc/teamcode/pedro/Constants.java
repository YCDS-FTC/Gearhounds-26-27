package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class Constants {


    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("Frontleft");
        c.frontRightName.set("Frontright");
        c.backLeftName.set("Backleft");
        c.backRightName.set("Backright");
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.manualBrakeMode.set(true);
    });

    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("pinpoint");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(2.440202067217489);
        c.yPodOffset.set(-7.318842129444513);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });

    public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                Controller primaryTranslationalForward = Controller.proportional(0.3598153489844142);
                Controller secondaryTranslationalForward = Controller.proportional(0.13294215700654446);
                Controller primaryTranslationalLateral = Controller.proportional(0.563629378969861);
                Controller secondaryTranslationalLateral = Controller.proportional(0.2082459950749852);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.013339657152247124));
                c.brake.set(Controller.proportionalFeedforward(0.011338708579410056));

                c.headingFeedback.set(Controller.proportional(6.911222339506969));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.05506054720814797, 0.009765516015466614));

                c.linearBrakeCoefficients.set(Matrix.diag(0.0557607914290889, 0.035416479711762455));
                c.quadraticBrakeCoefficients.set(Matrix.diag(0.002815864214283094, 0.0030976281652622195));

                c.maxAchievableForwardVelocity.set(73.20960997968793);
                c.maxAchievableStrafeVelocity.set(58.418603983920434);
                c.naturalForwardDeceleration.set(39.34975474222371);
                c.naturalStrafeDeceleration.set(81.87233798158839);
            }
    );
    public static Follower create(HardwareMap h) {

        // return new Follower(Drivetrain, Localizer, Foresight);
        return new Follower(
                new PinpointLocalizer(h, localizerConfig),
        new Mecanum(h, drivetrainConfig),
        new Foresight(foresightConfig)
        );

    }
}