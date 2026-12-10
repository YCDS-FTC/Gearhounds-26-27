package org.firstinspires.ftc.teamcode.Auto;

import static com.pedropathing.api.Paths.line;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.interpolator.Interpolator;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

@Autonomous
public class RedSolo2tip extends OpMode {

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(34, 7.625, 180);
    private final Pose path1 = poseFactory.of(9, 8.0616, 180);
    private final Pose point2 = poseFactory.of(45.9967, 119.8483, 90);
    private final Pose point2Control1 = poseFactory.of(28.077, 98.1739, 0);
    private final Pose point2Segment1Heading = poseFactory.of(45.9967, 119.8483, 180);
    private final Pose point2Segment2Start = poseFactory.of(45.9967, 119.8483, 70);
    private final Pose point2Segment2End = poseFactory.of(45.9967, 119.8483, 90);
    private final Pose point3 = poseFactory.of(46, 127, 90);

    public Path path1() {
        return Paths.line(start, path1).linear(start, path1);
    }

    public Path path2() {
        return Paths.curve(path1, point2Control1, point2).heading(Interpolator.piecewise().until(0.05, Interpolator.constant(point2Segment1Heading)).until(1, Interpolator.linear(point2Segment2Start, point2Segment2End)));
    }

    public Path path3() {
        return Paths.line(point2, point3).constant(point3);
    }
    public void buildPaths(){

    }

    @Override
    public void init(){
        buildPaths();
    }

    @Override
    public void start(){

    }

    @Override
    public void loop(){

    }
}
