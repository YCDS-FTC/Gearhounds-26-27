package org.biobuzzphysicssim;

public final class WorldConstants {
	public static double INCHES_PER_METER = 39.3701;
	public static final double GRAVITY = 9.81; //m/s^2
	public static final double AIR_DENSITY = 1.2;  //kg/m^3
	public static final double timeStep = 0.005; // seconds per step. RK4 is accurate to far less than 0.001 mm at this size
}
