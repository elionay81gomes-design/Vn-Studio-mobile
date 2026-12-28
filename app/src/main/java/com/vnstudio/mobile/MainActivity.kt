package com.vnstudio.mobile

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private val backgroundColor = Color.rgb(14, 16, 21)
    private val panelColor = Color.rgb(25, 29, 39)
    private val cellColor = Color.rgb(38, 44, 57)
    private val accentColor = Color.rgb(185, 239, 106)
    private val primaryText = Color.rgb(235, 239, 245)
    private val mutedText = Color.rgb(137, 147, 164)

    private var bpm = 110
    private var masterVolume = 0.80f
    private var isPlaying = false
    private var activeTab = "CHANNEL RACK"

    private val channelNames = listOf("KICK", "SNARE", "HI-HAT", "BASS")
    private val channelSteps = Array(4) { BooleanArray(16) }
    private val pianoSteps = Array(12) { BooleanArray(16) }
    private val playlistClips = Array(4) { BooleanArray(8) }
    private val channelVolumes = FloatArray(4) { 0.78f }

    private lateinit var engine: MiniAudioEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC)

        channelSteps[0][0] = true
        channelSteps[0][4] = true
        channelSteps[0][8] = true
        channelSteps[0][12] = true
        channelSteps[1][4] = true
        channelSteps[1][12] = true
        for (step in 0 until 16 step 2) channelSteps[2][step] = true
        channelSteps[3][0] = true
        channelSteps[3][8] = true

        playlistClips[0][0] = true
        playlistClips[1][2] = true

        engine = MiniAudioEngine(
            bpmProvider = { bpm },
            channelPatternProvider = { channelSteps },
            pianoPatternProvider = { pianoSteps },
            channelVolumeProvider = { channelVolumes },
            masterVolumeProvider = { masterVolume }
        )
        render()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun label(
        value: String,
        size: Float = 12f,
        color: Int = primaryText,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun actionButton(
        value: String,
        fill: Int,
        ink: Int = primaryText,
        onTap: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = 12f
            setTextColor(ink)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(fill)
            isClickable = true
            isFocusable = true
            setOnClickListener { onTap() }
        }
    }

    private fun render() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(8))
            setBackgroundColor(backgroundColor)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        brandBlock.addView(label("VN STUDIO", 21f, accentColor, true))
        brandBlock.addView(label("MOBILE WORKSTATION  •  EARLY BUILD", 9f, mutedText))
        header.addView(brandBlock, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(label("PROJECT 01", 10f, mutedText, true))
        page.addView(header)

        val transport = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(7), dp(8), dp(7))
            setBackgroundColor(panelColor)
        }

        val playButton = actionButton(
            if (isPlaying) "■  STOP" else "▶  PLAY",
            accentColor,
            backgroundColor
        ) {
            if (isPlaying) {
                engine.stop()
                isPlaying = false
            } else {
                try {
                    engine.start()
                    isPlaying = true
                } catch (error: Exception) {
                    isPlaying = false
                }
            }
            render()
        }
        transport.addView(playButton, LinearLayout.LayoutParams(dp(88), dp(38)))

        val tempoBlock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val minus = actionButton("−", cellColor) {
            bpm = (bpm - 1).coerceAtLeast(40)
            render()
        }
        val plus = actionButton("+", cellColor) {
            bpm = (bpm + 1).coerceAtMost(240)
            render()
        }
        tempoBlock.addView(minus, LinearLayout.LayoutParams(dp(34), dp(36)))
        val tempoLabel = label(bpm.toString() + " BPM", 13f, primaryText, true).apply {
            gravity = Gravity.CENTER
        }
        tempoBlock.addView(tempoLabel, LinearLayout.LayoutParams(dp(82), dp(36)))
        tempoBlock.addView(plus, LinearLayout.LayoutParams(dp(34), dp(36)))
        val tempoParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        tempoParams.leftMargin = dp(8)
        transport.addView(tempoBlock, tempoParams)
        page.addView(transport, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(8) })

        val tabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val tabNames = listOf("CHANNEL RACK", "PIANO ROLL", "PLAYLIST", "MIXER")
        for (tab in tabNames) {
            val selected = activeTab == tab
            val tabButton = actionButton(
                tab,
                if (selected) accentColor else panelColor,
                if (selected) backgroundColor else mutedText
            ) {
                activeTab = tab
                render()
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)
            )
            params.setMargins(0, dp(8), dp(6), dp(8))
            tabs.addView(tabButton, params)
        }
        tabsScroll.addView(tabs)
        page.addView(tabsScroll)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(5), 0, dp(10))
        }

        when (activeTab) {
            "CHANNEL RACK" -> renderChannelRack(content)
            "PIANO ROLL" -> renderPianoRoll(content)
            "PLAYLIST" -> renderPlaylist(content)
            "MIXER" -> renderMixer(content)
        }

        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val footer = label(
            if (isPlaying) "AUDIO ENGINE  •  RUNNING" else "AUDIO ENGINE  •  READY",
            9f,
            if (isPlaying) accentColor else mutedText,
            true
        )
        footer.gravity = Gravity.CENTER_VERTICAL
        page.addView(footer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(24)
        ))

        setContentView(page)
    }

    private fun sectionHeading(title: String, subtitle: String): LinearLayout {
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(7), 0, dp(12))
        }
        block.addView(label(title, 17f, primaryText, true))
        block.addView(label(subtitle, 10f, mutedText))
        return block
    }

    private fun renderChannelRack(content: LinearLayout) {
        content.addView(sectionHeading(
            "CHANNEL RACK",
            "16-step pattern sequencer  •  Tap a cell to switch it on or off"
        ))

        for (channel in channelNames.indices) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(5), dp(5), dp(5), dp(5))
                setBackgroundColor(panelColor)
            }
            val channelLabel = label(channelNames[channel], 10f, primaryText, true)
            row.addView(channelLabel, LinearLayout.LayoutParams(dp(66), dp(42)))

            val horizontal = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
            }
            val cells = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            for (step in 0 until 16) {
                val enabled = channelSteps[channel][step]
                val cell = actionButton(
                    if (enabled) "●" else "·",
                    if (enabled) accentColor else cellColor,
                    if (enabled) backgroundColor else mutedText
                ) {
                    channelSteps[channel][step] = !channelSteps[channel][step]
                    render()
                }
                cell.textSize = 17f
                val cellParams = LinearLayout.LayoutParams(dp(31), dp(36))
                cellParams.setMargins(dp(2), 0, dp(2), 0)
                cells.addView(cell, cellParams)
            }
            horizontal.addView(cells)
            row.addView(horizontal, LinearLayout.LayoutParams(0, dp(42), 1f))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
            )
            params.bottomMargin = dp(5)
            content.addView(row, params)
        }

        val help = label(
            "Tip: press PLAY to hear the built-in synth pattern. Change the tempo above.",
            10f,
            mutedText
        )
        help.setPadding(dp(3), dp(10), dp(3), dp(4))
        content.addView(help)
    }

    private fun renderPianoRoll(content: LinearLayout) {
        content.addView(sectionHeading(
            "PIANO ROLL",
            "12 notes  •  16 steps  •  Tap cells to create or remove notes"
        ))

        val noteNames = listOf(
            "C4", "C#4", "D4", "D#4", "E4", "F4",
            "F#4", "G4", "G#4", "A4", "A#4", "B4"
        )
        for (note in 11 downTo 0) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(2), dp(4), dp(2))
                setBackgroundColor(if (note % 2 == 0) panelColor else backgroundColor)
            }
            row.addView(label(noteNames[note], 9f, primaryText, true),
                LinearLayout.LayoutParams(dp(42), dp(31)))

            val horizontal = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
            }
            val cells = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (step in 0 until 16) {
                val enabled = pianoSteps[note][step]
                val cell = actionButton(
                    if (enabled) "■" else "",
                    if (enabled) accentColor else cellColor,
                    backgroundColor
                ) {
                    pianoSteps[note][step] = !pianoSteps[note][step]
                    render()
                }
                val params = LinearLayout.LayoutParams(dp(31), dp(27))
                params.setMargins(dp(2), 0, dp(2), 0)
                cells.addView(cell, params)
            }
            horizontal.addView(cells)
            row.addView(horizontal, LinearLayout.LayoutParams(0, dp(31), 1f))
            content.addView(row)
        }

        val help = label(
            "Notes created here are played by the basic synth when the transport runs.",
            10f,
            mutedText
        )
        help.setPadding(dp(3), dp(12), dp(3), dp(5))
        content.addView(help)
    }

    private fun renderPlaylist(content: LinearLayout) {
        content.addView(sectionHeading(
            "PLAYLIST",
            "Arrangement overview  •  Tap a block to activate or deactivate it"
        ))

        val barHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), dp(3), dp(4), dp(6))
        }
        barHeader.addView(View(this), LinearLayout.LayoutParams(dp(70), dp(20)))
        for (bar in 1..8) {
            val number = label(bar.toString(), 9f, mutedText, true)
            number.gravity = Gravity.CENTER
            barHeader.addView(number, LinearLayout.LayoutParams(dp(43), dp(20)))
        }
        content.addView(barHeader)

        for (track in 0 until 4) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(4), dp(4), dp(4))
                setBackgroundColor(panelColor)
            }
            row.addView(label("TRACK " + (track + 1), 9f, primaryText, true),
                LinearLayout.LayoutParams(dp(70), dp(40)))
            for (bar in 0 until 8) {
                val enabled = playlistClips[track][bar]
                val clip = actionButton(
                    if (enabled) "■" else "+",
                    if (enabled) accentColor else cellColor,
                    if (enabled) backgroundColor else mutedText
                ) {
                    playlistClips[track][bar] = !playlistClips[track][bar]
                    render()
                }
                val params = LinearLayout.LayoutParams(dp(39), dp(35))
                params.setMargins(dp(2), 0, dp(2), 0)
                row.addView(clip, params)
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
            )
            params.bottomMargin = dp(5)
            content.addView(row, params)
        }

        val note = label(
            "The Playlist is a visual arrangement prototype. Clip playback and saving are planned next.",
            10f,
            mutedText
        )
        note.setPadding(dp(3), dp(10), dp(3), dp(4))
        content.addView(note)
    }

    private fun renderMixer(content: LinearLayout) {
        content.addView(sectionHeading(
            "MIXER",
            "Four synth channels and a master output  •  Adjust the levels"
        ))

        for (channel in channelNames.indices) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(9), dp(6), dp(9), dp(6))
                setBackgroundColor(panelColor)
            }
            row.addView(label(channelNames[channel], 10f, primaryText, true),
                LinearLayout.LayoutParams(dp(70), dp(38)))

            val valueLabel = label((channelVolumes[channel] * 100).toInt().toString(), 10f, mutedText)
            valueLabel.gravity = Gravity.CENTER
            val seek = SeekBar(this).apply {
                max = 100
                progress = (channelVolumes[channel] * 100).toInt()
                progressTintList = ColorStateList.valueOf(accentColor)
                thumbTintList = ColorStateList.valueOf(accentColor)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        channelVolumes[channel] = progress / 100f
                        valueLabel.text = progress.toString()
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                    override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
                })
            }
            row.addView(seek, LinearLayout.LayoutParams(0, dp(38), 1f))
            row.addView(valueLabel, LinearLayout.LayoutParams(dp(34), dp(38)))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
            )
            params.bottomMargin = dp(5)
            content.addView(row, params)
        }

        val masterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(8), dp(9), dp(8))
            setBackgroundColor(cellColor)
        }
        masterRow.addView(label("MASTER", 10f, accentColor, true),
            LinearLayout.LayoutParams(dp(70), dp(42)))
        val masterValue = label((masterVolume * 100).toInt().toString(), 10f, primaryText)
        masterValue.gravity = Gravity.CENTER
        val masterSeek = SeekBar(this).apply {
            max = 100
            progress = (masterVolume * 100).toInt()
            progressTintList = ColorStateList.valueOf(accentColor)
            thumbTintList = ColorStateList.valueOf(accentColor)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    masterVolume = progress / 100f
                    masterValue.text = progress.toString()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        masterRow.addView(masterSeek, LinearLayout.LayoutParams(0, dp(42), 1f))
        masterRow.addView(masterValue, LinearLayout.LayoutParams(dp(34), dp(42)))
        val masterParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(58)
        )
        masterParams.topMargin = dp(5)
        content.addView(masterRow, masterParams)
    }

    override fun onPause() {
        if (::engine.isInitialized && isPlaying) {
            engine.stop()
            isPlaying = false
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (::engine.isInitialized) engine.stop()
        super.onDestroy()
    }
}
