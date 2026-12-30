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
    private var earned=0L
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

    // Normalized 1612 x 720 samples from Lenovo recording and Return Home still.
    private class Glyph(val x:Int,val y:Int,val w:Int,val h:Int,data:String,val red:Boolean) {
        val bits=android.util.Base64.decode(data,0)
        fun ok(frame:android.graphics.Bitmap):Boolean {
            val limit=((w+1)/2)*((h+1)/2)*7/100
            var errors=0
            var n=0
            for(j in 0 until h step 2) for(i in 0 until w step 2) {
                val p=frame.getPixel(x+i,y+j)
                val r=p shr 16 and 255
                val g=p shr 8 and 255
                val b=p and 255
                val hit=if(red) r>145 && g<90 && b<90 else r<100 && g<100 && b<100
                val target=(bits[n/8].toInt() and (128 shr (n%8)))!=0
                if(hit!=target && ++errors>limit) return false
                n++
            }
            return true
        }
    }
    private val findMark=Glyph(207,474,208,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQCQAACAAABQAACAAAAAAAAAgAAAQAAAAAABD5gACIACACAAIBgAAAEIIwCAAgAAICAQEEABCAIAggIAACA4cPAADwgCGIAAAQhAOIEAAAgYghCAIAEIRiCAAMAAGIMAgAABkEAggABA8P99/4P+D/f/54//eGAAAH8B8A4AHgAADxAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",false)
    private val armyMark=Glyph(1320,572,150,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAACAAEgQAAAQAAEAAAEAgAhCAARhAIB8IeAYAAAAOHw4BCAGAAAgAAAAGIAATgAAeAAAIBAIgAAADwAABAPBGIAAHh54PH/f/f8AAAAAAAAAAAAAAAAAAAAAAAAAAA",false)
    private val nextMark=Glyph(1455,513,104,32,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQAAAAAAAAAABACBAACGAMIQAgAAQYoBACAABAAwLh4AQEABAuEABAQfoCAAAGBAFCEAAAt/wQcAIAefn/ffHgAAAAAAAAA=",false)
    private val claimMark=Glyph(720,604,220,32,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABgiAIAAAAQAAAAAAAAAAIoQAEQACAQAAGQAAAQ+IBiGAEYQCMYgABFAEPi4QgABGEIgAfCMIABEIwAIAAQDAEAEAgCMAQiIQAAAEAwPABGIBDAEAiABEQBEEBwQQCIYBBwIwGRmARhgQEOAjDAQP////+8D3/8++///f8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==",false)
    private val giftMark=Glyph(684,515,246,26,"AAAAAAAAAAAAAAAAPAAAAAAAAAAAAAAAAAAAPAAAASOAADAEAAICAAAAfAAAACRAAAQAgABAQAAADAAAAAiIFBCAniEOOhgAeEhwKCgRAxEQMAmQxpiABAYiIjIyJ+cgfnIwBIMTnJwOTnBGAOSkDk5AQIAOc5ORyXiIyJicgYlIwBAMTlIzMS85ARA4MQMpgQBYGUpA8GQgI+P//j/9/+B7/+d4//+H//w/P4P3vfgP//zvPn/wf/AAAAAAAAAAeAAAHAAAAAA=",false)
    private val goMark=Glyph(690,576,200,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4AAAAAMAAAAAAAAAPgAAAQAgAAABACAAAgDgARAeABAAEMAAAAAKAAHhwAAAAQAAAAAAoAAAAAAAghB+AAABAACAIAAICAEAYABgGAIMAgAgQcA4BAAH///vfj4e9/f+/8AAAOP4YAHABgAAAHwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",false)
    private val badMark=Glyph(438,192,730,35,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADxwAAAAAAAAAAAADgADgAAA4AAAAOAAAAAAAAAAAAAAPAAAAAAAAAcAAAAAAADzgAAAAAPwAAAAIHAAHAAPxwAAAAcH4AAAH8AIAAAAAeGOAAD+AAA4B+H4AA+D+P844D+fz7v3P8/wAef5/jn/c4H/f5/z/P+fwP+/cD/ec/wH+f4DwD+f5/j+D4c9xwPAHn3fuc/+Af897jnOefgPw57zvPc84Ac9+4H495zgOe57/gA85zng8Hg57jgeD/P+/9544A45/3HOc8eADh/nnee45/A47/wDh/3/Af5/3HAf5/n/f4HBz3HA8HOb937zxwBxzwP8c448AHD/PO89/weBx3fgHDzvAA/zgOOA5z+eA5wOD/v+B/v8z7nz/DgD/n8fw5/x4AOHef8/7+D8D/mfAOHnf4B3n8f8B/nefx7gcD+P4Aff5jjHH8HAD/D84Bx/DgAcOcfx/nAPgD+McAcOOHwDnD4f4D/OcPj/AAAAAAAAAAAAAAAAAAAABwAAAAAAAAAAAAOAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAGAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",true)
    private val winMark=Glyph(702,184,210,44,"AAOP4AAAAAAAB8DgAAAA/4AAAAAAAAB/4AAAABwAAAAAAAAAA4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/AAAAAAAAAAAAACCIIIAAIIAAAAAAAAAQRBBAABBAAAAAAAAACAQcY+EIIOAyADwiEAQKDhQAQAGABQAECggDBgwKACAAgAGAAwIMAIEGBgfwAEDgwcDADgBABgMD/wPg8GDgcA4AMAMBgQeB8GgwAHwOAAgDAMCAAIgkGAB3BgAEAYBgPwBEHAwAMYIAAwGAMACIAgAGDAhDAACAwB4ARAGABwcCIQAAf8H//+Pw/////x+AAD/g/f/x+D//f3+PwAAAAAAAAAAAAB4MAAAAAAAAAAAAAAAAAAAAAA==",false)
    private val backMark=Glyph(752,596,110,76,"AAAAAAAAAAEACIAAAAABCBEACCFAYwGAAiAQQIAgAARGIEAIA44IgEAAMBkAEQGIBCASAAIhEAxwBAgMYjHvv48P9/+8AlAAAAAAAAigAAAAAAARQgEEKBAAIAgAEGAAAEARgAAEIACAIgAAAEABHEICIAeAAiiARkICAAff//9//AAHvHjg4HAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/////////////////////////////////////////////////////////////////////////wA==",false)
    private val endMark=Glyph(33,552,144,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABAAAAIAAAAAABAAAAAAECAACHCAAAICAAECABARAAEDHjEAAPATADEjEgEGABIQAAECEEECB///4f/+8c/8A/yH4P74AAYMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",false)
    private val surrenderMark=Glyph(28,552,154,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAIAAAAAABAAAADwICBABICAgQAAgREiIAQEBMABxIgYMGAiIODAACBESIEBgQMiAD//////////8AOHwZCAgg+BGQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==",false)

    private suspend fun loop() {
        val jobs=Jobs(this)
        var tower=jobs.p.getInt("tower",0)
        if(tower!=0 && !jobs.p.edit().remove("tower").commit()) return
        val jobsOnly=jobs.names.indices.any { jobs.p.getBoolean("enabled$it",false) }
        var stable=""
        var reward=false
        earned=0L
        var afterBattle=false
        val goal=jobs.p.getInt("goal",0)
        var entered = false
        matchNum=0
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
                ss.recycle()
                if(tower !in 1..3) return
                var sent=false
                Tower.run(acc,tower>=2){ sent=true }
                if(!sent || tower!=3 || jobsOnly) return
                tower=0
                delay(2500)
                continue
            }
            val home = patch(49,687,'Y') && (patch(1470,646,'Y') || Tower.village(ss))
            if (jobsOnly) {
                if (!home) { if (++misses>=12) return; delay(500); continue }
                if (!jobs.runJobs(acc)) BotLogger.warning("Job interrupted. Check the game.")
                return
            }
            if(reward && !home) {
                val done=giftMark.ok(ss) && goMark.ok(ss) && patch(690,580,'G')
                ss.recycle()
                if(done && stable=="gift"){
                    if(!acc.tap(800f,588f)) return
                    reward=false
                    stable=""
                } else stable=if(done) "gift" else ""
                if(++misses>=32){ BotLogger.warning("Finish reward manually. Session stopped."); return }
                delay(550)
                continue
            }
            if(home) reward=false
            if(afterBattle && home && Tower.village(ss)){
                ss.recycle()
                if(stable!="returned"){ stable="returned"; delay(450); continue }
                afterBattle=false
                stable=""
                misses=0
                BotLogger.system("Home verified • estimated gold + elixir won $earned")
                if(matchNum>=BotConfig.maxBattles || (goal>0 && earned>=goal)){
                    BotLogger.system("Session target reached")
                    return
                }
        val rest=Jobs(this).p.getInt("rest",0)
        if(rest>0) {
            BotLogger.system("Resting for $rest minutes. Sharing is still active.")
            repeat(rest*60) { delay(1000); if (!acc.gameVisible()) { pauseBot(); return } }
        }

                continue
            }
            if(afterBattle){
                ss.recycle()
                stable=""
                if(++misses>=32){ BotLogger.warning("Home not verified after battle. Check rewards."); return }
                delay(550)
                continue
            }
            val menu = findMark.ok(ss) && patch(180,511,'Y') && patch(178,686,'G')
            val army = armyMark.ok(ss) && patch(1280,590,'G') && patch(1485,134,'R')
            val scout = nextMark.ok(ss) && endMark.ok(ss) && patch(1445,568,'Y') && patch(54,581,'R')
            val claim=claimMark.ok(ss) && winMark.ok(ss)
            val result = (claim || backMark.ok(ss)) && patch(720,630,'G') && patch(888,630,'G')
            val ready = when (_state.value) {
                BotState.CHECKING_HOME, BotState.COLLECTING, BotState.OPENING_ATTACK -> home
                BotState.FINDING_MATCH -> menu
                BotState.SEARCHING -> army || scout
                BotState.SCOUTING, BotState.DEPLOYING_TROOPS -> scout
                BotState.READING_RESULT, BotState.RETURNING_HOME -> result
                else -> true
            }
            if (!ready) {
                ss.recycle()
                stable=""
                if (++misses >= 12) {
                    BotLogger.warning("Unexpected screen at " + _state.value + ". Paused.")
                    pauseBot()
                    return
                }
                delay(500)
                continue
            }
            misses = 0
            val key=_state.value.toString()+"-"+army+"-"+scout+"-"+claim
            if(stable!=key && _state.value!=BotState.WAITING_BATTLE){
                stable=key
                ss.recycle()
                delay(350)
                continue
            }
            stable=""
            try { when (_state.value) {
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
                BotState.READING_RESULT -> { reward=claim; afterBattle=true; doReadResult(ss, acc) }
                BotState.RETURNING_HOME -> doReturnHome(acc)
                BotState.UPGRADING_WALL -> return
                BotState.WAITING_TROOPS -> doWaitTroops()
                BotState.ERROR -> { BotLogger.error("Recovery..."); delay(5000); _state.value = BotState.CHECKING_HOME }
                BotState.PAUSED -> delay(1000)
            } } finally { ss.recycle() }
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

    // 13 by 9 RGB samples, spaced three normalized pixels apart.
    private val bubbles=listOf(android.util.Base64.decode("l6k+XFtY3eHL4+fO4+fO4+fO4+fO4+fO4+fO4+fO297JRkdErKlGjY9819y519y53uO/YGJLpKUzs7UyfH0lkpWB2N2619y519y5Xl9QwsOj1dq1w8eo//VN6Lww//1M//9O+vRS58YkpqZH2d641dq1oqOJvr6b0dasx6o398k5/+VK/+xJ/+gz/+UZ/+4f9eAtPj4q0NWrn5+Bt7mSytGh58FA17I5/9tI/swm/8kK/9EQ/9kX884nMSwEyM+gmpp5sbOHwsqTZD8B/95LzZsd9b0D9LwD+sAE16AO9sUQICQdwMiSlZZxra5+ucGGfoRcn2gArXgA7LYD8rwG3acBpWAQRS0Av8eKucGGj49oBwYFub+Bs7x7srt6BQcILyQAaFAAGBIALzMkt8F+s7x7u8GDAgMBiaY8VG8dFBwHAAAAhoReKSwbNDYjKCoaU1E5AAAACw8EBQgBZpAo",0),android.util.Base64.decode("ExEP5unN19y51tu31tu31tu319242uG7sr2Yys+t19y55OjNLDEQu72f19y519y519y52+C8VlRLxxGr6x7J5R7NNA4u19y519y5oKGJvL2c09my09myx86nqw2h8SvR8jPs8Dbh8SnX5zHc2d6209myqKiMuLiVzdOn09qsuBPGyzC+72fZ51DX9ZLs8mbj+xnbfYRlzdOnpKSFsbOLxs2baXJRoha3wT+71lLM4lzV41nV6kbW+CHjPEQvxs2bn6B8q62AvsWNrrWCwA/KjDGfvUW80U7H3kjJ5TLB4T3CpKt6vsWNmptymZZvtr+Btr+BipFiUwtQsg2+rRi6vxu5XitcipFitr+Btr+BgH1cR1sanZtvu8KAucF+s7x5pq5wkpljpKxvs715ucF+u8GAl5VrGiIKgq43f49WhX5icZIoDQwKuL58sLl1ub59DAsISkoiKzoSLjwTMEAU",0))
    private fun bubble(frame:android.graphics.Bitmap,mark:ByteArray):android.graphics.PointF? {
        val data=IntArray(1612*720)
        frame.getPixels(data,0,1612,0,0,1612,720)
        var best=351*36
        var point:android.graphics.PointF?=null
        for(y in 90 until 570) candidate@ for(x in 250 until 1350){
            val mid=data[y*1612+x]
            if((mid shr 16 and 255)<145) continue
            var n=0
            var error=0
            for(j in -12..12 step 3) for(i in -18..18 step 3){
                val pixel=data[(y+j)*1612+x+i]
                for(shift in 16 downTo 0 step 8){
                    error+=kotlin.math.abs((pixel shr shift and 255)-(mark[n++].toInt() and 255))
                }
                if(error>=best) continue@candidate
            }
            best=error
            point=android.graphics.PointF(x.toFloat(),y.toFloat())
        }
        return point
    }

    private suspend fun doCollect(ss: android.graphics.Bitmap, acc: AccessibilityBot) {
        BotLogger.info("Auto collect resources...")
        for((index,mark) in bubbles.withIndex()){
            val frame=if(index==0) ss else ScreenCaptureService.getInstance()?.captureScreen() ?: break
            val point=try { if(Tower.village(frame)) bubble(frame,mark) else null }
                finally { if(frame!==ss) frame.recycle() }
            if(point!=null && acc.gameVisible() && acc.tap(point)){
                count("taps")
                delay(800)
            }
        }
        val darkFrame=ScreenCaptureService.getInstance()?.captureScreen()
        if(darkFrame!=null) try {
            if(Tower.village(darkFrame)){
                val dark=tmgr.findTemplate(darkFrame,Template.DARK_COLLECTOR)
                if(dark.found && acc.tap(dark.position)) count("taps")
            }
        } finally { darkFrame.recycle() }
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
        val pre = 200L
        BotLogger.antibot("Jeda organik: ${String.format("%.3f", pre/1000.0)} detik...")
        delay(pre)
        BotLogger.action("Deploy pasukan ke 4 sisi")
        val prefs=getSharedPreferences("deployment",0)
        if(prefs.getBoolean("custom",false)) {
            val pattern=prefs.getInt("pattern",0).coerceIn(0,2)
            val pace=prefs.getInt("pace",90).coerceIn(90,600).toLong()
            var drops=0
            val slots=listOf(230f,344f,457f,570f,695f)
            for((i,x) in slots.withIndex()) {
                val n=prefs.getInt("slot$i",0)
                if(n==0) continue
                if(!acc.tap(x,663f)) { pauseBot(); return }
                delay(180)
                var outside=false
                repeat(n) { k ->
                    if(k%4==0) {
                        val frame=ScreenCaptureService.getInstance()?.captureScreen() ?: run { pauseBot(); return }
                        val valid=try {
                            if(badMark.ok(frame)) outside=true
                            surrenderMark.ok(frame) || (endMark.ok(frame) && nextMark.ok(frame))
                        } finally { frame.recycle() }
                        if(!valid){ BotLogger.warning("Deployment interrupted"); pauseBot(); return }
                    }
                    val offset=if(outside) 120f else 0f
                    val index=if(pattern==2) k/2 else k
                    val count=if(pattern==2) (n+1)/2 else n
                    val t=if(count<=1) 0.5f else (index%count).toFloat()/(count-1)
                    val right=if(pattern==0) 1030f+offset+(k%7)*18f else 980f+270f*t+offset
                    val px=if(pattern==2 && drops%2==1) 1612f-right else right
                    val py=if(pattern==0) 493f-(k%7)*12f else 521f-132f*t
                    if(!acc.tap(px,py)) { pauseBot(); return }
                    drops++
                    delay(pace)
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
        earned+=ld.gold+ld.elixir
        count("b"); count("g", ld.gold); count("e", ld.elixir); count("d", ld.darkElixir)
        val result = FarmResult(matchNum, ld.gold, ld.elixir, ld.darkElixir)
        val sess = _session.value; sess.addResult(result); _session.value = sess
        BotLogger.rekap("Pertandingan #$matchNum -> G:+${"%,d".format(ld.gold)} E:+${"%,d".format(ld.elixir)} DE:+${ld.darkElixir}")

        if(!acc.tap(806f,620f)) { pauseBot(); return }
        BotLogger.info("Selesai serang. Counter saat ini: $matchNum")
        BotLogger.wait("Menunggu 3 detik di Home sebelum langkah selanjutnya...")
        delay(3000)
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
