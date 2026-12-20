package dev.rajab.mobiledesk.input

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

/**
 * The pointer pad as a joystick: hold a finger down and push it away from where it went down;
 * the pointer moves that way for as long as it is held, faster the further the finger is pushed,
 * after a small dead zone. In [scrollMode] pushing scrolls the page instead. A tap clicks, and
 * tapping again and holding drags (e.g. to select text) while pushing.
 *
 * Positions are in dp; movement is emitted in page pixels. [tick] moves the pointer once per
 * frame while [isHeld]. Not thread-safe: main thread.
 */
class JoystickGestures(
    private val sensitivity: () -> Float,
    private val buttons: () -> Int,
    /** Vibrations for taps that click, drags starting and each step scrolled. */
    private val feedback: (Haptic) -> Unit = {},
    private val emit: (MouseSample) -> Unit,
) {
    private val detents = ScrollDetents()

    var scrollMode = false

    private var finger: Long? = null
    private var originX = 0f
    private var originY = 0f
    private var x = 0f
    private var y = 0f
    private var downMs = 0L
    private var travelled = false
    private var lastTapUpMs: Long? = null
    private var dragging = false

    val isHeld: Boolean get() = finger != null

    /** How far the finger is from where it went down, in dp, e.g. to draw the stick. */
    val offsetX: Float get() = if (isHeld) x - originX else 0f
    val offsetY: Float get() = if (isHeld) y - originY else 0f

    fun onDown(id: Long, x: Float, y: Float, timeMs: Long) {
        if (finger != null) return
        finger = id
        originX = x
        originY = y
        this.x = x
        this.y = y
        downMs = timeMs
        travelled = false
        detents.reset()
        val lastTap = lastTapUpMs
        lastTapUpMs = null
        if (lastTap != null && timeMs - lastTap <= TouchpadGestures.DOUBLE_TAP_MS) {
            dragging = true
            feedback(Haptic.DRAG_START)
            emit(sample(timeMs))
        }
    }

    fun onMove(id: Long, x: Float, y: Float) {
        if (id != finger) return
        this.x = x
        this.y = y
        if (hypot(x - originX, y - originY) > DEAD_ZONE_DP) travelled = true
    }

    fun onUp(id: Long, timeMs: Long) {
        if (id != finger) return
        finger = null
        when {
            dragging -> {
                dragging = false
                emit(sample(timeMs))
            }
            !travelled && timeMs - downMs <= TouchpadGestures.TAP_MS -> {
                feedback(Haptic.CLICK)
                emit(sample(timeMs, extraButtons = MotionEvent.BUTTON_PRIMARY))
                emit(sample(timeMs))
                lastTapUpMs = timeMs
            }
        }
    }

    /** Touches were taken away: stop, and release a drag. */
    fun onCancel(timeMs: Long) {
        finger = null
        lastTapUpMs = null
        if (dragging) {
            dragging = false
            emit(sample(timeMs))
        }
    }

    /** Moves (or scrolls) for the [elapsedMs] since the previous frame. */
    fun tick(elapsedMs: Long, timeMs: Long) {
        if (finger == null || elapsedMs <= 0) return
        val maxSpeed = if (scrollMode) MAX_SCROLL_NOTCHES_PER_MS else MAX_SPEED_PX_PER_MS
        val (vx, vy) = velocity(offsetX, offsetY, maxSpeed * sensitivity())
        if (vx == 0f && vy == 0f) return
        val dx = vx * elapsedMs
        val dy = vy * elapsedMs
        // Pushing up scrolls up, whatever the touchpad's scrolling direction.
        emit(if (scrollMode) sample(timeMs, scroll = -dy, sideways = dx) else sample(timeMs, dx, dy))
        if (scrollMode && detents.add(abs(dx) + abs(dy), timeMs)) feedback(Haptic.SCROLL_TICK)
    }

    private fun sample(timeMs: Long, dx: Float = 0f, dy: Float = 0f, scroll: Float = 0f, sideways: Float = 0f, extraButtons: Int = 0) =
        MouseSample(
            relativeX = dx,
            relativeY = dy,
            absoluteX = 0f,
            absoluteY = 0f,
            buttonState = buttons() or (if (dragging) MotionEvent.BUTTON_PRIMARY else 0) or extraButtons,
            verticalScroll = scroll,
            horizontalScroll = sideways,
            eventTimeMs = timeMs,
            hasAbsolute = false,
        )

    companion object {
        const val DEAD_ZONE_DP = 6f

        /** How far the finger goes for full speed. */
        const val FULL_SPEED_DP = 64f
        const val MAX_SPEED_PX_PER_MS = 1.5f
        const val MAX_SCROLL_NOTCHES_PER_MS = 0.025f

        /**
         * The velocity for a finger ([dx], [dy]) dp from where it went down: zero inside the dead
         * zone, then in proportion to the distance past it, up to [maxSpeed] per ms at
         * [FULL_SPEED_DP], in the finger's direction.
         */
        fun velocity(dx: Float, dy: Float, maxSpeed: Float): Pair<Float, Float> {
            val distance = hypot(dx, dy)
            if (distance <= DEAD_ZONE_DP) return 0f to 0f
            val fraction = ((distance - DEAD_ZONE_DP) / (FULL_SPEED_DP - DEAD_ZONE_DP)).coerceAtMost(1f)
            val speed = maxSpeed * fraction
            return dx / distance * speed to dy / distance * speed
        }
    }
}

/**
 * The pointer pad as a trackball: the pointer follows the finger, and a flick sets it rolling on
 * after the finger lifts, slowing down by friction until it stops. Touching stops a rolling ball
 * (without clicking); a tap clicks. In [scrollMode] the ball scrolls the page instead, in the
 * touchpad's scrolling direction, so a flick scrolls on and slows down.
 *
 * Positions are in dp; movement is emitted in page pixels. [tick] rolls the ball once per frame
 * while [isRolling]. Not thread-safe: main thread.
 */
