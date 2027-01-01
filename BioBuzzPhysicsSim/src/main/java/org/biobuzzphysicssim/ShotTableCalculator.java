package org.biobuzzphysicssim;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

public class ShotTableCalculator {
    // Table distance range and spacing, in meters
    static final double MINIMUM_DISTANCE_METERS = 0;
    static final double MAXIMUM_DISTANCE_METERS = 5.5;
    static final double DISTANCE_STEP_METERS = 0.05;

    // The table covers every aim height plus this much above and below,
    // so a height you type into the SuperShotTuner close to the zone heights is still inside the table.
    static final double HEIGHT_MARGIN_METERS = 0.05;
    static final double HEIGHT_STEP_METERS = 0.05;

    public static void main(String[] args) throws IOException {
        ShotTable shotTable = buildAndExport(AimingZones.ALL_SETS);
        System.out.printf("Wrote %d heights x %d distances%n", shotTable.heightsMeters.length, shotTable.distancesMeters.length);
    }

    /** Builds the shot table for every height these aiming spots use and writes ShotTableData.java into TeamCode. */
    static ShotTable buildAndExport(AimSample[][] sets) throws IOException {
        AimSample.checkSets(sets);
        ShotTable shotTable = buildShotTable(MINIMUM_DISTANCE_METERS, MAXIMUM_DISTANCE_METERS, DISTANCE_STEP_METERS,
                AimSample.lowestAimHeightMeters(sets) - HEIGHT_MARGIN_METERS,
                AimSample.highestAimHeightMeters(sets) + HEIGHT_MARGIN_METERS,
                HEIGHT_STEP_METERS);
        ShotTableExporter.exportShotTable(shotTable, sets);
        return shotTable;
    }


    static final double SLOWEST_LAUNCH_SPEED = 1.0;          // m/s
    static final double LAUNCH_SPEED_PRECISION = 1e-8;       // m/s

    /**
     * Finds the launch speed that reaches targetHeight at the target distance, or -1 if it takes more than fastestSpeed.
     * It keeps a too slow and a too fast guess. Instead of always trying the middle, it uses how far each one missed
     * to guess where the answer is, which takes far fewer test flights.
     */
    private static double calculateLaunchSpeedWithDrag(double distanceToTarget, double targetHeight,
                                                       double launchHeight, double launchAngleDegrees, double fastestSpeed) {
        double fastGuess = fastestSpeed;
        double fastMiss = simulateFlight(fastGuess, launchAngleDegrees, distanceToTarget, launchHeight).heightAtTarget - targetHeight;
        if (fastMiss < 0) return -1;
        double slowGuess = SLOWEST_LAUNCH_SPEED;
        double slowMiss = -targetHeight;
        boolean slowReachesTarget = false;   // false while the slow guess lands on the floor first, so its miss tells us nothing
        int lastSideMoved = 0;               // -1 = slow guess, 1 = fast guess

        for (int guessNumber = 0; guessNumber < 60 && fastGuess - slowGuess > LAUNCH_SPEED_PRECISION; guessNumber++) {
            // Try the middle until both guesses reach the target, and again if the smart guesses take too long
            boolean useMiddle = !slowReachesTarget || guessNumber > 30;
            double guess = useMiddle ? (slowGuess + fastGuess) / 2
                    : slowGuess + (fastGuess - slowGuess) * slowMiss / (slowMiss - fastMiss);
            FlightResult flight = simulateFlight(guess, launchAngleDegrees, distanceToTarget, launchHeight);
            double miss = flight.heightAtTarget - targetHeight;
            if (Math.abs(miss) < 1e-10) return guess;
            if (miss < 0) {
                slowGuess = guess;
                slowMiss = miss;
                slowReachesTarget = flight.heightAtTarget > 0;
                // The same side moved twice in a row: count the other side's miss as half, so the next guess moves that side
                if (lastSideMoved == -1) fastMiss /= 2;
                lastSideMoved = -1;
            } else {
                fastGuess = guess;
                fastMiss = miss;
                if (lastSideMoved == 1) slowMiss /= 2;
                lastSideMoved = 1;
            }
        }
        return (slowGuess + fastGuess) / 2;
    }


    static class FlightResult{
        double heightAtTarget;
        double entryAngleDegrees;
        double flightTimeSeconds;
    }

    private static FlightResult simulateFlight(double launchSpeed, double launchAngleDegrees,
                                               double distanceToTarget, double launchHeight){
        return simulateFlight(launchSpeed, launchAngleDegrees, distanceToTarget, launchHeight, null);
    }

