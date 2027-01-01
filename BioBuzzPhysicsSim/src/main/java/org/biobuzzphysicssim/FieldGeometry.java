package org.biobuzzphysicssim;

/**
 * Field and HIVE dimensions from the 2026-2027 BIOBUZZ Competition Manual (sections 9.1 to 9.7,
 * Figures 9-2 and 9-8 to 9-11), in inches, in Pedro coordinates: (0, 0) is the bottom left corner,
 * the audience is at the bottom (low y), red is on the left (low x).
 * The manual gives everything +/- 1 in.
 */
final class FieldGeometry {
	static final double FIELD_SIZE = 144;
	static final double FIELD_CENTER = 72;
	static final double TILE_SIZE = 24;

	// Frame (Figure 9-8): two triangles joined at the top by a crossbar that holds the pivots
	static final double FRAME_WIDTH = 49.46;        // along x
	static final double FRAME_DEPTH = 38.95;        // along y, at the base
	static final double PIVOT_HEIGHT = 43.95;       // pivot axis above the tiles

	// HIVE (Figures 9-9 and 9-10): a bar on the pivot with a CELL at each end, tilted 30 degrees
	static final double HIVE_CENTER_TO_CENTER = 25.5;   // red HIVE to blue HIVE, along x
	static final double RED_HIVE_X = FIELD_CENTER - HIVE_CENTER_TO_CENTER / 2;
	static final double BLUE_HIVE_X = FIELD_CENTER + HIVE_CENTER_TO_CENTER / 2;
	static final double TILT_DEGREES = 30;
	static final double HIVE_LENGTH = 42.91;            // outside of one CELL to outside of the other
	static final double CELL_GAP = 18.84;               // between the two CELLS
	static final double CELL_DEPTH = 12.04;             // along the bar

	// CELL opening (Figure 9-11): a pentagon, 20 in wide, 14 in tall, square part 7.61 in tall
	static final double CELL_WIDTH = 20;
	static final double CELL_HEIGHT = 14;
	static final double CELL_SIDE_HEIGHT = 7.61;

	// How far the middle of the CELL opening sits from the pivot line, measured square to the bar.
	// Not printed in the manual: worked out so the raised opening spans 53.5 to 65.6 in above the tiles (Figure 9-10).
	static final double OPENING_CENTER_OFFSET = 5.62;

	static final double BAR_OFFSET = OPENING_CENTER_OFFSET - CELL_HEIGHT / 2 - 1;   // the bar runs just under the CELLS

	static final double CELL_OUTER_DISTANCE = HIVE_LENGTH / 2;  // pivot to the opening face, along the bar
	static final double CELL_INNER_DISTANCE = CELL_GAP / 2;     // pivot to the inner face of the CELL

	// LOADING ZONES (23 x 11 in) and GARDENS (23 x 2 in), positions read from Figure 9-2: {xMin, yMin, xMax, yMax}
	static final double[] RED_LOADING_ZONE = {0, 97, 11, 120};
	static final double[] BLUE_LOADING_ZONE = {133, 24, 144, 47};
	static final double[] RED_GARDEN = {0, 0, 23, 2};
	static final double[] BLUE_GARDEN = {121, 142, 144, 144};

	// FLOWERS sit against the walls (Figure 9-2), about 4 in from the wall: {x, y}
	static final double[][] FLOWERS = {{48, 140}, {140, 96}, {96, 4}, {4, 48}};
	static final double FLOWER_RADIUS = 4.5;

	static final double ROBOT_SIZE = 18;

	/** +1 when the CELLS on the scoring side (high y) are raised, -1 when the audience side (low y) is raised. */
	static int raisedSign(boolean scoringSideRaised) {
		return scoringSideRaised ? 1 : -1;
	}

	/**
	 * A point on a HIVE, seen from the side. alongBar is the distance from the pivot along the bar, positive toward
	 * the raised end. squareToBar is the distance from the pivot line, square to the bar, positive upward.
	 * Returns {y, height} in inches.
	 */
	static double[] sidePoint(double alongBar, double squareToBar, int raisedSign) {
		double tilt = Math.toRadians(TILT_DEGREES);
		double y = FIELD_CENTER + alongBar * raisedSign * Math.cos(tilt) - squareToBar * raisedSign * Math.sin(tilt);
		double height = PIVOT_HEIGHT + alongBar * Math.sin(tilt) + squareToBar * Math.cos(tilt);
		return new double[]{y, height};
	}

