package com.example.ui.components

import com.example.model.PipeMode
import com.example.model.TrayMode

enum class HelpCategory(val label: String) {
    OVERVIEW("App & Tools"),
    TRAY("Cable Tray (8)"),
    CONDUIT("Conduit (7)"),
    TABLES("Tables & Glossary")
}

data class HelpGuideSection(
    val id: String,
    val category: HelpCategory,
    val title: String,
    val subtitle: String,
    val overview: String,
    val formula: String? = null,
    val steps: List<String>,
    val pitfall: String? = null,
    val targetTrayMode: TrayMode? = null,
    val targetPipeMode: PipeMode? = null
)

data class MultiplierRow(
    val angle: String,
    val multiplier: String,
    val shrinkPerInch: String,
    val commonUse: String
)

data class ShoeSpecRow(
    val size: String,
    val emtDeduct: String,
    val emtGain: String,
    val heavyDeduct: String,
    val necMinRadius: String
)

object HelpCatalog {

    val toolGuides: List<HelpGuideSection> = listOf(
        HelpGuideSection(
            id = "cad_viewport",
            category = HelpCategory.OVERVIEW,
            title = "Interactive CAD Blueprint",
            subtitle = "Inspect cuts, curves, dimensions & flat tape marks",
            overview = "Every calculation renders a live CAD drawing showing exactly where cuts, fold hinges, bender shoe marks, and obstacles land before you cut or bend material.",
            steps = listOf(
                "Switch between Flat Cut / Flat Marks (0%) and Bent (100%), or drag the FOLD / BEND slider to inspect intermediate angles.",
                "Tap Play (▶) to animate the bend smoothly between flat layout and final bent geometry.",
                "Toggle CAD layers below the slider: Dims (witness extension lines), Tape Ruler (flat stick layout marks), and Bender Shoe / Ladder Rungs.",
                "Pinch with two fingers to zoom in up to 4×, drag to pan when zoomed, double-tap to reset, or tap Fullscreen (⛶) for shop-floor viewing."
            ),
            pitfall = "Always check the Tape Ruler layer in Flat (0%) view before marking metal—it shows cumulative distances from the start end."
        ),
        HelpGuideSection(
            id = "phone_level",
            category = HelpCategory.OVERVIEW,
            title = "Phone Level & Angle Guide",
            subtitle = "Use your phone's gravity sensor as a digital protractor & spirit level",
            overview = "Helps beginners hit exact bend angles without guessing. Supports both edge-mounted conduit/tray angle tracking and 2D flat surface leveling.",
            steps = listOf(
                "Tap Level in the top bar or tip strip. It automatically pre-loads your current bend's target angle.",
                "Pipe / Tray Edge mode: rest the flat long side edge of your phone along the straight unbent section of pipe or tray rail.",
                "Tap Zero Here (Tare) to match any existing floor, wall, or strut slope before bending.",
                "Bend steadily until the gauge turns green, displays LOCKED, vibrates, and beeps (within ±0.7° of target).",
                "Flat Bubble mode: lay the phone flat on its back on top of a cable tray, enclosure, or Unistrut rack to level Pitch and Roll simultaneously."
            ),
            pitfall = "If your phone has a thick camera bump, rest the opposite flat edge or place a small spacer block so the frame sits flush."
        ),
        HelpGuideSection(
            id = "cut_list_calibration",
            category = HelpCategory.OVERVIEW,
            title = "Field Cut List & Bender Calibration",
            subtitle = "Save jobsite shots & match your physical bender shoe",
            overview = "Save multiple tray cuts and conduit bends into a persistent on-device checklist, or tune Deduct and Gain to match your exact hand or mechanical bender.",
            steps = listOf(
                "Tap Save to Cut List on any calculation to store dimensions, trade size, and key cut/mark numbers.",
                "Open the Cut List icon in the top bar to check off completed bends, copy a plain-text job summary, or share via SMS/email.",
                "Tap Calibrate Shoe in the Conduit panel if test bends on your physical bender come out slightly long or short, then enter your measured Deduct and Gain."
            )
        ),
        HelpGuideSection(
            id = "units_ladder_check",
            category = HelpCategory.OVERVIEW,
            title = "Metric / Imperial & Ladder Rung Check",
            subtitle = "Dual readouts & rung conflict warnings",
            overview = "Switch seamlessly between Metric (mm) and Imperial (fractional inches to 1/16\") using the MM / IN button in the top bar. Every readout displays both units simultaneously.",
            steps = listOf(
                "In Cable Tray Turn mode, enter your tray's Ladder Rung Pitch (e.g. 230 mm / 9 in or 300 mm / 12 in).",
                "TrayBend warns you if a V-cut edge lands directly on top of a structural rung so you can shift your centerline before cutting."
            )
        )
    )

