# FTC Shooter: How to Find Every Input Value


## Overview

Every input is one of three kinds: a number you look up (field and ball), a number you measure on the robot (geometry and offsets), or a number you calibrate with test shots (efficiency and drag). Each section below gives the value's name, where it lives in the code, how to find it, and what it is set to now. Anything marked **placeholder** is a guess and must be checked.

After you change any value used by the table (`GameConstants`, `RobotConstants`, `WorldConstants` or `ShotTableCalculator` on the PC side):

1. Rerun `ShotTableCalculator` so the table is rebuilt.
2. It exports a new `ShotTableData.java` straight into `TeamCode/.../utilities`, so there is nothing to copy by hand.
3. Offsets are the exception: they are not in the table, so change them directly in the robot's `RobotConstants` (TeamCode `utilities/RobotConstants.java`).

## Field values

These come from the game manual and field drawings, not from the robot.

| Value                  | Where in code       | How to find it                                                                                                                                                     | Now                 |
|------------------------|---------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------|
| `TARGET_HEIGHT`        | `GameConstants`     | Height above the floor of the point the ball should pass through, aimed at the middle of the opening. Read it from the field drawings in the manual. This is the default aim height for every zone in `AimingZones.java`; a single zone can be given its own height there. | 1.513 m             |
| `CELL_WIDTH`, `CELL_HEIGHT`, `CELL_SIDE_HEIGHT`, `TILT_DEGREES` | `FieldGeometry` | Shape and tilt of the opening, from manual Figures 9-10 and 9-11. | 20 in, 14 in, 7.61 in, 30 degrees |
| `marginInches`         | `ShotTableCalculator` | Clearance for rim thickness and aiming error. Start at 1 in and raise it if shots clip the rim.                                                                    | 1 in                |

The flattest entry angle comes from the real opening: a pentagon tilted 30 degrees, facing up and toward the shooter. `FieldGeometry.flattestEntryAngleDegrees` finds the flattest angle where the ball plus the margin still fits. It depends on how far to the side of the opening you shoot from:

| Approach (0 = straight at the opening) | Flattest entry angle that fits |
|----------------------------------------|--------------------------------|
| 0 degrees                              | -44 (still rising)             |
| 45 degrees                             | -27 (still rising)             |
| 60 degrees                             | -15 (still rising)             |
| 75 degrees                             | 0 (level)                      |
| 90 degrees                             | 37                             |

The table only knows distance and height, not direction, so it uses one limit for every shot: the one for `MAXIMUM_APPROACH_ANGLE_DEGREES` (75 degrees), which is 0. A spot farther to the side than that can still get a shot that misses, so check those spots in the Zone Editor, which checks the exact direction.

## Ball values

The manual gives the diameter and weight, but weigh and measure a few real pollen, because production parts vary.

| Value                  | Where in code    | How to find it                                                                                                                                                                         | Now                |
|------------------------|------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------|
| `BALL_DIAMETER`        | `GameConstants`  | Measure 5 or more pollen with calipers and average. The manual says 2.8 in. Also update `BALL_DIAMETER_INCHES`, which the rim and obstacle checks use.                                     | 0.07112 m (2.8 in) |
| `BALL_MASS`            | `GameConstants`  | Weigh 5 or more pollen on a kitchen scale in grams and average. The manual says 0.055 lb.                                                                                              | 0.02494758 kg      |
| `DRAG_COEFFICIENT`     | `GameConstants`  | A smooth sphere is typically 0.4 to 0.5 at these speeds, but the pollen's surface is unknown, so treat it as a guess. Refine it with the distance check in the Flywheel section.       | 0.45 (placeholder) |
| `AIR_DENSITY`          | `WorldConstants` | Sea level at about 20 C is 1.2 kg per cubic meter. It shifts slightly with altitude and temperature, so leave it.                                                                      | 1.2                |
| `GRAVITY`              | `WorldConstants` | Standard value.                                                                                                                                                                        | 9.81               |

## Shooter geometry

These are measured on your robot or in its CAD model. All are in the PC side `RobotConstants` unless marked TeamCode.

