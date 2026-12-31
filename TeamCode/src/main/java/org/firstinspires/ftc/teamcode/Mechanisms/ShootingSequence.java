package org.firstinspires.ftc.teamcode.Mechanisms;

import com.pedropathing.ivy.Command;

import static com.pedropathing.ivy.groups.Groups.parallel;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.sequential;

public class ShootingSequence {
    private final Gate gate;
    private final Transfer transfer;
    private final Intake intake;

    public ShootingSequence(Gate gate, Transfer transfer, Intake intake) {
        this.gate = gate;
        this.transfer = transfer;
        this.intake = intake;
    }

    public Command shoot() {
        return parallel(
                gate.cycleGate(),
                transfer.setTransfer(1),
                intake.setIntake(1)
        );
    }

    public Command shootSlow(double power) {
        return parallel(
                gate.cycleGateSlow(),
                sequential(
                        transfer.setTransfer(power),
                        intake.setIntake(power),
                        waitMs(500),
                        transfer.setTransfer(1),
                        intake.setIntake(1)
                )
        );
    }


}