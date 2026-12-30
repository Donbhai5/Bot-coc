package com.cocbot.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cocbot.*
import com.cocbot.state.*
import com.cocbot.vision.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class BotService : Service() {
    companion object {
        private const val NOTIF_ID = 1002
        private const val CH = "bot"
        @Volatile private var instance: BotService? = null
        fun getInstance() = instance
        fun start(ctx: Context) = ctx.startForegroundService(Intent(ctx, BotService::class.java))
        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, BotService::class.java))
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var tmgr: TemplateManager
    private lateinit var loot: LootScanner

    private val _state = MutableStateFlow(BotState.IDLE)
    val state: StateFlow<BotState> = _state
    private val _session = MutableStateFlow(FarmSession())
    val session: StateFlow<FarmSession> = _session
    private val _loot = MutableStateFlow(LootData())
    val currentLoot: StateFlow<LootData> = _loot

    private var job: Job? = null
    @Volatile private var paused = false
    fun inputEnabled() = !paused && job?.isActive == true
    private var matchNum = 0
    private var nextTaps = 0
    private var battleStart = 0L
    private var troopsWaitStart = 0L

    override fun onCreate() {
        super.onCreate(); instance = this
        tmgr = TemplateManager(this); loot = LootScanner()
        createChannel()
    }

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        startForeground(NOTIF_ID, buildNotif());  return START_NOT_STICKY
    }

    fun startBot() {
        if (job?.isActive == true) return
        _state.value = BotState.IDLE; paused = false; _session.value = FarmSession()
        BotLogger.system("Bot farming dimulai")
        job = scope.launch {
            try { withTimeoutOrNull(BotConfig.minutes * 60000L) { loop() } } finally { if (instance === this@BotService) pauseBot() }
        }
    }

    fun stopBot() {
        paused = true; job?.cancel(); _state.value = BotState.IDLE
        val s = _session.value
        BotLogger.system("Bot dihentikan. Total match: ${s.totalMatches}")
        BotLogger.rekap("TOTAL -> G:${"%,d".format(s.totalGold)} E:${"%,d".format(s.totalElixir)} DE:${s.totalDarkElixir}")
    }

    fun pauseBot() {
        paused = true
        job?.cancel()
        _state.value = BotState.PAUSED
        BotLogger.system("Sharing stopped. Tap Start to authorize a new session.")
        ScreenCaptureService.stop(this)
    }

    private fun count(key: String, amount: Long = 1L) {
        val p = getSharedPreferences("totals", 0)
        p.edit().putLong(key, p.getLong(key, 0L) + amount).apply()
    }

    private suspend fun loop() {
        val jobs=Jobs(this)
        val tower=jobs.p.getInt("tower",0)
        if(tower!=0 && !jobs.p.edit().remove("tower").commit()) return
        val jobsOnly=jobs.names.indices.any { jobs.p.getBoolean("enabled$it",false) }
        var entered = false
        var failures = 0
        val deadline = android.os.SystemClock.elapsedRealtime() + 30000
        var misses = 0
        while (currentCoroutineContext().isActive) {
            if (paused) { delay(1000); continue }

            val acc = AccessibilityBot.instance
            if (acc == null) return

            if (!acc.gameVisible()) {
                if (entered || android.os.SystemClock.elapsedRealtime() >= deadline) return
                delay(750)
                continue
            }
            entered = true
            val ss = ScreenCaptureService.getInstance()?.captureScreen()
            if (ss == null) { if (++failures >= 4) return; BotLogger.error("Gagal ambil screenshot"); delay(2000); continue }

            failures = 0
            if (!acc.gameVisible() || !inputEnabled()) return
            // Coordinates below refer to the normalized 1612 x 720 landscape frame.
            fun patch(x: Int, y: Int, kind: Char): Boolean {
                var hits = 0
                for (i in -16..16 step 2) for (j in -7..7) {
                    val p = ss.getPixel(x+i,y+j)
                    val r = p shr 16 and 255
                    val g = p shr 8 and 255
                    val b = p and 255
                    val ok = when(kind) {
                        'Y' -> r > 175 && g in 108..235 && b < 115 && r > g
                        'G' -> g > 155 && g > r+12 && g > b+40
                        'R' -> r > 150 && g < 110 && b < 115
                        else -> false
                    }
                    if (ok) hits++
                }
                return hits >= 70
            }
            if(tower!=0) {
                Tower.run(acc,tower==2)
                return
            }
            val home = patch(49,687,'Y') && (patch(1470,646,'Y') || Tower.village(ss))
            if (jobsOnly) {
                if (!home) { if (++misses>=12) return; delay(500); continue }
                if (!jobs.runJobs(acc)) BotLogger.warning("Job interrupted. Check the game.")
                return
            }
            val menu = patch(180,511,'Y') && patch(178,686,'G')
            val army = patch(1280,590,'G') && patch(1485,134,'R')
            val scout = patch(1445,568,'Y') && patch(54,581,'R')
            val result = patch(720,630,'G') && patch(888,630,'G')
            val ready = when (_state.value) {
                BotState.CHECKING_HOME, BotState.COLLECTING, BotState.OPENING_ATTACK -> home
                BotState.FINDING_MATCH -> menu
                BotState.SEARCHING -> army || scout
                BotState.SCOUTING, BotState.DEPLOYING_TROOPS -> scout
                BotState.READING_RESULT, BotState.RETURNING_HOME -> result
                else -> true
            }
            if (!ready) {
                if (++misses >= 12) {
                    BotLogger.warning("Unexpected screen at " + _state.value + ". Paused.")
                    pauseBot()
                    return
                }
                delay(500)
                continue
            }
            misses = 0

            when (_state.value) {
                BotState.IDLE -> _state.value = BotState.CHECKING_HOME
                BotState.CHECKING_HOME -> doCheckHome(acc)
                BotState.COLLECTING -> doCollect(ss, acc)
                BotState.OPENING_ATTACK -> doOpenAttack(acc)
                BotState.FINDING_MATCH -> doFindMatch(acc)
                BotState.SEARCHING -> {
                    if (army && !acc.tap(1364f,590f)) { pauseBot(); return }
                    doSearching()
                }
                BotState.SCOUTING -> doScouting(ss, acc)
                BotState.DEPLOYING_TROOPS -> doDeployTroops(acc)
                BotState.WAITING_BATTLE -> if (result) _state.value = BotState.READING_RESULT else doWaitBattle(ss, acc)
                BotState.READING_RESULT -> doReadResult(ss, acc)
                BotState.RETURNING_HOME -> doReturnHome(acc)
                BotState.UPGRADING_WALL -> return
                BotState.WAITING_TROOPS -> doWaitTroops()
                BotState.ERROR -> { BotLogger.error("Recovery..."); delay(5000); _state.value = BotState.CHECKING_HOME }
                BotState.PAUSED -> delay(1000)
            }
            delay(300)
        }
    }

    // Cek layar error/obstacle
    private suspend fun handleObstacles(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        if (tmgr.isVisible(ss, Template.RELOAD)) {
            BotLogger.warning("Koneksi error, tap reload...")
            val r = tmgr.findTemplate(ss, Template.RELOAD)
            if (r.found) acc.tap(r.position) else acc.tap(BotConfig.BTN_OKAY)
            delay(3000)
        }
        if (tmgr.isVisible(ss, Template.TRY_AGAIN)) {
            BotLogger.warning("Try again detected, tap...")
            val r = tmgr.findTemplate(ss, Template.TRY_AGAIN)
            if (r.found) acc.tap(r.position) else acc.tap(BotConfig.BTN_OKAY)
            delay(3000)
        }
        if (tmgr.isVisible(ss, Template.STAR_BONUS)) {
            BotLogger.info("Star bonus popup, menutup...")
            acc.tap(BotConfig.BTN_CLOSE_X)
            delay(1000)
        }
    }

    private suspend fun doCheckHome(acc: AccessibilityBot) {
        BotLogger.info("Tombol Home ditemukan.")
        delay(BotConfig.randomDelay())
        _state.value = if (BotConfig.autoCollect) BotState.COLLECTING else BotState.OPENING_ATTACK
    }

    private suspend fun doCollect(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        BotLogger.info("Auto collect resources...")
        // Cari dan tap collector yang penuh
        val goldCol = tmgr.findTemplate(ss, Template.GOLD_COLLECTOR)
        if (goldCol.found) { if (acc.tap(goldCol.position)) count("taps"); delay(500) }
        val elixirCol = tmgr.findTemplate(ss, Template.ELIXIR_COLLECTOR)
        if (elixirCol.found) { if (acc.tap(elixirCol.position)) count("taps"); delay(500) }
        val darkCol = tmgr.findTemplate(ss, Template.DARK_COLLECTOR)
        if (darkCol.found) { if (acc.tap(darkCol.position)) count("taps"); delay(500) }
        delay(BotConfig.randomDelay())
        if (BotConfig.collectOnly) { pauseBot(); return }
        _state.value = BotState.OPENING_ATTACK
    }

    private suspend fun doOpenAttack(acc: AccessibilityBot) {
        BotLogger.info("Men-tap tombol Serang!")
        acc.tap(BotConfig.BTN_ATTACK)
        delay(BotConfig.delayMenuLoad)
        _state.value = BotState.FINDING_MATCH
    }

    private suspend fun doFindMatch(acc: AccessibilityBot) {
        BotLogger.menu("Memulai Cari Lawan Tanding...")
        acc.tap(311f,505f)
        delay(BotConfig.delayMatchLoad)
        nextTaps = 0
        _state.value = BotState.SEARCHING
    }

    private suspend fun doSearching() {
        BotLogger.info("Mencari lawan...")
        delay(3000)
        _state.value = BotState.SCOUTING
    }

    private suspend fun doScouting(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        if (BotConfig.enableLootFilter) {
            BotLogger.info("Memindai loot lawan...")
            val ld = loot.scanLoot(ss)
            if (ld.gold == 0L && ld.elixir == 0L && ld.darkElixir == 0L) {
                BotLogger.warning("Unreadable loot. Paused.")
                pauseBot()
                return
            }
            _loot.value = ld
            BotLogger.scan("Loot: $ld")

            val individual = if (BotConfig.useAnyResource) {
                (BotConfig.minGoldTarget > 0 && ld.gold >= BotConfig.minGoldTarget) ||
                (BotConfig.minElixirTarget > 0 && ld.elixir >= BotConfig.minElixirTarget) ||
                (BotConfig.minDarkElixirTarget > 0 && ld.darkElixir >= BotConfig.minDarkElixirTarget)
            } else {
                ld.gold >= BotConfig.minGoldTarget && ld.elixir >= BotConfig.minElixirTarget && ld.darkElixir >= BotConfig.minDarkElixirTarget
            }

            val noTargets = BotConfig.minGoldTarget + BotConfig.minElixirTarget + BotConfig.minDarkElixirTarget == 0L
            val ok = (individual || noTargets) && ld.gold + ld.elixir >= BotConfig.combined
            if (!ok && nextTaps < BotConfig.maxNextTaps) {
                nextTaps++
                BotLogger.info("Loot kurang, skip ($nextTaps/${BotConfig.maxNextTaps})")
                if (!acc.tap(1478f,546f)) { pauseBot(); return }
                count("skip")
                delay(BotConfig.delayMatchLoad)
                return
            }
            if (!ok) {
                BotLogger.warning("Loot below target. Search limit reached. Paused.")
                pauseBot()
                return
            }
        }

        nextTaps = 0
        _state.value = BotState.DEPLOYING_TROOPS
    }

    private suspend fun doDeployTroops(acc: AccessibilityBot) {
        matchNum++; battleStart = System.currentTimeMillis()
        val pre = BotConfig.randomDelay()
        BotLogger.antibot("Jeda organik: ${String.format("%.3f", pre/1000.0)} detik...")
        delay(pre)
        BotLogger.action("Deploy pasukan ke 4 sisi")
        val prefs=getSharedPreferences("deployment",0)
        if(prefs.getBoolean("custom",false)) {
            val slots=listOf(230f,344f,457f,570f,695f)
            for((i,x) in slots.withIndex()) {
                val n=prefs.getInt("slot$i",0)
                if(n==0) continue
                if(!acc.tap(x,663f)) { pauseBot(); return }
                delay(180)
                repeat(n) { k ->
                    if(!acc.tap(1030f+(k%7)*18f,493f-(k%7)*12f)) { pauseBot(); return }
                    delay(90)
                }
            }
        } else when (BotConfig.attackStrategy) {
            AttackStrategy.ALL_SIDES -> acc.deployAllSides(BotConfig.troopsPerSide)
            AttackStrategy.TOP_BOTTOM -> deployTopBottom(acc)
            AttackStrategy.LEFT_RIGHT -> deployLeftRight(acc)
            AttackStrategy.SMART_ZONE -> acc.deployAllSides(BotConfig.troopsPerSide) // default ke all sides
        }
        _state.value = BotState.WAITING_BATTLE
    }

    private suspend fun deployTopBottom(acc: AccessibilityBot) {
        val n = BotConfig.troopsPerSide * 2
        val tStep = (BotConfig.DEPLOY_TOP_END.x - BotConfig.DEPLOY_TOP_START.x) / n
        for (i in 0 until n) { acc.tap(BotConfig.DEPLOY_TOP_START.x + tStep * i, BotConfig.DEPLOY_TOP_START.y); delay(120) }
        delay(300)
        val bStep = (BotConfig.DEPLOY_BOTTOM_END.x - BotConfig.DEPLOY_BOTTOM_START.x) / n
        for (i in 0 until n) { acc.tap(BotConfig.DEPLOY_BOTTOM_START.x + bStep * i, BotConfig.DEPLOY_BOTTOM_START.y); delay(120) }
    }

    private suspend fun deployLeftRight(acc: AccessibilityBot) {
        val n = BotConfig.troopsPerSide * 2
        val lStep = (BotConfig.DEPLOY_LEFT_END.y - BotConfig.DEPLOY_LEFT_START.y) / n
        for (i in 0 until n) { acc.tap(BotConfig.DEPLOY_LEFT_START.x, BotConfig.DEPLOY_LEFT_START.y + lStep * i); delay(120) }
        delay(300)
        val rStep = (BotConfig.DEPLOY_RIGHT_END.y - BotConfig.DEPLOY_RIGHT_START.y) / n
        for (i in 0 until n) { acc.tap(BotConfig.DEPLOY_RIGHT_START.x, BotConfig.DEPLOY_RIGHT_START.y + rStep * i); delay(120) }
    }

    private suspend fun doWaitBattle(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        val elapsed = (System.currentTimeMillis() - battleStart) / 1000
        BotLogger.wait("Menunggu battle... ${elapsed}s")

        if (elapsed > BotConfig.waitBattleSeconds) {
            BotLogger.warning("Result not recognized. Paused.")
            pauseBot()
            return
        }
        delay(BotConfig.delayBattleCheck.toLong())
    }

    private suspend fun doReadResult(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        BotLogger.info("Memindai statistik loot dari layar Battle Result...")
        val ld = loot.scanLoot(ss, result = true)
        count("b"); count("g", ld.gold); count("e", ld.elixir); count("d", ld.darkElixir)
        val result = FarmResult(matchNum, ld.gold, ld.elixir, ld.darkElixir)
        val sess = _session.value; sess.addResult(result); _session.value = sess
        BotLogger.rekap("Pertandingan #$matchNum -> G:+${"%,d".format(ld.gold)} E:+${"%,d".format(ld.elixir)} DE:+${ld.darkElixir}")

        acc.tap(806f,620f)
        BotLogger.info("Selesai serang. Counter saat ini: $matchNum")
        BotLogger.wait("Menunggu 3 detik di Home sebelum langkah selanjutnya...")
        delay(3000)
        if (matchNum >= BotConfig.maxBattles) { pauseBot(); return }
        val rest=Jobs(this).p.getInt("rest",0)
        if(rest>0) {
            BotLogger.system("Resting for $rest minutes. Sharing is still active.")
            repeat(rest*60) { delay(1000); if (!acc.gameVisible()) { pauseBot(); return } }
        }
        _state.value = BotState.CHECKING_HOME
    }

    private suspend fun doReturnHome(acc: AccessibilityBot) {
        acc.tap(806f,620f)
        delay(3000); _state.value = BotState.CHECKING_HOME
    }

    private suspend fun doWaitTroops() {
        if (troopsWaitStart == 0L) troopsWaitStart = System.currentTimeMillis()
        val elapsed = (System.currentTimeMillis() - troopsWaitStart) / 1000
        BotLogger.wait("Menunggu troops... ${elapsed}s")
        if (elapsed > BotConfig.waitTroopsSeconds) { troopsWaitStart = 0L; _state.value = BotState.OPENING_ATTACK }
        delay(10000)
    }

    override fun onDestroy() { scope.cancel(); loot.close(); instance = null; super.onDestroy() }
    override fun onBind(i: Intent?): IBinder? = null

    private fun createChannel() {
        val ch = NotificationChannel(CH, "Bot", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }
    private fun buildNotif() = NotificationCompat.Builder(this, CH)
        .setContentTitle("COC Bot").setContentText("Farming aktif")
        .setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true).build()
}