    /**
     * Same flight, and if flightPath is not null it gets a {horizontal distance, height} point (meters)
     * every 5 ms of flight, for drawing the ball's path in ZoneEditor.
     */
    static FlightResult simulateFlight(double launchSpeed, double launchAngleDegrees,
                                       double distanceToTarget, double launchHeight, List<double[]> flightPath){
        double ballRadius = GameConstants.BALL_DIAMETER / 2;
        double ballCrossSectionArea = Math.PI * ballRadius * ballRadius;
        double dragFactor = 0.5 * WorldConstants.AIR_DENSITY * GameConstants.DRAG_COEFFICIENT * ballCrossSectionArea / GameConstants.BALL_MASS;

        // {distance, height, distance velocity, height velocity}
        double[] ball = {0, launchHeight,
                launchSpeed * Math.cos(Math.toRadians(launchAngleDegrees)),
                launchSpeed * Math.sin(Math.toRadians(launchAngleDegrees))};
        double flightTimeSeconds = 0;

        if (flightPath != null) flightPath.add(new double[]{ball[0], ball[1]});
        while (ball[0] < distanceToTarget && ball[1] > 0){
            double stepSeconds = WorldConstants.timeStep;
            double[] next = flightStep(ball, stepSeconds, dragFactor);
            if (next[0] > distanceToTarget) {
                // Shorten the last step so it ends right at the target distance
                stepSeconds *= (distanceToTarget - ball[0]) / (next[0] - ball[0]);
                next = flightStep(ball, stepSeconds, dragFactor);
                double correctionSeconds = (distanceToTarget - next[0]) / next[2];
                stepSeconds += correctionSeconds;
                next = flightStep(ball, stepSeconds, dragFactor);
                next[0] = distanceToTarget;
            }
            ball = next;
            flightTimeSeconds += stepSeconds;
            if (flightPath != null) flightPath.add(new double[]{ball[0], ball[1]});
        }
        FlightResult flightResult = new FlightResult();
        flightResult.heightAtTarget = ball[1];
        flightResult.entryAngleDegrees = Math.toDegrees(Math.atan2(-ball[3], ball[2]));
        flightResult.flightTimeSeconds = flightTimeSeconds;
        return flightResult;
    }

    /**
     * Moves the ball forward by one time step with the RK4 method: it works out the gravity and drag at the start,
     * twice in the middle and at the end of the step, and blends them. Much more accurate per step than using only the start.
     */
    private static double[] flightStep(double[] ball, double stepSeconds, double dragFactor){
        double[] start = rateOfChange(ball, dragFactor);
        double[] firstMiddle = rateOfChange(moveBall(ball, start, stepSeconds / 2), dragFactor);
        double[] secondMiddle = rateOfChange(moveBall(ball, firstMiddle, stepSeconds / 2), dragFactor);
        double[] end = rateOfChange(moveBall(ball, secondMiddle, stepSeconds), dragFactor);
        double[] blended = new double[4];
        for (int index = 0; index < 4; index++) {
            blended[index] = (start[index] + 2 * firstMiddle[index] + 2 * secondMiddle[index] + end[index]) / 6;
        }
        return moveBall(ball, blended, stepSeconds);
    }

    /** How fast each ball value changes: position changes by velocity, velocity changes by drag and gravity. */
    private static double[] rateOfChange(double[] ball, double dragFactor){
        double ballSpeed = Math.sqrt(ball[2] * ball[2] + ball[3] * ball[3]);
        return new double[]{ball[2], ball[3],
                -dragFactor * ballSpeed * ball[2],
                -WorldConstants.GRAVITY - dragFactor * ballSpeed * ball[3]};
    }

    private static double[] moveBall(double[] ball, double[] rates, double seconds){
        double[] moved = new double[4];
        for (int index = 0; index < 4; index++) {
            moved[index] = ball[index] + rates[index] * seconds;
        }
        return moved;
    }


    static class BestShot {
        double launchAngleDegrees;
        double launchSpeed;
        double entryAngleDegrees;
        double flightTimeSeconds;
        double distanceToTarget;
    }

    // Extra room between the ball and the rim, split between both sides of the ball
    static final double marginInches = 1.0;

    // The table works for shots from up to this far to the side of the opening (0 = straight at it).
    // The flattest entry angle that fits through the real tilted opening from there is the limit for every shot.
    static final double MAXIMUM_APPROACH_ANGLE_DEGREES = 75;
    static final double MINIMUM_ENTRY_ANGLE_DEGREES = FieldGeometry.flattestEntryAngleDegrees(
            MAXIMUM_APPROACH_ANGLE_DEGREES, (GameConstants.BALL_DIAMETER_INCHES + marginInches) / 2);

    // The hood angle is first searched in these steps, then the step is halved until it is smaller than the finest step.
    // The finest step moves the hood servo by less than 0.0001, the last digit in the robot's table.
    static final double HOOD_SEARCH_STEP_DEGREES = 0.25;
    static final double FINEST_HOOD_STEP_DEGREES = 0.004;

