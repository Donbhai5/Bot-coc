package com.cocbot

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.cocbot.service.*
import com.cocbot.state.BotState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvStats: TextView
    private lateinit var tvLoot: TextView
    private lateinit var tvLog: TextView
    private lateinit var scrollLog: ScrollView
    private lateinit var btnPause: Button
    private lateinit var tabContent: LinearLayout

    // Untuk pilih gambar dari galeri
    private var currentTemplateTarget: String = ""
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            saveTemplateFromUri(uri, currentTemplateTarget)
        }
    }

    private var expectedMode: Int? = null
    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val expected=expectedMode ?: return@registerForActivityResult
            expectedMode=null
            if(Jobs(this).p.getInt("tower",0)!=expected) return@registerForActivityResult
            BotService.start(this)
            ScreenCaptureService.start(this, result.resultCode, data)

        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BotConfig.load(this)
        Jobs(this).p.edit().remove("tower").apply()
        setContentView(buildUI())
        observeBot()
    }

    private fun buildUI(): android.view.View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0d0d1a"))
        }

        // Header
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1a1a2e"))
            setPadding(16, 20, 16, 20)
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@MainActivity).apply {
                text = "⚔️ COC Bot"
                textSize = 20f
                setTextColor(Color.parseColor("#FFD700"))
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(this@MainActivity).apply {
                text = "v2.4"
                textSize = 11f
                setTextColor(Color.parseColor("#888888"))
            })
        })

        // Tab bar
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#16213e"))
        }
        val tabs = listOf("START", "SETTINGS", "ARMY", "CALIBRATE", "JOBS")
        val tabBtns = tabs.map { name ->
            Button(this).apply {
                text = name
                textSize = 11f
                setTextColor(Color.parseColor("#888888"))
                setBackgroundColor(Color.TRANSPARENT)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        }
        tabBtns.forEach { tabBar.addView(it) }
        root.addView(tabBar)

        tabContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(tabContent)

        tabBtns[0].setOnClickListener { showStartTab(); highlightTab(tabBtns, 0) }
        tabBtns[1].setOnClickListener { showSettingsTab(); highlightTab(tabBtns, 1) }
        tabBtns[2].setOnClickListener { showArmyTab(); highlightTab(tabBtns, 2) }
        tabBtns[3].setOnClickListener { showCalibrationTab(); highlightTab(tabBtns, 3) }

        tabBtns[4].setOnClickListener { showJobs(); highlightTab(tabBtns,4) }
        showStartTab()
        highlightTab(tabBtns, 0)
        return root
    }

    private var teaching = -1
    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if(uri!=null && teaching>=0) Jobs(this).teach(this,uri,teaching) { showJobs() }
    }
    private val plannerPicker=registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if(uri!=null) lifecycleScope.launch {
            val p=Jobs(this@MainActivity).p
            val result=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                runCatching {
                    val o=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it,null,o) }
                    require(o.outWidth in 800..5000 && o.outHeight in 400..3200 && o.outWidth>o.outHeight)
                    val src=contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it)!! }
                    val b=Bitmap.createScaledBitmap(src,1612,720,true)
                    if(src!==b) src.recycle()
                    try { Tower.plan(b,p.getInt("pg",0),p.getInt("pe",0),p.getInt("pr",0),p.getInt("po",0),p.getBoolean("keepOne",false),p.getString("priority","").orEmpty(),p.getBoolean("newRows",false)) }
                    finally { b.recycle() }
                }.getOrElse { "Unable to read this screenshot. Choose a landscape PNG." }
            }
            android.app.AlertDialog.Builder(this@MainActivity).setTitle("Upgrade suggestions").setMessage(result).setPositiveButton("Close",null).show()
        }
    }
    private fun showJobs() {
        tabContent.removeAllViews()
        val j=Jobs(this)
        val col=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,12,24,24) }
        col.addView(sectionHeader("VILLAGE JOBS • one run only"))
        col.addView(TextView(this).apply {
            text="Start each job at Home. Add a full tablet screenshot before each tap. Pick the control, then a stable label or cost. Include the steps back to Home. Use only in-game screens, never purchases, logins or codes. Green custom controls may be blocked. Use dedicated reward and research modes. A job may spend resources. Jobs run once in list order. Each must return Home. Check results in game."
            setTextColor(Color.WHITE); textSize=15f
        })
        col.addView(android.widget.CheckBox(this).apply {
            text="Continue with farming or collection after jobs return Home"
            isChecked=j.p.getBoolean("chain",false)
            setOnCheckedChangeListener { _,on -> j.p.edit().putBoolean("chain",on).apply() }
        })
        col.addView(sectionHeader("One-time actions • Tower needs 2/2 builders • gem protection always on"))
        val group=RadioGroup(this)
        listOf("Use normal jobs or farming","Preview only • stop before Confirm","Confirm once • spend 70,000 gold","Confirm once • 70,000 gold then farm (disable other jobs)","Preview Goblin 3 • open Research grid first","Research Goblin 3 once • 100,000 elixir • open Research grid first","Claim visible gem rewards • open My Profile at top first","Build list • preview one visible row","Build list • confirm one affordable upgrade or placement","Check automatic alignment • no taps").forEachIndexed { i,label ->
            val option=RadioButton(this).apply {
                text=label; setTextColor(Color.WHITE)
                id=android.view.View.generateViewId()
            }
            group.addView(option)
            option.isChecked=j.p.getInt("tower",0)==i
            option.setOnClickListener { j.p.edit().putInt("tower",i).apply() }
        }
        col.addView(group)
        col.addView(sectionHeader("Build list • enter balances for offline or manual mode"))
        val gold=inputRow(col,"Available gold",j.p.getInt("pg",0).toString())
        val elixir=inputRow(col,"Available elixir",j.p.getInt("pe",0).toString())
        val reserve=inputRow(col,"Keep this much of each resource",j.p.getInt("pr",10000).toString())
        val sort=Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Laboratory and army first","Cheapest first","Most expensive first","Game order on screen"))
            setSelection(j.p.getInt("po",0))
        }
        val keep=CheckBox(this).apply {
            text="Keep one of two builders free"
            setTextColor(Color.WHITE)
            isChecked=j.p.getBoolean("keepOne",false)
        }
        col.addView(keep)
        col.addView(sectionHeader("Priorities first • separate names with commas"))
        col.addView(TextView(this).apply { text=Tower.names().joinToString(", "); setTextColor(Color.LTGRAY) })
        val priority=android.widget.EditText(this).apply {
            setTextColor(Color.WHITE)
            hint="Laboratory, Army Camp"
            setHintTextColor(Color.GRAY)
            setText(j.p.getString("priority",""))
        }
        col.addView(priority)
        col.addView(sectionHeader("Fallback order"))
        col.addView(sort)
        val liveWallet=CheckBox(this).apply {
            text="Read gold and elixir automatically • stop if readings disagree"
            isChecked=j.p.getBoolean("liveWallet",true)
        }
        col.addView(liveWallet)
        val allowNew=CheckBox(this).apply {
            text="Allow new Gold Mine or Elixir Collector on verified green tiles"
            isChecked=j.p.getBoolean("newRows",false)
        }
        col.addView(allowNew)
        col.addView(TextView(this).apply {
            text="Live list supports Laboratory 3, Barracks 7, Archer Tower 5, Cannon 6 and a single Wall 5 at recorded prices. Other rows are planner only. Open the list at the desired section."
            setTextColor(Color.LTGRAY)
        })
        for(review in listOf(false,true)) col.addView(Button(this).apply {
            text=if(review) "Review a builder list screenshot" else "Save Build list settings"
            setOnClickListener {
                val v=listOf(gold,elixir,reserve).map { it.text.toString().toIntOrNull() ?: -1 }
                if(v.any { it !in 0..99999999 }) {
                    Toast.makeText(this@MainActivity,"Enter whole numbers from 0 to 99999999",Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                val names=priority.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val unknown=names.filter { name -> Tower.names().none { it.equals(name,true) } }
                if(unknown.isNotEmpty()){ priority.error="Unknown building • "+unknown.joinToString(); return@setOnClickListener }
                j.p.edit().putBoolean("keepOne",keep.isChecked).putString("priority",names.joinToString(", ")).putInt("pg",v[0]).putInt("pe",v[1]).putInt("pr",v[2]).putInt("po",sort.selectedItemPosition).apply()
                j.p.edit().putBoolean("liveWallet",liveWallet.isChecked).putBoolean("newRows",allowNew.isChecked).apply()
                if(review) plannerPicker.launch("image/*") else Toast.makeText(this@MainActivity,"Build settings saved",Toast.LENGTH_SHORT).show()
            }
        })
        col.addView(sectionHeader("Farming session • estimated from battle results"))
        val goal=inputRow(col,"Stop at total gold + elixir won (0 disables)",j.p.getInt("goal",0).toString())
        val rest=inputRow(col,"Rest between completed battles (minutes, 0–60)",j.p.getInt("rest",0).toString())
        col.addView(Button(this).apply {
            text="Save goal and rest interval"
            setOnClickListener {
                val n=rest.text.toString().toIntOrNull()
                val target=goal.text.toString().toIntOrNull()
                if(target==null || target !in 0..999999999){ goal.error="0–999999999"; return@setOnClickListener }
                if(n!=null && n in 0..60) { j.p.edit().putInt("goal",target).putInt("rest",n).apply(); text="Saved • $target loot • $n min" }
                else rest.error="0–60"
            }
        })
        j.names.forEachIndexed { i,name ->
            val row=LinearLayout(this)
            row.addView(CheckBox(this).apply {
                text=name+"  •  "+j.count(i)+" steps"
                setTextColor(Color.WHITE)
                isEnabled=j.count(i)>0
                isChecked=j.p.getBoolean("enabled$i",false)
                setOnCheckedChangeListener { _,v -> j.p.edit().putBoolean("enabled$i",v).apply() }
            },LinearLayout.LayoutParams(0,-2,1f))
            row.addView(Button(this).apply {
                text="+ Step"; isEnabled=j.count(i)<32
                setOnClickListener { teaching=i; picker.launch("image/*") }
            })
            row.addView(Button(this).apply {
                text="Clear"; isEnabled=j.count(i)>0
                setOnClickListener {
                    android.app.AlertDialog.Builder(this@MainActivity).setMessage("Delete all steps for "+name+"?")
                        .setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->j.clear(i); showJobs()}.show()
                }
            })
            col.addView(row)
        }
        tabContent.addView(ScrollView(this).apply { addView(col) })
    }

    private fun highlightTab(btns: List<Button>, idx: Int) {
        btns.forEachIndexed { i, btn ->
            btn.setTextColor(if (i == idx) Color.parseColor("#FF6B35") else Color.parseColor("#888888"))
        }
    }

    private fun showStartTab() {
        tabContent.removeAllViews()
        val sv = ScrollView(this)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        val stats = getSharedPreferences("totals", 0)
        ll.addView(sectionHeader("Recorded results • " + stats.getLong("b",0) + " battles"))
        ll.addView(sectionHeader("Gold " + stats.getLong("g",0) + "   Elixir " + stats.getLong("e",0) + "   Dark " + stats.getLong("d",0)))
        ll.addView(sectionHeader("Skips " + stats.getLong("skip",0) + "   Collection taps " + stats.getLong("taps",0)))
        ll.addView(sectionHeader("PERMISSIONS • Overlay optional"))
        val overlayOk = Settings.canDrawOverlays(this)
        ll.addView(permissionRow("Overlay (Floating Window)", overlayOk, "Grant") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        val accOk = AccessibilityBot.instance != null
        ll.addView(permissionRow("Accessibility Service", accOk, "Buka Settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })

        tvStatus = TextView(this).apply {
            text = "Status: IDLE"
            textSize = 14f
            setTextColor(Color.parseColor("#00FF88"))
            setPadding(0, 16, 0, 4)
        }
        ll.addView(tvStatus)

        tvStats = TextView(this).apply {
            text = "🏆 Match: 0  💛 Gold: 0  💜 Elixir: 0"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#16213e"))
            setPadding(12, 8, 12, 8)
        }
        ll.addView(tvStats)

        tvLoot = TextView(this).apply {
            text = "🎯 Scan: -"
            textSize = 12f
            setTextColor(Color.parseColor("#FFD700"))
            setBackgroundColor(Color.parseColor("#16213e"))
            setPadding(12, 4, 12, 8)
        }
        ll.addView(tvLoot)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 8)
        }
        btnRow.addView(Button(this).apply {
            text = "▶ START"
            setBackgroundColor(Color.parseColor("#00AA44"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { startBot() }
        })
        btnPause = Button(this).apply {
            text = "⏸ PAUSE"
            setBackgroundColor(Color.parseColor("#FF8800"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { togglePause() }
        }
        btnRow.addView(btnPause)
        btnRow.addView(Button(this).apply {
            text = "⏹ STOP"
            setBackgroundColor(Color.parseColor("#CC0000"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { stopBot() }
        })
        ll.addView(btnRow)

        ll.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(TextView(this@MainActivity).apply {
                text = "📋 LOG"
                textSize = 12f
                setTextColor(Color.parseColor("#FFD700"))
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(Button(this@MainActivity).apply {
                text = "Clear"
                textSize = 10f
                setBackgroundColor(Color.parseColor("#333355"))
                setTextColor(Color.parseColor("#AAAAAA"))
                layoutParams = LinearLayout.LayoutParams(120, 60)
                setOnClickListener { BotLogger.clear() }
            })
        })

        tvLog = TextView(this).apply {
            text = ""
            textSize = 10f
            setTextColor(Color.parseColor("#00FF88"))
            setBackgroundColor(Color.parseColor("#0d0d1a"))
            setPadding(12, 12, 12, 12)
            typeface = Typeface.MONOSPACE
        }
        scrollLog = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0d0d1a"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 600)
            addView(tvLog)
        }
        ll.addView(scrollLog)
        sv.addView(ll)
        tabContent.addView(sv)
        observeBot()
    }

    private fun showSettingsTab() {
        tabContent.removeAllViews()
        val sv = ScrollView(this)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        ll.addView(sectionHeader("1. LOOTING TARGET"))
        val etGold = inputRow(ll, "Min Gold", BotConfig.minGoldTarget.toString())
        val etElixir = inputRow(ll, "Min Elixir", BotConfig.minElixirTarget.toString())
        val etDark = inputRow(ll, "Min Dark Elixir", BotConfig.minDarkElixirTarget.toString())

        val cbAny = CheckBox(this).apply {
            text = "Gold OR Elixir (salah satu cukup)"
            isChecked = BotConfig.useAnyResource
            setTextColor(Color.WHITE)
        }
        cbAny.text = "Accept any enabled individual target (zero ignores a target)"
        ll.addView(cbAny)
        val total = inputRow(ll, "Minimum gold + elixir (always required)", BotConfig.combined.toString())
        val skips = inputRow(ll, "Maximum skips (0–50)", BotConfig.maxNextTaps.toString())
        val battles = inputRow(ll, "Battle limit (1–100)", BotConfig.maxBattles.toString())
        val minutes = inputRow(ll, "Stop after minutes (1–840, may interrupt battle)", BotConfig.minutes.toString())
        fun option(label: String, on: Boolean) = CheckBox(this).apply {
            text = label; isChecked = on; setTextColor(Color.WHITE); ll.addView(this)
        }
        val anyLoot = option("Attack regardless of loot", !BotConfig.enableLootFilter)
        val homeOnly = option("Collect once and stop without attacking", BotConfig.collectOnly)

        ll.addView(sectionHeader("2. ATTACK STRATEGY"))
        val strategies = listOf("All Sides (4 sisi)", "Top Bottom", "Left Right")
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, strategies).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            setBackgroundColor(Color.parseColor("#16213e"))
        }
        spinner.setSelection(when (BotConfig.attackStrategy) { AttackStrategy.TOP_BOTTOM -> 1; AttackStrategy.LEFT_RIGHT -> 2; else -> 0 })
        ll.addView(spinner)



        ll.addView(sectionHeader("5. MISCELLANEOUS"))
        val cbCollect = CheckBox(this).apply {
            text = "Auto Claim Collectors"
            isChecked = BotConfig.autoCollect
            setTextColor(Color.WHITE)
        }
        ll.addView(cbCollect)

        val etDelay = inputRow(ll, "Max Random Delay (detik)", BotConfig.maxRandomDelay.toString())

        ll.addView(Button(this).apply {
            text = "SAVE SETTINGS"
            setBackgroundColor(Color.parseColor("#FF6B35"))
            setTextColor(Color.WHITE)
            setPadding(0, 16, 0, 16)
            setOnClickListener {
                val nums = listOf(etGold,etElixir,etDark,total,skips,battles,minutes,etDelay).map { it.text.toString().toLongOrNull() ?: -1L }
                if (nums.take(4).any { it !in 0L..99999999L } || nums[4] !in 0L..50L || nums[5] !in 1L..100L || nums[6] !in 1L..840L || nums[7] !in 1L..10L) {
                    Toast.makeText(this@MainActivity,"Check limits and use a delay of 1–10 seconds",Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                BotConfig.minGoldTarget = nums[0]
                BotConfig.minElixirTarget = nums[1]
                BotConfig.minDarkElixirTarget = nums[2]
                BotConfig.combined = nums[3]
                BotConfig.maxNextTaps = nums[4].toInt()
                BotConfig.maxBattles = nums[5].toInt()
                BotConfig.minutes = nums[6].toInt()
                BotConfig.enableLootFilter = !anyLoot.isChecked
                BotConfig.collectOnly = homeOnly.isChecked
                BotConfig.useAnyResource = cbAny.isChecked
                BotConfig.autoCollect = cbCollect.isChecked || homeOnly.isChecked
                BotConfig.attackStrategy = when (spinner.selectedItemPosition) {
                    1 -> AttackStrategy.TOP_BOTTOM
                    2 -> AttackStrategy.LEFT_RIGHT
                    else -> AttackStrategy.ALL_SIDES
                }
                BotConfig.maxRandomDelay = etDelay.text.toString().toIntOrNull() ?: 5
                BotConfig.delayMaxMs = (BotConfig.maxRandomDelay * 1000).toLong()
                BotConfig.save(this@MainActivity)
                Toast.makeText(this@MainActivity, "Settings tersimpan!", Toast.LENGTH_SHORT).show()
            }
        })

        sv.addView(ll)
        tabContent.addView(sv)
    }

    private fun showArmyTab() {
        tabContent.removeAllViews()
        val sv = ScrollView(this)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        ll.addView(TextView(this).apply {
            text = "ARMY SETUP"
            textSize = 14f
            setTextColor(Color.parseColor("#FF6B35"))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 4)
        })
        ll.addView(TextView(this).apply {
            text = "Tap slot to pick from gallery"
            textSize = 11f
            setTextColor(Color.parseColor("#888888"))
            setPadding(0, 0, 0, 16)
        })

        val prefs=getSharedPreferences("deployment",0)
        val custom=CheckBox(this).apply {
            text="Use five-slot Lenovo layout instead of side settings"
            setTextColor(Color.WHITE); isChecked=prefs.getBoolean("custom",false)
        }
        ll.addView(custom)
        ll.addView(sectionHeader("Lenovo deployment • fixed camera and troop order"))
        val pattern=RadioGroup(this)
        val saved=prefs.getInt("pattern",0).coerceIn(0,2)
        listOf("Original short line","One long line • lower right","Alternate lower right and lower left").forEachIndexed { i,label ->
            val radio=RadioButton(this).apply {
                id=android.view.View.generateViewId()
                text=label
                setTextColor(Color.WHITE)
            }
            pattern.addView(radio)
            radio.isChecked=i==saved
        }
        ll.addView(pattern)
        val pace=inputRow(ll,"Pause between drops in ms (90–600)",prefs.getInt("pace",90).toString())
        ll.addView(sectionHeader("Set counts in current bar order • skip with 0 • slot 5 is King"))
        val fields=listOf(6,4,29,13,1).mapIndexed { index,default ->
            inputRow(ll, "Slot "+(index+1),prefs.getInt("slot$index",default).toString())
        }
        ll.addView(sectionHeader("Camp calculator • Giants, Wall Breakers, Archers, Barbarians"))
        val campCapacity=inputRow(ll,"Camp spaces", "80")
        val shares=listOf("Giants","Wall Breakers","Archers","Barbarians").mapIndexed { i,label ->
            inputRow(ll,label+" %",listOf(38,10,36,16)[i].toString())
        }
        ll.addView(Button(this).apply {
            text="Fill deployment counts • edit army in game separately"
            setOnClickListener {
                val cap=campCapacity.text.toString().toIntOrNull() ?: 0
                val s=shares.map{it.text.toString().toIntOrNull() ?: -1}
                if(cap !in 1..400 || s.any{it !in 0..100} || s.sum()!=100){
                    campCapacity.error="Use 1–400 spaces and whole shares totaling 100%"
                    return@setOnClickListener
                }
                val giants=cap*s[0]/500
                val breakers=cap*s[1]/200
                val left=cap-5*giants-2*breakers
                if(s[2]+s[3]==0 && left>0){campCapacity.error="Allow a one-space troop for rounding";return@setOnClickListener}
                val archers=if(left==0) 0 else (left*s[2]+(s[2]+s[3])/2)/(s[2]+s[3])
                val counts=listOf(giants,breakers,archers,left-archers)
                if(counts.any{it>100} || counts.sum()>199){campCapacity.error="Exceeds deployment limits";return@setOnClickListener}
                counts.forEachIndexed { i,n -> fields[i].setText(n.toString()) }
                campCapacity.error=null
                Toast.makeText(this@MainActivity,"Check slots and King, then save deployment",Toast.LENGTH_LONG).show()
            }
        })
        ll.addView(Button(this).apply {
            text="Save deployment"
            setOnClickListener {
                val values=fields.map { it.text.toString().toIntOrNull() ?: -1 }
                if(values.any { it !in 0..100 } || values.last()>1 || values.sum() !in 1..200) {
                    Toast.makeText(this@MainActivity,"Use 1–200 total and 0 or 1 King",Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                val ms=pace.text.toString().toIntOrNull()
                if(ms==null || ms !in 90..600){ pace.error="90–600"; return@setOnClickListener }
                val selected=(0..2).firstOrNull { pattern.getChildAt(it).id==pattern.checkedRadioButtonId } ?: return@setOnClickListener
                val e=prefs.edit().putBoolean("custom",custom.isChecked).putInt("pattern",selected).putInt("pace",ms)
                values.forEachIndexed { i,n -> e.putInt("slot$i",n) }
                e.apply()
                text="Deployment saved"
            }
        })
        ll.addView(sectionHeader("Reference images only • no automatic troop identification"))
        // TROOPS
        ll.addView(sectionHeader("⚔️ TROOPS"))
        ll.addView(armySlotRow(listOf("Troop 1", "Troop 2", "Troop 3", "Troop 4")))

        // HEROES
        ll.addView(sectionHeader("👑 HEROES (Maks: 4)"))
        ll.addView(armySlotRow(listOf("Hero 1", "Hero 2", "Hero 3", "Hero 4")))
        ll.addView(armySlotRow(listOf("Hero 5", "Hero 6", "", "")))

        // SPELLS
        ll.addView(sectionHeader("🧪 SPELLS"))
        ll.addView(armySlotRow(listOf("Spell 1", "Spell 2", "", "")))

        // SIEGE
        ll.addView(sectionHeader("🎯 SIEGE MACHINE"))
        ll.addView(armySlotRow(listOf("Siege", "", "", "")))

        // Troops per sisi
        ll.addView(sectionHeader("Deploy Settings"))
        ll.addView(TextView(this).apply {
            text = "Troops per sisi:"
            textSize = 13f
            setTextColor(Color.WHITE)
        })

        val troopsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 8)
        }
        val tvTroops = TextView(this).apply {
            text = BotConfig.troopsPerSide.toString()
            textSize = 22f
            setTextColor(Color.parseColor("#FFD700"))
            setPadding(24, 0, 24, 0)
        }
        troopsRow.addView(Button(this).apply {
            text = "-"
            setBackgroundColor(Color.parseColor("#CC0000"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(90, 90)
            setOnClickListener {
                if (BotConfig.troopsPerSide > 1) { BotConfig.troopsPerSide--; BotConfig.save(this@MainActivity); tvTroops.text = BotConfig.troopsPerSide.toString() }
            }
        })
        troopsRow.addView(tvTroops)
        troopsRow.addView(Button(this).apply {
            text = "+"
            setBackgroundColor(Color.parseColor("#00AA44"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(90, 90)
            setOnClickListener { BotConfig.troopsPerSide++; BotConfig.save(this@MainActivity); tvTroops.text = BotConfig.troopsPerSide.toString() }
        })
        ll.addView(troopsRow)

        ll.addView(TextView(this).apply {
            text = "Info: Bot akan deploy ${BotConfig.troopsPerSide} troops di tiap sisi (atas, bawah, kiri, kanan)"
            textSize = 12f
            setTextColor(Color.parseColor("#888888"))
        })

        sv.addView(ll)
        tabContent.addView(sv)
    }

    private fun armySlotRow(labels: List<String>): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 4)
            labels.forEach { label ->
                val slot = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setBackgroundColor(Color.parseColor("#16213e"))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = 4
                    }
                    setPadding(4, 8, 4, 8)
                }

                if (label.isNotEmpty()) {
                    // Image placeholder
                    val imgView = ImageView(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(80, 80)
                        setBackgroundColor(Color.parseColor("#0d0d1a"))
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        // Load dari template jika ada
                        val templateName = label.lowercase().replace(" ", "") + ".png"
                        loadTemplateImage(this, templateName)
                    }
                    slot.addView(imgView)

                    slot.addView(TextView(this@MainActivity).apply {
                        text = label
                        textSize = 10f
                        setTextColor(Color.parseColor("#888888"))
                        gravity = Gravity.CENTER
                    })

                    // Counter row
                    val counterRow = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        setPadding(0, 4, 0, 0)
                    }
                    counterRow.addView(Button(this@MainActivity).apply {
                        text = "-"; textSize = 10f
                        setBackgroundColor(Color.parseColor("#CC0000"))
                        setTextColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(50, 50)
                    })
                    counterRow.addView(TextView(this@MainActivity).apply {
                        text = "1"; textSize = 12f
                        setTextColor(Color.WHITE)
                        setPadding(8, 0, 8, 0)
                        gravity = Gravity.CENTER
                    })
                    counterRow.addView(Button(this@MainActivity).apply {
                        text = "+"; textSize = 10f
                        setBackgroundColor(Color.parseColor("#00AA44"))
                        setTextColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(50, 50)
                    })
                    slot.addView(counterRow)
                } else {
                    // Empty slot
                    slot.addView(ImageView(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(80, 80)
                        setBackgroundColor(Color.parseColor("#0d0d1a"))
                        setImageResource(android.R.drawable.ic_menu_add)
                    })
                }
                addView(slot)
            }
        }
    }

    private fun loadTemplateImage(iv: ImageView, name: String) {
        try {
            // Cek dulu di custom templates dir
            val customFile = File(getExternalFilesDir(null), "templates/$name")
            if (customFile.exists()) {
                iv.setImageBitmap(BitmapFactory.decodeFile(customFile.absolutePath))
                return
            }
            // Fallback ke assets
            val bmp = assets.open("templates/$name").use { BitmapFactory.decodeStream(it) }
            iv.setImageBitmap(bmp)
        } catch (e: Exception) {
            iv.setBackgroundColor(Color.parseColor("#16213e"))
        }
    }

    private fun showCalibrationTab() {
        tabContent.removeAllViews()
        val sv = ScrollView(this)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        ll.addView(TextView(this).apply {
            text = "AUTO ALIGNMENT • Lenovo landscape"
            textSize = 14f
            setTextColor(Color.parseColor("#FF6B35"))
            setTypeface(null, Typeface.BOLD)
        })
        ll.addView(TextView(this).apply {
            text = "Each run checks two landmarks twice before tapping. To test without gestures, select Check automatic alignment in JOBS. Use full screen and hold still."
            textSize = 11f
            setTextColor(Color.parseColor("#888888"))
            setPadding(0, 4, 0, 16)
        })

        ll.addView(sectionHeader("NAVIGATION"))
        listOf(
            "attack.png" to "Main attack sword icon",
            "find_match.png" to "Find opponent button",
            "attack2.png" to "Confirm attack button",
            "next.png" to "Skip enemy base",
            "returnhome.png" to "Go back to base",
            "searching.png" to "Loading/searching cloud"
        ).forEach { (name, desc) -> ll.addView(templateRow(name, desc)) }

        ll.addView(sectionHeader("OBSTACLE"))
        listOf(
            "reload.png" to "Connection error reload",
            "try_again.png" to "Connection retry button",
            "okay.png" to "Generic confirm OK",
            "cancel.png" to "Generic cancel",
            "x_close.png" to "Popup close button",
            "star_bonus.png" to "Star bonus popup header"
        ).forEach { (name, desc) -> ll.addView(templateRow(name, desc)) }

        ll.addView(sectionHeader("COLLECTOR TAP"))
        listOf(
            "gold_col.png" to "Gold collector icon",
            "elixir_col.png" to "Elixir collector icon",
            "dark_col.png" to "Dark elixir drill icon"
        ).forEach { (name, desc) -> ll.addView(templateRow(name, desc)) }

        ll.addView(sectionHeader("SMART ATTACK"))
        listOf(
            "gold1.png" to "Target Gold Musuh 1",
            "gold2.png" to "Target Gold Musuh 2",
            "gold3.png" to "Target Gold Musuh 3",
            "gold4.png" to "Target Gold Musuh 4",
            "elixir1.png" to "Target Elixir Musuh 1",
            "elixir2.png" to "Target Elixir Musuh 2",
            "elixir3.png" to "Target Elixir Musuh 3",
            "elixir4.png" to "Target Elixir Musuh 4",
            "de1.png" to "Target Dark Elixir Musuh 1",
            "de2.png" to "Target Dark Elixir Musuh 2",
            "battle_result.png" to "Battle result screen"
        ).forEach { (name, desc) -> ll.addView(templateRow(name, desc)) }

        ll.addView(sectionHeader("WALL UPGRADE"))
        listOf(
            "wall_builder.png" to "Open builder/upgrade menu",
            "wall_item.png" to "Wall in upgrade list"
        ).forEach { (name, desc) -> ll.addView(templateRow(name, desc)) }

        sv.addView(ll)
        tabContent.addView(sv)
    }

    private fun templateRow(name: String, desc: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#16213e"))
            setPadding(12, 10, 12, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 4 }
            gravity = Gravity.CENTER_VERTICAL

            // Thumbnail
            val imgView = ImageView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(80, 80).apply { marginEnd = 12 }
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.parseColor("#0d0d1a"))
            }
            loadTemplateImage(imgView, name)
            addView(imgView)

            // Text info
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(this@MainActivity).apply {
                    text = name
                    textSize = 13f
                    setTextColor(Color.WHITE)
                    setTypeface(null, Typeface.BOLD)
                })
                addView(TextView(this@MainActivity).apply {
                    text = desc
                    textSize = 11f
                    setTextColor(Color.parseColor("#888888"))
                })
                addView(TextView(this@MainActivity).apply {
                    // Cek apakah sudah custom
                    val customFile = File(getExternalFilesDir(null), "templates/$name")
                    text = if (customFile.exists()) "✅ Custom Asset" else "Default Asset (Auto Resize)"
                    textSize = 10f
                    setTextColor(if (customFile.exists()) Color.parseColor("#00FF88") else Color.parseColor("#FF6B35"))
                })
            })

            // Tombol Gambar
            addView(Button(this@MainActivity).apply {
                text = "📷 Gambar"
                textSize = 10f
                setBackgroundColor(Color.parseColor("#334466"))
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(180, LinearLayout.LayoutParams.WRAP_CONTENT)
                setOnClickListener {
                    currentTemplateTarget = name
                    val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    imagePickerLauncher.launch(intent)
                }
            })
        }
    }

    private fun saveTemplateFromUri(uri: Uri, templateName: String) {
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (templateName.endsWith("_col.png") && (bitmap.width !in 12..120 || bitmap.height !in 12..120)) {
                Toast.makeText(this, "Use a tight 12–120 px collector crop from a 1612 × 720 frame", Toast.LENGTH_LONG).show()
                return
            }
            val dir = File(getExternalFilesDir(null), "templates")
            dir.mkdirs()
            val file = File(dir, templateName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            Toast.makeText(this, "Template '$templateName' berhasil disimpan!", Toast.LENGTH_SHORT).show()
            BotLogger.system("Template $templateName diupdate dari galeri")

            // Refresh tab kalibrasi
            showCalibrationTab()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal simpan template: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sectionHeader(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(Color.parseColor("#FF6B35"))
        setTypeface(null, Typeface.BOLD)
        setPadding(0, 16, 0, 8)
    }

    private fun inputRow(parent: LinearLayout, label: String, default: String): EditText {
        parent.addView(TextView(this).apply {
            text = label; textSize = 12f
            setTextColor(Color.parseColor("#888888"))
            setPadding(0, 8, 0, 2)
        })
        return EditText(this).apply {
            setText(default); textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#16213e"))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(12, 12, 12, 12)
        }.also { parent.addView(it) }
    }

    private fun permissionRow(name: String, granted: Boolean, btnText: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(if (granted) Color.parseColor("#0d2e1a") else Color.parseColor("#2e1a0d"))
            setPadding(12, 12, 12, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8 }
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@MainActivity).apply {
                text = "${if (granted) "✅" else "❌"} $name"
                textSize = 13f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (!granted) {
                addView(Button(this@MainActivity).apply {
                    text = btnText; textSize = 11f
                    setBackgroundColor(Color.parseColor("#FF6B35"))
                    setTextColor(Color.WHITE)
                    setOnClickListener { action() }
                })
            }
        }
    }

    private fun startBot() {
        if (AccessibilityBot.instance == null) {
            Toast.makeText(this, "Aktifkan COC Bot Accessibility dulu!", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        if (ScreenCaptureService.getInstance() != null) return
        val jobs=Jobs(this)
        val selected=jobs.names.indices.filter { jobs.p.getBoolean("enabled$it",false) }.map { jobs.names[it] }
        val choice=jobs.p.getInt("tower",0)
        if(choice==3 && (selected.isNotEmpty() || BotConfig.collectOnly)){
            android.widget.Toast.makeText(this,"Disable other jobs and Collect only before combined farming",android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val mode=if(choice==9) "Check alignment only. No taps." else if(choice in 7..8) "Start at Home or Buildings & Heroes. "+(if(jobs.p.getBoolean("liveWallet",true)) "Read balances automatically. " else "Use saved balances. ")+(if(choice==8) "May spend gold or elixir once." else "Preview only.") else if(choice==6) "Start on My Profile with Home Village Achievements visible. Claim up to three visible gem rewards." else if(choice==4 || choice==5) "Open the Laboratory research grid first. "+(if(choice==4) "Preview Goblin level 3 only." else "Spend 100,000 elixir on Goblin level 3 once. No speed-up.") else if(choice==3) "Confirm ONE Archer Tower upgrade for 70,000 gold then farm up to ${BotConfig.maxBattles} battles. Planner reserves do not apply." else if(choice==1) "Preview Archer Tower only" else if(choice==2) "Confirm ONE Archer Tower to level 5 for 70,000 gold. Other tasks skipped." else if(selected.isEmpty()) (if(BotConfig.collectOnly) "Collect only" else "Farm up to ${BotConfig.maxBattles} battles") else "One-time jobs: "+selected.joinToString()+". Check costs before proceeding." + if(jobs.p.getBoolean("chain",false)) (if(BotConfig.collectOnly) " Then collect." else " Then farm up to ${BotConfig.maxBattles} battles.") else " Then stop."
        android.app.AlertDialog.Builder(this)
            .setTitle("Share Clash of Clans only")
            .setMessage(mode+"\n\nChoose One app, then Clash of Clans. Cancel if only Entire screen is available. Open the game within 30 seconds. Leaving the game or pausing ends sharing. Tap Start for a fresh session.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Choose app") { _, _ -> expectedMode=choice; projectionLauncher.launch(pm.createScreenCaptureIntent()) }
            .show()
    }

    private fun stopBot() {
        BotService.getInstance()?.stopBot()
        BotService.stop(this)
        ScreenCaptureService.stop(this)
        FloatingWindowService.stop(this)
    }

    private fun togglePause() {
        val bot = BotService.getInstance() ?: return
        bot.pauseBot()
    }

    private fun observeBot() {
        if (!::tvLog.isInitialized) return
        lifecycleScope.launch {
            BotLogger.logs.collectLatest { logs ->
                tvLog.text = logs.takeLast(80).joinToString("\n") { "[${it.timestamp}] [${it.level.name}] ${it.message}" }
                if (::scrollLog.isInitialized) scrollLog.post { scrollLog.fullScroll(ScrollView.FOCUS_DOWN) }
            }
        }
        lifecycleScope.launch {
            BotService.getInstance()?.state?.collectLatest { if (::tvStatus.isInitialized) tvStatus.text = "Status: $it" }
        }
        lifecycleScope.launch {
            BotService.getInstance()?.session?.collectLatest {
                if (::tvStats.isInitialized)
                    tvStats.text = "🏆${it.totalMatches} 💛${"%,d".format(it.totalGold)} 💜${"%,d".format(it.totalElixir)} 🖤${it.totalDarkElixir}"
            }
        }
        lifecycleScope.launch {
            BotService.getInstance()?.currentLoot?.collectLatest {
                if (::tvLoot.isInitialized)
                    tvLoot.text = "🎯 G:${"%,d".format(it.gold)} E:${"%,d".format(it.elixir)} DE:${it.darkElixir}"
            }
        }
    }
}
