package org.firstinspires.ftc.teamcode.utilities;

import java.time.Duration;
import java.time.Instant;

public class ShotCalculator {
	static final double INCHES_PER_METER = 39.3701;

	public enum Alliance { RED, BLUE }

	// Audience is the bottom of the field (low y), scoring is the top (high y).
	public enum Side { AUDIENCE, SCORING }

	public static class ShotCommand {
		public double turretAngleDegrees;
		public double wheelRpm;
		public double servoPosition;

		// Intermediate values, exposed for tuning telemetry
		public double aimXInches;
		public double aimYInches;
		public double aimHeightMeters;
		public double shooterXInches;
		public double shooterYInches;
		public double virtualTargetXInches;
		public double virtualTargetYInches;
		public double distanceToVirtualTargetInches;
		public double fieldAimAngleDegrees;
		public double flightTimeSeconds;
		public boolean tooClose;            // closer than the table's first real shot, so the ball will go long
	}

	/** Normal use: picks the aim point from the aiming zones for this alliance and side. */
	public static ShotCommand calculateShot(double robotXInches, double robotYInches, double headingDegrees,
											double robotVelocityXInchesPerSecond, double robotVelocityYInchesPerSecond,
											Alliance alliance, Side side) {
		AimPoint aimPoint = getAimPoint(robotXInches, robotYInches, alliance, side);
		return calculateShot(robotXInches, robotYInches, headingDegrees,
				robotVelocityXInchesPerSecond, robotVelocityYInchesPerSecond,
				aimPoint.xInches, aimPoint.yInches, aimPoint.heightMeters);
	}

	/** Aims at any point you give it. Used by the tuner. The height must be inside ShotTableData.HEIGHT_METERS. */
	public static ShotCommand calculateShot(double robotXInches, double robotYInches, double headingDegrees,
											double robotVelocityXInchesPerSecond, double robotVelocityYInchesPerSecond,
											double aimXInches, double aimYInches, double aimHeightMeters) {
		ShooterPosition shooterPosition = calculateShooterPosition(robotXInches, robotYInches, headingDegrees);
		MovingShot movingShot = calculateMovingShot(shooterPosition.xInches, shooterPosition.yInches,
				robotVelocityXInchesPerSecond, robotVelocityYInchesPerSecond, aimXInches, aimYInches, aimHeightMeters);
		ShotCommand shotCommand = new ShotCommand();
		shotCommand.turretAngleDegrees = calculateTurretAngleDegrees(movingShot.aimAngleDegrees, headingDegrees);
		shotCommand.wheelRpm = movingShot.shotSetting.wheelRpm;
		shotCommand.servoPosition = movingShot.shotSetting.servoPosition;
		shotCommand.aimXInches = aimXInches;
		shotCommand.aimYInches = aimYInches;
		shotCommand.aimHeightMeters = aimHeightMeters;
		shotCommand.shooterXInches = shooterPosition.xInches;
		shotCommand.shooterYInches = shooterPosition.yInches;
		shotCommand.virtualTargetXInches = movingShot.virtualTargetXMeters * INCHES_PER_METER;
		shotCommand.virtualTargetYInches = movingShot.virtualTargetYMeters * INCHES_PER_METER;
		shotCommand.distanceToVirtualTargetInches = movingShot.distanceToVirtualTargetMeters * INCHES_PER_METER;
		shotCommand.fieldAimAngleDegrees = movingShot.aimAngleDegrees;
		shotCommand.flightTimeSeconds = movingShot.shotSetting.flightTimeSeconds;
		shotCommand.tooClose = movingShot.distanceToVirtualTargetMeters
				< firstValidDistanceMeters(aimHeightMeters);
		return shotCommand;
	}

	// ---------- Aiming zones ----------

	public static class AimPoint {
		public double xInches;
		public double yInches;
		public double heightMeters;
	}

	// Column layout of the aiming spot rows in ShotTableData
	private static final int ROBOT_X = 0, ROBOT_Y = 1, AIM_X = 2, AIM_Y = 3, AIM_HEIGHT = 4;

	// How many of the closest saved spots get blended
	static final int SPOTS_TO_BLEND = 3;

	// Closer than this to a saved spot, use that spot exactly (also avoids dividing by zero)
	static final double ON_SPOT_DISTANCE_INCHES = 0.01;

	static double[][] getZones(Alliance alliance, Side side) {
		if (alliance == Alliance.RED) {
			return side == Side.AUDIENCE ? ShotTableData.RED_AUDIENCE_ZONES : ShotTableData.RED_SCORING_ZONES;
		}
		return side == Side.AUDIENCE ? ShotTableData.BLUE_AUDIENCE_ZONES : ShotTableData.BLUE_SCORING_ZONES;
	}

