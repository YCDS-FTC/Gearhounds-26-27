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
import org.firstinspires.ftc.teamcode.utilities.RobotConstants;

@TeleOp(name = "Teleop", group = "Example")
public class Teleop extends OpMode {

    private Follower follower;
    private double offsetHeading;
    protected boolean isRedAlliance;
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


        if (gamepad1.options) {
            offsetHeading = follower.pose().heading() - (isRedAlliance? Math.toRadians(180) : 0);
        }
        if(gamepad1.crossWasPressed()){
            follower.setPose(new Pose(8.375, 133.5, 0));
        }


            if(gamepad1.crossWasPressed()){
                if(isRedAlliance){
                    follower.setPose(RobotConstants.redResetPose);
                } else{
                    follower.setPose(RobotConstants.blueResetPose);
                }
            }


        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * shift,
                -gamepad1.left_stick_x * shift,
                -gamepad1.right_stick_x * shift,
                follower.pose().heading() - offsetHeading
        );


        ManualDrive.driveOrHold(follower, powers);

//        if(gamepad2.right_trigger > 0.1){
//            shooter.setPower(0.72);
//            hood.setPosition(.85);
//        }


        if (gamepad2.squareWasPressed() ) {
            if(intake.getIntakePower() == 0){
                intake.setIntake(1);
                transfer.setTransfer(1);
            } else{
                intake.setIntake(0);
                transfer.setTransfer(0);
            }
        }

        if(gamepad2.triangleWasPressed()){
          intake.setIntake(-1);
          intake.setIntake(-1);
        }


        if(gamepad1.left_trigger > 0.1){
            shift = 0.3;
        }else shift = 1;


        intake.periodic();
        transfer.periodic();
        Scheduler.execute();
        follower.update();

        telemetry.addData("RedAlliance", isRedAlliance);
        telemetry.addData("followerHeading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("offsetHeading", Math.toDegrees(offsetHeading));
        telemetry.update();

    }

}
