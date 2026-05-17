package com.nexacall.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ─── SHAPE TOKENS ───────────────────────────────────────────────
val ShapeXs = RoundedCornerShape(4.dp)       // Tags, chips
val ShapeSm = RoundedCornerShape(8.dp)       // Small cards
val ShapeMd = RoundedCornerShape(16.dp)      // List items, control buttons
val ShapeLg = RoundedCornerShape(24.dp)      // Bottom sheets, cards
val ShapeXl = RoundedCornerShape(28.dp)      // Modals, dialogs
val Shape2Xl = RoundedCornerShape(32.dp)     // Large panels
val ShapePill = RoundedCornerShape(9999.dp)  // Full-round pills
// shape-circle uses CircleShape from Compose

// ─── MATERIAL 3 SHAPES ─────────────────────────────────────────
val NexaCallShapes = Shapes(
    extraSmall = ShapeXs,
    small = ShapeSm,
    medium = ShapeMd,
    large = ShapeLg,
    extraLarge = ShapeXl
)