	/**
	 * Blends the aim points of the 3 saved spots closest to the robot, weighted by 1 / distance squared.
	 * Standing exactly on a saved spot gives exactly its aim point.
	 */
	public static AimPoint getAimPoint(double robotXInches, double robotYInches, Alliance alliance, Side side) {
		double[][] spots = getZones(alliance, side);

		// Find the closest spots (the lists are short, so a simple selection is plenty fast)
		int spotCount = Math.min(SPOTS_TO_BLEND, spots.length);
		int[] closestSpotNumbers = new int[spotCount];
		double[] closestDistances = new double[spotCount];
		java.util.Arrays.fill(closestDistances, Double.MAX_VALUE);
		for (int spotNumber = 0; spotNumber < spots.length; spotNumber++) {
			double distance = Math.hypot(spots[spotNumber][ROBOT_X] - robotXInches, spots[spotNumber][ROBOT_Y] - robotYInches);
			for (int rank = 0; rank < spotCount; rank++) {
				if (distance < closestDistances[rank]) {
					// Push the farther ones down one place
					for (int moved = spotCount - 1; moved > rank; moved--) {
						closestDistances[moved] = closestDistances[moved - 1];
						closestSpotNumbers[moved] = closestSpotNumbers[moved - 1];
					}
					closestDistances[rank] = distance;
					closestSpotNumbers[rank] = spotNumber;
					break;
				}
			}
		}

		AimPoint aimPoint = new AimPoint();
		if (closestDistances[0] < ON_SPOT_DISTANCE_INCHES) {
			double[] spot = spots[closestSpotNumbers[0]];
			aimPoint.xInches = spot[AIM_X];
			aimPoint.yInches = spot[AIM_Y];
			aimPoint.heightMeters = spot[AIM_HEIGHT];
			return aimPoint;
		}

		double weightTotal = 0;
		for (int rank = 0; rank < spotCount; rank++) {
			double weight = 1.0 / (closestDistances[rank] * closestDistances[rank]);
			double[] spot = spots[closestSpotNumbers[rank]];
			aimPoint.xInches += weight * spot[AIM_X];
			aimPoint.yInches += weight * spot[AIM_Y];
			aimPoint.heightMeters += weight * spot[AIM_HEIGHT];
			weightTotal += weight;
		}
		aimPoint.xInches /= weightTotal;
		aimPoint.yInches /= weightTotal;
		aimPoint.heightMeters /= weightTotal;
		return aimPoint;
	}

	// ---------- Shot table lookup ----------

	static class ShotSetting {
		double wheelRpm;
		double servoPosition;
		double flightTimeSeconds;
	}

	static double interpolate(double lowerValue, double upperValue, double fraction) {
		return lowerValue + fraction * (upperValue - lowerValue);
	}

	/** Index of the row just below value, clamped so index + 1 is always a valid row. */
	private static int lowerIndex(double[] values, double value) {
		int index = 0;
		while (index < values.length - 2 && value > values[index + 1]) {
			index++;
		}
		return index;
	}

	/** How far value is from values[index] to values[index + 1], from 0 to 1. Outside the table it sticks to the end. */
	private static double fractionBetween(double[] values, int index, double value) {
		double fraction = (value - values[index]) / (values[index + 1] - values[index]);
		return Math.max(0, Math.min(1, fraction));
	}

	/** Bilinear interpolation: blend along distance in the two nearest height rows, then blend the two rows by height. */
	private static double lookup(double[][] table, int heightIndex, double heightFraction,
								 int distanceIndex, double distanceFraction) {
		double lowerHeightValue = interpolate(table[heightIndex][distanceIndex],
				table[heightIndex][distanceIndex + 1], distanceFraction);
		double upperHeightValue = interpolate(table[heightIndex + 1][distanceIndex],
				table[heightIndex + 1][distanceIndex + 1], distanceFraction);
		return interpolate(lowerHeightValue, upperHeightValue, heightFraction);
	}

	static ShotSetting lookupShotSetting(double distanceMeters, double heightMeters) {
		int distanceIndex = lowerIndex(ShotTableData.DISTANCE_METERS, distanceMeters);
		double distanceFraction = fractionBetween(ShotTableData.DISTANCE_METERS, distanceIndex, distanceMeters);
		int heightIndex = lowerIndex(ShotTableData.HEIGHT_METERS, heightMeters);
		double heightFraction = fractionBetween(ShotTableData.HEIGHT_METERS, heightIndex, heightMeters);

		ShotSetting shotSetting = new ShotSetting();
		shotSetting.wheelRpm = lookup(ShotTableData.WHEEL_RPM, heightIndex, heightFraction, distanceIndex, distanceFraction);
		shotSetting.servoPosition = lookup(ShotTableData.SERVO_POSITION, heightIndex, heightFraction, distanceIndex, distanceFraction);
		shotSetting.flightTimeSeconds = lookup(ShotTableData.FLIGHT_TIME_SECONDS, heightIndex, heightFraction, distanceIndex, distanceFraction);
		return shotSetting;
	}

