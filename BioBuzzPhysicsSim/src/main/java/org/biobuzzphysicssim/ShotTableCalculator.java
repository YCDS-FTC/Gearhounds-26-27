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


    private static double calculateLaunchSpeedWithDrag(double distanceToTarget, double targetHeight,
                                                       double launchHeight, double launchAngleDegrees) {
        double slowestGuess = 1.0;
        double fastestguess = 30.0;
        double checkAmmount = 30;

        for(int guessNumber = 0; guessNumber < checkAmmount; guessNumber++){
            double middleGuess = (slowestGuess + fastestguess) / 2;
            double heightAtTarget = simulateFlight(middleGuess, launchAngleDegrees, distanceToTarget, launchHeight).heightAtTarget;

            if(heightAtTarget < targetHeight){
                slowestGuess = middleGuess;
            } else {
                fastestguess = middleGuess;
            }
        }
        return (slowestGuess + fastestguess) / 2;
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
     * about every 5 ms of flight, for drawing the ball's path in ZoneEditor.
     */
    static FlightResult simulateFlight(double launchSpeed, double launchAngleDegrees,
                                       double distanceToTarget, double launchHeight, List<double[]> flightPath){
        double ballRadius = GameConstants.BALL_DIAMETER / 2;
        double ballCrossSectionArea = Math.PI * Math.pow(ballRadius, 2);
        double flightTimeSeconds = 0;

        double dragFactor = 0.5 * WorldConstants.AIR_DENSITY * GameConstants.DRAG_COEFFICIENT * ballCrossSectionArea / GameConstants.BALL_MASS;

        double ballX = 0;
        double ballY = launchHeight;
        double ballXVelocity = launchSpeed * Math.cos(Math.toRadians(launchAngleDegrees));
        double ballYVelocity = launchSpeed * Math.sin(Math.toRadians(launchAngleDegrees));

        int stepNumber = 0;
        if (flightPath != null) flightPath.add(new double[]{ballX, ballY});
        while (ballX < distanceToTarget && ballY > 0){
            if (flightPath != null && ++stepNumber % 50 == 0) flightPath.add(new double[]{ballX, ballY});
            double ballSpeed = Math.sqrt(Math.pow(ballXVelocity,2) + Math.pow(ballYVelocity,2));
            ballX = ballX + ballXVelocity * WorldConstants.timeStep;
            ballY = ballY + ballYVelocity * WorldConstants.timeStep;
            ballXVelocity = ballXVelocity - dragFactor * ballSpeed * ballXVelocity * WorldConstants.timeStep;
            ballYVelocity = ballYVelocity - (WorldConstants.GRAVITY + dragFactor * ballSpeed * ballYVelocity) * WorldConstants.timeStep;
            flightTimeSeconds = flightTimeSeconds + WorldConstants.timeStep;
        }
        if (flightPath != null) flightPath.add(new double[]{ballX, ballY});
        double entryAngleDegrees = Math.toDegrees(Math.atan2(-ballYVelocity,ballXVelocity));
        FlightResult flightResult = new FlightResult();
        flightResult.heightAtTarget = ballY;
        flightResult.entryAngleDegrees = entryAngleDegrees;
        flightResult.flightTimeSeconds = flightTimeSeconds;
        return flightResult;
    }


    static class BestShot {
        double launchAngleDegrees;
        double launchSpeed;
        double entryAngleDegrees;
        double flightTimeSeconds;
        double distanceToTarget;
    }

    static BestShot findBestShot(double distanceToTarget, double targetHeight, double launchHeight){
        double marginInches = 1.0;
        double minimumEntryAngleDegrees = Math.toDegrees(Math.asin((GameConstants.BALL_DIAMETER_INCHES + marginInches) / GameConstants.OPENING_WIDTH_INCHES));

        double maximumLaunchSpeed = 0.85 * RobotConstants.speedEfficiency * Math.PI * RobotConstants.wheelDiameterMeters * RobotConstants.MAXIMUM_FLYWHEEL_RPM / 60;


        BestShot bestShot = null;

        for(double launchAngleDegrees = RobotConstants.minimumHoodAngleDegrees; launchAngleDegrees <= RobotConstants.maximumHoodAngleDegrees; launchAngleDegrees +=0.25){//change that 0.25 to be 1 if it gets to laggy
            double launchSpeed = calculateLaunchSpeedWithDrag(distanceToTarget, targetHeight, launchHeight, launchAngleDegrees);

            if(launchSpeed > maximumLaunchSpeed){
                continue;
            }

            ShotTableCalculator.FlightResult flightResult = simulateFlight(launchSpeed, launchAngleDegrees, distanceToTarget, launchHeight);

            if(flightResult.entryAngleDegrees < minimumEntryAngleDegrees){
                continue;
            }

            if(bestShot == null || launchSpeed < bestShot.launchSpeed){
                bestShot = new BestShot();
                bestShot.launchAngleDegrees = launchAngleDegrees;
                bestShot.launchSpeed = launchSpeed;
                bestShot.entryAngleDegrees = flightResult.entryAngleDegrees;
                bestShot.flightTimeSeconds = flightResult.flightTimeSeconds;
            }
        }
        return bestShot;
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
                BestShot bestShot = findBestShot(allDistances[distanceNumber], heights[heightNumber], RobotConstants.SHOOTER_HEIGHT_OFFSET);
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