    val trayGuides: List<HelpGuideSection> = listOf(
        HelpGuideSection(
            id = "tray_turn",
            category = HelpCategory.TRAY,
            title = "Horizontal Turn (V-Cut Miter)",
            subtitle = "Bend a tray left or right in the flat plane",
            overview = "Turns a cable tray horizontally by cutting a V-shaped wedge out of the base and inside rail while keeping the outside rail completely uncut as a structural hinge.",
            formula = "Cut Back d = Width × tan((Angle ÷ Cuts) ÷ 2)   |   Total Opening C = 2 × d   |   Diagonal Cut = Width ÷ cos(θ/2)",
            steps = listOf(
                "Square a centerline across the tray base at your bend location. Identify the Outer Rail (KEEP) and Inner Rail (CUT).",
                "Measure Cut Back (d) backward and forward from the centerline on the inside rail (total gap C = 2d).",
                "Cut straight down through the inner side rail at both outer marks, then cut both diagonal lines across the floor to meet at the uncut outer hinge rail.",
                "For smooth cable radii (>60° or wide trays), choose 2 or 3 Cuts and space centerlines by Center-to-Center (Segment + 2d).",
                "Fold smoothly until cut edges meet flush, then install splice plates and bolts."
            ),
            pitfall = "Never cut through the outer hinge rail—cutting both rails breaks the tray apart and loses structural strength.",
            targetTrayMode = TrayMode.TURN
        ),
        HelpGuideSection(
            id = "tray_offset",
            category = HelpCategory.TRAY,
            title = "Horizontal Offset",
            subtitle = "Shift a tray sideways around a column or obstacle",
            overview = "Uses two equal opposite-direction V-cuts so the tray jogs sideways by a fixed distance and resumes parallel.",
            formula = "Center-to-Center (C-C) = Offset ÷ sin(θ)   |   Run Advance = Offset ÷ tan(θ)",
            steps = listOf(
                "Mark Bend 1 centerline and lay out its V-notch (±d) on the inside rail of the first turn.",
                "Measure Center-to-Center along the tray to mark Bend 2 centerline.",
                "Lay out Bend 2's V-notch (±d) on the OPPOSITE rail so the second bend brings the tray back parallel.",
                "Cut both wedges, fold opposite directions, and bolt splice plates."
            ),
            pitfall = "Cutting both V-notches on the same side rail produces a U-turn instead of a parallel offset.",
            targetTrayMode = TrayMode.OFFSET
        ),
        HelpGuideSection(
            id = "tray_rolling_offset",
            category = HelpCategory.TRAY,
            title = "3D Rolling Offset",
            subtitle = "Simultaneous sideways shift and elevation change",
            overview = "Combines a horizontal shift (H) and vertical rise/drop (V) into one compound 3D bypass.",
            formula = "True 3D Offset = √(H² + V²)   |   C-C = True Offset ÷ sin(θ)   |   Roll Angle = atan2(V, H)",
            steps = listOf(
                "Measure both the Horizontal Offset (H) and Vertical Elevation Change (V).",
                "Use the computed True 3D Offset and Center-to-Center distance between the two bend points.",
                "Account for the compound roll orientation when supporting the elevated section with trapeze hangers."
            ),
            targetTrayMode = TrayMode.ROLLING_OFFSET
        ),
        HelpGuideSection(
            id = "tray_vertical_bend",
            category = HelpCategory.TRAY,
            title = "Vertical Rise / Drop",
            subtitle = "Climb up (Inside) or drop down (Outside)",
            overview = "Uses the tray bottom floor as the uncut hinge and cuts BOTH side rails symmetrically.",
            formula = "Side Rail Cut Back d = Rail Height × tan((Angle ÷ Cuts) ÷ 2)",
            steps = listOf(
                "Measure Side Rail Height (H) accurately—vertical V-cuts depend on rail height, not tray width.",
                "Inside Rise / Dip: cut a ±d V-wedge out of BOTH side rails down to the floor edge, leaving the tray floor intact. Fold upward so the wedges close.",
                "Outside Drop / Hump: make ONE straight vertical cut down both side rails to the floor edge. Folding downward opens the V-gap by 2d—bolt angled splice plates across the open rails."
            ),
            pitfall = "Do not cut through the tray floor; keep the bottom plate continuous so cables remain supported.",
            targetTrayMode = TrayMode.VERTICAL_BEND
        ),
        HelpGuideSection(
            id = "tray_vertical_offset",
            category = HelpCategory.TRAY,
            title = "Vertical Elevation Offset",
            subtitle = "Step up or down over ductwork and resume level",
            overview = "Pairs one Inside Rise V-cut with one Outside Drop single-cut separated by Center-to-Center along both side rails.",
            formula = "C-C = Elevation Offset ÷ sin(θ)   |   Inside Rail Cut Back d = Height × tan(θ/2)",
            steps = listOf(
                "Mark Bend 1 and Bend 2 spaced by Center-to-Center along both side rails.",
                "Cut the Inside V-wedge at the bend curving inward, and make a single straight rail cut at the bend curving outward.",
                "Fold into position and secure both side rails with hinged or angled splice plates."
            ),
            targetTrayMode = TrayMode.VERTICAL_OFFSET
        ),
        HelpGuideSection(
            id = "tray_parallel",
            category = HelpCategory.TRAY,
            title = "Parallel Tray Runs",
            subtitle = "Keep multi-tray racks spaced evenly through turns & offsets",
            overview = "Outer trays travel a larger arc than inner trays. Staggering each tray's bend centerline keeps the air gap uniform.",
            formula = "Pitch = Tray Width + Air Gap   |   Stagger / Tray = Pitch × tan(θ/2)",
            steps = listOf(
                "Lay out Tray 1 (innermost) normally.",
                "Shift each outward tray's bend centerline forward by Stagger / Tray (+) while keeping the same V-cut width (±d).",
                "For parallel offsets, keep the C-C travel distance between Bend 1 and Bend 2 identical on every tray—only stagger the start marks."
            ),
            targetTrayMode = TrayMode.PARALLEL_RUN
        ),
        HelpGuideSection(
            id = "tray_tee_cross",
            category = HelpCategory.TRAY,
            title = "90° Tee & 4-Way Cross Junctions",
            subtitle = "Cut clean branch doorways in main tray rails",
            overview = "Connects a perpendicular branch tray cleanly into a straight main run using fold-out splice tabs.",
            formula = "Opening Width = Branch Width + 2 × Tab Allowance",
            steps = listOf(
                "Mark the branch tray width centered on the main tray side rail (or both rails for a 4-Way Cross).",
                "Mark fold-out splice tab allowances on each side of the opening.",
                "Cut the side rail doorway, fold tabs outward 90°, slide in the branch tray, and bolt securely."
            ),
            targetTrayMode = TrayMode.TEE_CROSS
        ),
        HelpGuideSection(
            id = "tray_reducer",
            category = HelpCategory.TRAY,
            title = "Width Transition Reducer",
            subtitle = "Taper a wider tray down to a narrower tray",
            overview = "Smoothly narrows tray width over a set transition length with Centered, Left Flush, or Right Flush wall alignment.",
            formula = "Diagonal Taper Cut = √(Transition Length² + Side Offset²)",
            steps = listOf(
                "Select Centered for open racks, or Left Flush / Right Flush when one side runs tight along a wall.",
                "Mark the Transition Length (L) and narrow width (W2) at the output end.",
                "Snap chalk lines for the diagonal cut(s), shear the floor taper, and bolt side splice rails."
            ),
            targetTrayMode = TrayMode.REDUCER
        )
    )

