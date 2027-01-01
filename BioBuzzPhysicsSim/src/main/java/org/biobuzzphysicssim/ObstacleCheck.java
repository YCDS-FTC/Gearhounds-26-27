package org.biobuzzphysicssim;

import java.util.List;

/**
 * Checks whether the ball touches the frame or a HIVE on its way to the raised opening.
 * Everything is in Pedro inches, {x, y, height}. The frame and the HIVE bars are treated as thin lines,
 * because the manual does not give their thickness, so a very close pass could still touch in real life.
 */
final class ObstacleCheck {
	static final double BALL_RADIUS_INCHES = GameConstants.BALL_DIAMETER_INCHES / 2;
	static final int CHECKS_PER_PATH_PIECE = 5;   // path points are about 1.5 in apart, so this checks every 0.3 in

	/** What the ball hits first, or an empty string. mayHit is true when it depends on how the other HIVE is tipped. */
	static final class Result {
		String obstacle = "";
		boolean mayHit = false;
	}

	/** lastPathIndex is the last flight path point to check: stop where the ball goes in through the opening. */
	static Result check(List<double[]> flightPath, int lastPathIndex, double targetHiveX, int raisedSign) {
		Result result = new Result();
		boolean targetIsRed = targetHiveX == FieldGeometry.RED_HIVE_X;
		double otherHiveX = targetIsRed ? FieldGeometry.BLUE_HIVE_X : FieldGeometry.RED_HIVE_X;
		String targetName = targetIsRed ? "RED HIVE" : "BLUE HIVE";
		String otherName = targetIsRed ? "BLUE HIVE" : "RED HIVE";

		boolean hitsOtherAudienceUp = false, hitsOtherScoringUp = false;
		for (int index = 1; index <= Math.min(lastPathIndex, flightPath.size() - 1); index++) {
			double[] from = flightPath.get(index - 1), to = flightPath.get(index);
			for (int part = 0; part < CHECKS_PER_PATH_PIECE; part++) {
				double fraction = (double) part / CHECKS_PER_PATH_PIECE;
				double[] ball = new double[3];
				for (int axis = 0; axis < 3; axis++) ball[axis] = from[axis] + fraction * (to[axis] - from[axis]);

				if (hitsFrame(ball)) {
					result.obstacle = "FRAME";
					return result;
				}
				if (hitsBar(ball, targetHiveX, raisedSign) || hitsCell(ball, targetHiveX, false, raisedSign)) {
					result.obstacle = targetName + "'S BAR OR LOWER CELL";
					return result;
				}
				hitsOtherAudienceUp |= hitsHive(ball, otherHiveX, FieldGeometry.raisedSign(false));
				hitsOtherScoringUp |= hitsHive(ball, otherHiveX, FieldGeometry.raisedSign(true));
				if (hitsOtherAudienceUp && hitsOtherScoringUp) {
					result.obstacle = otherName;
					return result;
				}
			}
		}
		if (hitsOtherAudienceUp || hitsOtherScoringUp) {
			result.mayHit = true;
			result.obstacle = otherName + " when its " + (hitsOtherAudienceUp ? "audience" : "scoring") + " side is up";
		}
		return result;
	}

	private static boolean hitsFrame(double[] ball) {
		double halfWidth = FieldGeometry.FRAME_WIDTH / 2, halfDepth = FieldGeometry.FRAME_DEPTH / 2;
		double center = FieldGeometry.FIELD_CENTER, pivot = FieldGeometry.PIVOT_HEIGHT;
		for (double x : new double[]{center - halfWidth, center + halfWidth}) {
			double[] top = {x, center, pivot};
			if (touchesLine(ball, new double[]{x, center - halfDepth, 0}, top)
					|| touchesLine(ball, new double[]{x, center + halfDepth, 0}, top)) return true;
		}
		return touchesLine(ball, new double[]{center - halfWidth, center, pivot}, new double[]{center + halfWidth, center, pivot});
	}

	private static boolean hitsHive(double[] ball, double hiveX, int raisedSign) {
		return hitsBar(ball, hiveX, raisedSign) || hitsCell(ball, hiveX, true, raisedSign) || hitsCell(ball, hiveX, false, raisedSign);
	}

	private static boolean hitsBar(double[] ball, double hiveX, int raisedSign) {
		double[] low = FieldGeometry.sidePoint(-FieldGeometry.CELL_OUTER_DISTANCE, FieldGeometry.BAR_OFFSET, raisedSign);
		double[] high = FieldGeometry.sidePoint(FieldGeometry.CELL_OUTER_DISTANCE, FieldGeometry.BAR_OFFSET, raisedSign);
		return touchesLine(ball, new double[]{hiveX, low[0], low[1]}, new double[]{hiveX, high[0], high[1]});
	}

	/** True if the ball touches a CELL, treated as a solid block with the pentagon's shape. */
	static boolean hitsCell(double[] ball, double hiveX, boolean raisedCell, int raisedSign) {
		// Undo the tilt: how far the ball is along the bar and square to it, measured from the pivot
		double tilt = Math.toRadians(FieldGeometry.TILT_DEGREES);
		double flat = (ball[1] - FieldGeometry.FIELD_CENTER) * raisedSign;
		double above = ball[2] - FieldGeometry.PIVOT_HEIGHT;
		double alongBar = (raisedCell ? 1 : -1) * (flat * Math.cos(tilt) + above * Math.sin(tilt));
		double squareToBar = -flat * Math.sin(tilt) + above * Math.cos(tilt);

		double pastTheEnds = Math.max(0, Math.max(FieldGeometry.CELL_INNER_DISTANCE - alongBar, alongBar - FieldGeometry.CELL_OUTER_DISTANCE));
		double outsidePentagon = distanceOutsidePentagon(ball[0] - hiveX, squareToBar - FieldGeometry.OPENING_CENTER_OFFSET);
		return Math.hypot(pastTheEnds, outsidePentagon) < BALL_RADIUS_INCHES;
	}

	private static double distanceOutsidePentagon(double across, double up) {
		if (FieldGeometry.distanceInsideOpening(across, up) >= 0) return 0;
		double[][] corners = FieldGeometry.openingPentagon();
		double nearest = Double.MAX_VALUE;
		for (int index = 0; index < corners.length; index++) {
			double[] start = corners[index], end = corners[(index + 1) % corners.length];
			nearest = Math.min(nearest, distanceToLine(new double[]{across, up, 0},
					new double[]{start[0], start[1], 0}, new double[]{end[0], end[1], 0}));
		}
		return nearest;
	}

	private static boolean touchesLine(double[] ball, double[] start, double[] end) {
		return distanceToLine(ball, start, end) < BALL_RADIUS_INCHES;
	}

	/** Distance from a point to the closest spot on the line from start to end. */
	static double distanceToLine(double[] point, double[] start, double[] end) {
		double lengthSquared = 0, along = 0;
		for (int axis = 0; axis < 3; axis++) {
			double edge = end[axis] - start[axis];
			lengthSquared += edge * edge;
			along += (point[axis] - start[axis]) * edge;
		}
		double fraction = Math.max(0, Math.min(1, along / lengthSquared));
		double distanceSquared = 0;
		for (int axis = 0; axis < 3; axis++) {
			double difference = point[axis] - (start[axis] + fraction * (end[axis] - start[axis]));
			distanceSquared += difference * difference;
		}
		return Math.sqrt(distanceSquared);
	}
}
