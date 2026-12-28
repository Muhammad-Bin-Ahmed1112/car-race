package com.example.laneracer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface GameListener {
        fun onScoreChanged(score: Int, speedLevel: Int)
        fun onGameOver(finalScore: Int)
    }

    private data class RoadItem(
        var lane: Int,
        var y: Float,
        val isCoin: Boolean,
        val color: Int
    )

    var listener: GameListener? = null

    private val laneCount = 3
    private var roadLeft = 0f
    private var roadRight = 0f
    private var roadWidth = 0f
    private var laneWidth = 0f
    private var carWidth = 0f
    private var carHeight = 0f
    private var playerY = 0f

    private var playerLane = 1
    private var playerX = 0f
    private var targetX = 0f

    private var running = false
    private var score = 0
    private var speed = 0f
    private var baseSpeed = 0f
    private var dashOffset = 0f
    private var spawnTimer = 0f
    private var lastTime = 0L

    private val items = mutableListOf<RoadItem>()
    private val rect = RectF()
    private val enemyColors = intArrayOf(
        Color.parseColor("#3B82F6"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#A855F7"),
        Color.parseColor("#14B8A6")
    )

    private val paintGrass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14532D") }
    private val paintShoulder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569") }
    private val paintRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
    private val paintDash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1") }
    private val paintCar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintWindow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BAE6FD") }
    private val paintWheel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
    private val paintCoin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") }
    private val paintCoinInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAB308") }
    private val paintLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF08A") }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Scale road and cars safely inside actual canvas bounds
        roadWidth = w * 0.80f
        roadLeft = (w - roadWidth) / 2f
        roadRight = roadLeft + roadWidth
        laneWidth = roadWidth / laneCount

        carWidth = min(laneWidth * 0.56f, h * 0.11f)
        carHeight = carWidth * 1.65f
        playerY = h - carHeight - (h * 0.05f)
        baseSpeed = h * 0.52f

        targetX = laneCenterX(playerLane)
        playerX = targetX
    }

    private fun laneCenterX(lane: Int): Float = roadLeft + laneWidth * lane + laneWidth / 2f

    fun startGame() {
        items.clear()
        score = 0
        playerLane = 1
        targetX = laneCenterX(playerLane)
        playerX = targetX
        speed = baseSpeed
        spawnTimer = 0.6f
        lastTime = System.nanoTime()
        running = true
        listener?.onScoreChanged(score, 1)
        invalidate()
    }

    fun moveLeft() {
        if (!running) return
        if (playerLane > 0) {
            playerLane--
            targetX = laneCenterX(playerLane)
        }
    }

    fun moveRight() {
        if (!running) return
        if (playerLane < laneCount - 1) {
            playerLane++
            targetX = laneCenterX(playerLane)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN && running) {
            if (event.x < width / 2f) moveLeft() else moveRight()
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Update simulation when running
        if (running) {
            val now = System.nanoTime()
            val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastTime = now
            update(dt, h)
        }

        // Background grass
        canvas.drawRect(0f, 0f, w, h, paintGrass)

        // Road shoulders
        val shoulderW = (roadWidth * 0.03f).coerceAtLeast(6f)
        canvas.drawRect(roadLeft - shoulderW, 0f, roadRight + shoulderW, h, paintShoulder)

        // Road asphalt
        canvas.drawRect(roadLeft, 0f, roadRight, h, paintRoad)

        // Lane dashes
        val dashH = h * 0.06f
        val gapH = h * 0.05f
        val step = dashH + gapH
        val lineW = (laneWidth * 0.045f).coerceAtLeast(4f)
        for (i in 1 until laneCount) {
            val lx = roadLeft + laneWidth * i
            var y = (dashOffset % step) - step
            while (y < h) {
                canvas.drawRect(lx - lineW / 2f, y, lx + lineW / 2f, y + dashH, paintDash)
                y += step
            }
        }

        // Draw coins & enemy cars
        for (item in items) {
            val cx = laneCenterX(item.lane)
            if (item.isCoin) {
                val r = carWidth * 0.30f
                canvas.drawCircle(cx, item.y, r, paintCoin)
                canvas.drawCircle(cx, item.y, r * 0.65f, paintCoinInner)
            } else {
                drawCar(canvas, cx, item.y, item.color, facingUp = false)
            }
        }

        // Draw player car
        drawCar(canvas, playerX, playerY + carHeight / 2f, Color.parseColor("#EF4444"), facingUp = true)

        if (running) {
            postInvalidateOnAnimation()
        }
    }

    private fun update(dt: Float, h: Float) {
        // Smooth horizontal slide
        playerX += (targetX - playerX) * (dt * 16f).coerceAtMost(1f)

        dashOffset += speed * dt

        // Progressive speed scaling
        val speedLevel = 1 + (score / 10)
        speed = baseSpeed * (1f + (speedLevel - 1) * 0.14f)

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val isCoin = Random.nextFloat() < 0.32f
            val lane = Random.nextInt(laneCount)
            val color = enemyColors[Random.nextInt(enemyColors.size)]
            val startY = if (isCoin) -carWidth else -carHeight
            items.add(RoadItem(lane, startY, isCoin, color))

            val minInterval = (0.58f - (speedLevel - 1) * 0.04f).coerceAtLeast(0.32f)
            spawnTimer = minInterval + Random.nextFloat() * 0.28f
        }

        val playerRect = RectF(
            playerX - carWidth * 0.42f,
            playerY + carHeight * 0.08f,
            playerX + carWidth * 0.42f,
            playerY + carHeight * 0.92f
        )

        val iterator = items.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            item.y += speed * dt

            val cx = laneCenterX(item.lane)
            if (item.isCoin) {
                val r = carWidth * 0.30f
                val coinRect = RectF(cx - r, item.y - r, cx + r, item.y + r)
                if (RectF.intersects(playerRect, coinRect)) {
                    score += 3
                    listener?.onScoreChanged(score, 1 + (score / 10))
                    iterator.remove()
                    continue
                }
            } else {
                val enemyRect = RectF(
                    cx - carWidth * 0.42f,
                    item.y - carHeight * 0.42f,
                    cx + carWidth * 0.42f,
                    item.y + carHeight * 0.42f
                )
                if (RectF.intersects(playerRect, enemyRect)) {
                    running = false
                    listener?.onGameOver(score)
                    return
                }
            }

            if (item.y - carHeight > h) {
                if (!item.isCoin) {
                    score += 1
                    listener?.onScoreChanged(score, 1 + (score / 10))
                }
                iterator.remove()
            }
        }
    }

    private fun drawCar(canvas: Canvas, cx: Float, cy: Float, bodyColor: Int, facingUp: Boolean) {
        val left = cx - carWidth / 2f
        val right = cx + carWidth / 2f
        val top = cy - carHeight / 2f
        val bottom = cy + carHeight / 2f
        val wheelW = carWidth * 0.14f
        val wheelH = carHeight * 0.18f

        // Wheels
        canvas.drawRect(left - wheelW * 0.35f, top + carHeight * 0.16f, left + wheelW * 0.65f, top + carHeight * 0.16f + wheelH, paintWheel)
        canvas.drawRect(right - wheelW * 0.65f, top + carHeight * 0.16f, right + wheelW * 0.35f, top + carHeight * 0.16f + wheelH, paintWheel)
        canvas.drawRect(left - wheelW * 0.35f, bottom - carHeight * 0.34f, left + wheelW * 0.65f, bottom - carHeight * 0.34f + wheelH, paintWheel)
        canvas.drawRect(right - wheelW * 0.65f, bottom - carHeight * 0.34f, right + wheelW * 0.35f, bottom - carHeight * 0.34f + wheelH, paintWheel)

        // Body
        paintCar.color = bodyColor
        rect.set(left, top, right, bottom)
        canvas.drawRoundRect(rect, carWidth * 0.22f, carWidth * 0.22f, paintCar)

        // Windshield
        val winTop = if (facingUp) top + carHeight * 0.22f else bottom - carHeight * 0.42f
        val winBottom = winTop + carHeight * 0.20f
        rect.set(left + carWidth * 0.16f, winTop, right - carWidth * 0.16f, winBottom)
        canvas.drawRoundRect(rect, carWidth * 0.08f, carWidth * 0.08f, paintWindow)

        // Headlights
        val ly = if (facingUp) top + carHeight * 0.06f else bottom - carHeight * 0.10f
        canvas.drawCircle(left + carWidth * 0.24f, ly, carWidth * 0.08f, paintLight)
        canvas.drawCircle(right - carWidth * 0.24f, ly, carWidth * 0.08f, paintLight)
    }
}
