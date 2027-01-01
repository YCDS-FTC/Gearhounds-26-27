//package org.firstinspires.ftc.teamcode.Auto;
//
//import static com.pedropathing.api.Paths.*;
//import com.pedropathing.api.Paths;
//
//import com.pedropathing.api.PoseFactory;
//import com.pedropathing.follower.Follower;
//import com.pedropathing.math.Pose;
//import com.pedropathing.paths.Path;
//import com.pedropathing.ivy.Command;
//import com.pedropathing.ivy.Scheduler;
//import static com.pedropathing.ivy.Scheduler.schedule;
//import static com.pedropathing.ivy.commands.Commands.*;
//import static com.pedropathing.ivy.groups.Groups.sequential;
//import static com.pedropathing.ivy.pedro.PedroCommands.follow;
//import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
//import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
//
//import org.firstinspires.ftc.teamcode.Mechanisms.Flower;
//import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
//import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
//import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
//import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
//import org.firstinspires.ftc.teamcode.Mechanisms.ShootingSequence;
//import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
//import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
//import org.firstinspires.ftc.teamcode.Mechanisms.VoltageSensor;
//import org.firstinspires.ftc.teamcode.pedro.Constants;
//import org.firstinspires.ftc.teamcode.utilities.RobotConstants;
//import org.firstinspires.ftc.teamcode.utilities.ShotCalculator;
//import org.firstinspires.ftc.teamcode.utilities.TurretAiming;
//
//@Autonomous(name = "AutoPath", group = "Autonomous")
//public class AutoPath extends LinearOpMode {
//
//    private Follower follower;
//
//    private final PoseFactory poseFactory = PoseFactory.degrees();
//
//    private final Pose start = poseFactory.of(78.7575, 8.3671, 90);
//    private final Pose path1 = poseFactory.of(94.91, 19.68, 270);
//    private final Pose path1Control1 = poseFactory.of(81.9743, 50.9935, 0);
//    private final Pose point2 = poseFactory.of(94.91, 13.13, 270);
//    private final Pose point3 = poseFactory.of(94.91, 19.68, 270);
//    private final Pose point4Start = poseFactory.of(94.91, 19.68, 270);
//    private final Pose point4 = poseFactory.of(129.787, 18.5451, 180);
//    private final Pose point4Control1 = poseFactory.of(112.4898, 43.72, 0);
//
//    Gate gate;
//    Transfer transfer;
//    Intake intake;
//    Turret turret;
//    Shooter shooter;
//    VoltageSensor voltageSensor;
//    Hood hood;
//    ShootingSequence shootingSequence;
//    Flower flower;
//
//    double[] aim;
//    private double shooterX;
//    private boolean isRedAlliance = false;
//    private double turretAngle, wheelRpm, servoPos;
//
//    // Autonomous routine
//    public Command autoRoutine() {
//        return sequential(
//                gate.setGate(RobotConstants.GATE_CLOSED_POSITION),
//                waitMs(6000),
//                shootingSequence.shoot(),
//                waitMs(1000),
//                follow(follower, path1()),
//                flower.flowerDown,
//                waitMs(1000),
//                follow(follower, path2()),
//                waitMs(1000),
//                follow(follower, path3()),
//                waitMs(500),
//                shootingSequence.shoot(),
//                waitMs(700),
//                flower.flowerUp,
//                follow(follower, path4())
//        );
//    }
//
//    @Override
//    public void runOpMode() {
//
//        transfer = new Transfer(hardwareMap);
//        intake = new Intake(hardwareMap);
//        turret = new Turret(hardwareMap);
//        shooter = new Shooter(hardwareMap);
//        voltageSensor = new VoltageSensor(hardwareMap);
//        hood = new Hood(hardwareMap);
//        flower = new Flower(hardwareMap);
//        gate = new Gate(hardwareMap);
//        shootingSequence = new ShootingSequence(gate, transfer, intake);
//
//        Scheduler.reset();
//        follower = Constants.create(hardwareMap);
//        follower.setPose(start);
//        follower.update();
//
//        schedule(autoRoutine());
//        waitForStart();
//
//        while (opModeIsActive()) {
//            follower.update();
//            Scheduler.execute();
//
//
//            double robotX = follower.pose().x();
//            double robotY = follower.pose().y();
//
//
//            if (isRedAlliance) {
//                if (robotY > 72) {
//                    aim = TurretAiming.getAimPoint(shooterX, TurretAiming.redScoringZones);
//                } else {
//                    aim = TurretAiming.getAimPoint(shooterX, TurretAiming.redAudienceZones);
//                }
//            } else {
//                if (robotY > 72) {
//                    aim = TurretAiming.getAimPoint(shooterX, TurretAiming.blueScoringZones);
//                } else {
//                    aim = TurretAiming.getAimPoint(shooterX, TurretAiming.blueAudienceZones);
//                }
//            }
//            double aimX = aim[0];
//            double aimY = aim[1];
//
//            ShotCalculator.ShotCommand bestShot = ShotCalculator.calculateShot(
//                    robotX, robotY,
//                    Math.toDegrees(follower.pose().heading()),
//                    follower.velocity().vx, follower.velocity().vy,
//                    aimX, aimY);
//
//            shooterX = bestShot.shooterXInches;
//
//
//            turretAngle = bestShot.turretAngleDegrees;
//            wheelRpm = bestShot.wheelRpm;
//            servoPos = bestShot.servoPosition;
//
//            shooter.periodic(wheelRpm, voltageSensor.getVoltage());
//            turret.periodic(turretAngle);
//            Scheduler.schedule(hood.setHood(servoPos));
//
//            telemetry.addData("x", follower.pose().x());
//            telemetry.addData("y", follower.pose().y());
//            telemetry.addData("heading", follower.pose().heading());
//
//            if (follower.currentPath() != null) {
//                telemetry.addData("Current path distance remaining", follower.distanceToEndpoint());
//                telemetry.addData("Path number", follower.pathIndex());
//            }
//
//            telemetry.update();
//        }
//    }
//
//    public Path path1() {
//        return Paths.curve(start, path1Control1, path1).linear(start, path1);
//    }
//
//    public Path path2() {
//        return Paths.line(path1, point2).constant(point2);
//    }
//
//    public Path path3() {
//        return Paths.line(point2, point3).constant(point3);
//    }
//
//    public Path path4() {
//        return Paths.curve(point4Start, point4Control1, point4).linear(point4Start, point4);
//    }
//}