| Value                           | Where in code              | How to find it                                                                                                                                                                                                    | Now                 |
|---------------------------------|----------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------|
| `LAUNCH_HEIGHT_HOOD_UP`, `LAUNCH_HEIGHT_HOOD_DOWN` | `RobotConstants` | Launch height: how far above the floor the ball leaves the shooter, with the hood fully up and fully down. Take both from CAD or measure them with a tape on the robot. The simulator blends between them by hood angle. | 0.312075 m up, 0.28752 m down |
| `wheelDiameterMeters`           | `RobotConstants`           | Measure the flywheel with calipers.                                                                                                                                                                               | 0.072 m (72 mm)     |
| `minimumHoodAngleDegrees`       | `RobotConstants`           | Launch angle with the hood fully up (flattest). In CAD, measure the angle between a horizontal line through the wheel center and the line from the wheel center to the top of the hood, then subtract it from 90. | 43.15684 degrees    |
| `maximumHoodAngleDegrees`       | `RobotConstants`           | Same measurement with the hood fully down (steepest).                                                                                                                                                             | 70.15684 degrees    |
| `servoPositionHoodUp`           | `RobotConstants`           | Run a test OpMode that moves the servo in steps of 0.02. Record the value where the hood reaches its upper stop without straining the servo. Must match TeamCode `MAX_HOOD_ANGLE`.                                | 0.38                |
| `servoPositionHoodDown`         | `RobotConstants`           | Same test at the lower stop. Must match TeamCode `MIN_HOOD_ANGLE`.                                                                                                                                                | 0.999               |
| `SHOOTER_FORWARD_OFFSET_INCHES` | TeamCode `RobotConstants`  | Distance from the point your localization reports (usually the robot center) to the turret pivot, measured forward. Use CAD or a tape.                                                                            | -1.359 in           |
| `SHOOTER_LEFT_OFFSET_INCHES`    | TeamCode `RobotConstants`  | Same distance measured to the robot's left. Use a negative number if the pivot is on the right.                                                                                                                   | 0.0 (placeholder)   |

Check the hood mapping once the robot is built: set the servo to 0.68 and measure the real hood angle with a phone level. With the values above, the launch angle should be about 56.2 degrees. If it is off by more than 1 or 2 degrees, the servo is not linear with the hood angle, and the mapping needs a correction.

## Flywheel

**`MAXIMUM_FLYWHEEL_RPM`** (in `RobotConstants`, now 6000) is the fastest the wheel can really spin. Start from the motor's free speed times any gear ratio (the flywheel is 1:1 now). Then confirm it: run the flywheel at full power with a fresh battery and read the encoder velocity. The code keeps 15 percent of headroom below this for battery sag.

**`speedEfficiency`** (in `RobotConstants`, now 0.55, a placeholder) is the fraction of the wheel's surface speed that the ball leaves with. Only test shots can tell you this value. The full procedure is in the next section, together with `DRAG_COEFFICIENT`.

## Calibrating speedEfficiency and DRAG_COEFFICIENT

These two values are the biggest unknowns in the table, and they can only be found with test shots. This section explains what each one does, how to measure them, and what to do for each kind of miss you might see. It is written for the distances the robot really shoots from: about 1.0 m (3.3 ft) to 3.0 m (10 ft).

### What each value does

**`speedEfficiency`** sets how fast the ball leaves compared to the wheel's surface speed: `launchSpeed = speedEfficiency x wheelSurfaceSpeed`. It is a pure scale factor. If it is 5 percent too high, every rpm in the table is 5 percent too low, at every distance. This is the value that matters.

