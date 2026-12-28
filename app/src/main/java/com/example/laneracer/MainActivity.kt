package com.example.laneracer

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), GameView.GameListener {

    private lateinit var gameView: GameView
    private lateinit var tvScore: TextView
    private lateinit var tvBest: TextView
    private lateinit var tvSpeed: TextView
    private lateinit var overlayPanel: LinearLayout
    private lateinit var tvOverlayTitle: TextView
    private lateinit var tvOverlaySub: TextView
    private lateinit var btnPlay: Button

    private var bestScore = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        tvScore = findViewById(R.id.tvScore)
        tvBest = findViewById(R.id.tvBest)
        tvSpeed = findViewById(R.id.tvSpeed)
        overlayPanel = findViewById(R.id.overlayPanel)
        tvOverlayTitle = findViewById(R.id.tvOverlayTitle)
        tvOverlaySub = findViewById(R.id.tvOverlaySub)
        btnPlay = findViewById(R.id.btnPlay)

        val prefs = getSharedPreferences("lane_racer", Context.MODE_PRIVATE)
        bestScore = prefs.getInt("best_score", 0)
        tvBest.text = "Best: $bestScore"

        gameView.listener = this

        findViewById<Button>(R.id.btnLeft).setOnClickListener {
            gameView.moveLeft()
        }
        findViewById<Button>(R.id.btnRight).setOnClickListener {
            gameView.moveRight()
        }
        btnPlay.setOnClickListener {
            overlayPanel.visibility = View.GONE
            gameView.startGame()
        }
    }

    override fun onScoreChanged(score: Int, speedLevel: Int) {
        tvScore.text = "Score: $score"
        tvSpeed.text = "Speed: ${speedLevel}x"
        if (score > bestScore) {
            bestScore = score
            tvBest.text = "Best: $bestScore"
        }
    }

    override fun onGameOver(finalScore: Int) {
        val prefs = getSharedPreferences("lane_racer", Context.MODE_PRIVATE)
        if (finalScore >= bestScore) {
            bestScore = finalScore
            prefs.edit().putInt("best_score", bestScore).apply()
        }
        tvBest.text = "Best: $bestScore"
        tvOverlayTitle.text = "GAME OVER"
        tvOverlaySub.text = "Score: $finalScore  •  Best: $bestScore"
        btnPlay.text = "PLAY AGAIN"
        overlayPanel.visibility = View.VISIBLE
    }
}
