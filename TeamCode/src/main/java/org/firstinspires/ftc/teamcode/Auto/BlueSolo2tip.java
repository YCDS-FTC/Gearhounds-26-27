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
//import static com.pedropathing.ivy.groups.Groups.parallel;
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
//@Autonomous(name = "blueSolo2tip", group = "Autonomous")
//public class BlueSolo2tip extends LinearOpMode {
//
//    private Follower follower;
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
//    private final PoseFactory poseFactory = PoseFactory.degrees();
//
//    private final Pose start = poseFactory.of(103.3502, 133.9001, 0);
//    private final Pose path1 = poseFactory.of(120.6385, 132.6733, 0);
//    private final Pose point2Start = poseFactory.of(120.6385, 132.6733, 10);
//    private final Pose point2 = poseFactory.of(132.7963, 133.4452, 0);
//    private final Pose point3 = poseFactory.of(124.4597, 113.0304, 0);
//    private final Pose point4 = poseFactory.of(94.91, 19.6812, -116.2811);
//    private final Pose point4Control1 = poseFactory.of(114.2731, 58.8921, 0);
//    private final Pose point5Start = poseFactory.of(94.91, 19.6812, 257);
//    private final Pose point5 = poseFactory.of(92.9121, 14.125, 270);
//    private final Pose point6Start = poseFactory.of(92.9121, 14.125, 270);
//    private final Pose point6 = poseFactory.of(94.91, 19.68, 180);
//    private final Pose point7 = poseFactory.of(126.4421, 24.3566, 180);
//
//    // Autonomous routine
//    public Command autoRoutine() {
//
//                return sequential(
//                        gate.setGate(RobotConstants.GATE_CLOSED_POSITION),
//                        waitMs(3000),
//                        intake.setIntake(1),
//                        transfer.setTransfer(1),
//                        gate.cycleGate(),
//                        waitMs(1000),
//                        follow(follower, path1()),
//                        follow(follower, path2()),
//                        waitMs(1000),
//                        follow(follower, path3()),
//                        follow(follower, path4()),
//                        waitMs(1000),
//                        gate.cycleGate(),
//                        flower.flowerDown,
//                        waitMs(2000),
//                        follow(follower, path5()),
//                        waitMs(2000),
//                        follow(follower, path6()),
//                        waitMs(1500),
//                        gate.cycleGate(),
//                        waitMs(2000),
//                        follow(follower, path7())
//        );
//
//    }
//
//    @Override
//    public void runOpMode() {
//        transfer = new Transfer(hardwareMap);
//        intake = new Intake(hardwareMap);
//        turret = new Turret(hardwareMap);
//        shooter = new Shooter(hardwareMap);
//        voltageSensor = new VoltageSensor(hardwareMap);
//        hood = new Hood(hardwareMap);
//        gate = new Gate(hardwareMap);
//        shootingSequence = new ShootingSequence(gate, transfer, intake);
//        flower = new Flower(hardwareMap);
//        Scheduler.reset();
//        follower = Constants.create(hardwareMap);
//        follower.setPose(start);
//        follower.update();
//
//
//        waitForStart();
//        schedule(autoRoutine());
//
//        while (opModeIsActive()) {
//            follower.update();
//            Scheduler.execute();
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
//             turretAngle = bestShot.turretAngleDegrees;
//             wheelRpm = bestShot.wheelRpm;
//             servoPos = bestShot.servoPosition;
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
//        return Paths.line(start, path1).constant(path1);
//    }
//
//    public Path path2() {
//        return Paths.line(point2Start, point2).linear(point2Start, point2)
//        .with(Constants.foresightConfig.maxPathSpeed.at(0.4));
//
//    }
//
//    public Path path3() {
//        return Paths.line(point2, point3).constant(point3);
//
//    }
//
//    public Path path4() {
//        return Paths.curve(point3, point4Control1, point4).tangent();
//
//    }
//
//    public Path path5() {
//        return Paths.line(point5Start, point5).linear(point5Start, point5);
//    }
//
//    public Path path6() {
//        return Paths.line(point6Start, point6).linear(point6Start, point6);
//    }
//
//    public Path path7() {
//        return Paths.line(point6, point7).constant(point7);
//    }
//}
