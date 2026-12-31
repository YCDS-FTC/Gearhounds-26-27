package org.biobuzzphysicssim;

/**
 * One saved aiming spot: when the robot's center is at (robotX, robotY), aim at (aimX, aimY, aimHeight).
 * Field coordinates are Pedro inches (0 to 144), with (0, 0) in the bottom left corner.
 * The robot blends the aim points of the 3 saved spots closest to it.
 */
public final class AimSample {
	public static final double FIELD_SIZE_INCHES = 144;

	final double robotXInches, robotYInches;
	final double aimXInches, aimYInches;
	final double aimHeightMeters;

	public AimSample(double robotXInches, double robotYInches,
					 double aimXInches, double aimYInches, double aimHeightMeters) {
		this.robotXInches = robotXInches;
		this.robotYInches = robotYInches;
		this.aimXInches = aimXInches;
		this.aimYInches = aimYInches;
		this.aimHeightMeters = aimHeightMeters;
	}

	/** Flip across the seesaw pivot (y = 72): audience side to scoring side of the same hive. */
	AimSample mirrorY() {
		return new AimSample(robotXInches, FIELD_SIZE_INCHES - robotYInches,
				aimXInches, FIELD_SIZE_INCHES - aimYInches, aimHeightMeters);
	}

	/** Flip across the field's center line (x = 72): red hive to blue hive, same side. */
	AimSample mirrorX() {
		return new AimSample(FIELD_SIZE_INCHES - robotXInches, robotYInches,
				FIELD_SIZE_INCHES - aimXInches, aimYInches, aimHeightMeters);
	}

	// Order of the four sets everywhere: in AimingZones.ALL_SETS, in ShotTableData, and in the editor.
	static final int RED_AUDIENCE = 0, RED_SCORING = 1, BLUE_AUDIENCE = 2, BLUE_SCORING = 3;
	static final String[] SET_NAMES = {"RED_AUDIENCE_ZONES", "RED_SCORING_ZONES", "BLUE_AUDIENCE_ZONES", "BLUE_SCORING_ZONES"};
	static final String[] SET_LABELS = {"Red audience", "Red scoring", "Blue audience", "Blue scoring"};

	/** Builds the other three sets from red audience using the field's symmetry. */
	static AimSample[][] mirrorFromRedAudience(AimSample[] redAudience) {
		AimSample[][] sets = new AimSample[4][redAudience.length];
		for (int index = 0; index < redAudience.length; index++) {
			AimSample sample = redAudience[index];
			sets[RED_AUDIENCE][index] = sample;
			sets[RED_SCORING][index] = sample.mirrorY();
			sets[BLUE_AUDIENCE][index] = sample.mirrorX();
			sets[BLUE_SCORING][index] = sample.mirrorX().mirrorY();
		}
		return sets;
	}

	static double lowestAimHeightMeters(AimSample[][] sets) {
		double lowest = Double.MAX_VALUE;
		for (AimSample[] set : sets) {
			for (AimSample sample : set) {
				lowest = Math.min(lowest, sample.aimHeightMeters);
			}
		}
		return lowest;
	}

	static double highestAimHeightMeters(AimSample[][] sets) {
		double highest = -Double.MAX_VALUE;
		for (AimSample[] set : sets) {
			for (AimSample sample : set) {
				highest = Math.max(highest, sample.aimHeightMeters);
			}
		}
		return highest;
	}

	/** Every set needs at least one spot, or the robot has nothing to aim at on that side. */
	static void checkSets(AimSample[][] sets) {
		for (int setNumber = 0; setNumber < sets.length; setNumber++) {
			if (sets[setNumber].length == 0) {
				throw new IllegalStateException(SET_NAMES[setNumber] + " has no aiming spots. Add at least one.");
			}
		}
	}
}
