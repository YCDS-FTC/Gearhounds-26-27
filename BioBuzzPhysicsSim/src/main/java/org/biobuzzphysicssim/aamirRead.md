# FTC Shooter: How to Find Every Input Value

Dec 3, 2026 · @Bob

## Overview

Every input is one of three kinds: a number you look up (field and ball), a number you measure on the robot (geometry and offsets), or a number you calibrate with test shots (efficiency and drag). Each section below gives the value's name, where it lives in the code, how to find it, and what it is set to now. Anything marked **placeholder** is a guess and must be checked.

After you change any value used by the table (`RobotConstants`, `WorldConstants` or `ShotTableCalculator`):

1. Rerun `ShotTableCalculator` so the table is rebuilt.
2. Let it export a new `ShotTableData.java`.
3. Offsets are the exception: they are not in the table, so change them directly in `ShotCalculator` on the robot.

## Field values

These come from the game manual and field drawings, not from the robot.

| Value                | Where in code         | How to find it                                                                                                                                                     | Now                 |
|----------------------|-----------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------|
| `targetHeight`       | `ShotTableCalculator` | Height above the floor of the point the ball should pass through, aimed at the middle of the opening. Read it from the field drawings in the manual.               | 1.513 m             |
| `openingWidthInches` | `findBestShot`        | Width of the hole the ball passes through, measured in the direction it crosses. Manual Figure 9-11 shows 20, 14 and 7.61 in, so confirm which one is the opening. | 20 in (placeholder) |
| `marginInches`       | `findBestShot`        | Clearance for rim thickness and aiming error. Start at 1 in and raise it if shots clip the rim.                                                                    | 1 in                |

The flattest entry angle that still fits the ball is set by the opening width:

```latex
minimumEntryAngle = arcsin((ballDiameter + margin) / openingWidth)
```

With a 20 in opening and 1 in of margin this gives about 11 degrees; with 14 in it gives about 16 degrees. The formula measures the angle from the opening's plane. If the opening face is tilted (Figure 9-11 shows 30 degrees), check which way: tilted toward your shooter gives extra room, tilted away raises the minimum by that tilt.

## Ball values

The manual gives the diameter and weight, but weigh and measure a few real pollen, because production parts vary.

| Value             | Where in code    | How to find it                                                                                                                                                                         | Now                |
|-------------------|------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------|
| `ballDiameter`    | `simulateFlight` | Measure 5 or more pollen with calipers and average. The manual says 2.8 in.                                                                                                            | 0.07112 m          |
| `ballMass`        | `simulateFlight` | Weigh 5 or more pollen on a kitchen scale in grams and average. The manual says 0.055 lb.                                                                                              | 0.02494758 kg      |
| `dragCoefficient` | `simulateFlight` | A smooth sphere is typically 0.4 to 0.5 at these speeds, but the pollen's surface is unknown to me, so treat it as a guess. Refine it with the distance check in the Flywheel section. | 0.45 (placeholder) |
| `AIR_DENSITY`     | `WorldConstants` | Sea level at about 20 C is 1.2 kg per cubic meter. It shifts slightly with altitude and temperature, so leave it.                                                                      | 1.2                |
| `GRAVITY`         | `WorldConstants` | Standard value.                                                                                                                                                                        | 9.81               |

## Shooter geometry

These are measured on your robot or in its CAD model.

| Value                           |   | Where in code     | How to find it                                                                                                                                                                                                    | Now               |
|---------------------------------|:--|-------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------|
| `launchHeight`                  |   | `RobotConstants`  | Height above the floor where the ball leaves the shooter. Take it from CAD (0.311 m with the hood down, 0.334 m with it up) or measure it with a tape on the robot. The code uses the average.                    | 0.322 m           |
| `wheelDiameterMeters`           |   | `RobotConstants`  | Measure the flywheel with calipers.                                                                                                                                                                               | 0.072 m (72 mm)   |
| `minimumHoodAngleDegrees`       |   | `RobotConstants`  | Launch angle with the hood fully up (flattest). In CAD, measure the angle between a horizontal line through the wheel center and the line from the wheel center to the top of the hood, then subtract it from 90. | 43.15684 degrees  |
| `maximumHoodAngleDegrees`       |   | `RobotConstants`  | Same measurement with the hood fully down (steepest).                                                                                                                                                             | 70.15684 degrees  |
| `servoPositionHoodUp`           |   | `RobotConstants`  | Run a test OpMode that moves the servo in steps of 0.02. Record the value where the hood reaches its upper stop without straining the servo.                                                                      | 0.36              |
| `servoPositionHoodDown`         |   | `RobotConstants`  | Same test at the lower stop.                                                                                                                                                                                      | 1.0               |
| `SHOOTER_FORWARD_OFFSET_INCHES` |   | `RobotConstants`  | Distance from the point your localization reports (usually the robot center) to the turret pivot, measured forward. Use CAD or a tape.                                                                            | 0.0 (placeholder) |
| `SHOOTER_LEFT_OFFSET_INCHES`    |   | `RobotConstants`  | Same distance measured to the robot's left. Use a negative number if the pivot is on the right.                                                                                                                   | 0.0 (placeholder) |