	static double firstValidDistanceMeters(double heightMeters) {
		int heightIndex = lowerIndex(ShotTableData.HEIGHT_METERS, heightMeters);
		double heightFraction = fractionBetween(ShotTableData.HEIGHT_METERS, heightIndex, heightMeters);
		return interpolate(ShotTableData.FIRST_VALID_DISTANCE_METERS[heightIndex],
				ShotTableData.FIRST_VALID_DISTANCE_METERS[heightIndex + 1], heightFraction);
	}

	// ---------- Shooter position and turret ----------

    public static class ShooterPosition {
        public double xInches;
        public double yInches;
    }

	public static ShooterPosition calculateShooterPosition(double robotXInches, double robotYInches, double headingDegrees) {
		double headingRadians = Math.toRadians(headingDegrees);
		ShooterPosition shooterPosition = new ShooterPosition();
		shooterPosition.xInches = robotXInches + RobotConstants.SHOOTER_FORWARD_OFFSET_INCHES * Math.cos(headingRadians) - RobotConstants.SHOOTER_LEFT_OFFSET_INCHES * Math.sin(headingRadians);
		shooterPosition.yInches = robotYInches + RobotConstants.SHOOTER_FORWARD_OFFSET_INCHES * Math.sin(headingRadians) + RobotConstants.SHOOTER_LEFT_OFFSET_INCHES * Math.cos(headingRadians);
		return shooterPosition;
	}


    static double calculateTurretAngleDegrees(double aimAngleDegrees, double headingDegrees){
        return aimAngleDegrees - headingDegrees - RobotConstants.TURRET_ZERO_FROM_FRONT_DEG;
    }

	// ---------- Moving shot ----------

	static class MovingShot {
		double aimAngleDegrees;              // field angle to point the shooter
		double distanceToVirtualTargetMeters;
		double virtualTargetXMeters;
		double virtualTargetYMeters;
		ShotSetting shotSetting;
	}

	static MovingShot calculateMovingShot(double shooterXInches, double shooterYInches,
										  double robotVelocityXInchesPerSecond, double robotVelocityYInchesPerSecond,
										  double targetXInches, double targetYInches, double targetHeightMeters) {

		double shooterXMeters = shooterXInches / INCHES_PER_METER;
		double shooterYMeters = shooterYInches / INCHES_PER_METER;
		double robotVelocityXMetersPerSecond = robotVelocityXInchesPerSecond / INCHES_PER_METER;
		double robotVelocityYMetersPerSecond = robotVelocityYInchesPerSecond / INCHES_PER_METER;
		double targetXMeters = targetXInches / INCHES_PER_METER;
		double targetYMeters = targetYInches / INCHES_PER_METER;

		double virtualTargetXMeters = targetXMeters;
		double virtualTargetYMeters = targetYMeters;

		for (int round = 0; round < 4; round++) {
			double distanceMeters = Math.hypot(virtualTargetXMeters - shooterXMeters,
					virtualTargetYMeters - shooterYMeters);
			ShotSetting shotSetting = lookupShotSetting(distanceMeters, targetHeightMeters);
			virtualTargetXMeters = targetXMeters - robotVelocityXMetersPerSecond * shotSetting.flightTimeSeconds;
			virtualTargetYMeters = targetYMeters - robotVelocityYMetersPerSecond * shotSetting.flightTimeSeconds;
		}

		MovingShot movingShot = new MovingShot();
		movingShot.virtualTargetXMeters = virtualTargetXMeters;
		movingShot.virtualTargetYMeters = virtualTargetYMeters;
		movingShot.distanceToVirtualTargetMeters = Math.hypot(virtualTargetXMeters - shooterXMeters,
				virtualTargetYMeters - shooterYMeters);
		movingShot.shotSetting = lookupShotSetting(movingShot.distanceToVirtualTargetMeters, targetHeightMeters);
		movingShot.aimAngleDegrees = Math.toDegrees(Math.atan2(virtualTargetYMeters - shooterYMeters,
				virtualTargetXMeters - shooterXMeters));
		return movingShot;
	}

	public static void main(String[] args) {
		Instant start = Instant.now();
		ShotCommand testShot = calculateShot(70.75, 30, 90, 0, 0, Alliance.RED, Side.AUDIENCE);
		Instant end = Instant.now();
		System.out.printf("calculationTimeMS:%d%n", Duration.between(start,end).toMillis());
		System.out.printf("TestShot   aim: (%.1f, %.1f, %.3f m)  turret: %.1f  rpm: %.0f  servo: %.3f  tooClose: %b%n",
				testShot.aimXInches, testShot.aimYInches, testShot.aimHeightMeters,
				testShot.turretAngleDegrees, testShot.wheelRpm, testShot.servoPosition, testShot.tooClose);
	}
}
