package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.data.model.AnimationKind
import com.example.data.model.CharacterVisualParams
import com.example.data.model.Sex
import com.example.ui.components.rig.Move
import com.example.ui.components.rig.RigBody
import com.example.ui.components.rig.RigCamera
import com.example.ui.components.rig.RigParams
import com.example.ui.components.rig.SceneColors
import com.example.ui.components.rig.mixColor
import com.example.ui.theme.RankColorZPlus
import kotlinx.coroutines.delay
import kotlin.math.PI

enum class CameraViewAngle(val label: String, val yawRad: Float) {
    FACE("Face", 0.20f),
    PROFIL("Profil", 1.15f),
    DOS("Dos", 3.34f),
}

/** Vue de départ la plus lisible pour chaque mouvement (pompes et squats se voient de profil). */
fun AnimationKind.preferredView(): CameraViewAngle = if (toMove().prefersSideView) CameraViewAngle.PROFIL else CameraViewAngle.FACE

fun AnimationKind.toMove(): Move = when (this) {
    AnimationKind.IDLE_BREATHE -> Move.IDLE
    AnimationKind.SHOULDER_PRESS -> Move.SHOULDER_PRESS
    AnimationKind.LATERAL_RAISE -> Move.LATERAL_RAISE
    AnimationKind.BICEP_CURL -> Move.BICEP_CURL
    AnimationKind.TRICEP_EXTENSION -> Move.TRICEP_EXTENSION
    AnimationKind.SQUAT -> Move.SQUAT
    AnimationKind.JUMPING_JACK -> Move.JUMPING_JACK
    AnimationKind.CALF_RAISE -> Move.CALF_RAISE
    AnimationKind.PUSHUP -> Move.PUSHUP
    AnimationKind.PULLUP -> Move.PULLUP
    AnimationKind.DIP -> Move.DIP
    AnimationKind.PLANK -> Move.PLANK
    AnimationKind.ROWING -> Move.ROW
    AnimationKind.LUNGE -> Move.LUNGE
    AnimationKind.BENCH_PRESS -> Move.BENCH_PRESS
    AnimationKind.DEADLIFT -> Move.DEADLIFT
    AnimationKind.HIP_THRUST -> Move.HIP_THRUST
    AnimationKind.CRUNCH -> Move.CRUNCH
}

@Composable
fun Character3DView(
    params: CharacterVisualParams,
    animation: AnimationKind = AnimationKind.IDLE_BREATHE,
    cameraAngle: CameraViewAngle = CameraViewAngle.FACE,
    reduceMotion: Boolean = false,
    economy30Fps: Boolean = false,
    interactiveOrbit: Boolean = true,
    atGym: Boolean = true,
    floorBase: Color = Color(0xFF2A2A2D),
    modifier: Modifier = Modifier,
) {
    var yawOffset by remember(cameraAngle) { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animation, reduceMotion, economy30Fps) {
        if (reduceMotion) {
            phase = 2.3f
            return@LaunchedEffect
        }
        val frameDelayMs = if (economy30Fps) 33L else 16L
        val step = if (economy30Fps) 0.055f else 0.028f
        while (true) {
            phase = (phase + step) % (2f * PI.toFloat())
            delay(frameDelayMs)
        }
    }

    val dragModifier = if (interactiveOrbit) {
        Modifier.pointerInput(cameraAngle) {
            detectHorizontalDragGestures { change, dragAmount ->
                change.consume()
                yawOffset += dragAmount * 0.012f
            }
        }
    } else {
        Modifier
    }

    val move = animation.toMove()
    val rig = remember(params) {
        RigParams(
            female = params.sex == Sex.FEMME,
            age = params.age,
            heightCm = params.heightCm,
            weightKg = params.weightKg,
            morph = params.morphotype.ordinal,
            muscleStage = params.muscleStage,
            skin = params.skinColor.toArgb(),
            outfit = params.outfitColor.toArgb(),
            shoeAccent = params.shoeAccentColor.toArgb(),
        )
    }
    val sceneColors = remember(floorBase) {
        val base = floorBase.toArgb()
        SceneColors(
            floor = mixColor(base, 0xFF000000.toInt(), 0.25f),
            shadow = mixColor(base, 0xFF000000.toInt(), 0.55f),
            gear = 0xFF8C8C92.toInt(),
            plate = 0xFF2E2E33.toInt(),
        )
    }
    val fitPts = remember(rig, move, atGym) { RigBody.fitPoints(rig, move, atGym) }
    val path = remember { Path() }

    Canvas(modifier = modifier.then(dragModifier)) {
        val yaw = cameraAngle.yawRad + yawOffset
        val pitch = 0.10f
        val w = size.width
        val h = size.height
        val fit = RigCamera.fit(fitPts, yaw, pitch, w, h)
        val tris = RigBody.mesh(rig, move, RigBody.phaseToS(phase), atGym, sceneColors)
        val projected = RigCamera.project(tris, yaw, pitch, w, h, fit)
        for (t in projected) {
            path.reset()
            path.moveTo(t.x1, t.y1)
            path.lineTo(t.x2, t.y2)
            path.lineTo(t.x3, t.y3)
            path.close()
            drawPath(path, color = Color(t.color))
            // Fin liseré de la même teinte : supprime les jointures visibles entre facettes
            drawPath(path, color = Color(t.color), style = Stroke(width = 0.8f))
        }
        if (params.hasGoldAura) {
            drawCircle(
                color = RankColorZPlus.copy(alpha = 0.45f),
                radius = minOf(w, h) * 0.46f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = 3.dp.toPx()),
            )
        }
    }
}
