package org.biobuzzphysicssim;

public final class RobotConstants {

	public static double speedEfficiency = 0.55 / 1.2292/0.964/.97;      // placeholder, measure with test shots
	public static double wheelDiameterMeters = 0.072;

	public static final double minimumHoodAngleDegrees = 90 - 46.84316; // hood fully up
	public static final double maximumHoodAngleDegrees = 90 - 19.84316; // hood fully down


	public static final double servoPositionHoodUp = 0.38;
	public static final double servoPositionHoodDown = .999;

	public static final double SHOOTER_HEIGHT_OFFSET = 0.2998; //meters

	public static final double MAXIMUM_FLYWHEEL_RPM = 6000; //rpm
}
