package org.biobuzzphysicssim;

public final class RobotConstants {

	public static double speedEfficiency = 0.55/1.11/1.0565/1.013;      // placeholder, measure with test shots
	public static double wheelDiameterMeters = 0.072;

	public static final double minimumHoodAngleDegrees = 90 - 46.84316; // hood fully up
	public static final double maximumHoodAngleDegrees = 90 - 19.84316; // hood fully down


	public static final double servoPositionHoodUp = 0.38;
	public static final double servoPositionHoodDown = .999;

	// Height of the ball above the floor as it leaves the shooter, from CAD. It drops as the hood comes down.
	public static final double LAUNCH_HEIGHT_HOOD_UP = 0.312075; //meters
	public static final double LAUNCH_HEIGHT_HOOD_DOWN = 0.28752; //meters

	/** Launch height (meters) at this launch angle, in a straight line between hood up and hood down. */
	static double launchHeightMeters(double launchAngleDegrees) {
		double hoodFraction = (launchAngleDegrees - minimumHoodAngleDegrees) / (maximumHoodAngleDegrees - minimumHoodAngleDegrees);
		return LAUNCH_HEIGHT_HOOD_UP + hoodFraction * (LAUNCH_HEIGHT_HOOD_DOWN - LAUNCH_HEIGHT_HOOD_UP);
	}

	public static final double MAXIMUM_FLYWHEEL_RPM = 6000; //rpm
}