	/** The 4 corners of a CELL seen from the side, {y, height} each. raisedCell picks the raised or lowered CELL. */
	static double[][] cellSideCorners(boolean raisedCell, int raisedSign) {
		double sign = raisedCell ? 1 : -1;
		double low = OPENING_CENTER_OFFSET - CELL_HEIGHT / 2;
		double high = OPENING_CENTER_OFFSET + CELL_HEIGHT / 2;
		return new double[][]{
				sidePoint(sign * CELL_INNER_DISTANCE, low, raisedSign),
				sidePoint(sign * CELL_OUTER_DISTANCE, low, raisedSign),
				sidePoint(sign * CELL_OUTER_DISTANCE, high, raisedSign),
				sidePoint(sign * CELL_INNER_DISTANCE, high, raisedSign),
		};
	}

	/** Middle of the raised CELL's opening, {y, height}. */
	static double[] raisedOpeningCenter(int raisedSign) {
		return sidePoint(CELL_OUTER_DISTANCE, OPENING_CENTER_OFFSET, raisedSign);
	}

	/**
	 * The pentagon outline of a CELL face seen from the front (audience), {x, height} for each corner.
	 * alongBar picks the face: +-CELL_OUTER_DISTANCE for the opening, +-CELL_INNER_DISTANCE for the back.
	 */
	static double[][] cellFrontPentagon(double hiveX, double alongBar) {
		double bottom = OPENING_CENTER_OFFSET - CELL_HEIGHT / 2;
		double[][] corners = {
				{-CELL_WIDTH / 2, bottom},
				{CELL_WIDTH / 2, bottom},
				{CELL_WIDTH / 2, bottom + CELL_SIDE_HEIGHT},
				{0, bottom + CELL_HEIGHT},
				{-CELL_WIDTH / 2, bottom + CELL_SIDE_HEIGHT},
		};
		double[][] points = new double[corners.length][];
		for (int index = 0; index < corners.length; index++) {
			// Height does not depend on which side is raised
			double height = sidePoint(alongBar, corners[index][1], 1)[1];
			points[index] = new double[]{hiveX + corners[index][0], height};
		}
		return points;
	}

	// ---------- The raised CELL opening in 3D, for checking whether the ball goes in ----------

	/** Middle of the raised CELL opening, {x, y, height}. */
	static double[] openingCenter3D(double hiveX, int raisedSign) {
		double[] side = raisedOpeningCenter(raisedSign);
		return new double[]{hiveX, side[0], side[1]};
	}

	/** Direction straight out of the opening face (along the bar, away from the pivot), {x, y, height}. */
	static double[] openingOutward(int raisedSign) {
		double tilt = Math.toRadians(TILT_DEGREES);
		return new double[]{0, raisedSign * Math.cos(tilt), Math.sin(tilt)};
	}

	/** "Up" on the opening face (square to the bar, toward the pentagon's point), {x, y, height}. */
	static double[] openingUp(int raisedSign) {
		double tilt = Math.toRadians(TILT_DEGREES);
		return new double[]{0, -raisedSign * Math.sin(tilt), Math.cos(tilt)};
	}

	/** The opening pentagon on its face, {across, up} from its middle, in order around the edge (counterclockwise). */
	static double[][] openingPentagon() {
		double halfWidth = CELL_WIDTH / 2, halfHeight = CELL_HEIGHT / 2;
		return new double[][]{
				{-halfWidth, -halfHeight}, {halfWidth, -halfHeight}, {halfWidth, -halfHeight + CELL_SIDE_HEIGHT},
				{0, halfHeight}, {-halfWidth, -halfHeight + CELL_SIDE_HEIGHT}};
	}

