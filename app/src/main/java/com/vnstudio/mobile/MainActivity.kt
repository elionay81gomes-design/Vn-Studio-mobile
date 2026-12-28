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
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val backgroundColor = Color.rgb(18, 19, 22)
    private val panelColor = Color.rgb(37, 39, 43)
    private val cellColor = Color.rgb(48, 51, 56)
    private val accentColor = Color.rgb(255, 153, 43)
    private val primaryText = Color.rgb(239, 240, 242)
    private val mutedText = Color.rgb(151, 154, 160)

    private var bpm = 110
    private var masterVolume = 0.80f
    private var isPlaying = false
    private var activeTab = "PLAYLIST"
    private var sampleCategory = "ALL"
    private var soundPage = 0
    private var isSongMode = true
    private var previewingSample = ""

    private val channelNames = listOf("KICK", "SNARE", "HI-HAT", "BASS")
    private val channelSteps = Array(4) { BooleanArray(16) }
    private val pianoSteps = Array(12) { BooleanArray(16) }
    private val playlistClips = Array(4) { BooleanArray(8) }
    private val channelVolumes = FloatArray(4) { 0.78f }

    private lateinit var engine: MiniAudioEngine
    private lateinit var samplePlayer: SamplePreviewPlayer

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

        samplePlayer = SamplePreviewPlayer(this)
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

    private fun actionButton(value: String, fill: Int, ink: Int = primaryText, onTap: () -> Unit): TextView {
        return TextView(this).apply {
            text = value
            textSize = 10f
            setTextColor(ink)
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(5), dp(7), dp(5))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(4).toFloat()
                setStroke(dp(1), Color.rgb(64, 67, 72))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { onTap() }
        }
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(4), dp(5), dp(3))
            setBackgroundColor(backgroundColor)
        }

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(4), 0)
            setBackgroundColor(panelColor)
        }
        menu.addView(label("VN", 17f, accentColor, true), LinearLayout.LayoutParams(dp(28), dp(30)))
        menu.addView(label("STUDIO", 11f, primaryText, true), LinearLayout.LayoutParams(dp(60), dp(30)))
        for (name in listOf("FILE", "EDIT", "ADD", "PATTERNS", "VIEW", "OPTIONS", "TOOLS")) {
            menu.addView(actionButton(name, panelColor, mutedText) {
                when (name) {
                    "FILE" -> saveProject()
                    "VIEW" -> { activeTab = "PLAYLIST"; render() }
                    else -> Toast.makeText(this, "$name menu", Toast.LENGTH_SHORT).show()
                }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(27)))
        }
        menu.addView(label("UNTITLED_01", 8f, mutedText, true), LinearLayout.LayoutParams(0, dp(28), 1f))
        menu.addView(actionButton("SAVE", cellColor, accentColor) { saveProject() },
            LinearLayout.LayoutParams(dp(45), dp(26)))
        menu.addView(actionButton("LOAD", cellColor, primaryText) { loadProject() },
            LinearLayout.LayoutParams(dp(45), dp(26)))
        root.addView(menu, LinearLayout.LayoutParams(-1, dp(32)))

        val transport = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
            setBackgroundColor(Color.rgb(29, 31, 35))
        }
        transport.addView(actionButton(if (isPlaying) "Ⅱ" else "▶", accentColor, backgroundColor) {
            if (isPlaying) { engine.stop(); isPlaying = false }
            else try { engine.start(); isPlaying = true }
            catch (_: Exception) { isPlaying = false; Toast.makeText(this, "Audio engine unavailable", Toast.LENGTH_SHORT).show() }
            render()
        }, LinearLayout.LayoutParams(dp(38), dp(32)))
        transport.addView(actionButton("■", cellColor) {
            if (isPlaying) engine.stop()
            isPlaying = false
            render()
        }, LinearLayout.LayoutParams(dp(34), dp(32)))
        transport.addView(actionButton("●", cellColor, Color.rgb(239, 83, 80)) {
            Toast.makeText(this, "Recording will be added in a future build", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(dp(30), dp(32)))

        val tempo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), 0, dp(5), 0)
        }
        tempo.addView(label("BPM", 8f, mutedText, true))
        tempo.addView(actionButton("−", cellColor) { bpm = (bpm - 1).coerceAtLeast(40); render() },
            LinearLayout.LayoutParams(dp(26), dp(29)))
        tempo.addView(label("%03d".format(bpm), 14f, primaryText, true).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(dp(42), dp(29)))
        tempo.addView(actionButton("+", cellColor) { bpm = (bpm + 1).coerceAtMost(240); render() },
            LinearLayout.LayoutParams(dp(26), dp(29)))
        transport.addView(tempo)
        transport.addView(actionButton("4/4", cellColor) {
            Toast.makeText(this, "Time signature 4/4", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(dp(42), dp(29)))
        transport.addView(actionButton(if (isSongMode) "SONG" else "PAT", if (isSongMode) cellColor else accentColor,
            if (isSongMode) primaryText else backgroundColor) { isSongMode = !isSongMode; render() },
            LinearLayout.LayoutParams(dp(48), dp(29)))
        transport.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        transport.addView(label("MASTER", 8f, mutedText, true))
        transport.addView(actionButton("100%", cellColor, accentColor) {
            Toast.makeText(this, "Master volume is in the Mixer", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(dp(52), dp(29)))
        root.addView(transport, LinearLayout.LayoutParams(-1, dp(41)).apply { topMargin = dp(3) })

        val tools = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(panelColor)
        }
        val toolRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        for (tool in listOf("DRAW", "PAINT", "SLIP", "SNAP 1/4", "PATTERN 1", "AUTOMATION", "METRONOME")) {
            toolRow.addView(actionButton(tool, panelColor, if (tool == "DRAW" || tool == "PATTERN 1") accentColor else mutedText) {
                Toast.makeText(this, "$tool tool", Toast.LENGTH_SHORT).show()
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(27)))
        }
        tools.addView(toolRow)
        root.addView(tools, LinearLayout.LayoutParams(-1, dp(30)).apply { topMargin = dp(3) })

        val workspace = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(4), dp(2), 0)
            setBackgroundColor(panelColor)
        }
        val tabs = listOf("PLAYLIST" to "ARR", "CHANNEL RACK" to "RACK",
            "PIANO ROLL" to "PIANO", "MIXER" to "MIX", "SOUNDS" to "BROWSER")
        for ((tab, short) in tabs) {
            nav.addView(actionButton(short, if (activeTab == tab) accentColor else panelColor,
                if (activeTab == tab) backgroundColor else mutedText) {
                activeTab = tab
                soundPage = 0
                render()
            }, LinearLayout.LayoutParams(-1, dp(42)).apply { bottomMargin = dp(4) })
        }
        workspace.addView(nav, LinearLayout.LayoutParams(dp(64), 0, 1f))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), dp(5), dp(7), dp(8))
        }
        when (activeTab) {
            "CHANNEL RACK" -> renderChannelRack(body)
            "PIANO ROLL" -> renderPianoRoll(body)
            "PLAYLIST" -> renderPlaylist(body)
            "MIXER" -> renderMixer(body)
            "SOUNDS" -> renderSounds(body)
        }
        scroll.addView(body)
        workspace.addView(scroll, LinearLayout.LayoutParams(0, 0, 1f))
        root.addView(workspace, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(3) })

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
            setBackgroundColor(panelColor)
        }
        status.addView(label(if (isPlaying) "AUDIO ENGINE  •  PLAYING" else "AUDIO ENGINE  •  READY",
            8f, if (isPlaying) accentColor else mutedText, true), LinearLayout.LayoutParams(0, dp(18), 1f))
        status.addView(label("PATTERN 1  •  ${bpm} BPM  •  VN STUDIO 0.4.0", 8f, mutedText))
        root.addView(status, LinearLayout.LayoutParams(-1, dp(19)).apply { topMargin = dp(2) })
        setContentView(root)
    }

    private fun sectionHeading(title: String, subtitle: String): LinearLayout {
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(8))
            setBackgroundColor(panelColor)
        }
        block.addView(label(title.uppercase(), 14f, accentColor, true))
        block.addView(label(subtitle, 9f, mutedText))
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


    private fun collectWavAssets(directory: String): List<String> {
        val children = assets.list(directory) ?: return emptyList()
        val result = mutableListOf<String>()
        for (name in children) {
            val childPath = "$directory/$name"
            val nested = assets.list(childPath)
            if (!nested.isNullOrEmpty()) result.addAll(collectWavAssets(childPath))
            else if (childPath.endsWith(".wav", ignoreCase = true)) result.add(childPath)
        }
        return result
    }

    private fun soundCategory(assetPath: String): String {
        val path = assetPath.lowercase()
        if (path.startsWith("samples/")) return "OUR LOOPS"
        if (path.startsWith("vcsl/")) return "PLUCKED STRINGS"
        return when {
            "/drums/" in path -> "DRUMS"
            "/loops/" in path -> "LOOPS"
            "bass" in path -> "BASS"
            "guitar" in path -> "GUITAR"
            listOf("violin", "cello", "viola", "strings", "string-").any { it in path } -> "STRINGS"
            "piano" in path || "keys" in path || "keyboard" in path -> "KEYS"
            "synth" in path -> "SYNTH"
            "found-sounds" in path || "/fx/" in path || "effect" in path -> "FX"
            else -> "OTHER"
        }
    }

    private fun renderSounds(content: LinearLayout) {
        content.addView(sectionHeading(
            "BROWSER  /  SOUND LIBRARY",
            "576 WAV samples  •  VN loops  •  Stargate  •  VCSL plucked strings"
        ))

        val filters = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val categories = listOf(
            "ALL", "OUR LOOPS", "DRUMS", "LOOPS", "BASS", "GUITAR",
            "STRINGS", "PLUCKED STRINGS", "KEYS", "SYNTH", "FX", "OTHER"
        )
        for (category in categories) {
            filterRow.addView(actionButton(
                category,
                if (sampleCategory == category) accentColor else panelColor,
                if (sampleCategory == category) backgroundColor else mutedText
            ) {
                sampleCategory = category
                soundPage = 0
                render()
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(29)
            ).apply { setMargins(0, 0, dp(4), 0) })
        }
        filters.addView(filterRow)
        content.addView(filters, LinearLayout.LayoutParams(-1, dp(35)))

        val allSamples = (
            collectWavAssets("samples") +
            collectWavAssets("stargate") +
            collectWavAssets("vcsl")
        ).distinct().sorted()

        val filtered = allSamples.filter { assetPath ->
            sampleCategory == "ALL" || soundCategory(assetPath) == sampleCategory
        }
        val pageSize = 32
        val pageCount = maxOf(1, (filtered.size + pageSize - 1) / pageSize)
        soundPage = soundPage.coerceIn(0, pageCount - 1)
        val visible = filtered.drop(soundPage * pageSize).take(pageSize)

        val previewName = previewingSample.substringAfterLast("/")
            .removeSuffix(".wav").replace("_", " ")
        val summary = label(
            "${filtered.size} SOUNDS  •  PAGE ${soundPage + 1}/$pageCount  •  " +
                if (previewingSample.isEmpty()) "SELECT A SAMPLE TO PREVIEW" else "PLAYING: $previewName",
            9f, mutedText, true
        )
        summary.setPadding(dp(3), dp(5), dp(3), dp(5))
        content.addView(summary)

        for (assetPath in visible) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(6), dp(2), dp(5), dp(2))
                setBackgroundColor(panelColor)
            }
            val displayName = assetPath
                .removePrefix("stargate/")
                .removePrefix("samples/")
                .removePrefix("vcsl/")
                .removeSuffix(".wav")
                .replace("/", "  /  ")
                .replace("_", " ")
            row.addView(label(displayName, 8.5f, primaryText, true),
                LinearLayout.LayoutParams(0, dp(32), 1f))

            val current = previewingSample == assetPath
            row.addView(actionButton(
                if (current) "STOP" else "PREVIEW",
                if (current) accentColor else cellColor,
                if (current) backgroundColor else primaryText
            ) {
                try {
                    if (current) {
                        samplePlayer.stop()
                        previewingSample = ""
                    } else {
                        if (isPlaying) {
                            engine.stop()
                            isPlaying = false
                        }
                        previewingSample = assetPath
                        samplePlayer.play(
                            assetPath,
                            onCompletion = {
                                runOnUiThread {
                                    if (previewingSample == assetPath) {
                                        previewingSample = ""
                                        render()
                                    }
                                }
                            },
                            onError = { message ->
                                runOnUiThread {
                                    if (previewingSample == assetPath) {
                                        previewingSample = ""
                                        Toast.makeText(this@MainActivity,
                                            "Sample preview failed: $message",
                                            Toast.LENGTH_LONG).show()
                                        render()
                                    }
                                }
                            }
                        )
                    }
                } catch (error: Exception) {
                    previewingSample = ""
                    Toast.makeText(this,
                        "Could not preview this sample: " + (error.message ?: "audio error"),
                        Toast.LENGTH_LONG).show()
                }
                render()
            }, LinearLayout.LayoutParams(dp(74), dp(29)))
            content.addView(row, LinearLayout.LayoutParams(-1, dp(36)).apply {
                bottomMargin = dp(2)
            })
        }

        val paging = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(4))
        }
        paging.addView(actionButton("◀ PREVIOUS", cellColor, primaryText) {
            soundPage = (soundPage - 1).coerceAtLeast(0)
            render()
        }, LinearLayout.LayoutParams(dp(112), dp(30)))
        paging.addView(label("  ${soundPage + 1} / $pageCount  ", 9f, mutedText, true))
        paging.addView(actionButton("NEXT ▶", cellColor, primaryText) {
            soundPage = (soundPage + 1).coerceAtMost(pageCount - 1)
            render()
        }, LinearLayout.LayoutParams(dp(90), dp(30)))
        content.addView(paging)

        content.addView(label(
            "OFFLINE LIBRARY  •  VN STUDIO + STARGATE CC0 + VCSL CC0",
            8f, mutedText, true
        ).apply { setPadding(dp(3), dp(5), dp(3), dp(3)) })
    }

    private fun stepsToJson(pattern: Array<BooleanArray>): JSONArray {
        val rows = JSONArray()
        for (line in pattern) {
            val row = JSONArray()
            for (enabled in line) row.put(enabled)
            rows.put(row)
        }
        return rows
    }

    private fun floatArrayToJson(values: FloatArray): JSONArray {
        val result = JSONArray()
        for (value in values) result.put(value.toDouble())
        return result
    }

    private fun restoreSteps(target: Array<BooleanArray>, source: JSONArray?) {
        if (source == null) return
        for (rowIndex in target.indices) {
            val savedRow = source.optJSONArray(rowIndex) ?: continue
            for (column in target[rowIndex].indices) {
                target[rowIndex][column] = savedRow.optBoolean(
                    column, target[rowIndex][column]
                )
            }
        }
    }

    private fun restoreFloatArray(target: FloatArray, source: JSONArray?) {
        if (source == null) return
        for (index in target.indices) {
            target[index] = source.optDouble(
                index, target[index].toDouble()
            ).toFloat().coerceIn(0f, 1f)
        }
    }

    private fun saveProject() {
        try {
            val project = JSONObject()
                .put("format", "VN_STUDIO_PROJECT")
                .put("version", 1)
                .put("bpm", bpm)
                .put("masterVolume", masterVolume.toDouble())
                .put("channelSteps", stepsToJson(channelSteps))
                .put("pianoSteps", stepsToJson(pianoSteps))
                .put("playlistClips", stepsToJson(playlistClips))
                .put("channelVolumes", floatArrayToJson(channelVolumes))

            getSharedPreferences("vn_studio_projects", MODE_PRIVATE)
                .edit()
                .putString("current_project", project.toString())
                .apply()

            Toast.makeText(this, "Project saved on this device", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Could not save project", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadProject() {
        val saved = getSharedPreferences("vn_studio_projects", MODE_PRIVATE)
            .getString("current_project", null)
        if (saved.isNullOrBlank()) {
            Toast.makeText(this, "No saved project found yet", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val project = JSONObject(saved)
            bpm = project.optInt("bpm", bpm).coerceIn(40, 240)
            masterVolume = project.optDouble(
                "masterVolume", masterVolume.toDouble()
            ).toFloat().coerceIn(0f, 1f)
            restoreSteps(channelSteps, project.optJSONArray("channelSteps"))
            restoreSteps(pianoSteps, project.optJSONArray("pianoSteps"))
            restoreSteps(playlistClips, project.optJSONArray("playlistClips"))
            restoreFloatArray(channelVolumes, project.optJSONArray("channelVolumes"))

            Toast.makeText(this, "Project loaded", Toast.LENGTH_SHORT).show()
            render()
        } catch (error: Exception) {
            Toast.makeText(this, "Saved project could not be read", Toast.LENGTH_LONG).show()
        }
    }

    override fun onPause() {
        if (::samplePlayer.isInitialized) {
            samplePlayer.stop()
            previewingSample = ""
        }
        if (::engine.isInitialized && isPlaying) {
            engine.stop()
            isPlaying = false
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (::samplePlayer.isInitialized) samplePlayer.stop()
        if (::engine.isInitialized) engine.stop()
        super.onDestroy()
    }
}
