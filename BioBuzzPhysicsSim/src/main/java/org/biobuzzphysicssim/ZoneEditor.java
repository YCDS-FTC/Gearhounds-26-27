package org.biobuzzphysicssim;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Window for placing aiming spots. Drag the robot on the field, drag the aim point in any view,
 * save the spot, and click Save to write AimingZones.java and rebuild ShotTableData.java.
 * save the spot, and click Save to write AimingZones.java and rebuild ShotTableData.java.
 * Run this class's main method from Android Studio (green arrow next to main).
 */
public class ZoneEditor extends JFrame {

	static final double INCHES_PER_METER = 39.3701;
	static final int SPOTS_TO_BLEND = 3;   // must match ShotCalculator.SPOTS_TO_BLEND on the robot

	/** A spot the editor can change. Saved as an AimSample. */
	static class Spot {
		double robotXInches, robotYInches, aimXInches, aimYInches, aimHeightMeters;

		Spot(double robotXInches, double robotYInches, double aimXInches, double aimYInches, double aimHeightMeters) {
			this.robotXInches = robotXInches;
			this.robotYInches = robotYInches;
			this.aimXInches = aimXInches;
			this.aimYInches = aimYInches;
			this.aimHeightMeters = aimHeightMeters;
		}

		AimSample toSample() {
			return new AimSample(robotXInches, robotYInches, aimXInches, aimYInches, aimHeightMeters);
		}
	}

	/** What the simulator says about the current robot spot and aim point. */
	static class ShotPreview {
		boolean valid;
		String problem = "";
		double distanceMeters, launchAngleDegrees, launchSpeed, entryAngleDegrees, flightTimeSeconds, wheelRpm, servoPosition;
		List<double[]> flightPath = new ArrayList<>();   // {x, y, height} in inches, continuing a little past the aim point

		// Where the ball crosses the raised opening's face, coming in from the front
		boolean reachesOpening;
		int crossingIndex = -1;                      // first flight path point past the face
		double[] crossingPoint;                      // {x, y, height} in inches
		double openingAcross, openingUp;             // crossing spot on the face, from the opening's middle (inches)
		double distanceInsideEdge;                   // crossing spot to the nearest edge, measured on the face, inside is positive
		double rimDistance;                          // closest the ball's center gets to the rim on its path
		double slantAcross, slantUp;                 // how far the ball moves across and up the face per inch it goes in
		ObstacleCheck.Result hit = new ObstacleCheck.Result();   // frame or HIVE in the way

		// How far off the rpm, launch angle and turret can each be, {lowest, highest}, with the ball still going in.
		// null until it is worked out, which happens once you stop dragging.
		double[][] errorRoom;

		static final double BALL_RADIUS_INCHES = GameConstants.BALL_DIAMETER_INCHES / 2;
		static final int IN = 0, CLIPS_EDGE = 1, MISS = 2, HITS_OBSTACLE = 3, MAY_HIT_OBSTACLE = 4;

		int verdict() {
			if (!hit.obstacle.isEmpty() && !hit.mayHit) return HITS_OBSTACLE;
			if (!reachesOpening || distanceInsideEdge <= 0) return MISS;
			if (rimDistance < BALL_RADIUS_INCHES) return CLIPS_EDGE;
			return hit.mayHit ? MAY_HIT_OBSTACLE : IN;
		}

		boolean canGoIn() {
			return valid && (verdict() == IN || verdict() == MAY_HIT_OBSTACLE);
		}

		String verdictText() {
			if (!valid) return "";
			if (verdict() == HITS_OBSTACLE) return "HITS THE " + hit.obstacle;
			if (!reachesOpening) return "MISS: the ball never comes in through the opening's face";
			switch (verdict()) {
				case IN: return String.format(Locale.US, "IN: %.1f in to spare", rimDistance - BALL_RADIUS_INCHES);
				case MAY_HIT_OBSTACLE: return "MAY HIT THE " + hit.obstacle;
				case CLIPS_EDGE: return String.format(Locale.US, "CLIPS THE EDGE: %.1f in of the ball hits the rim", BALL_RADIUS_INCHES - rimDistance);
				default: return String.format(Locale.US, "MISS: center passes %.1f in outside the opening", -distanceInsideEdge);
			}
		}
	}

	static Color verdictColor(int verdict) {
		return verdict == ShotPreview.IN ? new Color(0, 150, 60) : verdict == ShotPreview.CLIPS_EDGE || verdict == ShotPreview.MAY_HIT_OBSTACLE ? new Color(230, 140, 0) : new Color(210, 30, 30);
	}

	// ---------- State ----------
	@SuppressWarnings("unchecked")
	private final List<Spot>[] sets = new List[4];
	private int currentSet = AimSample.RED_AUDIENCE;
	private int selectedSpot = -1;
	private double robotX = 58.775, robotY = 20.4;
	private double aimX = 60, aimY = 60, aimHeightMeters = GameConstants.TARGET_HEIGHT;
	private boolean unsavedChanges = false;
	private ShotPreview preview = new ShotPreview();

