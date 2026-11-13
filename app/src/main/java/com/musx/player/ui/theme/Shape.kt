package com.musx.player.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.musx.player.ui.component.ContinuousCornerShape

@Immutable
data class MusxShapes(
    val xs: CornerBasedShape = ContinuousCornerShape(6.dp),
    val sm: CornerBasedShape = ContinuousCornerShape(10.dp),
    val md: CornerBasedShape = ContinuousCornerShape(14.dp),
    val lg: CornerBasedShape = ContinuousCornerShape(20.dp),
    val xl: CornerBasedShape = ContinuousCornerShape(28.dp),
    val pill: Shape = CircleShape
)