    /** Finds the slowest shot that reaches the target and comes in steeply enough, or null if there is none. */
    static BestShot findBestShot(double distanceToTarget, double targetHeight){
        BestShot bestShot = null;
        for (double launchAngleDegrees = RobotConstants.minimumHoodAngleDegrees; launchAngleDegrees <= RobotConstants.maximumHoodAngleDegrees; launchAngleDegrees += HOOD_SEARCH_STEP_DEGREES) {
            bestShot = betterShot(bestShot, launchAngleDegrees, distanceToTarget, targetHeight);
        }
        if (bestShot == null) return null;

        // The best angle is less than one step away, so look a little to each side with smaller and smaller steps
        for (double stepDegrees = HOOD_SEARCH_STEP_DEGREES / 2; stepDegrees > FINEST_HOOD_STEP_DEGREES / 2; stepDegrees /= 2) {
            double middleAngleDegrees = bestShot.launchAngleDegrees;
            bestShot = betterShot(bestShot, middleAngleDegrees - stepDegrees, distanceToTarget, targetHeight);
            bestShot = betterShot(bestShot, middleAngleDegrees + stepDegrees, distanceToTarget, targetHeight);
        }
        return bestShot;
    }

    /** Tries one hood angle. Returns its shot if it works and is slower than the best shot so far, otherwise the best shot so far. */
    private static BestShot betterShot(BestShot bestShot, double launchAngleDegrees, double distanceToTarget, double targetHeight){
        if (launchAngleDegrees < RobotConstants.minimumHoodAngleDegrees || launchAngleDegrees > RobotConstants.maximumHoodAngleDegrees) {
            return bestShot;
        }
        double maximumLaunchSpeed = 0.85 * RobotConstants.speedEfficiency * Math.PI * RobotConstants.wheelDiameterMeters * RobotConstants.MAXIMUM_FLYWHEEL_RPM / 60;
        double launchHeight = RobotConstants.launchHeightMeters(launchAngleDegrees);
        // Only a slower shot than the best one so far is useful, so skip this angle right away if it needs more speed
        double fastestUsefulSpeed = bestShot == null ? maximumLaunchSpeed : bestShot.launchSpeed;
        double launchSpeed = calculateLaunchSpeedWithDrag(distanceToTarget, targetHeight, launchHeight, launchAngleDegrees, fastestUsefulSpeed);
        if (launchSpeed < 0 || (bestShot != null && launchSpeed >= bestShot.launchSpeed)) {
            return bestShot;
        }

        FlightResult flightResult = simulateFlight(launchSpeed, launchAngleDegrees, distanceToTarget, launchHeight);
        if (flightResult.entryAngleDegrees < MINIMUM_ENTRY_ANGLE_DEGREES) {
            return bestShot;
        }

        BestShot newShot = new BestShot();
        newShot.launchAngleDegrees = launchAngleDegrees;
        newShot.launchSpeed = launchSpeed;
        newShot.entryAngleDegrees = flightResult.entryAngleDegrees;
        newShot.flightTimeSeconds = flightResult.flightTimeSeconds;
        return newShot;
    }

    /** Best shots for every target height (rows) and distance (columns). Every cell is filled. */
    static class ShotTable {
        double[] heightsMeters;
        double[] distancesMeters;
        BestShot[][] shots;                 // shots[heightNumber][distanceNumber]
        double[] firstValidDistanceMeters;  // closest distance that really has a shot, for each height
    }