	/**
	 * How far a point on the opening face (across, up from its middle) is inside the pentagon's edge, in inches.
	 * Negative means outside.
	 */
	static double distanceInsideOpening(double across, double up) {
		double[][] corners = openingPentagon();
		double nearest = Double.MAX_VALUE;
		for (int index = 0; index < corners.length; index++) {
			double[] start = corners[index], end = corners[(index + 1) % corners.length];
			double edgeX = end[0] - start[0], edgeY = end[1] - start[1];
			double inside = (edgeX * (up - start[1]) - edgeY * (across - start[0])) / Math.hypot(edgeX, edgeY);
			nearest = Math.min(nearest, inside);
		}
		return nearest;
	}

	/** The corners of the raised CELL opening in the field, {x, y, height}, in order around the edge. */
	static double[][] openingCorners3D(double hiveX, int raisedSign) {
		double[] center = openingCenter3D(hiveX, raisedSign), faceUp = openingUp(raisedSign);
		double[][] pentagon = openingPentagon();
		double[][] corners = new double[pentagon.length][];
		for (int index = 0; index < pentagon.length; index++) {
			double across = pentagon[index][0], up = pentagon[index][1];
			corners[index] = new double[]{center[0] + across, center[1] + up * faceUp[1], center[2] + up * faceUp[2]};
		}
		return corners;
	}

	/**
	 * Distance from the middle of a ball to the closest part of the rim (inches), when it flies through the middle of
	 * the tilted opening. approachAngleDegrees is how far to the side it comes from, 0 = straight at the face.
	 * Returns 0 if the ball is not coming in from the front of the face.
	 */
	static double openingClearance(double entryAngleDegrees, double approachAngleDegrees) {
		double entry = Math.toRadians(entryAngleDegrees), approach = Math.toRadians(approachAngleDegrees);
		int raisedSign = raisedSign(false);
		double[] direction = {Math.cos(entry) * Math.sin(approach), Math.cos(entry) * Math.cos(approach), -Math.sin(entry)};
		if (ZoneEditor.dot(direction, openingOutward(raisedSign)) >= 0) return 0;
		double[] center = openingCenter3D(RED_HIVE_X, raisedSign);
		double[][] corners = openingCorners3D(RED_HIVE_X, raisedSign);
		double nearest = Double.MAX_VALUE;
		for (int index = 0; index < corners.length; index++) {
			double[] edge = ZoneEditor.subtract(corners[(index + 1) % corners.length], corners[index]);
			double[] squareToBoth = ZoneEditor.cross(direction, edge);
			double distance = Math.abs(ZoneEditor.dot(ZoneEditor.subtract(corners[index], center), squareToBoth)) / ZoneEditor.length(squareToBoth);
			nearest = Math.min(nearest, distance);
		}
		return nearest;
	}

	/** The flattest entry angle (degrees, whole numbers) that leaves this much clearance at this approach angle. */
	static double flattestEntryAngleDegrees(double approachAngleDegrees, double neededClearanceInches) {
		for (int entryAngle = -60; entryAngle < 90; entryAngle++) {
			if (openingClearance(entryAngle, approachAngleDegrees) >= neededClearanceInches) return entryAngle;
		}
		throw new IllegalStateException("The ball does not fit through the opening from " + approachAngleDegrees + " degrees to the side.");
	}

	/** The y range a CELL covers seen from above, {yMin, yMax}. */
	static double[] cellTopYRange(boolean raisedCell, int raisedSign) {
		double yMin = Double.MAX_VALUE, yMax = -Double.MAX_VALUE;
		for (double[] corner : cellSideCorners(raisedCell, raisedSign)) {
			yMin = Math.min(yMin, corner[0]);
			yMax = Math.max(yMax, corner[0]);
		}
		return new double[]{yMin, yMax};
	}

	/** The y range of the raised CELL's opening face seen from above, {yMin, yMax}. */
	static double[] openingTopYRange(int raisedSign) {
		double low = OPENING_CENTER_OFFSET - CELL_HEIGHT / 2;
		double high = OPENING_CENTER_OFFSET + CELL_HEIGHT / 2;
		double first = sidePoint(CELL_OUTER_DISTANCE, low, raisedSign)[0];
		double second = sidePoint(CELL_OUTER_DISTANCE, high, raisedSign)[0];
		return new double[]{Math.min(first, second), Math.max(first, second)};
	}
}
