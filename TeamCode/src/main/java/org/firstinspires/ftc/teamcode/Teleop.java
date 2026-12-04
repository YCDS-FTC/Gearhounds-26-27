package org.firstinspires.ftc.teamcode;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import static com.pedropathing.ivy.Scheduler.schedule;
import static org.firstinspires.ftc.teamcode.utilities.RobotConstants.shift;

import org.firstinspires.ftc.teamcode.Mechanisms.Gate;
import org.firstinspires.ftc.teamcode.Mechanisms.Hood;
import org.firstinspires.ftc.teamcode.Mechanisms.Shooter;
import org.firstinspires.ftc.teamcode.Mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.Mechanisms.Intake;
import org.firstinspires.ftc.teamcode.Mechanisms.Turret;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@TeleOp(name = "Teleop", group = "Example")
public class Teleop extends OpMode {

    private Follower follower;
    private double offsetHeading;
    private boolean isRedAlliance;
    public static Pose startingPose; //See ExampleAuto to understand how to use this

    Gate gate;
    Transfer transfer;
    Intake intake;
    Turret turret;
    Shooter shooter;


    @Override
    public void init() {
        transfer = new Transfer(hardwareMap);
        intake = new Intake(hardwareMap);
        turret = new Turret(hardwareMap);
        follower = Constants.create(hardwareMap);
//        assert follower != null;
//        follower.setPose(startingPose == null ? new Pose(0,0,0) : startingPose);

    }

    @Override
    public void start(){
        Scheduler.reset();
    }

    @Override
    public void loop() {
        if(gamepad1.x){
            isRedAlliance = true;
        }
        if(gamepad1.circle){
            isRedAlliance = false;
        }
        if (gamepad1.options && isRedAlliance) {
            offsetHeading = follower.pose().heading();
            follower.setPose(new Pose(follower.pose().x(), follower.pose().y(), Math.toRadians(180)));
        } else if (gamepad1.options && !isRedAlliance) {
            offsetHeading = follower.pose().heading();
            follower.setPose(new Pose(follower.pose().x(), follower.pose().y(), Math.toRadians(0)));
        }

        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * shift,
                -gamepad1.left_stick_x * shift,
                -gamepad1.right_stick_x * shift,
                follower.pose().heading()
        );


        ManualDrive.driveOrHold(follower, powers);

//        if(gamepad2.right_trigger > 0.1){
//            shooter.setPower(0.72);
//            hood.setPosition(.85);
//        }

        if(gamepad2.yWasPressed())

        if (gamepad2.triangleWasPressed() && intake.intakeMode == Intake.intakeState.intakeOff){
            intake.intakeMode = Intake.intakeState.intakeOn;
            transfer.transferMode = Transfer.transferState.transferOn;
        } else if(gamepad2.){
            Scheduler.schedule(transfer.setTransfer(0));
        }

        if(gamepad1.left_trigger > 0.1){
            shift = 0.3;
        }else shift = 1;


        intake.periodic();
        transfer.periodic();
        Scheduler.execute();
        follower.update();

    }

}