    val pipeGuides: List<HelpGuideSection> = listOf(
        HelpGuideSection(
            id = "pipe_stub90",
            category = HelpCategory.CONDUIT,
            title = "90° Stub-Up & Back-to-Back",
            subtitle = "Exact finished stub height & U-shaped back-to-back runs",
            overview = "Hand bender shoes curve conduit along a radius, adding height automatically. Subtracting Deduct places the finished stub at the exact target height.",
            formula = "Arrow Mark = Stub Height − Deduct   |   Back-to-Back Star Mark = Overall Span − Gain",
            steps = listOf(
                "Measure Stub Height minus Deduct (e.g. 5\" for 1/2\" EMT, 6\" for 3/4\" EMT, 8\" for 1\" EMT) from the conduit end.",
                "Align that mark with the cast-in ▲ ARROW on the bender shoe, hook on the foot pedal, and bend until 90° plumb.",
                "For Back-to-Back: hook your tape on the outside back of the 1st 90°, measure Overall Span minus Gain, and align that mark with the ★ STAR on the shoe."
            ),
            pitfall = "If your desired stub is shorter than the bender Deduct, bend a longer stub first and cut the tail down after bending.",
            targetPipeMode = PipeMode.STUB_90
        ),
        HelpGuideSection(
            id = "pipe_offset",
            category = HelpCategory.CONDUIT,
            title = "Two-Bend Pipe Offset",
            subtitle = "Clear walls, edges, or box knockouts cleanly",
            overview = "Two equal opposite bends shift the conduit height while keeping ends parallel. Bending toward an obstacle shortens ('shrinks') the forward reach.",
            formula = "Distance Between Marks (Travel) = Offset × csc(θ)   |   Shrinkage = Offset × tan(θ/2)",
            steps = listOf(
                "If bending toward an obstacle, mark Bend 2 at (Obstacle Distance + Shrinkage) from your reference end.",
                "Measure backward from Mark 2 by Travel (Offset × Multiplier) to place Mark 1.",
                "Place Mark 1 on the ▲ ARROW and bend to your angle (e.g. 30°).",
                "Rotate the conduit exactly 180° in the shoe (check with Phone Level to prevent dog-leg), slide Mark 2 to the ▲ ARROW, and bend the opposite direction."
            ),
            pitfall = "Twisting even a few degrees off 180° between Bend 1 and Bend 2 creates a crooked dog-leg that won't lie flat.",
            targetPipeMode = PipeMode.OFFSET
        ),
        HelpGuideSection(
            id = "pipe_rolling_offset",
            category = HelpCategory.CONDUIT,
            title = "3D Rolling Offset",
            subtitle = "Simultaneous vertical rise & horizontal roll",
            overview = "Uses Pythagoras to find the True 3D diagonal offset, then rolls the bent pipe at the calculated plane angle.",
            formula = "True 3D Offset = √(Rise² + Roll²)   |   Travel = True Offset × csc(θ)   |   Roll Angle = atan2(Roll, Rise)",
            steps = listOf(
                "Enter Vertical Rise, Horizontal Roll, and Bend Angle.",
                "Lay out Mark 1 and Mark 2 using the computed Travel and Shrinkage just like a standard 2-bend offset.",
                "Rotate the finished offset assembly by the Roll Plane Angle so it hits both vertical and horizontal targets."
            ),
            targetPipeMode = PipeMode.ROLLING_OFFSET
        ),
        HelpGuideSection(
            id = "pipe_saddle_3pt",
            category = HelpCategory.CONDUIT,
            title = "3-Point Saddle",
            subtitle = "Hop neatly over a single round pipe or conduit",
            overview = "Uses a center bend (typically 45°) flanked by two equal half-angle outer bends (22.5°) to return straight on the other side.",
            formula = "45° Saddle: Outer Spacing = 2.5 × Height/in, Center Shift = +3/16\" per in   |   60° Saddle: 2.0 × Height/in, +1/4\" per in",
            steps = listOf(
                "Place Center Mark B at (Obstacle Center + Center Shift).",
                "Measure Outer Spacing equally backward (Mark A) and forward (Mark C) from Mark B.",
                "Align Center Mark B on the bender's ▼ RIM / NOTCH (NOT the Arrow) and bend the center angle (45° or 60°).",
                "Flip the conduit 180°, align Mark A on the Arrow (or Rim consistently per bender chart) and bend half-angle (22.5°/30°), then repeat at Mark C."
            ),
            pitfall = "Putting Center Mark B on the Arrow instead of the Rim/Notch shifts the saddle hump off-center from the pipe beneath.",
            targetPipeMode = PipeMode.SADDLE_3PT
        ),
        HelpGuideSection(
            id = "pipe_saddle_4pt",
            category = HelpCategory.CONDUIT,
            title = "4-Point Saddle",
            subtitle = "Square bridge over wide ducts, beams, or trays",
            overview = "Consists of two back-to-back equal offsets separated by a flat top bridge spanning the wide obstacle plus clearance.",
            formula = "Mark B = Obstacle Start − Clearance   |   Top Span B–C = Width + 2 × Clearance   |   Travel = Height × csc(θ)",
            steps = listOf(
                "Mark B and C to frame the obstacle width plus clearance on each side.",
                "Measure outward by Travel from B (to A) and from C (to D), adding Shrinkage toward the starting reference.",
                "Bend A then B as an upward offset, then flip/reverse and bend C then D back down parallel."
            ),
            targetPipeMode = PipeMode.SADDLE_4PT
        ),
        HelpGuideSection(
            id = "pipe_kick90",
            category = HelpCategory.CONDUIT,
            title = "Kick 90°",
            subtitle = "Add a small kick behind a 90° stub to hit knockouts",
            overview = "Lifts or shifts a 90° stub cleanly into an elevated box or wall offset without needing a separate offset.",
            formula = "90° Stub Mark = Stub − Deduct + Kick Shrink   |   Kick Angle = asin(Kick ÷ Leg Distance)",
            steps = listOf(
                "Mark and bend the 90° stub first (remembering to add Kick Shrink to your stub mark).",
                "Measure backward from the back of the 90° by your leg distance and place the Kick mark on the ▲ ARROW.",
                "Bend the small kick angle toward/away from the stub plane as required."
            ),
            targetPipeMode = PipeMode.KICK_90
        ),
        HelpGuideSection(
            id = "pipe_parallel",
            category = HelpCategory.CONDUIT,
            title = "Parallel Conduit Runs (Offsets & Concentric 90s)",
            subtitle = "Keep 2 to 6 conduits aligned around corners & shifts",
            overview = "Concentric 90s expand center-to-center radius by one spacing step per outer pipe; parallel offsets stagger start marks while keeping travel equal.",
            formula = "Offset Stagger = C-C Spacing × tan(θ/2)   |   Concentric 90° Step = +C-C Spacing per conduit",
            steps = listOf(
                "Parallel Offsets: advance every successive pipe's Mark 1 AND Mark 2 forward by Stagger, keeping the Travel distance between Mark 1 and Mark 2 identical.",
                "Concentric 90s: increase each successive outer pipe's Stub/Arrow mark and radius by one Center-to-Center pitch (ensure spacing exceeds outer diameter + clearance)."
            ),
            targetPipeMode = PipeMode.PARALLEL
        )
    )

