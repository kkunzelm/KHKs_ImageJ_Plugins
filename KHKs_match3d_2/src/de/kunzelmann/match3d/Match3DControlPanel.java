/*
 * Copyright (c) 2008-2026 Karl-Heinz Kunzelmann
 * SPDX-License-Identifier: GPL-2.0-or-later
 */

package de.kunzelmann.match3d;

import ij.*;
import ij.gui.GUI;
import ij.plugin.frame.PlugInFrame;
import de.kunzelmann.match3d.roi.MaskStore;

import java.awt.*;
import java.awt.event.*;

/**
 * Persistent control panel for Match3D registration.
 *
 * <p>This panel stays open after registration, displays results,
 * and allows iterative refinement with modified parameters.
 *
 * <p>Features:
 * <ul>
 *   <li>Image selection dropdowns with refresh capability</li>
 *   <li>ICP parameter configuration</li>
 *   <li>Option to restart from previous transformation</li>
 *   <li>Real-time display of registration results</li>
 * </ul>
 *
 * @author Karl-Heinz Kunzelmann
 */
public class Match3DControlPanel extends PlugInFrame implements ActionListener, ItemListener {

    private static final long serialVersionUID = 1L;

    // Reference to the main plugin
    private final Match3d_withFiducialMarkersAndICPv2_1 plugin;

    // Image selection
    private Choice sourceChoice;
    private Choice targetChoice;

    // ICP Parameters
    private Choice algorithmChoice;
    private Choice rotationChoice;
    private Choice schemeChoice;
    private TextField clampField;
    private TextField sdField;
    private TextField clipField;
    private TextField sparseField;
    private TextField minPointsField;

    // Options
    private Checkbox useMaskCheckbox;
    private Checkbox saveMatrixCheckbox;
    private Checkbox usePreviousCheckbox;
    private Label previousStatusLabel;

    // Interpolation
    private Choice interpolationChoice;

    // Buttons
    private Button runButton;
    private Button refreshButton;
    private Button closeButton;

    // Results display
    private Label txLabel;
    private Label tyLabel;
    private Label tzLabel;
    private Label rxLabel;
    private Label ryLabel;
    private Label rzLabel;
    private Label icpStepsLabel;
    private Label finalErrorLabel;
    private Label validPointsLabel;

    // State
    private double[][] previousTransformationMatrix = null;
    private int[] imageIDs;
    private String[] imageTitles;

    // ICP scheme names
    private static final String[] SCHEMES = {
        "refine_clamp",
        "refine_sd",
        "refine_clip",
        "refine_sparse",
        "refine_unique"
    };

    // Interpolation method names
    private static final String[] INTERPOLATION_METHODS = {
        "nearest neighbor",
        "bilinear",
        "bicubic",
        "bicubic (Bob Dougherty)"
    };

    // Default values
    private static final int DEFAULT_SCHEME = 1;  // refine_sd
    private static final int DEFAULT_INTERPOLATION = 1;  // bilinear
    private static final double DEFAULT_CLAMP = 3.0;
    private static final double DEFAULT_SD = 2.5;
    private static final double DEFAULT_CLIP = 0.90;
    private static final double DEFAULT_SPARSE = 0.50;
    private static final int DEFAULT_MIN_POINTS = 800;

    /**
     * Creates a new control panel for Match3D registration.
     *
     * @param plugin reference to the main plugin instance
     */
    public Match3DControlPanel(Match3d_withFiducialMarkersAndICPv2_1 plugin) {
        super("Match3D Control Panel");
        this.plugin = plugin;

        setupUI();
        refreshImageList();

        // Position window
        pack();
        GUI.center(this);
    }