Check the hood mapping once the robot is built: set the servo to 0.68 (the midpoint) and measure the real hood angle with a phone level. The launch angle should be about 56.7 degrees. If it is off by more than 1 or 2 degrees, the servo is not linear with the hood angle, and the mapping needs a correction.

## Flywheel

**`maximumWheelRpm`** (in `findBestShot`, now 6000) is the fastest the wheel can really spin. Start from the motor's free speed times any gear ratio. Then confirm it: run the flywheel at full power with a fresh battery and read the encoder velocity. The code keeps 15 percent of headroom below this for battery sag.

**`speedEfficiency`** (in `RobotConstants`, now 0.55, a placeholder) is the fraction of the wheel's surface speed that the ball leaves with. Only test shots can tell you this value.

1. Use a fresh, fully charged battery. Place the robot at a measured distance such as 2.5 m, with the hood at the servo value the table gives for that distance.
2. Fire several balls at each rpm, stepping up by about 50 rpm. Note the lowest and the highest rpm that score consistently, and take the middle as `measuredRpm`. Read the rpm at the moment of release, not the setpoint, because it dips when the ball hits the wheel.
3. Correct the efficiency, because rpm scales inversely with it:

```java
double newSpeedEfficiency = oldSpeedEfficiency * (tableRpm / measuredRpm);
```

Example: the table says 3,173 rpm at 2.5 m with 0.55, but you need 3,400, so the efficiency is 0.55 x 3173 / 3400 = 0.513.

4. Repeat at about three distances (1.5 m, 2.5 m and 3.5 m). If the three agree within a few percent, average them, put the result in `RobotConstants.speedEfficiency`, and regenerate the table.
5. If the efficiency drifts with distance, the drag coefficient or the hood mapping is off. Record the measured rpm at each distance and use it to adjust `dragCoefficient`.

As a cross-check, film one shot in slow motion at a known frame rate and measure how far the ball travels per frame.

## Table settings

These are choices, not measurements.

| Value                                   | Where in code                   | How to choose it                                                                                                                                                                                                                                                  | Now              |
|-----------------------------------------|---------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------|
| `minimumDistance` and `maximumDistance` | `buildShotTable` call in `main` | The closest and farthest distances from the shooter to the target where you will ever shoot. Check them against your shooting spots on the field. Distances outside the range use the nearest row. No valid shot exists at 1.00 m, so the table starts at 1.25 m. | 1.25 m to 3.75 m |
| `distanceStep`                          | `buildShotTable` call in `main` | Spacing between rows. 0.05 m is plenty, since the robot blends between rows.                                                                                                                                                                                      | 0.05 m           |
| Hood search step                        | `findBestShot` loop             | How finely the hood angle is searched. A smaller step gives a smoother table and takes longer to build, which does not matter because it runs on your computer.                                                                                                   | 0.25 degrees     |

If you change the range or either step, rerun `ShotTableCalculator` and copy the new `ShotTableData.java` to the robot.

## Runtime inputs from the robot

These are the arguments you pass to `ShotCalculator.calculateShot` every loop.

| Input                                                            | Units             | How to get it                                                                                                                                                                                                                      |
|------------------------------------------------------------------|-------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `robotXInches`, `robotYInches`                                   | inches            | From your localization (odometry or Pinpoint), in the field frame: origin at the bottom-left corner, +x to the right, +y up the field. The field is 141.5 in square.                                                               |
| `headingDegrees`                                                 | degrees           | From the same localization. 0 is along +x and it increases counterclockwise. If it reports radians, wrap it in `Math.toDegrees(...)`.                                                                                              |
| `robotVelocityXInchesPerSecond`, `robotVelocityYInchesPerSecond` | inches per second | The robot's velocity along the field x and y axes, not relative to the robot's front. If your localization gives robot-relative velocity, rotate it by the heading first. If you have no velocity yet, use 0 for stationary shots. |
| `targetXInches`, `targetYInches`                                 | inches            | The target's position on the same field frame, read from the field drawing in the manual.                                                                                                                                          |

The call returns a `ShotCommand` with `turretAngleDegrees`, `wheelRpm` and `servoPosition`. If the turret or servo moves the wrong way when you connect them, flip the sign or direction once at the hardware, not in the math.

## Suggested order on the real robot

1. **Weigh and measure the pollen.** Update `ballMass` and `ballDiameter`.
2. **Confirm the opening.** Check Figure 9-11 for the real opening width and tilt direction, and update `openingWidthInches` and `marginInches`.
3. **Measure the shooter.** Check `launchHeight`, `wheelDiameterMeters` and the turret offsets on the finished robot.
4. **Map the hood.** Find the servo values at both hood stops, then check the midpoint (0.68 should give about 56.7 degrees).
5. **Find the real maximum rpm.** Run the flywheel at full power and update `maximumWheelRpm`.
6. **Rebuild the table** with the new values and copy `ShotTableData.java` to the robot.
7. **Calibrate `speedEfficiency`** at three distances, rebuild the table, and copy it again.
8. **Check drag.** If the efficiency drifts with distance, adjust `dragCoefficient` and rebuild.
9. **Test a moving shot.** Drive past the target at a steady speed and check that the turret leads the target correctly. If the shot lands consistently early or late, check the velocity units and direction first.