    val multipliers: List<MultiplierRow> = listOf(
        MultiplierRow("10°", "5.76×", "1/16\" (0.09\")", "Tiny kick / tight box alignment"),
        MultiplierRow("15°", "3.86×", "1/8\" (0.13\")", "Low-profile offset, easy wire pull"),
        MultiplierRow("22.5°", "2.61×", "3/16\" (0.20\")", "Outer bends of 45° 3-Pt saddle"),
        MultiplierRow("30°", "2.00×", "1/4\" (0.27\")", "Most popular field offset (exact 2×)"),
        MultiplierRow("45°", "1.41×", "3/8\" (0.41\")", "Steep tight-clearance offset"),
        MultiplierRow("60°", "1.15×", "9/16\" (0.58\")", "Deep saddle center / steep jog")
    )

    val shoeSpecs: List<ShoeSpecRow> = listOf(
        ShoeSpecRow("1/2\" (16mm)", "5\"", "2-3/16\"", "6\" (IMC/RMC)", "4\""),
        ShoeSpecRow("3/4\" (21mm)", "6\"", "2-3/4\"", "8\" (IMC/RMC)", "4-1/2\""),
        ShoeSpecRow("1\" (27mm)", "8\"", "3-7/8\"", "11\" (IMC/RMC)", "5-3/4\""),
        ShoeSpecRow("1-1/4\" (35mm)", "11\"", "5\"", "13\" (Mech/Hyd)", "7-1/4\""),
        ShoeSpecRow("1-1/2\" (41mm)", "13\"", "6\"", "15\" (Power/Hyd)", "8-1/4\""),
        ShoeSpecRow("2\" (53mm)", "16\"", "7-1/2\"", "18\" (Power/Hyd)", "9-1/2\"")
    )