    static ShotTable buildShotTable(double minimumDistance, double maximumDistance, double distanceStep,
                                    double minimumHeight, double maximumHeight, double heightStep) {
        int distanceCount = (int) Math.round((maximumDistance - minimumDistance) / distanceStep) + 1;
        int heightCount = Math.max(2, (int) Math.ceil((maximumHeight - minimumHeight) / heightStep - 1e-9) + 1);

        double[] allDistances = new double[distanceCount];
        for (int distanceNumber = 0; distanceNumber < distanceCount; distanceNumber++) {
            allDistances[distanceNumber] = minimumDistance + distanceNumber * distanceStep;
        }
        double[] heights = new double[heightCount];
        for (int heightNumber = 0; heightNumber < heightCount; heightNumber++) {
            heights[heightNumber] = minimumHeight + heightNumber * heightStep;
        }

        // Simulate every cell. Each height runs on its own processor core, because this is the slow part.
        BestShot[][] rawShots = new BestShot[heightCount][distanceCount];
        IntStream.range(0, heightCount).parallel().forEach(heightNumber -> {
            for (int distanceNumber = 0; distanceNumber < distanceCount; distanceNumber++) {
                BestShot bestShot = findBestShot(allDistances[distanceNumber], heights[heightNumber]);
                if (bestShot != null) {
                    bestShot.distanceToTarget = allDistances[distanceNumber];
                }
                rawShots[heightNumber][distanceNumber] = bestShot;
            }
        });

        // Keep only the distances where at least one height has a shot.
        int firstUsedDistance = distanceCount;
        int lastUsedDistance = -1;
        for (int heightNumber = 0; heightNumber < heightCount; heightNumber++) {
            for (int distanceNumber = 0; distanceNumber < distanceCount; distanceNumber++) {
                if (rawShots[heightNumber][distanceNumber] != null) {
                    firstUsedDistance = Math.min(firstUsedDistance, distanceNumber);
                    lastUsedDistance = Math.max(lastUsedDistance, distanceNumber);
                }
            }
        }
        if (lastUsedDistance < 0) {
            throw new IllegalStateException("No valid shot at any distance or height. Check the constants.");
        }

        ShotTable shotTable = new ShotTable();
        shotTable.heightsMeters = heights;
        shotTable.distancesMeters = Arrays.copyOfRange(allDistances, firstUsedDistance, lastUsedDistance + 1);
        shotTable.shots = new BestShot[heightCount][];
        shotTable.firstValidDistanceMeters = new double[heightCount];

        for (int heightNumber = 0; heightNumber < heightCount; heightNumber++) {
            BestShot[] row = Arrays.copyOfRange(rawShots[heightNumber], firstUsedDistance, lastUsedDistance + 1);

            int firstValid = -1;
            for (int column = 0; column < row.length; column++) {
                if (row[column] != null) { firstValid = column; break; }
            }
            if (firstValid < 0) {
                throw new IllegalStateException(String.format(
                        "No valid shot at height %.3f m. Lower that zone's aim height or check the constants.", heights[heightNumber]));
            }
            shotTable.firstValidDistanceMeters[heightNumber] = shotTable.distancesMeters[firstValid];

            // Fill the gaps with the nearest real shot, the same way the robot used to clamp at the ends of the table.
            for (int column = 0; column < firstValid; column++) {
                row[column] = row[firstValid];
            }
            for (int column = firstValid + 1; column < row.length; column++) {
                if (row[column] == null) {
                    row[column] = row[column - 1];
                }
            }
            shotTable.shots[heightNumber] = row;
        }
        return shotTable;
    }

    static double interpolate(double lowerValue, double upperValue, double fraction){
        return lowerValue + fraction * (upperValue - lowerValue);
    }


    static BestShot lookupShot(ArrayList<BestShot> shotTable, double distance) {
        BestShot firstRow = shotTable.get(0);
        BestShot lastRow = shotTable.get(shotTable.size() - 1);
        if (distance <= firstRow.distanceToTarget) { return firstRow; }
        if (distance >= lastRow.distanceToTarget) { return lastRow; }

        for (int rowNumber = 0; rowNumber < shotTable.size() - 1; rowNumber++) {
            BestShot lowerRow = shotTable.get(rowNumber);
            BestShot upperRow = shotTable.get(rowNumber + 1);
            if (distance >= lowerRow.distanceToTarget && distance <= upperRow.distanceToTarget) {
                double fraction = (distance - lowerRow.distanceToTarget)
                        / (upperRow.distanceToTarget - lowerRow.distanceToTarget);

                BestShot interpolatedShot = new BestShot();
                interpolatedShot.distanceToTarget = distance;
                interpolatedShot.launchSpeed = interpolate(lowerRow.launchSpeed, upperRow.launchSpeed, fraction);
                interpolatedShot.launchAngleDegrees = interpolate(lowerRow.launchAngleDegrees, upperRow.launchAngleDegrees, fraction);
                interpolatedShot.flightTimeSeconds = interpolate(lowerRow.flightTimeSeconds, upperRow.flightTimeSeconds, fraction);
                return interpolatedShot;
            }
        }
        return lastRow;
    }

    static double calculateWheelRpm(double launchSpeed){
        double wheelSurfaceSpeed = launchSpeed/ RobotConstants.speedEfficiency;
        return wheelSurfaceSpeed * 60 / (Math.PI * RobotConstants.wheelDiameterMeters);
    }

    static double calculateServoPosition(double launchAngleDegrees){
        double hoodFraction = (launchAngleDegrees - RobotConstants.minimumHoodAngleDegrees) / (RobotConstants.maximumHoodAngleDegrees - RobotConstants.minimumHoodAngleDegrees);
        return RobotConstants.servoPositionHoodUp + hoodFraction * (RobotConstants.servoPositionHoodDown - RobotConstants.servoPositionHoodUp);
    }
}
