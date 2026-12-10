package com.bk.djapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var deckA: DeckPlayer
    private lateinit var deckB: DeckPlayer
    private lateinit var visual: VisualizerView
    private lateinit var bpmText: TextView
    private lateinit var analyzer: BeatAnalyzer
    private lateinit var listView: ListView
    private var songs: List<Song> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deckA = DeckPlayer(this)
        deckB = DeckPlayer(this)
        analyzer = BeatAnalyzer { b, m, h, beat, bpm ->
            runOnUiThread {
                visual.update(b, m, h, beat)
                if (bpm > 0f) bpmText.text = "BPM: " + bpm.toInt()
            }
        }
        buildUi()
        askPermissions()
    }

    private fun askPermissions() {
        val audioPerm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val needed = listOf(audioPerm, Manifest.permission.RECORD_AUDIO).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) loadSongs() else requestPermissions(needed.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        loadSongs()
    }

    private fun loadSongs() {
        songs = try {
            SongScanner.scan(this)
        } catch (e: Exception) {
            emptyList()
        }
        listView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            songs.map { it.title + " - " + it.artist }
        )
        if (songs.isEmpty()) {
            Toast.makeText(this, "No songs found", Toast.LENGTH_LONG).show()
        }
    }

    private fun applyCrossfade(value: Int) {
        val x = value / 100f
        deckA.volume = if (x <= 0.5f) 1f else (1f - x) * 2f
        deckB.volume = if (x >= 0.5f) 1f else x * 2f
    }

    private fun label(text: String): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(0xFFFFFFFF.toInt())
        t.setPadding(16, 4, 16, 4)
        return t
    }

    private fun deckButtons(name: String, deck: DeckPlayer, other: DeckPlayer): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        row.addView(label(name))
        fun btn(text: String, action: () -> Unit) {
            val b = Button(this)
            b.text = text
            b.textSize = 11f
            b.setOnClickListener { action() }
            row.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        btn("PLAY") {
            deck.play()
            analyzer.attach(deck.audioSessionId)
        }
        btn("STOP") { deck.pause() }
        btn("SYNC") { deck.syncTo(other) }
        btn("L4") { deck.loopBeats(4) }
        btn("L8") { deck.loopBeats(8) }
        btn("OFF") { deck.exitLoop() }
        return row
    }

    private fun slider(name: String, start: Int, onChange: (Int) -> Unit): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.addView(label(name))
        val bar = SeekBar(this)
        bar.max = 100
        bar.progress = start
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) onChange(p)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(bar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return box
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(0xFF000000.toInt())

        visual = VisualizerView(this)
        visual.setOnClickListener { visual.nextMode() }
        root.addView(visual, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f))

        bpmText = label("BPM: -- (tap the animation to change it)")
        bpmText.gravity = Gravity.CENTER
        root.addView(bpmText)

        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.VERTICAL
        controls.addView(deckButtons("A", deckA, deckB))
        controls.addView(slider("A speed", 50) { deckA.setSpeed(0.5f + it / 100f) })
        controls.addView(deckButtons("B", deckB, deckA))
        controls.addView(slider("B speed", 50) { deckB.setSpeed(0.5f + it / 100f) })
        controls.addView(slider("Crossfader", 50) { applyCrossfade(it) })
        val bands = listOf("Bass", "Mid", "High")
        for (i in bands.indices) {
            controls.addView(slider("A " + bands[i], 50) { deckA.setEq(i, it) })
            controls.addView(slider("B " + bands[i], 50) { deckB.setEq(i, it) })
        }
        val scroll = ScrollView(this)
        scroll.addView(controls)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f))

        listView = ListView(this)
        listView.setOnItemClickListener { _, _, pos, _ ->
            deckA.load(songs[pos])
            Toast.makeText(this, "Deck A: " + songs[pos].title, Toast.LENGTH_SHORT).show()
        }
        listView.setOnItemLongClickListener { _, _, pos, _ ->
            deckB.load(songs[pos])
            Toast.makeText(this, "Deck B: " + songs[pos].title, Toast.LENGTH_SHORT).show()
            true
        }
        root.addView(listView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f))
        setContentView(root)
    }

    override fun onDestroy() {
        super.onDestroy()
        analyzer.release()
        deckA.release()
        deckB.release()
    }
}