    private void setupUI() {
        setLayout(new BorderLayout(5, 5));

        // Main panel with GridBagLayout for flexible layout
        Panel mainPanel = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 5, 2, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        // === Image Selection Section ===
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(createSectionLabel("Image Selection"), gbc);
        row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Source (Image 1):"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        sourceChoice = new Choice();
        mainPanel.add(sourceChoice, gbc);
        row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Target (Image 2):"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        targetChoice = new Choice();
        mainPanel.add(targetChoice, gbc);
        row++;

        // === ICP Parameters Section ===
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 3;
        mainPanel.add(createSectionLabel("ICP Parameters"), gbc);
        row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Algorithm:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        algorithmChoice = new Choice();
        for (String name : ICPAlgorithmType.getDisplayNames()) {
            algorithmChoice.add(name);
        }
        algorithmChoice.select(0);  // Default: Point-to-Point
        algorithmChoice.addItemListener(this);
        mainPanel.add(algorithmChoice, gbc);
        row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Rotation:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        rotationChoice = new Choice();
        for (String name : RotationRepresentation.getDisplayNames()) {
            rotationChoice.add(name);
        }
        rotationChoice.select(1);  // Default: Quaternion (recommended)
        rotationChoice.setEnabled(false);  // Only enabled for Point-to-Plane
        mainPanel.add(rotationChoice, gbc);
        row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Scheme:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        schemeChoice = new Choice();
        for (String scheme : SCHEMES) {
            schemeChoice.add(scheme);
        }
        schemeChoice.select(DEFAULT_SCHEME);
        mainPanel.add(schemeChoice, gbc);
        row++;

        // Parameter fields in 2 columns
        gbc.gridwidth = 1;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Clamp (median mult):"), gbc);
        gbc.gridx = 1;
        clampField = new TextField(String.valueOf(DEFAULT_CLAMP), 6);
        mainPanel.add(clampField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("SD (std dev mult):"), gbc);
        gbc.gridx = 1;
        sdField = new TextField(String.valueOf(DEFAULT_SD), 6);
        mainPanel.add(sdField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Clip (percentile):"), gbc);
        gbc.gridx = 1;
        clipField = new TextField(String.valueOf(DEFAULT_CLIP), 6);
        mainPanel.add(clipField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Sparse (rate):"), gbc);
        gbc.gridx = 1;
        sparseField = new TextField(String.valueOf(DEFAULT_SPARSE), 6);
        mainPanel.add(sparseField, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Min valid points:"), gbc);
        gbc.gridx = 1;
        minPointsField = new TextField(String.valueOf(DEFAULT_MIN_POINTS), 6);
        mainPanel.add(minPointsField, gbc);
        row++;

        // === Options Section ===
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 3;
        mainPanel.add(createSectionLabel("Options"), gbc);
        row++;

        gbc.gridwidth = 2;
        gbc.gridx = 0; gbc.gridy = row;
        useMaskCheckbox = new Checkbox("Use ROI mask (if available)", true);
        mainPanel.add(useMaskCheckbox, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        saveMatrixCheckbox = new Checkbox("Save transformation matrix", false);
        mainPanel.add(saveMatrixCheckbox, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        usePreviousCheckbox = new Checkbox("Restart with previous transformation", true);
        usePreviousCheckbox.setEnabled(false);  // Disabled until we have a previous result
        mainPanel.add(usePreviousCheckbox, gbc);
        gbc.gridx = 2;
        gbc.gridwidth = 1;
        previousStatusLabel = new Label("(none yet)");
        previousStatusLabel.setForeground(Color.GRAY);
        mainPanel.add(previousStatusLabel, gbc);
        row++;

        // Interpolation
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Interpolation:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        interpolationChoice = new Choice();
        for (String method : INTERPOLATION_METHODS) {
            interpolationChoice.add(method);
        }
        interpolationChoice.select(DEFAULT_INTERPOLATION);
        mainPanel.add(interpolationChoice, gbc);
        row++;

        // === Results Section ===
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 3;
        mainPanel.add(createSectionLabel("Results"), gbc);
        row++;

        // Translation
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Translation:"), gbc);
        gbc.gridx = 1;
        Panel transPanel = new Panel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        txLabel = new Label("X: ---      ");
        tyLabel = new Label("Y: ---      ");
        tzLabel = new Label("Z: ---      ");
        transPanel.add(txLabel);
        transPanel.add(tyLabel);
        transPanel.add(tzLabel);
        gbc.gridwidth = 2;
        mainPanel.add(transPanel, gbc);
        row++;

        // Rotation
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Rotation (deg):"), gbc);
        gbc.gridx = 1;
        Panel rotPanel = new Panel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        rxLabel = new Label("Rx: ---    ");
        ryLabel = new Label("Ry: ---    ");
        rzLabel = new Label("Rz: ---    ");
        rotPanel.add(rxLabel);
        rotPanel.add(ryLabel);
        rotPanel.add(rzLabel);
        gbc.gridwidth = 2;
        mainPanel.add(rotPanel, gbc);
        row++;

        // ICP statistics
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("ICP Steps:"), gbc);
        gbc.gridx = 1;
        icpStepsLabel = new Label("---");
        mainPanel.add(icpStepsLabel, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Final Error:"), gbc);
        gbc.gridx = 1;
        finalErrorLabel = new Label("---");
        mainPanel.add(finalErrorLabel, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row;
        mainPanel.add(new Label("Valid Points:"), gbc);
        gbc.gridx = 1;
        validPointsLabel = new Label("---");
        mainPanel.add(validPointsLabel, gbc);
        row++;

        add(mainPanel, BorderLayout.CENTER);

        // === Button Panel ===
        Panel buttonPanel = new Panel(new FlowLayout(FlowLayout.CENTER, 10, 5));

        runButton = new Button("Run Registration");
        runButton.addActionListener(this);
        buttonPanel.add(runButton);

        refreshButton = new Button("Refresh Images");
        refreshButton.addActionListener(this);
        buttonPanel.add(refreshButton);

        closeButton = new Button("Close");
        closeButton.addActionListener(this);
        buttonPanel.add(closeButton);

        add(buttonPanel, BorderLayout.SOUTH);

        // Add window listener for proper cleanup
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                close();
            }
        });
    }

    private Label createSectionLabel(String text) {
        Label label = new Label("--- " + text + " ---");
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        return label;
    }

    /**
     * Refreshes the list of available images.
     */
    public void refreshImageList() {
        int[] wList = WindowManager.getIDList();

        if (wList == null || wList.length < 2) {
            sourceChoice.removeAll();
            targetChoice.removeAll();
            sourceChoice.add("(no images)");
            targetChoice.add("(no images)");
            runButton.setEnabled(false);
            return;
        }

        // Store current selections if any
        String prevSource = sourceChoice.getItemCount() > 0 ? sourceChoice.getSelectedItem() : null;
        String prevTarget = targetChoice.getItemCount() > 0 ? targetChoice.getSelectedItem() : null;

        // Update list
        imageIDs = wList;
        imageTitles = new String[wList.length];

        sourceChoice.removeAll();
        targetChoice.removeAll();

        for (int i = 0; i < wList.length; i++) {
            ImagePlus imp = WindowManager.getImage(wList[i]);
            if (imp != null) {
                imageTitles[i] = imp.getTitle();
            } else {
                imageTitles[i] = "(unknown)";
            }
            sourceChoice.add(imageTitles[i]);
            targetChoice.add(imageTitles[i]);
        }

        // Restore selections if possible
        if (prevSource != null) {
            for (int i = 0; i < imageTitles.length; i++) {
                if (imageTitles[i].equals(prevSource)) {
                    sourceChoice.select(i);
                    break;
                }
            }
        }
        if (prevTarget != null) {
            for (int i = 0; i < imageTitles.length; i++) {
                if (imageTitles[i].equals(prevTarget)) {
                    targetChoice.select(i);
                    break;
                }
            }
        }

        // Set different defaults if same image is selected
        if (sourceChoice.getSelectedIndex() == targetChoice.getSelectedIndex() && wList.length > 1) {
            targetChoice.select(1);
        }

        runButton.setEnabled(true);
        updateMaskInfo();
    }

    private void updateMaskInfo() {
        // Check mask availability for selected images
        if (imageIDs == null || imageIDs.length == 0) return;

        int srcIdx = sourceChoice.getSelectedIndex();
        int tgtIdx = targetChoice.getSelectedIndex();

        if (srcIdx >= 0 && srcIdx < imageIDs.length && tgtIdx >= 0 && tgtIdx < imageIDs.length) {
            ImagePlus srcImp = WindowManager.getImage(imageIDs[srcIdx]);
            ImagePlus tgtImp = WindowManager.getImage(imageIDs[tgtIdx]);

            boolean hasMask = false;
            if (srcImp != null && MaskStore.hasMask(srcImp)) hasMask = true;
            if (tgtImp != null && MaskStore.hasMask(tgtImp)) hasMask = true;

            useMaskCheckbox.setEnabled(hasMask);
            if (!hasMask) {
                useMaskCheckbox.setState(false);
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object source = e.getSource();

        if (source == runButton) {
            runRegistration();
        } else if (source == refreshButton) {
            refreshImageList();
        } else if (source == closeButton) {
            close();
        }
    }

    @Override
    public void itemStateChanged(ItemEvent e) {
        updateMaskInfo();
        updateRotationChoiceState();
    }

    /**
     * Enables rotation representation choice only when Point-to-Plane algorithm is selected.
     */
    private void updateRotationChoiceState() {
        if (algorithmChoice != null && rotationChoice != null) {
            int algIdx = algorithmChoice.getSelectedIndex();
            // Point-to-Plane is index 1
            boolean isPointToPlane = (algIdx == 1);
            rotationChoice.setEnabled(isPointToPlane);
        }
    }

    /**
     * Runs the registration with current parameters.
     */
    private void runRegistration() {
        // Validate inputs
        if (imageIDs == null || imageIDs.length < 2) {
            IJ.error("At least two images are required");
            return;
        }

        int srcIdx = sourceChoice.getSelectedIndex();
        int tgtIdx = targetChoice.getSelectedIndex();

        ImagePlus sourceImage = WindowManager.getImage(imageIDs[srcIdx]);
        ImagePlus targetImage = WindowManager.getImage(imageIDs[tgtIdx]);

        if (sourceImage == null || targetImage == null) {
            IJ.error("Selected images are no longer available. Click 'Refresh Images'.");
            refreshImageList();
            return;
        }

        // Parse ICP parameters
        double clampPar, sdPar, clipPar, sparsePar;
        int minPoints;
        try {
            clampPar = Double.parseDouble(clampField.getText().trim());
            sdPar = Double.parseDouble(sdField.getText().trim());
            clipPar = Double.parseDouble(clipField.getText().trim());
            sparsePar = Double.parseDouble(sparseField.getText().trim());
            minPoints = Integer.parseInt(minPointsField.getText().trim());
        } catch (NumberFormatException ex) {
            IJ.error("Invalid parameter value: " + ex.getMessage());
            return;
        }

        // Validate ranges
        if (clipPar <= 0 || clipPar > 1) clipPar = DEFAULT_CLIP;
        if (sparsePar <= 0 || sparsePar > 1) sparsePar = DEFAULT_SPARSE;
        if (minPoints < 3) minPoints = 3;

        // Build parameters
        int schemeIdx = schemeChoice.getSelectedIndex();
        boolean refineClamp = (schemeIdx == 0);
        boolean refineSd = (schemeIdx == 1);
        boolean refineClip = (schemeIdx == 2);
        boolean refineSparse = (schemeIdx == 3);
        boolean refineUnique = (schemeIdx == 4);

        // Get selected algorithm type
        ICPAlgorithmType algorithmType = ICPAlgorithmType.values()[algorithmChoice.getSelectedIndex()];

        // Get selected rotation representation (only relevant for Point-to-Plane)
        RotationRepresentation rotationRep = RotationRepresentation.values()[rotationChoice.getSelectedIndex()];

        ParameterICP params = new ParameterICP(
            refineClamp, clampPar,
            refineSd, sdPar,
            refineClip, clipPar,
            refineSparse, sparsePar,
            refineUnique, minPoints,
            algorithmType,
            rotationRep
        );

        int interpolMethod = interpolationChoice.getSelectedIndex();
        boolean useMask = useMaskCheckbox.getState();
        boolean saveMatrix = saveMatrixCheckbox.getState();

        // Check if we should use previous transformation
        double[][] initialTransform = null;
        IJ.log("--- Starting Registration ---");
        IJ.log("Previous transformation available: " + (previousTransformationMatrix != null));
        IJ.log("Checkbox enabled: " + usePreviousCheckbox.isEnabled());
        IJ.log("Checkbox checked: " + usePreviousCheckbox.getState());

        if (usePreviousCheckbox.getState() && usePreviousCheckbox.isEnabled()
            && previousTransformationMatrix != null) {
            initialTransform = TransformationUtils.copyMatrix(previousTransformationMatrix);
            IJ.log(">>> Using previous transformation as starting point for ICP");
            IJ.log("Previous matrix:");
            IJ.log(TransformationUtils.matrixToString(initialTransform));
        } else {
            IJ.log(">>> Computing fresh transformation from fiducial markers");
        }

        // Disable button during registration
        runButton.setEnabled(false);
        runButton.setLabel("Running...");

        try {
            // Run registration
            RegistrationResult result = plugin.performRegistration(
                sourceImage, targetImage,
                params, interpolMethod,
                useMask, saveMatrix,
                initialTransform
            );

            // Update display
            if (result.isSuccess()) {
                updateResultsDisplay(result);
                previousTransformationMatrix = result.getTransformationMatrix();

                // Enable checkbox and update UI
                usePreviousCheckbox.setEnabled(true);
                previousStatusLabel.setText("(ready)");
                previousStatusLabel.setForeground(new Color(0, 128, 0));  // Green

                IJ.log("Registration successful");
                IJ.log(result.toString());
                IJ.log("Transformation matrix stored for next run");
            } else {
                IJ.error("Registration failed: " + result.getErrorMessage());
                clearResultsDisplay();
            }
        } catch (Exception ex) {
            IJ.error("Registration error: " + ex.getMessage());
            ex.printStackTrace();
            clearResultsDisplay();
        } finally {
            runButton.setEnabled(true);
            runButton.setLabel("Run Registration");
        }
    }

    private void updateResultsDisplay(RegistrationResult result) {
        double[] trans = result.getTranslation();
        double[] angles = result.getEulerAngles();

        txLabel.setText(String.format("X: %.4f", trans[0]));
        tyLabel.setText(String.format("Y: %.4f", trans[1]));
        tzLabel.setText(String.format("Z: %.4f", trans[2]));

        rxLabel.setText(String.format("Rx: %.4f", angles[0]));
        ryLabel.setText(String.format("Ry: %.4f", angles[1]));
        rzLabel.setText(String.format("Rz: %.4f", angles[2]));

        icpStepsLabel.setText(String.valueOf(result.getIcpSteps()));
        finalErrorLabel.setText(String.format("%.6f", result.getFinalError()));
        validPointsLabel.setText(String.valueOf(result.getValidPoints()));
    }

    private void clearResultsDisplay() {
        txLabel.setText("X: ---");
        tyLabel.setText("Y: ---");
        tzLabel.setText("Z: ---");
        rxLabel.setText("Rx: ---");
        ryLabel.setText("Ry: ---");
        rzLabel.setText("Rz: ---");
        icpStepsLabel.setText("---");
        finalErrorLabel.setText("---");
        validPointsLabel.setText("---");
    }

    /**
     * Closes the control panel.
     */
    @Override
    public void close() {
        super.close();
        dispose();
    }
}