class TrackballGestures(
    private val sensitivity: () -> Float,
    private val buttons: () -> Int,
    private val naturalScroll: () -> Boolean = { true },
    /** Vibrations for taps that click. */
    private val feedback: (Haptic) -> Unit = {},
    private val emit: (MouseSample) -> Unit,
) {
    /** The ball scrolls instead of moving the pointer, from the next touch. */
    var scrollMode = false

    // Whether the current touch, and the roll it flicks, scrolls.
    private var scrolling = false
    private var finger: Long? = null
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var downMs = 0L
    private var lastMoveMs = 0L
    private var travelled = false
    private var stoppedRolling = false

    // Page pixels per ms: the finger's recent speed while touching, the ball's while rolling.
    private var vx = 0f
    private var vy = 0f

    var isRolling = false
        private set

    fun onDown(id: Long, x: Float, y: Float, timeMs: Long) {
        if (finger != null) return
        finger = id
        stoppedRolling = isRolling
        isRolling = false
        scrolling = scrollMode
        vx = 0f
        vy = 0f
        downX = x
        downY = y
        lastX = x
        lastY = y
        downMs = timeMs
        lastMoveMs = timeMs
        travelled = false
    }

    fun onMove(id: Long, x: Float, y: Float, timeMs: Long) {
        if (id != finger) return
        val gain = GAIN_PX_PER_DP * sensitivity()
        val dx = (x - lastX) * gain
        val dy = (y - lastY) * gain
        val elapsedMs = (timeMs - lastMoveMs).coerceAtLeast(1)
        lastX = x
        lastY = y
        lastMoveMs = timeMs
        if (hypot(x - downX, y - downY) > TouchpadGestures.TOUCH_SLOP_DP) travelled = true
        vx += (dx / elapsedMs - vx) * VELOCITY_SMOOTHING
        vy += (dy / elapsedMs - vy) * VELOCITY_SMOOTHING
        if (dx != 0f || dy != 0f) roll(timeMs, dx, dy)
    }

    fun onUp(id: Long, timeMs: Long) {
        if (id != finger) return
        finger = null
        val resting = timeMs - lastMoveMs > REST_MS
        when {
            !travelled && !stoppedRolling && timeMs - downMs <= TouchpadGestures.TAP_MS -> {
                feedback(Haptic.CLICK)
                emit(sample(timeMs, extraButtons = MotionEvent.BUTTON_PRIMARY))
                emit(sample(timeMs))
            }
            travelled && !resting && hypot(vx, vy) >= MIN_FLICK_PX_PER_MS -> {
                val speed = hypot(vx, vy)
                if (speed > MAX_SPEED_PX_PER_MS) {
                    vx = vx / speed * MAX_SPEED_PX_PER_MS
                    vy = vy / speed * MAX_SPEED_PX_PER_MS
                }
                isRolling = true
            }
        }
    }

    /** Stops the ball and forgets the finger, e.g. when the pad's mode changes. */
    fun onCancel() {
        finger = null
        isRolling = false
    }

    /** Rolls on for the [elapsedMs] since the previous frame. */
    fun tick(elapsedMs: Long, timeMs: Long) {
        if (!isRolling || elapsedMs <= 0) return
        roll(timeMs, vx * elapsedMs, vy * elapsedMs)
        val factor = decay(elapsedMs)
        vx *= factor
        vy *= factor
        if (hypot(vx, vy) < STOP_PX_PER_MS) isRolling = false
    }

    /** Moves the pointer by ([dx], [dy]) page pixels, or scrolls as far when [scrolling]. */
    private fun roll(timeMs: Long, dx: Float, dy: Float) {
        if (!scrolling) return emit(sample(timeMs, dx, dy))
        // Natural: the content follows the ball, so rolling down scrolls up.
        val sign = if (naturalScroll()) 1f else -1f
        emit(sample(timeMs, scroll = dy / SCROLL_PX_PER_NOTCH * sign, sideways = -dx / SCROLL_PX_PER_NOTCH * sign))
    }

    private fun sample(timeMs: Long, dx: Float = 0f, dy: Float = 0f, scroll: Float = 0f, sideways: Float = 0f, extraButtons: Int = 0) =
        MouseSample(
            relativeX = dx,
            relativeY = dy,
            absoluteX = 0f,
            absoluteY = 0f,
            buttonState = buttons() or extraButtons,
            verticalScroll = scroll,
            horizontalScroll = sideways,
            eventTimeMs = timeMs,
            hasAbsolute = false,
        )

    companion object {
        const val GAIN_PX_PER_DP = 2f
        const val VELOCITY_SMOOTHING = 0.5f
        const val MIN_FLICK_PX_PER_MS = 0.4f
        const val MAX_SPEED_PX_PER_MS = 8f
        const val STOP_PX_PER_MS = 0.02f

        /** Scrolling: at normal pointer speed, as far per dp of finger as the touchpad scrolls. */
        const val SCROLL_PX_PER_NOTCH = GAIN_PX_PER_DP * TouchpadGestures.SCROLL_DP_PER_NOTCH

        /** A finger still this long before lifting rests the ball rather than flicking it. */
        const val REST_MS = 60L

        /** Friction: the ball loses about 63% of its speed in this time. */
        const val FRICTION_TIME_MS = 350f

        /** What the ball's speed is multiplied by after rolling [elapsedMs]. */
        fun decay(elapsedMs: Long): Float = exp(-elapsedMs / FRICTION_TIME_MS)
    }
}
