package org.firstinspires.ftc.teamcode.utilities;

import com.seattlesolvers.solverslib.util.InterpLUT;

public class Shootervalues {
    public InterpLUT getShootPower = new InterpLUT();
    public InterpLUT getHoodAngle = new InterpLUT();

public Shootervalues(){
    getShootPower.add(-200, 3000);
    getShootPower.add(40, 3040);
    getShootPower.add(45, 3180);
    getShootPower.add(55, 3260);
    getShootPower.add(65, 3370);
    getShootPower.add(70, 3400);
    getShootPower.add(76,3400);
    getShootPower.add(86, 3480);
    getShootPower.add(100, 3520);



    getHoodAngle.add(-100, 0.82);
    getHoodAngle.add(40, 0.82);
    getHoodAngle.add(45, 0.69);
    getHoodAngle.add(55, 0.61);
    getHoodAngle.add(65, 0.6);
    getHoodAngle.add(70, 0.56);
    //farthest value is here at 76 inches
    getHoodAngle.add(76, 0.56);
    getHoodAngle.add(86, 0.53);
    getHoodAngle.add(100, 0.51);

    getShootPower.createLUT();   // required before get()
    getHoodAngle.createLUT();


    }



}