**`DRAG_COEFFICIENT`** sets how much the air slows the ball. The longer the ball flies, the more drag matters. Our shots are short (0.54 s to 0.81 s in the air), so drag barely matters, as this run of the simulator shows (the hood stays at the table's angle, as it does on the robot):

| Distance       | Table rpm | Real Cd 0.30 | Real Cd 0.35 | Real Cd 0.40 | Real Cd 0.50 | Real Cd 0.55 | Real Cd 0.60 |
|----------------|-----------|--------------|--------------|--------------|--------------|--------------|--------------|
| 1.0 m (3.3 ft) | 2605      | -1.1%        | -0.7%        | -0.4%        | +0.4%        | +0.7%        | +1.1%        |
| 1.5 m (4.9 ft) | 2785      | -1.3%        | -0.9%        | -0.4%        | +0.4%        | +0.9%        | +1.3%        |
| 2.0 m (6.6 ft) | 2982      | -1.6%        | -1.0%        | -0.5%        | +0.5%        | +1.1%        | +1.6%        |
| 2.5 m (8.2 ft) | 3187      | -1.8%        | -1.2%        | -0.6%        | +0.6%        | +1.3%        | +1.9%        |
| 3.0 m (9.8 ft) | 3392      | -2.1%        | -1.4%        | -0.7%        | +0.7%        | +1.5%        | +2.2%        |

Each cell is how much more or less rpm the shot really needs if the true drag coefficient is that value instead of 0.45.

What this means:

1. **A drag error mostly looks like an efficiency error.** Even at 0.60 it shifts the whole range by about 1 to 2 percent, and the efficiency calibration absorbs that shift.
2. **Only the difference between 1.0 m and 3.0 m is really drag,** and it is about 1 percent at most. That is about one shot's worth of noise, so you cannot measure drag reliably in this range. Leave `DRAG_COEFFICIENT` at 0.45 unless the check in Step 2 clearly says otherwise.
3. **Calibrate efficiency in the middle, at 2.0 m.** Then even if drag is anywhere from 0.30 to 0.60, the leftover error is at most about 0.5 percent at 1.0 m and 0.6 percent at 3.0 m.

**How big a miss is.** If the launch speed is 1 percent low, the ball crosses the target about 3 cm low at 1.0 m, 4.5 cm low at 2.0 m and 6 cm low at 3.0 m. That is why the steps below use 0.01 scale steps.

**Things that do not look like efficiency or drag errors.** A 1 degree hood angle error changes the needed speed by less than 0.2 percent, because the table picks the hood angle where the speed changes least. A 2 cm launch height error changes it by about 0.7 percent at 1.0 m and 0.3 percent at 3.0 m, so it shows up mostly on the closest shots.

**What "short" and "long" mean below.** A short shot is too slow: it hits the front rim or below the opening. A long shot is too fast: it hits the back of the goal or goes over.

### Before you start

1. **Check the other inputs first.** The hood mapping, the two launch heights and `wheelDiameterMeters` should already be correct. Otherwise the efficiency soaks up their errors.
2. **Tune the shooter PIDF first.** "Measured RPM" should settle within about 1 percent of "Wheel RPM" in `SuperShotTuner`, and it should recover between shots. If it doesn't, you end up calibrating the PIDF error instead of the ball.
3. **Use a fresh, fully charged battery** and the same set of pollen for the whole session.
4. **Measure the distance** with a tape, from the turret pivot to the point under the target, flat along the floor. Make sure the robot's localization agrees, because the tuner uses the localization, not your tape.
5. **Add an rpm scale knob to `SuperShotTuner`.** The tuner currently always uses the table rpm, so you can't step the speed. Add a field such as `public static double rpmScale = 1.0;` (the class already has `@Config`, so it shows on FTC Dashboard), pass `wheelRpm * rpmScale` to `shooter.periodic`, and show `rpmScale` in telemetry. This scale is what you tune.
6. **Fire one ball at a time.** Wait until Measured RPM is within about 1 percent of Wheel RPM before each shot.

### Step 1: efficiency at 2.0 m (6.6 ft)

1. Put the robot 2.0 m from the target with `rpmScale` at 1.00. Fire 5 balls and write down how many score, go short and go long.
2. If they go short, raise `rpmScale` in steps of 0.01. If they go long, lower it in steps of 0.01. If you are far off, use 0.03 steps first to get close, then 0.01. Keep going until you find the lowest scale where most balls score and the highest scale where most balls score.
3. Take the middle of those two as `bestScale`.
4. Correct the efficiency. Needing more rpm than the table means the real efficiency is lower:

```java
double newSpeedEfficiency = oldSpeedEfficiency / bestScale;
```

Example: scores from 1.04 to 1.08, so `bestScale` is 1.06 and the new efficiency is 0.55 / 1.06 = 0.519.

5. Put the new value in `RobotConstants.speedEfficiency`, rerun `ShotTableCalculator`, deploy, and set `rpmScale` back to 1.00. At 2.0 m the shots should now score at 1.00.

### Step 2: check the ends of the range (1.0 m and 3.0 m)

1. With the new table and `rpmScale` at 1.00, shoot 10 balls at 1.0 m and 10 at 3.0 m.
2. If both score, you are done. Leave `DRAG_COEFFICIENT` at 0.45.
3. If one end misses, do the same scale search there and write down `bestScale` at 1.0 m and at 3.0 m. Then look at the difference, `bestScale at 3.0 m - bestScale at 1.0 m`:

| Difference           | What it means                                                                 | What to do                                                                                                                       |
|----------------------|-------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------|
| -0.01 to +0.01       | Normal. Drag is fine and the miss is noise.                                   | Nothing. Take more shots if you are unsure.                                                                                      |
| +0.01 to +0.02       | Far shots need a little more speed than the table. Drag may be higher.        | Raise `DRAG_COEFFICIENT` by 0.14 for each 0.01 of difference (for example +0.015 gives 0.45 + 0.21 = 0.66), rebuild, and redo Step 1. |
| -0.02 to -0.01       | Far shots need a little less speed. Drag may be lower.                        | Lower `DRAG_COEFFICIENT` the same way (for example -0.01 gives 0.45 - 0.14 = 0.31), rebuild, and redo Step 1.                    |
| Bigger than 0.02 either way | Too big to be drag. Even a drag coefficient of 0.30 or 0.60 only makes about 0.01. | Look for another cause in the table below: launch height (if only the close end is off), the shooter not reaching high rpm, or the distance or localization being wrong. |

The 0.14 comes from the simulator table above: going from 0.45 to 0.60 (0.15) only opens a gap of about 1.1 percent between 1.0 m and 3.0 m.

As a cross-check, film one shot in slow motion at a known frame rate and measure how far the ball travels per frame. That gives the launch speed directly, so you can compare it with the table's `launchSpeed`.

### What you might see and what to do

| What you see | What it means | What to do |
|---|---|---|
| Short at every distance, by about the same amount | `speedEfficiency` is too high | Step 1. Needing a scale above 1.00 lowers the efficiency. |
| Long at every distance, by about the same amount | `speedEfficiency` is too low | Step 1. A scale below 1.00 raises the efficiency. |
| 2.0 m scores, 3.0 m goes slightly short, 1.0 m is fine | Drag may be a little higher than 0.45 | Step 2. Only change drag if the difference is 0.01 or more. |
| 2.0 m scores, 3.0 m goes slightly long, 1.0 m is fine | Drag may be a little lower than 0.45 | Step 2. Only change drag if the difference is 0.01 or more. |
| 2.0 m and 3.0 m score, only 1.0 m misses | Probably launch height, which matters most up close | Measure `LAUNCH_HEIGHT_HOOD_UP` and `LAUNCH_HEIGHT_HOOD_DOWN` again. 2 cm of height error is worth about 0.7 percent of rpm at 1.0 m. |
| Far shots short by a lot more than 2 percent | Not drag. The shooter is probably not reaching the higher rpm, or the distance is wrong. | Compare Measured RPM with Wheel RPM at 3.0 m, and check the robot's distance against a tape. |
| At one setting, balls land both short and long | The shots are not repeatable. This is not a calibration problem. | Fix it before calibrating: wait for the rpm to recover, check the battery, check that the hood servo has stopped moving, check that the feed pushes each ball the same way, and check for damaged pollen. Do not average scattered results. |
| The first ball scores, but the next balls in a quick burst go short | The wheel slows down when a ball goes through and has not recovered | Not efficiency. Retune the shooter PIDF (start with F) or wait longer between shots. Calibrate with single shots. |
| Good on a fresh battery, short as the battery drains | Voltage compensation or the F term is off | Not efficiency. Fix the shooter control and always calibrate on a fresh battery. |
| `bestScale` jumps around between repeats (for example 1.03, then 0.99) | Not enough shots per setting | Use 10 balls per setting and only trust a step that changes the result clearly. |
| Misses to the left or right | Turret aim, not speed | Check `TURRET_OFFSET_DEG`, the shooter offsets and the localization. Efficiency and drag only change short and long. |
| Stationary shots score, moving shots miss | The moving shot math or velocity input | Check that the velocity is from `follower.velocity()` in inches per second, and look at the flight time. Do not change efficiency or drag for this. |
| The table stops before 3.0 m after you lowered the efficiency | The top speed the code allows is `0.85 x speedEfficiency x` the wheel speed at `MAXIMUM_FLYWHEEL_RPM`. With 6000 rpm this only happens if the efficiency drops below about 0.37. | Check the last row of the new `ShotTableData.java`. If it is short, find the real maximum rpm, or ask why the efficiency is so low (wheel slip, worn wheel, too little compression). |
| The speed seems right, but the ball hits the rim and bounces out | The entry angle or the aim point, not the speed | Look at the spot in the Zone Editor, then check `marginInches` and `TARGET_HEIGHT`. |

## Table settings

These are choices, not measurements.

| Value                                   | Where in code                   | How to choose it                                                                                                                                                                                                                                                           | Now                                        |
|-----------------------------------------|---------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------|
| `minimumDistance` and `maximumDistance` | `buildShotTable` call in `main` | The closest and farthest distances from the shooter to the target where you will ever shoot. Check them against your shooting spots on the field. Distances where no height has a valid shot are dropped. Inside the table, a gap in one height row is filled with the nearest real shot. Distances outside the table use the nearest column. Watch `tooClose` for shots closer than the first real shot. | 0 m to 5.5 m asked; table has 0.90 to 4.95 m |
| `distanceStep`                          | `buildShotTable` call in `main` | Spacing between rows. 0.05 m is plenty, since the robot blends between rows.                                                                                                                                                                                               | 0.05 m                                     |
| Hood search step                        | `HOOD_SEARCH_STEP_DEGREES`, `FINEST_HOOD_STEP_DEGREES` | The hood angle is first searched in big steps, then in smaller and smaller steps around the best one. The finest step moves the servo by less than 0.0001, so a smaller one would not change the table. | 0.25 degrees, then down to 0.004 degrees |

If you change the range or either step, rerun `ShotTableCalculator`. It writes the new `ShotTableData.java` into TeamCode for you.

## Runtime inputs from the robot

These are the arguments you pass to `ShotCalculator.calculateShot` every loop. With Pedro Pathing, all of them come from the follower in inches, because the Pinpoint distance unit is set to INCH.

| Input                                                            | Units             | How to get it                                                                                                                                                                                                                                                   |
|------------------------------------------------------------------|-------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `robotXInches`, `robotYInches`                                   | inches            | From your localization, in the field frame: origin at the bottom-left corner, +x to the right, +y up the field. The field is 141.5 in square, so measure the start pose and targets on the real field.                                                          |
| `headingDegrees`                                                 | degrees           | From the same localization. 0 is along +x and it increases counterclockwise. Pedro's `follower.pose().heading()` is in radians, so wrap it in `Math.toDegrees(...)`.                                                                                            |
| `robotVelocityXInchesPerSecond`, `robotVelocityYInchesPerSecond` | inches per second | The robot's velocity along the field x and y axes, not relative to the robot's front. Use Pedro's `follower.velocity()` (field frame), not `follower.twist()` (robot frame). If you have no velocity yet, use 0 for stationary shots.                            |
| `alliance`, `side`                                               | enums             | `ShotCalculator.Alliance.RED` or `BLUE`, and `ShotCalculator.Side.AUDIENCE` (bottom of the field, low y) or `SCORING` (top, high y). Together they pick which of the four spot sets in `AimingZones.java` to aim with. The robot's x and y pick the 3 closest spots in that set. In `Teleop`, gamepad 2 dpad up picks scoring and dpad down picks audience. |

The call returns a `ShotCommand` with `turretAngleDegrees`, `wheelRpm` and `servoPosition`. It also has `tooClose`, which is true when the shooter is closer to the aim point than the table's first real shot (`FIRST_VALID_DISTANCE_METERS`). That shot will go long. If the turret or servo moves the wrong way when you connect them, flip the sign or direction once at the hardware, not in the math.

There is a second version of `calculateShot` that takes `aimXInches, aimYInches, aimHeightMeters` instead of the alliance and side. It aims at exactly that point. `SuperShotTuner` uses it when `useZones` is false, so you can type any aim point and height on FTC Dashboard.

## Aiming zones and aim height

The aim points live in `AimingZones.java` in the simulator, not in TeamCode. Each set is a list of saved spots. A spot is a robot center position (`robotX`, `robotY` in Pedro inches) and the point to aim at from there (`aimX`, `aimY` in Pedro inches, `aimHeightMeters` above the floor). The robot finds the 3 saved spots closest to its center and blends their aim points, weighted by 1 / distance squared. Standing exactly on a saved spot gives exactly its aim point.

### Zone Editor

The easiest way to change spots is `ZoneEditor` (run its `main` from Android Studio). The window shows:

- **Field (bottom):** a top view drawn to scale from the manual (tiles, frame, HIVE CELLS, loading zones, gardens, flowers). Drag the gray robot to move it, drag the orange dot to move the aim point, and click a saved spot's dot to select it. The hollow circle is the aim point the robot would blend from the saved spots at the current robot position.
- **Front view (top left):** seen from the audience. Drag to set the aim x and height.
- **Side view (top right):** seen from the blue wall. Drag to set the aim y and height. The thick line is the raised CELL's opening.
- **Green line:** the ball's path from the simulator for the current robot spot and aim point. The readout on the right shows the rpm, servo position, launch and entry angles and flight time, or why there is no valid shot.
- **Result:** **IN** gives the room left between the ball and the rim, measured from the ball's path. **CLIPS THE EDGE** means the ball touches the rim. **MISS** means its center goes outside the opening. **HITS THE ...** means the frame or a HIVE is in the way. **MAY HIT THE ...** means it depends on which way the other HIVE is tipped. The frame and the HIVE bars are checked as thin lines, because the manual does not give their thickness, so leave extra room on very close passes (`ObstacleCheck`).
- **Still goes in if only one is off:** how far the rpm, launch angle or turret can be off with the ball still going in, if everything else is perfect. For example, `-60 to +80` rpm. A higher launch angle is a steeper shot, and + on the turret is counterclockwise. Two small errors at once can still miss, so don't use up the whole range. It shows up a moment after you stop dragging, and only for shots that go in.

To build the spots:

1. Pick **Red audience** in the Zone set box.
2. Drag the robot to a spot you will shoot from, place the aim point, and click **Add spot**. Repeat until the area is covered. To change a saved spot, select it, adjust it, and click **Update selected**.
3. Click **Mirror red audience to the other 3 sets** to build red scoring, blue audience and blue scoring from the field's symmetry. You can still adjust any set by hand afterward.
4. Click **Save + build table**. It writes `AimingZones.java` (the old one is kept as `AimingZones.java.bak`) and rebuilds `ShotTableData.java` in TeamCode in a few seconds.
5. Deploy.

The HIVE drawing uses the manual's dimensions (Figures 9-8 to 9-11): pivot 43.95 in above the tiles, 30 degree tilt, CELL opening 20 x 14 in, raised opening from 53.5 to 65.6 in above the tiles. They are in `FieldGeometry.java`. The preview launches from the robot center, so it leaves out the small shooter offset.

### By hand

You can also edit `AimingZones.java` directly and rerun `ShotTableCalculator`. It builds the table for every height from the lowest aim height minus 0.05 m to the highest plus 0.05 m, in 0.05 m steps (`HEIGHT_MARGIN_METERS`, `HEIGHT_STEP_METERS` in `ShotTableCalculator`), and writes the spots and the table into `ShotTableData.java`. The robot blends between distance columns and height rows (bilinear interpolation).

Keep the zone heights close together. Every extra 0.05 m of height range adds another full row to the table. The exporter stops with an error if the table grows past 4000 cells, because Java can't compile a class with arrays that big.

Heights outside the table range use the top or bottom row, so an aim height typed into `SuperShotTuner` should stay inside `HEIGHT_METERS`.

## Suggested order on the real robot

1. **Weigh and measure the pollen.** Update `BALL_MASS`, `BALL_DIAMETER` and `BALL_DIAMETER_INCHES`.
2. **Confirm the opening.** Check Figure 9-11 for the real opening size and tilt, and update `FieldGeometry` and `marginInches`.
3. **Measure the shooter.** Check the launch height with the hood up and down, `wheelDiameterMeters` and the turret offsets on the finished robot.
4. **Map the hood.** Find the servo values at both hood stops, then check that 0.68 gives about 56.2 degrees.
5. **Find the real maximum rpm.** Run the flywheel at full power and update `MAXIMUM_FLYWHEEL_RPM`.
6. **Rebuild the table** with the new values. The exporter writes `ShotTableData.java` into TeamCode.
7. **Calibrate `speedEfficiency`** at 2.0 m and rebuild the table (Step 1 of the calibration section).
8. **Check 1.0 m and 3.0 m.** Only change `DRAG_COEFFICIENT` if Step 2 clearly says to.
9. **Test a moving shot.** Drive past the target at a steady speed and check that the turret leads the target correctly. If the shot lands consistently early or late, check the velocity units and direction first.
