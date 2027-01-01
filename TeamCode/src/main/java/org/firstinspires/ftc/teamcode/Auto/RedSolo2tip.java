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
//@Autonomous(name = "RedSolo2tip", group = "Autonomous")
//public class RedSolo2tip extends LinearOpMode {
//
//    private Follower follower;
//
//    private final PoseFactory poseFactory = PoseFactory.degrees();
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
//    private boolean isRedAlliance = true;
//    private double turretAngle, wheelRpm, servoPos;
//
//    private final Pose start = poseFactory.of(38.3835, 7.625, 180);
//    private final Pose path1 = poseFactory.of(20.9293, 10.0109, 180);
//    private final Pose point2Start = poseFactory.of(20.9293, 10.0109, 190);
//    private final Pose point2 = poseFactory.of(9.7581, 8.5213, 180);
//    private final Pose point3 = poseFactory.of(13.8802, 22.3647, 180);
//    private final Pose point4 = poseFactory.of(46.79, 118.8839, 61.9992);
//    private final Pose point4Control1 = poseFactory.of(32.1066, 91.2693, 0);
//    private final Pose point5Start = poseFactory.of(46.79, 118.8839, 76);
//    private final Pose point5 = poseFactory.of(46.7856, 126.39, 90);
//    private final Pose point6 = poseFactory.of(46.79, 118.88, 90);
//    private final Pose point7 = poseFactory.of(13.78, 93.72, 0);
//    private final Pose point7Control1 = poseFactory.of(28.1411, 87.5488, 0);
//    // Autonomous routine
//    public Command autoRoutine() {
//        return sequential(
//                gate.setGate(RobotConstants.GATE_CLOSED_POSITION),
//                flower.flowerUp,
//                waitMs(5000),
//                intake.setIntake(1),
//                transfer.setTransfer(1),
//                gate.cycleGate(),
//                waitMs(1000),
//                follow(follower, path1()),
//                follow(follower, path2()),
//                waitMs(1000),
//                follow(follower, path3()),
//                follow(follower, path4()),
//                waitMs(1000),
//                gate.cycleGate(),
//                flower.flowerDown,
//                waitMs(2000),
//                follow(follower, path5()),
//                waitMs(2000),
//                follow(follower, path6()),
//                waitMs(1500),
//                gate.cycleGate(),
//                waitMs(2000),
//                follow(follower, path7())
//        );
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
//        flower = new Flower(hardwareMap);
//        gate = new Gate(hardwareMap);
//        shootingSequence = new ShootingSequence(gate, transfer, intake);
//
//        Scheduler.reset();
//        follower = Constants.create(hardwareMap);
//        follower.setPose(start);
//        follower.update();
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
//            turretAngle = bestShot.turretAngleDegrees;
//            wheelRpm = bestShot.wheelRpm;
//            servoPos = bestShot.servoPosition;
//
//            shooter.periodic(wheelRpm, voltageSensor.getVoltage());
//            turret.periodic(turretAngle);
//            Scheduler.schedule(hood.setHood(servoPos));
//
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
//        return Paths.line(start, path1).linear(start, path1);
//    }
//
//    public Path path2() {
//        return Paths.line(point2Start, point2).linear(point2Start, point2)
//                .with(Constants.foresightConfig.maxPathSpeed.at(0.4));
//
//    }
//
//    public Path path3() {
//        return Paths.line(point2, point3).constant(point3);
//    }
//
//    public Path path4() {
//        return Paths.curve(point3, point4Control1, point4).tangent();
//    }
//
//    public Path path5() {
//        return Paths.line(point5Start, point5).linear(point5Start, point5);
//    }
//
//    public Path path6() {
//        return Paths.line(point5, point6).constant(point6);
//    }
//
//    public Path path7() {
//        return Paths.curve(point6, point7Control1, point7).constant(point7);
//    }}