	private final ExecutorService previewWorker = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "shot preview");
		thread.setDaemon(true);
		return thread;
	});
	private final AtomicInteger previewVersion = new AtomicInteger();
	private int shownPreviewVersion = 0;   // request number of the preview on screen

	// ---------- Widgets ----------
	private final FieldView fieldView = new FieldView();
	private final FrontView frontView = new FrontView();
	private final SideView sideView = new SideView();
	private final PerspectiveView perspectiveView = new PerspectiveView();
	private final JComboBox<String> setChooser = new JComboBox<>(AimSample.SET_LABELS);
	private final DefaultListModel<String> spotListModel = new DefaultListModel<>();
	private final JList<String> spotList = new JList<>(spotListModel);
	private final JSpinner robotXSpinner = spinner(0, 144, 0.25);
	private final JSpinner robotYSpinner = spinner(0, 144, 0.25);
	private final JSpinner aimXSpinner = spinner(0, 144, 0.25);
	private final JSpinner aimYSpinner = spinner(0, 144, 0.25);
	private final JSpinner aimHeightSpinner = spinner(0.5, 2.5, 0.005);
	private final JTextArea readout = new JTextArea(18, 26);
	private final JLabel statusLabel = new JLabel(" ");
	private final JButton saveButton = new JButton("Save + build table");
	private final JToggleButton followBlendedToggle = new JToggleButton("Follow blended aim");
	private final JToggleButton lockHeightBox = lockButton();
	private boolean updatingWidgets = false;

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> new ZoneEditor().setVisible(true));
	}

	ZoneEditor() {
		super("Zone Editor");
		for (int setNumber = 0; setNumber < 4; setNumber++) {
			sets[setNumber] = new ArrayList<>();
			for (AimSample sample : AimingZones.ALL_SETS[setNumber]) {
				sets[setNumber].add(new Spot(sample.robotXInches, sample.robotYInches,
						sample.aimXInches, sample.aimYInches, sample.aimHeightMeters));
			}
		}
		buildLayout();
		refreshSpotList();
		changed(false);

		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent event) {
				if (!unsavedChanges || JOptionPane.showConfirmDialog(ZoneEditor.this,
						"You have unsaved changes. Close anyway?", "Zone Editor",
						JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
					dispose();
				}
			}
		});
		setSize(1500, 980);
		setLocationRelativeTo(null);
	}

	// ---------- Layout ----------

	private void buildLayout() {
		JPanel views = new JPanel(new GridBagLayout());
		GridBagConstraints place = new GridBagConstraints();
		place.fill = GridBagConstraints.BOTH;
		place.insets = new Insets(3, 3, 3, 3);
		// Top row: front and side views. Bottom row: field on the left, 3D view on the right.
		place.weightx = 1;
		place.gridy = 0; place.weighty = 0.42;
		place.gridx = 0; views.add(frontView, place);
		place.gridx = 1; views.add(sideView, place);
		place.gridy = 1; place.weighty = 0.58;
		place.gridx = 0; views.add(fieldView, place);
		place.gridx = 1; views.add(perspectiveView, place);

		JPanel controls = new JPanel();
		controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
		controls.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
		controls.setPreferredSize(new Dimension(340, 900));

		controls.add(section("Zone set"));
		setChooser.addActionListener(event -> {
			currentSet = setChooser.getSelectedIndex();
			selectedSpot = -1;
			refreshSpotList();
			changed(false);
		});
		controls.add(fullWidth(setChooser));

		controls.add(section("Saved spots (robot -> aim)"));
		spotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		spotList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		spotList.addListSelectionListener(event -> {
			if (event.getValueIsAdjusting() || updatingWidgets) return;
			selectSpot(spotList.getSelectedIndex());
		});
		JScrollPane listScroll = new JScrollPane(spotList);
		listScroll.setPreferredSize(new Dimension(320, 170));
		controls.add(fullWidth(listScroll));

		JPanel spotButtons = new JPanel(new GridLayout(2, 2, 4, 4));
		spotButtons.add(button("Add spot", event -> addSpot()));
		spotButtons.add(button("Update selected", event -> updateSelectedSpot()));
		spotButtons.add(button("Delete selected", event -> deleteSelectedSpot()));
		followBlendedToggle.setToolTipText("While on, the aim point follows the blend of the 3 nearest saved spots as you move the robot. Moving the aim point by hand turns it off.");
		followBlendedToggle.addActionListener(event -> {
			if (followBlendedToggle.isSelected() && spots().isEmpty()) {
				followBlendedToggle.setSelected(false);
				status("This set has no saved spots to blend.");
			}
			changed(false);
		});
		spotButtons.add(followBlendedToggle);
		controls.add(fullWidth(spotButtons));

		controls.add(section("Robot center (in)"));
		controls.add(fullWidth(row("x", robotXSpinner, "y", robotYSpinner)));
		controls.add(section("Aim point"));
		controls.add(fullWidth(row("x (in)", aimXSpinner, "y (in)", aimYSpinner)));
		lockHeightBox.setToolTipText("Lock height: keeps the aim height fixed while you drag the aim point. Every extra 0.05 m of height range adds a row to the table.");
		lockHeightBox.addActionListener(event -> aimHeightSpinner.setEnabled(!lockHeightBox.isSelected()));
		controls.add(fullWidth(row("height (m)", aimHeightSpinner, null, lockHeightBox)));
		ChangeListener spinnerListener = event -> {
			if (updatingWidgets) return;
			robotX = (Double) robotXSpinner.getValue();
			robotY = (Double) robotYSpinner.getValue();
			if ((Double) aimXSpinner.getValue() != aimX || (Double) aimYSpinner.getValue() != aimY
					|| (Double) aimHeightSpinner.getValue() != aimHeightMeters) {
				aimMovedByHand();
			}
			aimX = (Double) aimXSpinner.getValue();
			aimY = (Double) aimYSpinner.getValue();
			aimHeightMeters = (Double) aimHeightSpinner.getValue();
			changed(false);
		};
		for (JSpinner each : new JSpinner[]{robotXSpinner, robotYSpinner, aimXSpinner, aimYSpinner, aimHeightSpinner}) {
			each.addChangeListener(spinnerListener);
		}

		controls.add(section("Shot from the simulator"));
		readout.setEditable(false);
		readout.setLineWrap(true);
		readout.setWrapStyleWord(true);
		readout.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		controls.add(fullWidth(new JScrollPane(readout)));

		controls.add(section("Files"));
		JButton mirrorButton = button("Mirror red audience to the other 3 sets", event -> mirrorRedAudience());
		controls.add(fullWidth(mirrorButton));
		saveButton.addActionListener(event -> saveAndBuild());
		controls.add(fullWidth(saveButton));
		controls.add(fullWidth(statusLabel));
		controls.add(Box.createVerticalGlue());

		getContentPane().setLayout(new BorderLayout());
		getContentPane().add(views, BorderLayout.CENTER);
		getContentPane().add(new JScrollPane(controls), BorderLayout.EAST);
	}

	/** A small button with a padlock: open when the height can change, closed when it is locked. */
	private static JToggleButton lockButton() {
		JToggleButton button = new JToggleButton(new LockIcon(false));
		button.setSelectedIcon(new LockIcon(true));
		button.setMargin(new Insets(2, 4, 2, 4));
		button.setFocusPainted(false);
		return button;
	}

	/** Draws a padlock. */
	static class LockIcon implements Icon {
		private final boolean locked;

		LockIcon(boolean locked) {
			this.locked = locked;
		}

		@Override public int getIconWidth() { return 16; }
		@Override public int getIconHeight() { return 18; }

		@Override
		public void paintIcon(Component component, Graphics graphics, int x, int y) {
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			Color color = locked ? new Color(190, 120, 0) : Color.GRAY;
			// Shackle: closed sits in the body, open is lifted and swung to the right
			g.setColor(color);
			g.setStroke(new BasicStroke(2.2f));
			int shackleLeft = locked ? x + 4 : x + 8;
			g.drawArc(shackleLeft, y + 1, 8, 10, 0, 180);
			g.drawLine(shackleLeft + 8, y + 6, shackleLeft + 8, y + 9);
			if (locked) g.drawLine(shackleLeft, y + 6, shackleLeft, y + 9);
			// Body
			g.fillRoundRect(x + 2, y + 8, 12, 9, 3, 3);
			g.setColor(Color.WHITE);
			g.fillOval(x + 7, y + 11, 3, 3);
			g.dispose();
		}
	}

	private static JSpinner spinner(double minimum, double maximum, double step) {
		JSpinner spinner = new JSpinner(new SpinnerNumberModel(minimum, minimum, maximum, step));
		JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, step < 0.01 ? "0.000" : "0.00");
		spinner.setEditor(editor);
		return spinner;
	}

	private static JLabel section(String title) {
		JLabel label = new JLabel(title);
		label.setFont(label.getFont().deriveFont(Font.BOLD));
		label.setBorder(BorderFactory.createEmptyBorder(10, 0, 3, 0));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		return label;
	}

	private static JComponent fullWidth(JComponent component) {
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
		return component;
	}

	private static JButton button(String text, java.awt.event.ActionListener action) {
		JButton button = new JButton(text);
		button.addActionListener(action);
		return button;
	}

	private static JPanel row(String firstLabel, JComponent first, String secondLabel, JComponent second) {
		JPanel row = new JPanel(new GridLayout(1, 4, 4, 0));
		row.add(new JLabel(firstLabel));
		row.add(first);
		row.add(secondLabel == null ? new JLabel() : new JLabel(secondLabel));
		row.add(second == null ? new JLabel() : second);
		return row;
	}

	// ---------- Spot actions ----------

	private List<Spot> spots() {
		return sets[currentSet];
	}

	private void addSpot() {
		spots().add(new Spot(robotX, robotY, aimX, aimY, aimHeightMeters));
		selectedSpot = spots().size() - 1;
		refreshSpotList();
		changed(true);
	}

	private void updateSelectedSpot() {
		if (selectedSpot < 0) {
			status("Select a spot in the list first.");
			return;
		}
		spots().set(selectedSpot, new Spot(robotX, robotY, aimX, aimY, aimHeightMeters));
		refreshSpotList();
		changed(true);
	}

	private void deleteSelectedSpot() {
		if (selectedSpot < 0) {
			status("Select a spot in the list first.");
			return;
		}
		spots().remove(selectedSpot);
		selectedSpot = -1;
		refreshSpotList();
		changed(true);
	}

	private void selectSpot(int index) {
		selectedSpot = index;
		if (index >= 0 && index < spots().size()) {
			Spot spot = spots().get(index);
			robotX = spot.robotXInches;
			robotY = spot.robotYInches;
			aimX = spot.aimXInches;
			aimY = spot.aimYInches;
			aimHeightMeters = spot.aimHeightMeters;
		}
		changed(false);
	}

	/** Called when the aim point is moved by hand: it stops following the blended aim. */
	private void aimMovedByHand() {
		followBlendedToggle.setSelected(false);
	}

	private void mirrorRedAudience() {
		if (sets[AimSample.RED_AUDIENCE].isEmpty()) {
			status("Red audience has no spots to mirror.");
			return;
		}
		if (JOptionPane.showConfirmDialog(this,
				"Replace red scoring, blue audience and blue scoring with mirrors of red audience?",
				"Mirror", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
			return;
		}
		AimSample[] redAudience = new AimSample[sets[AimSample.RED_AUDIENCE].size()];
		for (int index = 0; index < redAudience.length; index++) {
			redAudience[index] = sets[AimSample.RED_AUDIENCE].get(index).toSample();
		}
		AimSample[][] mirrored = AimSample.mirrorFromRedAudience(redAudience);
		for (int setNumber = 1; setNumber < 4; setNumber++) {
			sets[setNumber].clear();
			for (AimSample sample : mirrored[setNumber]) {
				sets[setNumber].add(new Spot(sample.robotXInches, sample.robotYInches,
						sample.aimXInches, sample.aimYInches, sample.aimHeightMeters));
			}
		}
		selectedSpot = -1;
		refreshSpotList();
		changed(true);
		status("Mirrored red audience to the other 3 sets.");
	}

	private void saveAndBuild() {
		AimSample[][] samples = new AimSample[4][];
		for (int setNumber = 0; setNumber < 4; setNumber++) {
			if (sets[setNumber].isEmpty()) {
				status(AimSample.SET_LABELS[setNumber] + " has no spots. Add one or mirror red audience.");
				return;
			}
			samples[setNumber] = new AimSample[sets[setNumber].size()];
			for (int index = 0; index < samples[setNumber].length; index++) {
				samples[setNumber][index] = sets[setNumber].get(index).toSample();
			}
		}
		if (JOptionPane.showConfirmDialog(this,
				"This overwrites AimingZones.java (the old one is kept as AimingZones.java.bak)\n"
						+ "and rebuilds ShotTableData.java in TeamCode. Continue?",
				"Save", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
			return;
		}
		saveButton.setEnabled(false);
		status("Saving and building the table (a few seconds)...");
		new SwingWorker<String, Void>() {
			@Override
			protected String doInBackground() throws Exception {
				ShotTableExporter.exportAimingZones(samples);
				ShotTableCalculator.ShotTable table = ShotTableCalculator.buildAndExport(samples);
				return String.format("Saved. Table: %d heights x %d distances. Deploy to the robot to use it.",
						table.heightsMeters.length, table.distancesMeters.length);
			}

			@Override
			protected void done() {
				saveButton.setEnabled(true);
				try {
					status(get());
					unsavedChanges = false;
					updateTitle();
				} catch (Exception problem) {
					Throwable cause = problem.getCause() != null ? problem.getCause() : problem;
					status("Save failed: " + cause.getMessage());
					JOptionPane.showMessageDialog(ZoneEditor.this, "Save failed:\n" + cause.getMessage(),
							"Save", JOptionPane.ERROR_MESSAGE);
				}
			}
		}.execute();
	}

	private void status(String message) {
		statusLabel.setText("<html>" + message + "</html>");
	}

	// ---------- Blending (same rule as ShotCalculator on the robot) ----------

	/** Aim point the robot would use at this spot: the 3 closest saved spots, weighted by 1 / distance squared. */
	double[] blendedAim(double atX, double atY) {
		List<Spot> spots = spots();
		if (spots.isEmpty()) return null;
		List<Spot> sorted = new ArrayList<>(spots);
		sorted.sort((first, second) -> Double.compare(
				Math.hypot(first.robotXInches - atX, first.robotYInches - atY),
				Math.hypot(second.robotXInches - atX, second.robotYInches - atY)));
		double weightTotal = 0, blendedX = 0, blendedY = 0, blendedHeight = 0;
		for (int rank = 0; rank < Math.min(SPOTS_TO_BLEND, sorted.size()); rank++) {
			Spot spot = sorted.get(rank);
			double distance = Math.hypot(spot.robotXInches - atX, spot.robotYInches - atY);
			if (distance < 0.01) {
				return new double[]{spot.aimXInches, spot.aimYInches, spot.aimHeightMeters};
			}
			double weight = 1 / (distance * distance);
			blendedX += weight * spot.aimXInches;
			blendedY += weight * spot.aimYInches;
			blendedHeight += weight * spot.aimHeightMeters;
			weightTotal += weight;
		}
		return new double[]{blendedX / weightTotal, blendedY / weightTotal, blendedHeight / weightTotal};
	}

	// ---------- Updates ----------

	/** Call after anything changes. madeEdit marks the spot lists as changed since the last save. */
	private void changed(boolean madeEdit) {
		if (madeEdit) unsavedChanges = true;
		robotX = clamp(robotX, FieldGeometry.ROBOT_SIZE / 2, FieldGeometry.FIELD_SIZE - FieldGeometry.ROBOT_SIZE / 2);
		robotY = clamp(robotY, FieldGeometry.ROBOT_SIZE / 2, FieldGeometry.FIELD_SIZE - FieldGeometry.ROBOT_SIZE / 2);
		if (followBlendedToggle.isSelected()) {
			double[] blended = blendedAim(robotX, robotY);
			if (blended != null) {
				aimX = blended[0];
				aimY = blended[1];
				aimHeightMeters = blended[2];
			}
		}
		aimX = clamp(aimX, 0, FieldGeometry.FIELD_SIZE);
		aimY = clamp(aimY, 0, FieldGeometry.FIELD_SIZE);
		aimHeightMeters = clamp(aimHeightMeters, 0.5, 2.5);

		updatingWidgets = true;
		robotXSpinner.setValue(robotX);
		robotYSpinner.setValue(robotY);
		aimXSpinner.setValue(aimX);
		aimYSpinner.setValue(aimY);
		aimHeightSpinner.setValue(aimHeightMeters);
		if (spotList.getSelectedIndex() != selectedSpot) {
			if (selectedSpot >= 0) spotList.setSelectedIndex(selectedSpot); else spotList.clearSelection();
		}
		updatingWidgets = false;

		updateTitle();
		requestPreview();
		updateReadout();
		repaintViews();
	}

	private void updateTitle() {
		setTitle("Zone Editor - " + AimSample.SET_LABELS[currentSet] + (unsavedChanges ? "  (unsaved changes)" : ""));
	}

	private void refreshSpotList() {
		updatingWidgets = true;
		spotListModel.clear();
		List<Spot> spots = spots();
		for (int index = 0; index < spots.size(); index++) {
			Spot spot = spots.get(index);
			spotListModel.addElement(String.format(Locale.US, "%2d: (%5.1f, %5.1f) -> (%5.1f, %5.1f, %.3f m)",
					index + 1, spot.robotXInches, spot.robotYInches, spot.aimXInches, spot.aimYInches, spot.aimHeightMeters));
		}
		if (selectedSpot >= 0 && selectedSpot < spots.size()) spotList.setSelectedIndex(selectedSpot);
		updatingWidgets = false;
	}

	private void repaintViews() {
		fieldView.repaint();
		frontView.repaint();
		sideView.repaint();
		perspectiveView.repaint();
	}

	private static double clamp(double value, double minimum, double maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}

	/** Runs the simulator for the current spot on a background thread. While you drag, each finished shot is shown even if
	 * a newer one is waiting, so the ball path keeps moving. Waiting requests that are already out of date are skipped. */
	private void requestPreview() {
		final int version = previewVersion.incrementAndGet();
		final double fromX = robotX, fromY = robotY, toX = aimX, toY = aimY, height = aimHeightMeters;
		final double hiveX = allianceColor() == RED ? FieldGeometry.RED_HIVE_X : FieldGeometry.BLUE_HIVE_X;
		final int raisedSign = FieldGeometry.raisedSign(scoringSideRaised());
		previewWorker.submit(() -> {
			if (version != previewVersion.get()) return;   // a newer request is already waiting
			ShotPreview result = computePreview(fromX, fromY, toX, toY, height, hiveX, raisedSign);
			SwingUtilities.invokeLater(() -> {
				if (version < shownPreviewVersion) return;   // never go back to an older shot
				shownPreviewVersion = version;
				preview = result;
				updateReadout();
				repaintViews();
			});

			// This is slower, so it comes after the shot is on screen and gives up as soon as you move something
			if (!result.canGoIn()) return;
			double[][] errorRoom = findErrorRoom(result, fromX, fromY, toX, toY, hiveX, raisedSign, () -> version != previewVersion.get());
			if (errorRoom == null) return;
			SwingUtilities.invokeLater(() -> {
				result.errorRoom = errorRoom;
				if (preview == result) updateReadout();
			});
		});
	}

	static final double PATH_PAST_AIM_METERS = 0.5;   // keep drawing the ball this far past the aim point

	/** hiveX and raisedSign pick the opening the ball is checked against. */
	static ShotPreview computePreview(double fromX, double fromY, double toX, double toY, double heightMeters,
	                                  double hiveX, int raisedSign) {
		ShotPreview result = new ShotPreview();
		double horizontalInches = Math.hypot(toX - fromX, toY - fromY);
		result.distanceMeters = horizontalInches / INCHES_PER_METER;
		ShotTableCalculator.BestShot shot = ShotTableCalculator.findBestShot(result.distanceMeters, heightMeters);
		if (shot == null) {
			result.problem = result.distanceMeters < 2.0
					? "NO SHOT: too close (the ball can't come down steeply enough)"
					: "NO SHOT: too far for the flywheel's top speed";
			return result;
		}
		result.valid = true;
		result.launchAngleDegrees = shot.launchAngleDegrees;
		result.launchSpeed = shot.launchSpeed;
		result.entryAngleDegrees = shot.entryAngleDegrees;
		result.flightTimeSeconds = shot.flightTimeSeconds;
		result.wheelRpm = ShotTableCalculator.calculateWheelRpm(shot.launchSpeed);
		result.servoPosition = ShotTableCalculator.calculateServoPosition(shot.launchAngleDegrees);

		double directionDegrees = Math.toDegrees(Math.atan2(toY - fromY, toX - fromX));
		flyAndCheck(result, fromX, fromY, directionDegrees, shot.launchSpeed, shot.launchAngleDegrees, hiveX, raisedSign);
		return result;
	}

	/** Flies the ball and fills in the flight path, where it crosses the opening, and anything it hits. */
	private static void flyAndCheck(ShotPreview result, double fromX, double fromY, double directionDegrees,
	                                double launchSpeed, double launchAngleDegrees, double hiveX, int raisedSign) {
		List<double[]> path = new ArrayList<>();
		// Flown a little farther than the aim point, so the drawing shows the ball going past it
		ShotTableCalculator.simulateFlight(launchSpeed, launchAngleDegrees, result.distanceMeters + PATH_PAST_AIM_METERS,
				RobotConstants.launchHeightMeters(launchAngleDegrees), path);
		double directionX = Math.cos(Math.toRadians(directionDegrees));
		double directionY = Math.sin(Math.toRadians(directionDegrees));
		for (double[] point : path) {
			double along = point[0] * INCHES_PER_METER;
			result.flightPath.add(new double[]{fromX + directionX * along, fromY + directionY * along, point[1] * INCHES_PER_METER});
		}
		findOpeningCrossing(result, hiveX, raisedSign);
		int lastPathIndex = result.reachesOpening && result.distanceInsideEdge > 0 ? result.crossingIndex - 1 : result.flightPath.size() - 1;
		result.hit = ObstacleCheck.check(result.flightPath, lastPathIndex, hiveX, raisedSign);
	}

	// ---------- Room for error ----------

	static final double RPM_ROOM_STEP = 20;
	static final double ANGLE_ROOM_STEP_DEGREES = 0.25;
	static final int MOST_ROOM_STEPS = 40;      // stop looking after this many steps (800 rpm or 10 degrees)

	/** Works out how far off the rpm, launch angle and turret can each be, or returns null if stop says to give up. */
	static double[][] findErrorRoom(ShotPreview planned, double fromX, double fromY, double toX, double toY,
	                                double hiveX, int raisedSign, BooleanSupplier stop) {
		double directionDegrees = Math.toDegrees(Math.atan2(toY - fromY, toX - fromX));
		double speed = planned.launchSpeed, angle = planned.launchAngleDegrees;
		double[] rpmRoom = errorRoom(RPM_ROOM_STEP, stop, rpmError -> goesIn(planned, fromX, fromY, directionDegrees,
				speed * (1 + rpmError / planned.wheelRpm), angle, hiveX, raisedSign));
		double[] launchAngleRoom = errorRoom(ANGLE_ROOM_STEP_DEGREES, stop, angleError -> goesIn(planned, fromX, fromY, directionDegrees,
				speed, angle + angleError, hiveX, raisedSign));
		double[] turretRoom = errorRoom(ANGLE_ROOM_STEP_DEGREES, stop, turretError -> goesIn(planned, fromX, fromY, directionDegrees + turretError,
				speed, angle, hiveX, raisedSign));
		return stop.getAsBoolean() ? null : new double[][]{rpmRoom, launchAngleRoom, turretRoom};
	}

	interface ErrorTest {
		boolean goesIn(double error);
	}

	/** One line of the error room: "-60 to +80". */
	private static String roomText(String name, double[] room, double step, String format, String unit) {
		double mostRoom = step * MOST_ROOM_STEPS;
		return String.format(Locale.US, "  %-8s " + format + "%s to " + format + "%s%s%n", name,
				room[0], room[0] <= -mostRoom ? " or more" : "", room[1], room[1] >= mostRoom ? " or more" : "", unit);
	}

	/** True if this slightly wrong shot does as well as the planned one: goes in without touching the rim or an obstacle. */
	private static boolean goesIn(ShotPreview planned, double fromX, double fromY, double directionDegrees,
	                              double launchSpeed, double launchAngleDegrees, double hiveX, int raisedSign) {
		ShotPreview offShot = new ShotPreview();
		offShot.distanceMeters = planned.distanceMeters;
		flyAndCheck(offShot, fromX, fromY, directionDegrees, launchSpeed, launchAngleDegrees, hiveX, raisedSign);
		return offShot.verdict() == ShotPreview.IN || offShot.verdict() == planned.verdict();
	}

	/** The {lowest, highest} error that still goes in, with everything else perfect. */
	private static double[] errorRoom(double step, BooleanSupplier stop, ErrorTest test) {
		return new double[]{-roomOneWay(-step, stop, test), roomOneWay(step, stop, test)};
	}

	/** Steps away from the planned shot until it stops going in, then closes in on the exact spot. Always positive. */
	private static double roomOneWay(double step, BooleanSupplier stop, ErrorTest test) {
		double stillGoesIn = 0;
		for (int stepNumber = 1; stepNumber <= MOST_ROOM_STEPS && !stop.getAsBoolean(); stepNumber++) {
			double failed = stepNumber * step;
			if (test.goesIn(failed)) {
				stillGoesIn = failed;
				continue;
			}
			for (int halving = 0; halving < 5; halving++) {
				double middle = (stillGoesIn + failed) / 2;
				if (test.goesIn(middle)) stillGoesIn = middle; else failed = middle;
			}
			break;
		}
		return Math.abs(stillGoesIn);
	}

	/** Finds where the ball passes through the plane of the raised opening, coming in from the front. */
	static void findOpeningCrossing(ShotPreview result, double hiveX, int raisedSign) {
		double[] center = FieldGeometry.openingCenter3D(hiveX, raisedSign);
		double[] outward = FieldGeometry.openingOutward(raisedSign);
		double[] faceUp = FieldGeometry.openingUp(raisedSign);
		List<double[]> path = result.flightPath;
		for (int index = 1; index < path.size(); index++) {
			double before = dot(subtract(path.get(index - 1), center), outward);
			double after = dot(subtract(path.get(index), center), outward);
			if (before > 0 && after <= 0) {
				double fraction = before / (before - after);
				double[] crossing = plus(path.get(index - 1), scale(subtract(path.get(index), path.get(index - 1)), fraction));
				double[] offset = subtract(crossing, center);
				result.reachesOpening = true;
				result.crossingIndex = index;
				result.crossingPoint = crossing;
				result.openingAcross = offset[0];
				result.openingUp = dot(offset, faceUp);
				result.distanceInsideEdge = FieldGeometry.distanceInsideOpening(result.openingAcross, result.openingUp);
				double[] move = subtract(path.get(index), path.get(index - 1));
				result.slantAcross = move[0] / (before - after);
				result.slantUp = dot(move, faceUp) / (before - after);
				result.rimDistance = closestToRim(path, index, FieldGeometry.openingCorners3D(hiveX, raisedSign));
				return;
			}
		}
	}

	/** Closest the ball's center gets to the rim while it goes through, in inches. */
	private static double closestToRim(List<double[]> path, int crossingIndex, double[][] corners) {
		double nearest = Double.MAX_VALUE;
		// 15 path points on each side of the crossing is about 20 in, farther than the ball can be and still touch the rim
		for (int index = Math.max(1, crossingIndex - 15); index <= Math.min(path.size() - 1, crossingIndex + 15); index++) {
			double[] from = path.get(index - 1), move = subtract(path.get(index), from);
			for (int part = 0; part < 20; part++) {
				double[] ball = plus(from, scale(move, part / 20.0));
				for (int corner = 0; corner < corners.length; corner++) {
					nearest = Math.min(nearest, ObstacleCheck.distanceToLine(ball, corners[corner], corners[(corner + 1) % corners.length]));
				}
			}
		}
		return nearest;
	}

	private void updateReadout() {
		StringBuilder text = new StringBuilder();
		double distanceInches = Math.hypot(aimX - robotX, aimY - robotY);
		double fieldAngle = Math.toDegrees(Math.atan2(aimY - robotY, aimX - robotX));
		text.append(String.format(Locale.US, "Robot      (%.2f, %.2f) in%n", robotX, robotY));
		text.append(String.format(Locale.US, "Aim        (%.2f, %.2f) in%n", aimX, aimY));
		text.append(String.format(Locale.US, "Aim height %.3f m (%.2f in)%n", aimHeightMeters, aimHeightMeters * INCHES_PER_METER));
		text.append(String.format(Locale.US, "Distance   %.1f in (%.3f m)%n", distanceInches, distanceInches / INCHES_PER_METER));
		text.append(String.format(Locale.US, "Field aim  %.1f deg%n", fieldAngle));
		ShotPreview shown = preview;
		if (shown.valid) {
			text.append(String.format(Locale.US, "Wheel rpm  %.0f%n", shown.wheelRpm));
			text.append(String.format(Locale.US, "Servo      %.4f%n", shown.servoPosition));
			text.append(String.format(Locale.US, "Launch     %.2f deg at %.2f m/s%n", shown.launchAngleDegrees, shown.launchSpeed));
			text.append(String.format(Locale.US, "Entry      %.1f deg (min %.1f)%n", shown.entryAngleDegrees,
					ShotTableCalculator.MINIMUM_ENTRY_ANGLE_DEGREES));
			text.append(String.format(Locale.US, "Flight     %.3f s%n", shown.flightTimeSeconds));
			text.append(shown.verdictText()).append('\n');
			if (shown.errorRoom != null) {
				text.append("Still goes in if only one is off:\n");
				text.append(roomText("Rpm", shown.errorRoom[0], RPM_ROOM_STEP, "%+.0f", ""));
				text.append(roomText("Launch", shown.errorRoom[1], ANGLE_ROOM_STEP_DEGREES, "%+.1f", " deg"));
				text.append(roomText("Turret", shown.errorRoom[2], ANGLE_ROOM_STEP_DEGREES, "%+.1f", " deg"));
			} else if (shown.canGoIn()) {
				text.append("Working out the room for error...\n\n\n\n");
			}
		} else {
			text.append(shown.problem.isEmpty() ? "Simulating..." : shown.problem).append('\n');
		}
		double[] blended = blendedAim(robotX, robotY);
		if (blended != null) {
			text.append(String.format(Locale.US, "Blended aim here (%.1f, %.1f, %.3f m)%n", blended[0], blended[1], blended[2]));
		}
		text.append("Ball leaves from the robot center (shooter offset not included).");
		readout.setText(text.toString());
		readout.setCaretPosition(0);
	}

	// ---------- Drawing helpers ----------

	/** Launch height of the shot being shown, or with the hood up when there is no shot. */
	private double shownLaunchHeightInches() {
		return (preview.valid ? RobotConstants.launchHeightMeters(preview.launchAngleDegrees)
				: RobotConstants.LAUNCH_HEIGHT_HOOD_UP) * INCHES_PER_METER;
	}

	// Height range shown in the front and side views. Smaller range = more zoomed in on the HIVE.
	// The width shown adjusts to the window, centered on the HIVE.
	static final double ZOOMED_VIEW_BOTTOM_INCHES = 24;
	static final double ZOOMED_VIEW_TOP_INCHES = 72;

	static final Color RED = new Color(210, 40, 40);
	static final Color BLUE = new Color(40, 80, 210);
	static final Color AIM = new Color(255, 160, 0);
	static final Color FLIGHT = new Color(0, 160, 90);
	static final Color GRID = new Color(205, 205, 205);
	static final Color FRAME = new Color(120, 120, 120);

	private Color allianceColor() {
		return currentSet == AimSample.RED_AUDIENCE || currentSet == AimSample.RED_SCORING ? RED : BLUE;
	}

	private boolean scoringSideRaised() {
		return currentSet == AimSample.RED_SCORING || currentSet == AimSample.BLUE_SCORING;
	}

	/**
	 * A panel that shows a rectangle of world coordinates (inches), keeping the scale the same in both directions.
	 * The second world axis points up on screen.
	 */
	abstract class View extends JPanel {
		final String title;
		double horizontalMinimum, horizontalMaximum;
		final double verticalMinimum, verticalMaximum;
		// When set, the view fits the vertical range to the panel and shows as much width as fits,
		// centered here. Used to zoom the front and side views in on the HIVE.
		Double zoomCenter = null;
		double scale, originX, originY;
		String hoverText = "";

		View(String title, double horizontalMinimum, double horizontalMaximum, double verticalMinimum, double verticalMaximum) {
			this.title = title;
			this.horizontalMinimum = horizontalMinimum;
			this.horizontalMaximum = horizontalMaximum;
			this.verticalMinimum = verticalMinimum;
			this.verticalMaximum = verticalMaximum;
			setBackground(Color.WHITE);
			setBorder(BorderFactory.createLineBorder(GRID));
			MouseAdapter mouse = new MouseAdapter() {
				@Override public void mousePressed(MouseEvent event) { pressed(worldH(event.getX()), worldV(event.getY()), event); }
				@Override public void mouseDragged(MouseEvent event) { dragged(worldH(event.getX()), worldV(event.getY())); hover(event); }
				@Override public void mouseReleased(MouseEvent event) { released(); }
				@Override public void mouseMoved(MouseEvent event) { hover(event); }
			};
			addMouseListener(mouse);
			addMouseMotionListener(mouse);
		}

		private void hover(MouseEvent event) {
			hoverText = String.format(Locale.US, "(%.1f, %.1f) in", worldH(event.getX()), worldV(event.getY()));
			repaint();
		}

		void layoutScale() {
			int margin = 34;
			if (zoomCenter != null) {
				double height = verticalMaximum - verticalMinimum;
				scale = (getHeight() - 2.0 * margin - 10) / height;
				double halfWidth = (getWidth() - 2.0 * margin) / (2 * scale);
				horizontalMinimum = zoomCenter - halfWidth;
				horizontalMaximum = zoomCenter + halfWidth;
				originX = margin;
				originY = (getHeight() - height * scale) / 2 + 8;
				return;
			}
			double width = horizontalMaximum - horizontalMinimum, height = verticalMaximum - verticalMinimum;
			scale = Math.min((getWidth() - 2.0 * margin) / width, (getHeight() - 2.0 * margin - 10) / height);
			originX = (getWidth() - width * scale) / 2;
			originY = (getHeight() - height * scale) / 2 + 8;
		}

		double screenX(double h) { return originX + (h - horizontalMinimum) * scale; }
		double screenY(double v) { return originY + (verticalMaximum - v) * scale; }
		double worldH(int x) { return horizontalMinimum + (x - originX) / scale; }
		double worldV(int y) { return verticalMaximum - (y - originY) / scale; }

		/** Keeps everything drawn after this inside the plot area, so zoomed views don't draw over the axis labels. */
		void clipToPlot(Graphics2D g) {
			g.clip(new java.awt.geom.Rectangle2D.Double(screenX(horizontalMinimum), screenY(verticalMaximum),
					(horizontalMaximum - horizontalMinimum) * scale, (verticalMaximum - verticalMinimum) * scale));
		}

		boolean near(double h, double v, int x, int y, double pixels) {
			return Math.hypot(screenX(h) - x, screenY(v) - y) <= pixels;
		}

		void pressed(double h, double v, MouseEvent event) {}
		void dragged(double h, double v) {}
		void released() {}
		abstract void draw(Graphics2D graphics);

		@Override
		protected void paintComponent(Graphics graphics) {
			super.paintComponent(graphics);
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			layoutScale();
			Graphics2D content = (Graphics2D) g.create();   // its own copy, so clipping in draw() doesn't hide the title
			draw(content);
			content.dispose();
			g.setColor(Color.DARK_GRAY);
			g.setFont(getFont().deriveFont(Font.BOLD, 13f));
			g.drawString(title, 8, 16);
			g.setFont(getFont().deriveFont(11f));
			g.drawString(hoverText, getWidth() - 110, getHeight() - 6);
			g.dispose();
		}

		void line(Graphics2D g, double h1, double v1, double h2, double v2) {
			g.draw(new java.awt.geom.Line2D.Double(screenX(h1), screenY(v1), screenX(h2), screenY(v2)));
		}

		void rectangle(Graphics2D g, double hMin, double vMin, double hMax, double vMax, Color fill, Color outline) {
			java.awt.geom.Rectangle2D.Double shape = new java.awt.geom.Rectangle2D.Double(
					screenX(hMin), screenY(vMax), (hMax - hMin) * scale, (vMax - vMin) * scale);
			if (fill != null) { g.setColor(fill); g.fill(shape); }
			if (outline != null) { g.setColor(outline); g.draw(shape); }
		}

		void polygon(Graphics2D g, double[][] points, Color fill, Color outline) {
			Path2D.Double path = new Path2D.Double();
			path.moveTo(screenX(points[0][0]), screenY(points[0][1]));
			for (int index = 1; index < points.length; index++) path.lineTo(screenX(points[index][0]), screenY(points[index][1]));
			path.closePath();
			if (fill != null) { g.setColor(fill); g.fill(path); }
			if (outline != null) { g.setColor(outline); g.draw(path); }
		}

		void dot(Graphics2D g, double h, double v, double radiusPixels, Color fill, Color outline) {
			java.awt.geom.Ellipse2D.Double shape = new java.awt.geom.Ellipse2D.Double(
					screenX(h) - radiusPixels, screenY(v) - radiusPixels, 2 * radiusPixels, 2 * radiusPixels);
			if (fill != null) { g.setColor(fill); g.fill(shape); }
			if (outline != null) { g.setColor(outline); g.draw(shape); }
		}

		void grid(Graphics2D g, double step) {
			g.setColor(GRID);
			g.setStroke(new BasicStroke(1));
			for (double h = Math.ceil(horizontalMinimum / step) * step; h <= horizontalMaximum + 1e-9; h += step) line(g, h, verticalMinimum, h, verticalMaximum);
			for (double v = Math.ceil(verticalMinimum / step) * step; v <= verticalMaximum + 1e-9; v += step) line(g, horizontalMinimum, v, horizontalMaximum, v);
			g.setColor(Color.GRAY);
			g.setFont(getFont().deriveFont(10f));
			for (double h = Math.ceil(horizontalMinimum / step) * step; h <= horizontalMaximum + 1e-9; h += step) {
				g.drawString(String.format(Locale.US, "%.0f", h), (float) screenX(h) - 6, (float) screenY(verticalMinimum) + 13);
			}
			for (double v = Math.ceil(verticalMinimum / step) * step; v <= verticalMaximum + 1e-9; v += step) {
				g.drawString(String.format(Locale.US, "%.0f", v), (float) screenX(horizontalMinimum) - 26, (float) screenY(v) + 4);
			}
		}

		/** The ball's path, using the given two of {x, y, height}. */
		void flightPath(Graphics2D g, int horizontalIndex, int verticalIndex) {
			ShotPreview shown = preview;
			if (!shown.valid || shown.flightPath.size() < 2) return;
			g.setColor(FLIGHT);
			g.setStroke(new BasicStroke(2.2f));
			Path2D.Double path = new Path2D.Double();
			double[] first = shown.flightPath.get(0);
			path.moveTo(screenX(first[horizontalIndex]), screenY(first[verticalIndex]));
			for (double[] point : shown.flightPath) path.lineTo(screenX(point[horizontalIndex]), screenY(point[verticalIndex]));
			g.draw(path);
			g.setStroke(new BasicStroke(1));
		}

		/** The robot from the front or side, with a dot where the ball leaves (launch height). */
		void robotBox(Graphics2D g, double center) {
			double half = FieldGeometry.ROBOT_SIZE / 2;
			double launchHeight = shownLaunchHeightInches();
			rectangle(g, center - half, 0, center + half, launchHeight + 2, new Color(60, 60, 60, 60), allianceColor().darker());
			dot(g, center, launchHeight, 3, Color.BLACK, null);
		}

		/** Saved spots' aim points, the blended aim (hollow), and the current aim point (filled). */
		void aimMarkers(Graphics2D g, int horizontalIndex, int verticalIndex) {
			List<Spot> spots = spots();
			for (int index = 0; index < spots.size(); index++) {
				Spot spot = spots.get(index);
				double[] values = {spot.aimXInches, spot.aimYInches, spot.aimHeightMeters * INCHES_PER_METER};
				dot(g, values[horizontalIndex], values[verticalIndex], index == selectedSpot ? 4 : 2.5,
						allianceColor(), null);
			}
			double[] blended = blendedAim(robotX, robotY);
			if (blended != null) {
				double[] values = {blended[0], blended[1], blended[2] * INCHES_PER_METER};
				g.setStroke(new BasicStroke(1.5f));
				dot(g, values[horizontalIndex], values[verticalIndex], 7, null, Color.DARK_GRAY);
			}
			double[] current = {aimX, aimY, aimHeightMeters * INCHES_PER_METER};
			dot(g, current[horizontalIndex], current[verticalIndex], 6, AIM, Color.BLACK);
			g.setStroke(new BasicStroke(1));
		}
	}

	// ---------- Field view (top) ----------

	class FieldView extends View {
		private static final int DRAG_NONE = 0, DRAG_ROBOT = 1, DRAG_AIM = 2;
		private int dragging = DRAG_NONE;
		private double grabOffsetX, grabOffsetY;

		FieldView() {
			super("Field (top, audience at bottom)  -  drag robot or orange aim, click a spot",
					0, FieldGeometry.FIELD_SIZE, 0, FieldGeometry.FIELD_SIZE);
		}

		@Override
		void pressed(double x, double y, MouseEvent event) {
			if (near(aimX, aimY, event.getX(), event.getY(), 9)) {
				dragging = DRAG_AIM;
				return;
			}
			double half = FieldGeometry.ROBOT_SIZE / 2;
			if (Math.abs(x - robotX) <= half && Math.abs(y - robotY) <= half) {
				dragging = DRAG_ROBOT;
				grabOffsetX = robotX - x;
				grabOffsetY = robotY - y;
				return;
			}
			List<Spot> spots = spots();
			for (int index = 0; index < spots.size(); index++) {
				if (near(spots.get(index).robotXInches, spots.get(index).robotYInches, event.getX(), event.getY(), 8)) {
					selectSpot(index);
					return;
				}
			}
		}

		@Override
		void dragged(double x, double y) {
			if (dragging == DRAG_ROBOT) {
				robotX = x + grabOffsetX;
				robotY = y + grabOffsetY;
				selectedSpot = -1;
				changed(false);
			} else if (dragging == DRAG_AIM) {
				aimMovedByHand();
				aimX = x;
				aimY = y;
				changed(false);
			}
		}

		@Override
		void released() {
			dragging = DRAG_NONE;
		}

		@Override
		void draw(Graphics2D g) {
			rectangle(g, 0, 0, FieldGeometry.FIELD_SIZE, FieldGeometry.FIELD_SIZE, new Color(245, 245, 245), null);
			grid(g, FieldGeometry.TILE_SIZE);
			g.setStroke(new BasicStroke(2));
			rectangle(g, 0, 0, FieldGeometry.FIELD_SIZE, FieldGeometry.FIELD_SIZE, null, Color.DARK_GRAY);
			g.setStroke(new BasicStroke(1));

			zone(g, FieldGeometry.RED_LOADING_ZONE, RED, "loading");
			zone(g, FieldGeometry.BLUE_LOADING_ZONE, BLUE, "loading");
			zone(g, FieldGeometry.RED_GARDEN, RED, null);
			zone(g, FieldGeometry.BLUE_GARDEN, BLUE, null);
			for (double[] flower : FieldGeometry.FLOWERS) {
				dot(g, flower[0], flower[1], FieldGeometry.FLOWER_RADIUS * scale, new Color(250, 215, 80), Color.DARK_GRAY);
			}

			// Frame footprint
			double halfWidth = FieldGeometry.FRAME_WIDTH / 2, halfDepth = FieldGeometry.FRAME_DEPTH / 2;
			g.setStroke(new BasicStroke(2));
			rectangle(g, FieldGeometry.FIELD_CENTER - halfWidth, FieldGeometry.FIELD_CENTER - halfDepth,
					FieldGeometry.FIELD_CENTER + halfWidth, FieldGeometry.FIELD_CENTER + halfDepth, null, FRAME);
			g.setStroke(new BasicStroke(1));

			// HIVES: each CELL from above, with the raised CELL's opening face highlighted
			int raised = FieldGeometry.raisedSign(scoringSideRaised());
			for (int hive = 0; hive < 2; hive++) {
				double hiveX = hive == 0 ? FieldGeometry.RED_HIVE_X : FieldGeometry.BLUE_HIVE_X;
				Color color = hive == 0 ? RED : BLUE;
				for (int cell = 0; cell < 2; cell++) {
					boolean raisedCell = cell == 0;
					double[] yRange = FieldGeometry.cellTopYRange(raisedCell, raised);
					rectangle(g, hiveX - FieldGeometry.CELL_WIDTH / 2, yRange[0], hiveX + FieldGeometry.CELL_WIDTH / 2, yRange[1],
							raisedCell ? translucent(color, 70) : translucent(color, 25), color);
				}
				double[] opening = FieldGeometry.openingTopYRange(raised);
				rectangle(g, hiveX - FieldGeometry.CELL_WIDTH / 2, opening[0], hiveX + FieldGeometry.CELL_WIDTH / 2, opening[1],
						translucent(color, 150), color.darker());
			}

			// Saved spots: robot center dot with a line to its aim point
			List<Spot> spots = spots();
			for (int index = 0; index < spots.size(); index++) {
				Spot spot = spots.get(index);
				boolean selected = index == selectedSpot;
				g.setColor(translucent(allianceColor(), selected ? 220 : 110));
				g.setStroke(new BasicStroke(selected ? 2f : 1f));
				line(g, spot.robotXInches, spot.robotYInches, spot.aimXInches, spot.aimYInches);
				dot(g, spot.robotXInches, spot.robotYInches, selected ? 6 : 4.5, allianceColor(), Color.BLACK);
				g.setColor(Color.BLACK);
				g.setFont(getFont().deriveFont(10f));
				g.drawString(String.valueOf(index + 1), (float) screenX(spot.robotXInches) + 6, (float) screenY(spot.robotYInches) - 6);
			}
			g.setStroke(new BasicStroke(1));

			// Robot and its line of fire
			double half = FieldGeometry.ROBOT_SIZE / 2;
			rectangle(g, robotX - half, robotY - half, robotX + half, robotY + half, new Color(60, 60, 60, 90), allianceColor().darker());
			g.setColor(Color.DARK_GRAY);
			g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
			line(g, robotX, robotY, aimX, aimY);
			g.setStroke(new BasicStroke(1));
			dot(g, robotX, robotY, 3, Color.BLACK, null);
			flightPath(g, 0, 1);
			aimMarkers(g, 0, 1);
		}

		private void zone(Graphics2D g, double[] box, Color color, String label) {
			rectangle(g, box[0], box[1], box[2], box[3], translucent(color, 60), color);
			if (label != null) {
				g.setColor(color.darker());
				g.setFont(getFont().deriveFont(9f));
				g.drawString(label, (float) screenX(box[0]) + 2, (float) screenY(box[3]) - 3);
			}
		}
	}

	static Color translucent(Color color, int alpha) {
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}

	// ---------- Front view (from the audience): x across, height up ----------

	class FrontView extends View {
		private boolean dragging;

		FrontView() {
			super("Front view (from the audience)  -  drag to set aim x and height", 0, FieldGeometry.FIELD_SIZE,
					ZOOMED_VIEW_BOTTOM_INCHES, ZOOMED_VIEW_TOP_INCHES);
			zoomCenter = FieldGeometry.FIELD_CENTER;
		}

		@Override void pressed(double x, double height, MouseEvent event) { dragging = true; dragged(x, height); }
		@Override void released() { dragging = false; }

		@Override
		void dragged(double x, double height) {
			if (!dragging) return;
			aimMovedByHand();
			aimX = x;
			if (!lockHeightBox.isSelected()) aimHeightMeters = height / INCHES_PER_METER;
			changed(false);
		}

		@Override
		void draw(Graphics2D g) {
			grid(g, 12);
			clipToPlot(g);
			g.setColor(Color.DARK_GRAY);
			g.setStroke(new BasicStroke(2));
			line(g, 0, 0, FieldGeometry.FIELD_SIZE, 0);

			// Frame seen from the front: the two triangles look like posts, joined by the crossbar at pivot height
			double halfWidth = FieldGeometry.FRAME_WIDTH / 2;
			g.setColor(FRAME);
			line(g, FieldGeometry.FIELD_CENTER - halfWidth, 0, FieldGeometry.FIELD_CENTER - halfWidth, FieldGeometry.PIVOT_HEIGHT);
			line(g, FieldGeometry.FIELD_CENTER + halfWidth, 0, FieldGeometry.FIELD_CENTER + halfWidth, FieldGeometry.PIVOT_HEIGHT);
			line(g, FieldGeometry.FIELD_CENTER - halfWidth, FieldGeometry.PIVOT_HEIGHT, FieldGeometry.FIELD_CENTER + halfWidth, FieldGeometry.PIVOT_HEIGHT);
			g.setStroke(new BasicStroke(1));

			// Lowered CELL first (it is behind), then the raised CELL with its opening filled in
			for (int hive = 0; hive < 2; hive++) {
				double hiveX = hive == 0 ? FieldGeometry.RED_HIVE_X : FieldGeometry.BLUE_HIVE_X;
				Color color = hive == 0 ? RED : BLUE;
				polygon(g, FieldGeometry.cellFrontPentagon(hiveX, -FieldGeometry.CELL_OUTER_DISTANCE), translucent(color, 25), translucent(color, 120));
				polygon(g, FieldGeometry.cellFrontPentagon(hiveX, -FieldGeometry.CELL_INNER_DISTANCE), null, translucent(color, 120));
				polygon(g, FieldGeometry.cellFrontPentagon(hiveX, FieldGeometry.CELL_INNER_DISTANCE), null, translucent(color, 160));
				g.setStroke(new BasicStroke(2));
				polygon(g, FieldGeometry.cellFrontPentagon(hiveX, FieldGeometry.CELL_OUTER_DISTANCE), translucent(color, 60), color);
				g.setStroke(new BasicStroke(1));
				dot(g, hiveX, FieldGeometry.PIVOT_HEIGHT, 3, FRAME, null);
			}

			robotBox(g, robotX);
			flightPath(g, 0, 2);
			aimMarkers(g, 0, 2);
		}
	}

	// ---------- Side view (from the blue wall): y across, height up ----------

	class SideView extends View {
		private boolean dragging;

		SideView() {
			super("Side view (from the blue wall, audience on the left)  -  drag to set aim y and height",
					0, FieldGeometry.FIELD_SIZE, ZOOMED_VIEW_BOTTOM_INCHES, ZOOMED_VIEW_TOP_INCHES);
			zoomCenter = FieldGeometry.FIELD_CENTER;
		}

		@Override void pressed(double y, double height, MouseEvent event) { dragging = true; dragged(y, height); }
		@Override void released() { dragging = false; }

		@Override
		void dragged(double y, double height) {
			if (!dragging) return;
			aimMovedByHand();
			aimY = y;
			if (!lockHeightBox.isSelected()) aimHeightMeters = height / INCHES_PER_METER;
			changed(false);
		}

		@Override
		void draw(Graphics2D g) {
			grid(g, 12);
			clipToPlot(g);
			g.setColor(Color.DARK_GRAY);
			g.setStroke(new BasicStroke(2));
			line(g, 0, 0, FieldGeometry.FIELD_SIZE, 0);

			// Frame: a triangle from the base up to the pivot
			double halfDepth = FieldGeometry.FRAME_DEPTH / 2;
			g.setColor(FRAME);
			line(g, FieldGeometry.FIELD_CENTER - halfDepth, 0, FieldGeometry.FIELD_CENTER, FieldGeometry.PIVOT_HEIGHT);
			line(g, FieldGeometry.FIELD_CENTER + halfDepth, 0, FieldGeometry.FIELD_CENTER, FieldGeometry.PIVOT_HEIGHT);
			g.setStroke(new BasicStroke(1));

			// The HIVE seen from the side: both colors line up, so draw the current alliance's HIVE
			int raised = FieldGeometry.raisedSign(scoringSideRaised());
			Color color = allianceColor();
			double barSquare = FieldGeometry.BAR_OFFSET;
			g.setColor(FRAME);
			g.setStroke(new BasicStroke(3));
			double[] barStart = FieldGeometry.sidePoint(-FieldGeometry.CELL_OUTER_DISTANCE, barSquare, raised);
			double[] barEnd = FieldGeometry.sidePoint(FieldGeometry.CELL_OUTER_DISTANCE, barSquare, raised);
			line(g, barStart[0], barStart[1], barEnd[0], barEnd[1]);
			g.setStroke(new BasicStroke(1));
			polygon(g, FieldGeometry.cellSideCorners(false, raised), translucent(color, 25), translucent(color, 140));
			polygon(g, FieldGeometry.cellSideCorners(true, raised), translucent(color, 60), color);

			// The opening face of the raised CELL
			double low = FieldGeometry.OPENING_CENTER_OFFSET - FieldGeometry.CELL_HEIGHT / 2;
			double high = FieldGeometry.OPENING_CENTER_OFFSET + FieldGeometry.CELL_HEIGHT / 2;
			double[] faceLow = FieldGeometry.sidePoint(FieldGeometry.CELL_OUTER_DISTANCE, low, raised);
			double[] faceHigh = FieldGeometry.sidePoint(FieldGeometry.CELL_OUTER_DISTANCE, high, raised);
			g.setColor(color.darker());
			g.setStroke(new BasicStroke(4));
			line(g, faceLow[0], faceLow[1], faceHigh[0], faceHigh[1]);
			g.setStroke(new BasicStroke(1));
			dot(g, FieldGeometry.FIELD_CENTER, FieldGeometry.PIVOT_HEIGHT, 3, FRAME, null);

			robotBox(g, robotY);
			flightPath(g, 1, 2);
			aimMarkers(g, 1, 2);
		}
	}

	// ---------- 3D view from the robot ----------

	/**
	 * Perspective view from the robot: the camera sits behind, to the right of and above the robot, and looks at the
	 * middle of the current alliance's HIVE, zoomed so the HIVE stays the same size. Drag to swing the camera around the
	 * HIVE for a look from another angle; when you let go it snaps back to the normal view. The aim can't be moved here.
	 */
	class PerspectiveView extends JPanel {
		// How much of the scene around the HIVE fills the panel (inches). Smaller = more zoomed in.
		static final double VIEW_SPAN_INCHES = 70;
		// Limit on how wide the lens gets when the camera is close to the HIVE
		static final double MAXIMUM_FIELD_OF_VIEW_DEGREES = 100;
		static final double NEAR_PLANE_INCHES = 1;
		static final int BALL_EVERY_PATH_POINTS = 10;   // path points are 5 ms apart, so a ball every 50 ms
		static final double WALL_HEIGHT = 12;
		static final double PIECE_LENGTH = 6;   // long lines are split so they sort correctly against the HIVE
		// Camera spot, measured from the robot center: behind it (away from the HIVE), to its right, and above the floor.
		// Set behind and right to 0 and height to about 11.8 for the exact shooter view (the ball path then looks like a straight line).
		static final double CAMERA_BEHIND_INCHES = 54;
		static final double CAMERA_RIGHT_INCHES = 18;
		static final double CAMERA_HEIGHT_INCHES = 36;

		private double[] camera, right, up, forward;
		private double focal, centerX, centerY;
		// Camera swing while the mouse is held down (radians). Both go back to 0 on release.
		static final double ORBIT_RADIANS_PER_PIXEL = 0.01;
		static final double LOWEST_CAMERA_ELEVATION_DEGREES = -5;
		static final double HIGHEST_CAMERA_ELEVATION_DEGREES = 85;
		private double orbitTurnRadians, orbitTiltRadians;
		private Point dragStart;

		/** Something to draw, sorted far to near. */
		private class Item {
			final double depth;
			final java.util.function.Consumer<Graphics2D> painter;
			Item(double depth, java.util.function.Consumer<Graphics2D> painter) { this.depth = depth; this.painter = painter; }
		}

		PerspectiveView() {
			setBackground(new Color(235, 240, 248));
			setBorder(BorderFactory.createLineBorder(GRID));
			MouseAdapter mouse = new MouseAdapter() {
				@Override public void mousePressed(MouseEvent event) {
					dragStart = event.getPoint();
					setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
				}
				@Override public void mouseDragged(MouseEvent event) {
					if (dragStart == null) return;
					// Drag right swings the camera left around the HIVE, drag down lifts it (like grabbing the scene)
					orbitTurnRadians = -(event.getX() - dragStart.x) * ORBIT_RADIANS_PER_PIXEL;
					orbitTiltRadians = (event.getY() - dragStart.y) * ORBIT_RADIANS_PER_PIXEL;
					repaint();
				}
				@Override public void mouseReleased(MouseEvent event) {
					dragStart = null;
					orbitTurnRadians = 0;
					orbitTiltRadians = 0;
					setCursor(Cursor.getDefaultCursor());
					repaint();
				}
			};
			addMouseListener(mouse);
			addMouseMotionListener(mouse);
		}

		private boolean orbiting() { return orbitTurnRadians != 0 || orbitTiltRadians != 0; }

		private void setupCamera() {
			double hiveX = allianceColor() == RED ? FieldGeometry.RED_HIVE_X : FieldGeometry.BLUE_HIVE_X;
			double[] opening = FieldGeometry.raisedOpeningCenter(FieldGeometry.raisedSign(scoringSideRaised()));
			double[] target = {hiveX, opening[0], opening[1]};
			// Flat direction from the robot to the HIVE; the camera goes behind and to the right of that line
			double towardX = target[0] - robotX, towardY = target[1] - robotY;
			double flatDistance = Math.hypot(towardX, towardY);
			if (flatDistance < 1) { towardX = 0; towardY = 1; flatDistance = 1; }
			towardX /= flatDistance;
			towardY /= flatDistance;
			camera = new double[]{
					robotX - towardX * CAMERA_BEHIND_INCHES + towardY * CAMERA_RIGHT_INCHES,
					robotY - towardY * CAMERA_BEHIND_INCHES - towardX * CAMERA_RIGHT_INCHES,
					CAMERA_HEIGHT_INCHES};
			// Point the camera at the middle of the HIVE: halfway between the pivot and the raised opening
			double[] hiveMiddle = {hiveX, (FieldGeometry.FIELD_CENTER + opening[0]) / 2, (FieldGeometry.PIVOT_HEIGHT + opening[1]) / 2};
			if (orbiting()) {
				// Swing the camera around the HIVE middle at the same distance, so the zoom stays the same
				double[] offset = subtract(camera, hiveMiddle);
				double distance = length(offset);
				double turn = Math.atan2(offset[1], offset[0]) + orbitTurnRadians;
				double tilt = Math.asin(offset[2] / distance) + orbitTiltRadians;
				tilt = Math.max(Math.toRadians(LOWEST_CAMERA_ELEVATION_DEGREES), Math.min(Math.toRadians(HIGHEST_CAMERA_ELEVATION_DEGREES), tilt));
				camera = new double[]{
						hiveMiddle[0] + distance * Math.cos(tilt) * Math.cos(turn),
						hiveMiddle[1] + distance * Math.cos(tilt) * Math.sin(turn),
						hiveMiddle[2] + distance * Math.sin(tilt)};
			}
			double[] toHive = subtract(hiveMiddle, camera);
			forward = normalize(toHive);
			double[] sideways = cross(forward, new double[]{0, 0, 1});
			right = length(sideways) < 1e-6 ? new double[]{1, 0, 0} : normalize(sideways);
			up = cross(right, forward);
			centerX = getWidth() / 2.0;
			centerY = getHeight() / 2.0 + 8;
			// Zoom with distance so VIEW_SPAN_INCHES around the HIVE always fills the panel's shorter side:
			// farther away = more zoomed in, so the HIVE stays the same size on screen
			focal = Math.min(getWidth(), getHeight() - 30) * length(toHive) / VIEW_SPAN_INCHES;
			double widestFocal = (getWidth() / 2.0) / Math.tan(Math.toRadians(MAXIMUM_FIELD_OF_VIEW_DEGREES / 2));
			focal = Math.max(focal, widestFocal);
		}

		/** World point (inches) to camera space: {right, up, forward}. */
		private double[] toCamera(double[] point) {
			double[] offset = subtract(point, camera);
			return new double[]{dot(offset, right), dot(offset, up), dot(offset, forward)};
		}

		private double[] toScreen(double[] cameraPoint) {
			return new double[]{centerX + focal * cameraPoint[0] / cameraPoint[2], centerY - focal * cameraPoint[1] / cameraPoint[2]};
		}

		/** Cuts off the part of a shape behind the camera. */
		private List<double[]> clipNear(List<double[]> cameraPoints, boolean closed) {
			List<double[]> result = new ArrayList<>();
			int count = cameraPoints.size();
			int last = closed ? count : count - 1;
			if (!closed && count > 0 && cameraPoints.get(0)[2] >= NEAR_PLANE_INCHES) result.add(cameraPoints.get(0));
			for (int index = 0; index < last; index++) {
				double[] from = cameraPoints.get(index), to = cameraPoints.get((index + 1) % count);
				boolean fromIn = from[2] >= NEAR_PLANE_INCHES, toIn = to[2] >= NEAR_PLANE_INCHES;
				if (fromIn != toIn) {
					double fraction = (NEAR_PLANE_INCHES - from[2]) / (to[2] - from[2]);
					result.add(new double[]{from[0] + (to[0] - from[0]) * fraction, from[1] + (to[1] - from[1]) * fraction, NEAR_PLANE_INCHES});
				}
				if (toIn) result.add(to);
			}
			return result;
		}

		private Path2D.Double path(double[][] worldPoints, boolean closed) {
			List<double[]> cameraPoints = new ArrayList<>();
			for (double[] point : worldPoints) cameraPoints.add(toCamera(point));
			List<double[]> clipped = clipNear(cameraPoints, closed);
			if (clipped.size() < 2) return null;
			Path2D.Double shape = new Path2D.Double();
			double[] first = toScreen(clipped.get(0));
			shape.moveTo(first[0], first[1]);
			for (int index = 1; index < clipped.size(); index++) {
				double[] point = toScreen(clipped.get(index));
				shape.lineTo(point[0], point[1]);
			}
			if (closed) shape.closePath();
			return shape;
		}

		private double depthOf(double[]... worldPoints) {
			double total = 0;
			for (double[] point : worldPoints) total += toCamera(point)[2];
			return total / worldPoints.length;
		}

		private void addFace(List<Item> items, double[][] corners, Color fill, Color outline, float width) {
			items.add(new Item(depthOf(corners), g -> {
				Path2D.Double shape = path(corners, true);
				if (shape == null) return;
				if (fill != null) { g.setColor(fill); g.fill(shape); }
				if (outline != null) { g.setColor(outline); g.setStroke(new BasicStroke(width)); g.draw(shape); }
			}));
		}

		private void addLine(List<Item> items, double[] from, double[] to, Color color, float width) {
			int pieces = Math.max(1, (int) Math.ceil(length(subtract(to, from)) / PIECE_LENGTH));
			for (int piece = 0; piece < pieces; piece++) {
				double[] start = plus(from, scale(subtract(to, from), (double) piece / pieces));
				double[] end = plus(from, scale(subtract(to, from), (double) (piece + 1) / pieces));
				items.add(new Item(depthOf(start, end), g -> {
					Path2D.Double shape = path(new double[][]{start, end}, false);
					if (shape == null) return;
					g.setColor(color);
					g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(shape);
				}));
			}
		}

		private void addDot(List<Item> items, double[] point, double radius, Color fill, Color outline) {
			items.add(new Item(depthOf(point) - 0.5, g -> {
				double[] cameraPoint = toCamera(point);
				if (cameraPoint[2] < NEAR_PLANE_INCHES) return;
				double[] screen = toScreen(cameraPoint);
				java.awt.geom.Ellipse2D.Double shape = new java.awt.geom.Ellipse2D.Double(screen[0] - radius, screen[1] - radius, 2 * radius, 2 * radius);
				if (fill != null) { g.setColor(fill); g.fill(shape); }
				if (outline != null) { g.setColor(outline); g.setStroke(new BasicStroke(1.5f)); g.draw(shape); }
			}));
		}

		/** A point on a HIVE in 3D: across the bar (x), along the bar, and square to the bar. */
		private double[] hivePoint(double hiveX, double across, double alongBar, double squareToBar, int raisedSign) {
			double[] side = FieldGeometry.sidePoint(alongBar, squareToBar, raisedSign);
			return new double[]{hiveX + across, side[0], side[1]};
		}

		/** A ball drawn at its real size. */
		private void addBall(List<Item> items, double[] point, Color fill, Color outline) {
			items.add(new Item(depthOf(point) - 0.5, g -> {
				double[] cameraPoint = toCamera(point);
				if (cameraPoint[2] < NEAR_PLANE_INCHES) return;
				double[] screen = toScreen(cameraPoint);
				double radius = Math.max(2, focal * ShotPreview.BALL_RADIUS_INCHES / cameraPoint[2]);
				java.awt.geom.Ellipse2D.Double shape = new java.awt.geom.Ellipse2D.Double(screen[0] - radius, screen[1] - radius, 2 * radius, 2 * radius);
				g.setColor(fill);
				g.fill(shape);
				g.setColor(outline);
				g.setStroke(new BasicStroke(1.5f));
				g.draw(shape);
			}));
		}

		/** faded: draw it light, because it is not the HIVE being shot at. */
		private void addCell(List<Item> items, double hiveX, boolean raisedCell, int raisedSign, Color color, boolean faded, Color openingOutline) {
			if (faded) {
				addFadedCell(items, hiveX, raisedCell, raisedSign, color);
				return;
			}
			double sign = raisedCell ? 1 : -1;
			double bottom = FieldGeometry.OPENING_CENTER_OFFSET - FieldGeometry.CELL_HEIGHT / 2;
			double halfWidth = FieldGeometry.CELL_WIDTH / 2;
			double[][] outline = {
					{-halfWidth, bottom}, {halfWidth, bottom}, {halfWidth, bottom + FieldGeometry.CELL_SIDE_HEIGHT},
					{0, bottom + FieldGeometry.CELL_HEIGHT}, {-halfWidth, bottom + FieldGeometry.CELL_SIDE_HEIGHT}};
			double[][] inner = new double[5][], outer = new double[5][];
			for (int corner = 0; corner < 5; corner++) {
				inner[corner] = hivePoint(hiveX, outline[corner][0], sign * FieldGeometry.CELL_INNER_DISTANCE, outline[corner][1], raisedSign);
				outer[corner] = hivePoint(hiveX, outline[corner][0], sign * FieldGeometry.CELL_OUTER_DISTANCE, outline[corner][1], raisedSign);
			}
			Color edge = raisedCell ? color : translucent(color, 140);
			addFace(items, inner, translucent(color, raisedCell ? 50 : 25), edge, 1);
			for (int corner = 0; corner < 5; corner++) {
				int next = (corner + 1) % 5;
				addFace(items, new double[][]{inner[corner], outer[corner], outer[next], inner[next]},
						translucent(color, raisedCell ? 45 : 20), edge, 1);
			}
			// The raised CELL's outer face is the opening the ball goes into: light fill so the ball shows through,
			// outlined in the result color (green in, orange clips the edge, red miss)
			if (raisedCell) addFace(items, outer, translucent(color, 45), openingOutline, 3.5f);
			else addFace(items, outer, translucent(color, 25), edge, 1);
		}

		private void addFadedCell(List<Item> items, double hiveX, boolean raisedCell, int raisedSign, Color color) {
			double sign = raisedCell ? 1 : -1;
			double[][] outline = FieldGeometry.openingPentagon();
			double[][] inner = new double[5][], outer = new double[5][];
			for (int corner = 0; corner < 5; corner++) {
				double square = outline[corner][1] + FieldGeometry.OPENING_CENTER_OFFSET;
				inner[corner] = hivePoint(hiveX, outline[corner][0], sign * FieldGeometry.CELL_INNER_DISTANCE, square, raisedSign);
				outer[corner] = hivePoint(hiveX, outline[corner][0], sign * FieldGeometry.CELL_OUTER_DISTANCE, square, raisedSign);
			}
			Color edge = translucent(color, 60);
			addFace(items, inner, translucent(color, 12), edge, 1);
			addFace(items, outer, translucent(color, 12), edge, 1);
			for (int corner = 0; corner < 5; corner++) {
				int next = (corner + 1) % 5;
				addFace(items, new double[][]{inner[corner], outer[corner], outer[next], inner[next]}, translucent(color, 10), edge, 1);
			}
		}

		/** The opening seen straight on, with where the ball's center crosses it. Drawn in the bottom right corner. */
		private void drawOpeningInset(Graphics2D g, ShotPreview shown, Color allianceColor) {
			int insetWidth = 170, insetHeight = 150, margin = 8;
			int left = getWidth() - insetWidth - margin, top = getHeight() - insetHeight - margin - 14;
			g.setColor(new Color(255, 255, 255, 230));
			g.fillRoundRect(left, top, insetWidth, insetHeight, 10, 10);
			g.setColor(Color.GRAY);
			g.setStroke(new BasicStroke(1));
			g.drawRoundRect(left, top, insetWidth, insetHeight, 10, 10);
			g.setColor(Color.DARK_GRAY);
			g.setFont(getFont().deriveFont(Font.BOLD, 11f));
			g.drawString("Opening, seen straight on", left + 8, top + 15);

			double inchesShown = 30;   // the inset shows 30 in across
			double pixelsPerInch = (insetWidth - 20) / inchesShown;
			double middleX = left + insetWidth / 2.0, middleY = top + 20 + (insetHeight - 20) / 2.0;
			double[][] corners = FieldGeometry.openingPentagon();
			Path2D.Double pentagon = new Path2D.Double();
			for (int index = 0; index < corners.length; index++) {
				double x = middleX + corners[index][0] * pixelsPerInch, y = middleY - corners[index][1] * pixelsPerInch;
				if (index == 0) pentagon.moveTo(x, y); else pentagon.lineTo(x, y);
			}
			pentagon.closePath();
			g.setColor(translucent(allianceColor, 50));
			g.fill(pentagon);
			g.setColor(allianceColor.darker());
			g.setStroke(new BasicStroke(2));
			g.draw(pentagon);
			// Middle of the opening
			g.setStroke(new BasicStroke(1));
			g.setColor(Color.GRAY);
			g.draw(new java.awt.geom.Line2D.Double(middleX - 4, middleY, middleX + 4, middleY));
			g.draw(new java.awt.geom.Line2D.Double(middleX, middleY - 4, middleX, middleY + 4));

			if (shown.valid && shown.reachesOpening) {
				double radius = ShotPreview.BALL_RADIUS_INCHES * pixelsPerInch;
				double ballX = middleX + shown.openingAcross * pixelsPerInch, ballY = middleY - shown.openingUp * pixelsPerInch;
				// A ball coming in at a slant needs a longer hole: stretch the circle along the slant
				double stretch = Math.sqrt(1 + shown.slantAcross * shown.slantAcross + shown.slantUp * shown.slantUp);
				java.awt.geom.AffineTransform slanted = java.awt.geom.AffineTransform.getTranslateInstance(ballX, ballY);
				slanted.rotate(Math.atan2(-shown.slantUp, shown.slantAcross));
				slanted.scale(stretch, 1);
				Shape ball = slanted.createTransformedShape(new java.awt.geom.Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius));
				Shape oldClip = g.getClip();
				g.clip(new java.awt.geom.Rectangle2D.Double(left, top + 18, insetWidth, insetHeight - 18));
				g.setColor(translucent(verdictColor(shown.verdict()), 170));
				g.fill(ball);
				g.setColor(Color.BLACK);
				g.draw(ball);
				g.setClip(oldClip);
			}
		}

		@Override
		protected void paintComponent(Graphics graphics) {
			super.paintComponent(graphics);
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			setupCamera();
			double size = FieldGeometry.FIELD_SIZE;

			// Floor first: it is under everything
			Path2D.Double floor = path(new double[][]{{0, 0, 0}, {size, 0, 0}, {size, size, 0}, {0, size, 0}}, true);
			if (floor != null) { g.setColor(new Color(214, 214, 214)); g.fill(floor); }
			g.setColor(new Color(185, 185, 185));
			g.setStroke(new BasicStroke(1));
			for (double line = 0; line <= size; line += FieldGeometry.TILE_SIZE) {
				for (double[][] tileLine : new double[][][]{{{line, 0, 0}, {line, size, 0}}, {{0, line, 0}, {size, line, 0}}}) {
					Path2D.Double shape = path(tileLine, false);
					if (shape != null) g.draw(shape);
				}
			}
			for (Object[] zone : new Object[][]{{FieldGeometry.RED_LOADING_ZONE, RED}, {FieldGeometry.BLUE_LOADING_ZONE, BLUE},
					{FieldGeometry.RED_GARDEN, RED}, {FieldGeometry.BLUE_GARDEN, BLUE}}) {
				double[] box = (double[]) zone[0];
				Path2D.Double shape = path(new double[][]{{box[0], box[1], 0.1}, {box[2], box[1], 0.1}, {box[2], box[3], 0.1}, {box[0], box[3], 0.1}}, true);
				if (shape != null) { g.setColor(translucent((Color) zone[1], 90)); g.fill(shape); }
			}

			List<Item> items = new ArrayList<>();

			// Walls
			Color wallColor = new Color(110, 110, 110);
			double[][] corners = {{0, 0}, {size, 0}, {size, size}, {0, size}};
			for (int corner = 0; corner < 4; corner++) {
				double[] a = corners[corner], b = corners[(corner + 1) % 4];
				addLine(items, new double[]{a[0], a[1], WALL_HEIGHT}, new double[]{b[0], b[1], WALL_HEIGHT}, wallColor, 2);
				addLine(items, new double[]{a[0], a[1], 0}, new double[]{a[0], a[1], WALL_HEIGHT}, wallColor, 2);
			}
			for (double[] flower : FieldGeometry.FLOWERS) {
				addDot(items, new double[]{flower[0], flower[1], 4}, 5, new Color(250, 215, 80), Color.DARK_GRAY);
			}

			// Frame: two triangles joined by the crossbar at pivot height
			double halfWidth = FieldGeometry.FRAME_WIDTH / 2, halfDepth = FieldGeometry.FRAME_DEPTH / 2;
			double center = FieldGeometry.FIELD_CENTER, pivot = FieldGeometry.PIVOT_HEIGHT;
			for (double x : new double[]{center - halfWidth, center + halfWidth}) {
				addLine(items, new double[]{x, center - halfDepth, 0}, new double[]{x, center, pivot}, FRAME, 3);
				addLine(items, new double[]{x, center + halfDepth, 0}, new double[]{x, center, pivot}, FRAME, 3);
				addLine(items, new double[]{x, center - halfDepth, 0}, new double[]{x, center + halfDepth, 0}, FRAME, 2);
			}
			addLine(items, new double[]{center - halfWidth, center, pivot}, new double[]{center + halfWidth, center, pivot}, FRAME, 3);

			// HIVES: the one being shot at is drawn solid, the other one faded
			ShotPreview shown = preview;
			Color openingOutline = shown.valid ? verdictColor(shown.verdict()) : Color.GRAY;
			int raised = FieldGeometry.raisedSign(scoringSideRaised());
			double barSquare = FieldGeometry.BAR_OFFSET;
			for (int hive = 0; hive < 2; hive++) {
				double hiveX = hive == 0 ? FieldGeometry.RED_HIVE_X : FieldGeometry.BLUE_HIVE_X;
				Color color = hive == 0 ? RED : BLUE;
				boolean faded = color != allianceColor();
				addLine(items, hivePoint(hiveX, 0, -FieldGeometry.CELL_OUTER_DISTANCE, barSquare, raised),
						hivePoint(hiveX, 0, FieldGeometry.CELL_OUTER_DISTANCE, barSquare, raised),
						faded ? translucent(FRAME, 80) : FRAME, 3);
				addCell(items, hiveX, false, raised, color, faded, openingOutline);
				addCell(items, hiveX, true, raised, color, faded, openingOutline);
			}

			// Robot: a box on its center, up to just above the shooter
			double half = FieldGeometry.ROBOT_SIZE / 2;
			double top = shownLaunchHeightInches() + 2;
			double[][] base = {{robotX - half, robotY - half}, {robotX + half, robotY - half},
					{robotX + half, robotY + half}, {robotX - half, robotY + half}};
			Color robotFill = new Color(60, 60, 60, 70), robotEdge = allianceColor().darker();
			for (int corner = 0; corner < 4; corner++) {
				double[] a = base[corner], b = base[(corner + 1) % 4];
				addFace(items, new double[][]{{a[0], a[1], 0}, {b[0], b[1], 0}, {b[0], b[1], top}, {a[0], a[1], top}},
						robotFill, robotEdge, 1.5f);
			}
			addFace(items, new double[][]{{base[0][0], base[0][1], top}, {base[1][0], base[1][1], top},
					{base[2][0], base[2][1], top}, {base[3][0], base[3][1], top}}, robotFill, robotEdge, 1.5f);

			// Ball flight: solid up to the opening face, faint after it. Real-size balls every 50 ms,
			// and one where the ball crosses the face, in the result color.
			if (shown.valid) {
				int crossing = shown.reachesOpening ? shown.crossingIndex : Integer.MAX_VALUE;
				for (int index = 1; index < shown.flightPath.size(); index++) {
					boolean pastFace = index > crossing;
					addLine(items, shown.flightPath.get(index - 1), shown.flightPath.get(index),
							pastFace ? translucent(FLIGHT, 90) : FLIGHT, pastFace ? 1.5f : 2.5f);
				}
				for (int index = BALL_EVERY_PATH_POINTS; index < Math.min(crossing, shown.flightPath.size()); index += BALL_EVERY_PATH_POINTS) {
					addBall(items, shown.flightPath.get(index), new Color(255, 255, 255, 150), translucent(FLIGHT, 200));
				}
				if (shown.reachesOpening) {
					addBall(items, shown.crossingPoint, translucent(verdictColor(shown.verdict()), 200), Color.BLACK);
				}
			}

			// Aim points: saved (small), blended (hollow), current (orange)
			List<Spot> spots = spots();
			for (int index = 0; index < spots.size(); index++) {
				Spot spot = spots.get(index);
				addDot(items, new double[]{spot.aimXInches, spot.aimYInches, spot.aimHeightMeters * INCHES_PER_METER},
						index == selectedSpot ? 4 : 2.5, allianceColor(), null);
			}
			double[] blended = blendedAim(robotX, robotY);
			if (blended != null) {
				addDot(items, new double[]{blended[0], blended[1], blended[2] * INCHES_PER_METER}, 7, null, Color.DARK_GRAY);
			}
			addDot(items, new double[]{aimX, aimY, aimHeightMeters * INCHES_PER_METER}, 6, AIM, Color.BLACK);

			items.sort((first, second) -> Double.compare(second.depth, first.depth));
			for (Item item : items) item.painter.accept(g);

			g.setStroke(new BasicStroke(1));
			g.setColor(Color.DARK_GRAY);
			g.setFont(getFont().deriveFont(Font.BOLD, 13f));
			g.drawString("3D view from behind the robot  -  drag to look around", 8, 16);
			g.setFont(getFont().deriveFont(11f));
			g.drawString(String.format(Locale.US, "Camera at (%.1f, %.1f), %.1f in up%s",
					camera[0], camera[1], camera[2], orbiting() ? "  -  let go to snap back" : ", looking at the HIVE"),
					8, getHeight() - 6);

			// Result banner under the title
			String result = shown.valid ? shown.verdictText() : (shown.problem.isEmpty() ? "Simulating..." : shown.problem);
			Color resultColor = shown.valid ? verdictColor(shown.verdict()) : Color.DARK_GRAY;
			g.setFont(getFont().deriveFont(Font.BOLD, 14f));
			int textWidth = g.getFontMetrics().stringWidth(result);
			g.setColor(new Color(255, 255, 255, 225));
			g.fillRoundRect(6, 24, textWidth + 16, 24, 8, 8);
			g.setColor(resultColor);
			g.setStroke(new BasicStroke(2));
			g.drawRoundRect(6, 24, textWidth + 16, 24, 8, 8);
			g.drawString(result, 14, 41);

			drawOpeningInset(g, shown, allianceColor());
			g.dispose();
		}
	}

	// ---------- Small vector helpers for the 3D view ----------

	static double[] plus(double[] a, double[] b) { return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }
	static double[] subtract(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
	static double[] scale(double[] a, double factor) { return new double[]{a[0] * factor, a[1] * factor, a[2] * factor}; }
	static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
	static double length(double[] a) { return Math.sqrt(dot(a, a)); }
	static double[] normalize(double[] a) { return scale(a, 1 / length(a)); }
	static double[] cross(double[] a, double[] b) {
		return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}
}
