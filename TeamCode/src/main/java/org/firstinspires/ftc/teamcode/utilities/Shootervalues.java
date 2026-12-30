package org.firstinspires.ftc.teamcode.utilities;

import com.seattlesolvers.solverslib.util.InterpLUT;

public class Shootervalues {
    public InterpLUT getShootPower = new InterpLUT();
    public InterpLUT getHoodAngle = new InterpLUT();

public Shootervalues(){
    getShootPower.add(-200, 1000);
    getShootPower.add(27, 1000);
    getShootPower.add(30, 960);
    getShootPower.add(40, 1000);
    getShootPower.add(45, 1020);
    getShootPower.add(50, 1080);
    getShootPower.add(55, 1100);
    getShootPower.add(60, 1140);
    getShootPower.add(65, 1140);
    getShootPower.add(70, 1160);
    getShootPower.add(75, 1220);
    getShootPower.add(76,3400);
    getShootPower.add(80, 1260);
    getShootPower.add(85, 1280);
    getShootPower.add(90, 1320);
    getShootPower.add(100, 1350);
    getShootPower.add(105, 1460);


    getHoodAngle.add(-100, 0.23);
    getHoodAngle.add(0,0.23);
    getHoodAngle.add(30, 0.22);
    getHoodAngle.add(40, 0.18);
    getHoodAngle.add(45, 0.17);
    getHoodAngle.add(50, 0.16);
    getHoodAngle.add(55, 0.16);
    getHoodAngle.add(60, 0.14);
    getHoodAngle.add(65, 0.14);
    getHoodAngle.add(70, 0.14);
    //farthest value is here at 76 inches
    getHoodAngle.add(76, 0.56);
    getHoodAngle.add(80, 0.11);
    getHoodAngle.add(85, 0.11);
    getHoodAngle.add(90, 0.11);
    getHoodAngle.add(100, 0.08);
    getHoodAngle.add(110, 0.07);
    getHoodAngle.add(120, 0.09);
    getHoodAngle.add(123, 0.086);
    getHoodAngle.add(125, 0.095);
    getHoodAngle.add(130, 0.1);
    getHoodAngle.add(140, .1);
    getHoodAngle.add(150, .08);
    getHoodAngle.add(190, .15);

    getShootPower.createLUT();   // required before get()
    getHoodAngle.createLUT();


    }



}
