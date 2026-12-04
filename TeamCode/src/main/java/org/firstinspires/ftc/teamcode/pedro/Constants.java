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
                Controller primaryTranslationalForward = Controller.proportional(0.32034853308477534);
                Controller secondaryTranslationalForward = Controller.proportional(0.11836022310437111);
                Controller primaryTranslationalLateral = Controller.proportional(0.7037643765136078);
                Controller secondaryTranslationalLateral = Controller.proportional(0.26002213219130227);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.01443203192502904));
                c.brake.set(Controller.proportionalFeedforward(0.012267227136274683));

                c.headingFeedback.set(Controller.proportional(6.642185393909583));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.05314598170219408, 0.009561184900094371));

                c.linearBrakeCoefficients.set(Matrix.diag(0.12224046116307452, 0.03239710820467576));
                c.quadraticBrakeCoefficients.set(Matrix.diag(8.151831634117116E-4, 0.0026803159856322134));

                c.maxAchievableForwardVelocity.set(73.15305038227152);
                c.maxAchievableStrafeVelocity.set(56.49159310098347);
                c.naturalForwardDeceleration.set(43.96953870800874);
                c.naturalStrafeDeceleration.set(67.87844586673586);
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