package org.firstinspires.ftc.teamcode.Mechanisms;

import com.pedropathing.ivy.Command;

import static com.pedropathing.ivy.groups.Groups.parallel;

public class ShootingIntaking {
    private final Gate gate;
    private final Transfer transfer;
    private final Intake intake;

    public ShootingIntaking(Gate gate, Transfer transfer, Intake intake) {
        this.gate = gate;
        this.transfer = transfer;
        this.intake = intake;
    }

    public Command shoot() {
        return parallel(
                gate.cycleGate(1.0),
                transfer.setTransfer(1),
                intake.setIntake(1)
        );
    }

    public Command reverseAll(){
        return parallel(
                intake.setIntake(-1),
                transfer.setTransfer(-1)
        );
    }


}