    val glossaryTerms: List<Pair<String, String>> = listOf(
        "Deduct (Take-Up)" to "Inches consumed by the bender shoe radius when curving a 90° bend. Subtract Deduct from your wanted stub height before marking.",
        "Gain" to "Length saved because a curved 90° arc is shorter than two straight square legs meeting at a corner. Subtract Gain on back-to-back 90s.",
        "Shrinkage" to "Forward length lost along a wall when conduit bends upward/sideways for an offset. Add Shrinkage when measuring toward an obstacle.",
        "Multiplier (Cosecant)" to "Factor (1 / sin θ) multiplied by offset height to find center-to-center distance between bends (e.g., 30° = 2.0×).",
        "Arrow / Star / Rim" to "Shoe alignment marks: ▲ Arrow starts stubs & offsets; ★ Star aligns the back of a 1st 90° for back-to-back bends; ▼ Rim/Notch marks 3-point saddle centers.",
        "Dog-Leg" to "A twisted offset that sits crooked off the wall because the pipe rotated off 180° between Bend 1 and Bend 2.",
        "Springback" to "Slight elastic un-bending after releasing the shoe handle—especially noticeable (1–2°) on heavy-wall IMC and RMC steel conduit.",
        "Hinge Rail & Cut Back (±)" to "In cable tray miters, Cut Back (±d) is measured both ways from centerline on the cut rail; the opposite outer rail stays uncut as the hinge."
    )

    val conduitTypesSummary: List<Pair<String, String>> = listOf(
        "EMT (Thin-Wall)" to "Standard Electrical Metallic Tubing. Hand-bend 1/2\" through 1-1/4\" on matching EMT Benfield shoes.",
        "IMC (Int. Metal)" to "Heavier threaded steel wall. Use an IMC/Rigid shoe (or next-size-up EMT shoe up to 1\"); allow ~1–2° springback; use mechanical/hydraulic benders for 1-1/4\"+.",
        "RMC (Rigid Steel)" to "Thickest galvanized rigid conduit. Requires rigid/power/hydraulic benders with larger deducts and springback compensation.",
        "PVC (Sch 40 / 80)" to "Heat evenly with a PVC heat blanket or hot box, insert bending plugs on 1-1/4\"+ to prevent oval collapse, and cool with a wet sponge to lock the bend."
    )
}
