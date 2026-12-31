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

    private class Bright(val x:Int,val y:Int,val w:Int,val h:Int,data:String){
        private val bits=android.util.Base64.decode(data,0)
        fun ok(frame:android.graphics.Bitmap):Boolean {
            var errors=0
            var n=0
            for(j in 0 until h step 2) for(i in 0 until w step 2){
                val p=frame.getPixel(x+i,y+j)
                val white=(p shr 16 and 255)>200 && (p shr 8 and 255)>200 && (p and 255)>200
                val expected=(bits[n/8].toInt() and (128 shr (n%8)))!=0
                if(white!=expected && ++errors>w*h/50) return false
                n++
            }
            return true
        }
    }
    private class Scene(val x:Int,val y:Int,val w:Int,val h:Int,data:String){
        private val rgb=android.util.Base64.decode(data,0)
        fun ok(frame:android.graphics.Bitmap):Boolean {
            var error=0
            var n=0
            for(j in 0 until h step 12) for(i in 0 until w step 12){
                val p=frame.getPixel(x+i,y+j)
                for(s in 16 downTo 0 step 8){
                    error+=kotlin.math.abs((p shr s and 255)-(rgb[n++].toInt() and 255))
                    if(error>rgb.size*19) return false
                }
            }
            return true
        }
    }
    private val storedMark=Bright(700,208,240,35,"AAAAAAAAA/AABwAAAAAAAAAAAAAAAeAAABwAAAAAAAAAAAAAAAAAAB4AAAAAAAAAAAAAAAAAAAgAAAAAAAADAAAAAAAAAAAAAAAAH/gADnAHAAAAA/+OHgAAHnwACHAHAAAAA+eAHgAAHjzjznAHH+P+AeOOP8/wH/Dj3nH/HPOOAf8O/954H/zj3nHHPPOOAf+OHh54Hjzj3HPHP/P8AePOHB/4Hjzz3HPHPAO8AePOHB4AH/z/jHH/P+OeAf/OHB/wD+AAAAD/AEMIAfwAAAAgAAAAAAAAAAAAAAAAAAAAIAAAAAAAAAAAAAAAAAAAMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val continueItemMark=Bright(735,584,160,34,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADgAAAOGAAAAAAP4AAADhgAAAAAHgfx4x+J8zjn8B4POfN/mfM473gcDjn/Hhn/OO/4HgY5vxwZ3zjvAB/vOZ8MGd897wAH5/GPDBnPH8PwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val welcomeMark=Bright(520,72,574,46,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADA8AAAAAAAAAAAAAAAAAH/8AAAAAAAAAAAAAAAPAAAAPw+D4fh4AAD8AAAAAAAAAAAAA//8AAAAAHwAAA/+AAA+AAAD/z8Hw/HwAAH4AAAAAAAAAAAAB/38AAAAAPgAAH/8AAB8AAAH8HwPj/Pgf8PwH8H/g/h/AP+AB+H4P/gH8fDwAP8B8HgAD/gPgPgfn+fH/8fj/4f/x/D+H/8AB8Pwf/j/8+PwA/gD4PHx//AfAfA/f+8fz4/H8B/vj/P+P78AD8+AA/H8B8/AB+AHwePj+/H/4+B///4/Hx+fgD4fn+/8fD4AH/8AB+PgD78AD8APh8fHw+f/x8B///x8fj8/AHw/P//5+PwAP/+B/8/AH/wAH4Af/4+fj8X4BwD/3/j//n58APh+f//z//gA/D+P/5+AP/AAPwA//x8//4PwDgH/P/H4APz4AfD89/Pn4AAB+H8/Hz8Af/AAfgB/fj5+AAfgAAP+P8PwAfn4A+H758fPwAAD8P58Pn4A+/AA//j4PHz8AA/AAAP8f4f/w/P/x//nz4+P/wAH9/j//P/58/AB//nwePn/8B+A8Afw/wf/h+P/h/+Pjh8P/gAP//D/+H/z4/AA//Pg8fD/4B8B8AAAAAAAAAAAAAAAAAAAAAAP/AD8AAAAAAAAAAfAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val okayMark=Bright(780,572,94,36,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/zAAAAABz2c/cwADjvwOfAAHHfH8cAAOe3OY4AAf5nPxwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val bonusMark=Bright(480,122,650,52,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAPAAAAAAAAeD4AH/wPwAAAAAAAD//4AAAAAAAAAAAAAAAAAAAAAAAAAPgAAAAAAAfh+Af/4H4AAAAAAAB//+AAAAAAAAAAAAAAAAAAAAAAAAAHwAAAAAAAPw+AP/4D8A/4D/wAA/x/AAAAAAAAAAAfAAf+AABgAAAAMAAAAAAHAAH4fAH8AB/wf/h//gAH4fg//h/h8fD8P/gAf/4H/8H/w//gA/B8f/wAD8PgH8AP/+f/w//wAD8Pg//4/4+fh+P/wAP/+H/+H/4//w+Pg8f/8Af+HwD/AH//AD8fD8AB//g/j8f8fPw/H4AAHw/H8fH8Afj8fHw+Pw+H//D4B//wPwAH+Ph+AA//4fg+P/Pn4fn8AAD4Pz8Pz8Afh+Pj8eH4fD//h4Af/4H4D//Hw/AA//+PwfH//z8Pz/4AB8Px//5+AP//Hw+eH//j8Pw8AAH8D8D//j//AAfw/n4Pj//5+H5//gA//w//8/AH//j4f/D//x+H4YAAD+B+B+Px//AAP4fz8Hx5/8/D8AfwAf/wfgAfgD8AB8H/B/AB+D8AAAH/A/A+H4//gAH8P5+D48f+fh+AP4AP38PwAPwB/AA+D/g/gA/B+AAB//gfgf/8fH4AD+f8f/8eH/H/+B/4AHx/H/+H/8//wfB/gP/4P//DwA/+APwP/+Ph+AB//8P/8PB/h//D/4AD4fh//B/+P/4PgfwD/8D//j8AfgADAD/wHwcAAf/wAfwAAAAAAB8AAB8HAAPAAAAB8AAEAAA+A//h8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val claimBonusMark=Bright(782,546,110,36,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHzgAOAAAAf5wAGAAAAPA4/xnj4AHgcB5z78AHgOH85/+ADwHPOc3/AA+DnnOZzgAf5x/nMxwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val busyMark=Bright(604,205,398,70,"//////////H//////////////////////gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAf4HDgB4AAADx4APAAAAAAAAAAAAAAAAAA/+Hj4A8AAAB48AHgAAAAAAAAAAAAAAAAAf/Dx4AeAAAAAeADwB8f+APgA/wf8AHgAAPvh48AP/D4+ePAB4f+P/h/wAf+f/j/4AAHj48eAH/x8fPHh/8fvnj5+AAAfPjx88AAHx8ePAD78+Pnjx/+PDzw8+AAAPnh98fAAD4+PHgB4ffHzx48PH/54+f8AH/z58//gAD//HjwA8PPj548+Hj/w/8B/gHx5/8f/AAB//zx4AePnx88efDx8Af/AHwD48/+PgAAA8D548AP/x/8ePH/4/+PPg/wB/+fPn/wAA+B88eAH/wf8PHh/8H/Hh4/gAf/Pjwf4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAHgAAAAAAAAAAAAAAAAAAAAAAPAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAHgAAAAAAAB4AAAAAAAAAAAAAAAAAAAAAADwg+Pn/Hhw8AAAAAAAAAAAAAAAAAAAAAAB/8fHz8D54cAAAAAAAAAAAAAAAAAAAAAAA//Pjz4A/4OAAAAAAAAAAAAAAAAAAAAAAAeHnx5/gP4HAAAAAAAAAAAAAAAAAAAAAAAPDz48f+D4AAAAAAAAAAAAAAAAAAAAAAAAHj58eAfB8AAAAAAAAAAAAAAAAAAAAAAAAD/8f/A/A8A4AAAAAAAAAAAAAAAAAAAAAAB/8P/D/AeA8AAAAAAAAAAAAAAAAAAAAAAAAAAABAAAAcAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val finishPrompt=Scene(420,192,750,326,"d4ROf45Ve4pRcoRIcoJTeodZd4dYd4dYfoxXgY9edIFTdIRVbnhWdIVOfIRTe4VTgYhVgY5WhohWg4xXhI1Yh5FciZNefIZRfYdSf4lUg41YgoxXgoxXg4xXe4RPeoNOf4hTgIlUf4hTgYtWhY9agYtWhpBbfYdSdHRSU09EdmRkcVFSXFpLfGxTg4peiJBfgoxYgIpYf4lXfohWgopbho5fg4tcfIJWe4RZeoRQcYJMbn9Jd4FNdoFZdH5Zc31YhI9kiJNohZFhgo5eg45mhpFph5JqiZRshpFmhZBlhY1mh41nhYxih45khotihI9keWVNhopnjJVojJNnh45ih5BjhY5hi5RnipNmi5RnjJVoipNmipBkiI5ii5Fli5FljJJmi5FliJFkipNmho9iiJFkho9id4hbdoBdaHFWe2xlhYJhdX9Nho5nipVqiZJliZJliJFkh5Nli5Bni4tli5Nin6aHhpJqfmlOonlln2pYnm9bnGhboWhdlJSUhI1yfYhee4ZbfYhdjJKGjJlkfYlZf4pfgIxef4tdgItgg4xhgIdbgYhchYxgen5DdzMoYXBdhJhdgopjfYVefolfeoVafolego5ggYxkho1rjJNpfoNahItfhItfgIxadm5Hl6Flgotgf4tdf4tdgY1ffopafopafodcgYpfh41nfoZdgIlegIhfgotggotcf4hbgIlcgIlagIlag4tidYdVYFZedHRaj1dIuH5y1M+xeGVWvL+iqYF1bHhUcn5Md4JYe4ZceoVbVWY6gpF8d4dgfIlbeIRWdoJSeYVXeYJVfIVYeoNWfYZZd4lXSEUyPWpJeYRaXmc8wcinSU8zu8KhuL+emJ99r6+Xko16r6KPm6SFu8OegYtoub+daUc7t66dkIxvqq+PsbqbvcapOkModnxisbqbrriTtsCbe4Zbf4Zdf4Zdf4ZdfYRbfoVbfYRafYRafoVbf4def4deeoJZen9WmVNHuXRlW0o2wMGxTFA5uWthPkIrXmVDcXtJcHtQcXhPb3ZNcHdOcXhPcnlQbnVMbnZHbnZHcHhJcnlNbXRKcHdNanFHb3ZMcnlPcXhOc3tMq7WQfIdfpauJuL2dpqSLp6SVi4d+k5N5qLeWqbOQO0MeqKqcSDkypZ+PvL2rtbqcu8CqsLigcnter7idlZ2IqrSRoKKKX01BhYdVcHdNb3ZNb3ZNbXRLbXRLbnVMbXRLb3ZNa3JJbnVMdnhRjUU2oTwyr7CQWlQ6pqWQkUg5ZHQ2a3k+a3VBa3VDb3dIbnZHcHhJdHdKdHdKcHNGb3JHb3JFdHdKdHdKc3ZJc3ZJc3ZJdHdKdXhLdHdKdHpMcHdNdX1OcnpLeGlIjXtLg3FDb2VMZG5ManpLYGdGZWpWZG9RRkk2a29MbnJNbHNJcXlKc3hYc3tMc3tMcHhFbnVLSEo8cEY6joJYb3ZNcnlNcXhObXRKbXRKbXRKbXRKbXRKbXRKbXRKb3RLbUsvmkI0lz8xj0IykUAvlEMyanhFaHhJanNEanNGcHhJb3dIcHhJbnRGcXdJbnRGbnRGb3VHeH5Qc3lLcnhKcHZIcHZIcnhKdHpMcXdJdHpKcHZKeoBQd2dXOTQ6Vj40ZEg6l4R2cXpDkZl0UFU3RkQ3UklAZntAZndKZHZQT15BcoRIcIFLc3tMc3tKbnpIRlAtR0M4X0QmW1JXc3xHcnpHcXpFcXlIbXRIbXRIbXRIbXRIbXRIbnVJbXRIa3RHbnVJaXVHZXJEZHFDaHVHbXZHgotesLiPpq6FqLCHqbGIoamAp7CFp7CFqK+Fq7KIrbKJq7CHqa6Fqq+GqK2Eo6eCpKmBra+Iq7CHqq2Qnp6UmpqSpL+Mi5V9mpuWq6agnqyJlZeKopCEnKOEn6yAl6xroLKCjZp8l5eXnpaDoqSPp6CNqK2FrK6Jq7KJpbOCqa2Mm6J2mrB/na2AqK+FrLOHo6qAoqiCqrCKqK6IpauFqa+Jtbmgp6yMpauFpauFqrGIqrGIrbSLpayDbHNKrrSSvMGjuLyhtruktruktruktruktruktruktbqjtryitbqjub6nu8Cpv8iptLWltLGouLaqvLqjsLCktbWrw8Kwvb6uvb6uvryvvLqtvL2tururubqqurymwLqgwbmivLWjub6nub6nubynuryuub6owMWnxbuxwrWsvbqrvsGuub6qtbakvMGqvMClu7+kur6jvMClur6lurykvL+kvL6ptbqjs7epubutvsKpu7+ku7+kub2ivsKnV2M9naaJnKWIpq+Uqq+YrbKbrLGarLGarrOcrLGarbKbqa6XpqyQq7GVvsOtm5eMoJyTo5yUoZqSnpWQk5SEmp6Nn6iVraqbqqOZrKido5+WlpeJr7GbrK2dpaaWqqORy8CkwreZq6CMsa2Up6aSqqCfsZ+vppeSrqiaqamRqaSQtLKdtK+ZoaaPnp+RmpuNjYt/pqmYrLCZrbGaqK6UrrOfoqaXpJ2VoaGXo6aVpqqRqayXqKuWq66Zq66ZanpNoq2LoquMqa+TqrCUq7GVq7GVq7GVq7GVrLKWrbOXq7GVq7GVlpp/nJqLmpWPnZaOnpePmpOLnpqRo6eQqKiOr5+Praaer56Up6aSoqSOo6GVo6eMnqSKnJ2Lo52RpZ6MsaWLr6GUpJSFpqSVnp6SnpuUqqCWp6GTrLOUqq6TpaWJop6Snp+RnZ+RnqCSnJ2NpaiXqayXp6qVo6eZi49+naGQnJySpqaaq6yaqq+Pq6+Uq7CSq6+UrLCXcnxKqa+Nq7CSrLCVrLCVrLCVrLCVrLCVrLCVq6+UqrOWhI9xh5Bze4RleoJqi4p2cGxjeHFrg4FybnxjnaGQd3Zij4V7i3hxiH5ykpiOmaKHh4x2nKCJdX1mkJCEcGljjX1ufGxdfHJog3pxpKKTlZOGenhrgHNqnpiIo62Lm6aGgYlxdn5mmp+LZGZbfH9sjpN8iI5yoKaMiYOFmZeLgoZ4c3dpoamEqbCRrK6WqrCUqq+Rqq+RpKeWoKKUdH5MqK6MrLCVrLCVrLCVrLCVrLCVrLCVrLCVqq6Tqa2Sq6+Upq+SkJp3n6SQpq2LpKuJoKeFpKuJp6uSpqySoaSHnpiMpqWQpKORop6SoKKNpaKRqqiTpbCIqrCUmZqKmZeIoZ6PqKWUnpePsaufwriuqZuSnJCCpaKTpamQpKiNmZx/qK+QjpF8pamSm56Jl5qJpqWRpayNp6uUqK2PqKuQpKuKq66TrKySqauTpamYqK2ZoqSZm52Qqaybc3xRp6yMrLCVrLCVrLCVrLCVrLCVrLCVrLCVrLCVq6+Uq6+Uq6+UrK+UrK+UrbCVrK+UrK+UrrGWqKeTsJylsZyrrqWerauepa6RoauQh5R6b3FclJN/i5F1fIFtqaqcgIJtc2phkYl+iYJyiINwiH5yfG5llJB3s6iUqqKLsqqVpqSLqaCPq5+PsayYra2VqayZm5yKpqWTrrCarLCVrLCZrLCVu7Ocs6SPsqOQtKeUoJ6Pp6mUqq6Tqq6VcXtJpqyKrLGTrLCVrLCVrLCVrLCVrLCVrLCVrLCVq6+Uq6+Uq6+UrLCVrLCVrLCVrLCVqa+To6yPoqiOopaYr5umo5eZqqyWoquMnKqTo6uTm6mGnqiGm6mFop2JpqiTsLOelaqDlaqBmaSEm6aGh4p3g5Jzq5+TrqCTqJqNtaeaqZ6KpZyNq52Sqp6QrKOUqqeUrKuWq6uTp6CNrqaTsa+asKiVsqeRs6iSqqaNp6WMq62Xqq2Yqq6TtrevZmpRqq6VrLCVrLCVrLCVrLCVrLCVrLCVrLCVrLCVq6+Uq6+UrLCVrLCVrLCVrLCVrLCVq6+UrLCVq6+UpKuMoKmKo6yNoquMmp+JnqCVn6CQpaeRqaeSoKSNpKiPo6WQq6uTq7KRpquNnaCNpKWTo6WNqqyUnJKJpJqQp6SRp6WQqKGPqqWSqp6OraGVqJ+QqJ6SpaqTpq+Sp6yMtqmWqKCLuKmUr6SOraeNrK+Uqq6Tq6+UrK6WoaqNoKWRY25MqK2NrLCXrLCVrLCVrLCVrLCVrLCVrLCVrLCVq6+Uq6+UrLCVrLCVrLCVrLCVrLCVq6+UrLCVrLKWrLCVq6+Uq6+Uqa2SqLGSoquQpqyQpquNsKeYsKuVq7CSramMrKWJqqWIqamRmJaJop6SoaaQp6yOqaiWpqmUn6ePpa+WpamSqKWSraqXoZeLraOZopiPta2gsKaLsKSUvK+cqp2KrqiQqq2Qq7CQq6+Uq6+Uqq6TrLCVo6qLoqaLb3pQqq6Xr7OYrLCVrLCVrLCVrLCVrLCVrLCVrLCVq6+Uq6+UrLCVrLCVrLCVrLCVrLCVq6+UrLCVpa6PoquOhot0io94k5eAkJV/kpR+h5R6b2xjgH14lZN8iIx9gnhvhXp0i4lyi4Ryko6ClpiKkpaHhZVxeH1peX1sd39oeH5whIZxmJuGqaiUn52Op56XpZyTpJ2XqZyTqaOLp6aKqq6Tq6+UrLCXrLCVrLCVrLCVrLCVrLCVrLCVrLCVa3RFnJ6JpKuMq7GVrLCVrLCVrLCVrLCVrLCVqbKTqq+RrLCVrLCVrLCVrLCVrLCVrLCVq6+UrbGWandMlbherdB+rtSBqM57rNJ9rtSBqtB7rtF/r9KAsNOBqst6qcx8qct+q82BqtCDp9CBpc11rNN6r9Z7stZ8sdV9s9d9sdh/p892lcBkZ21TpaOXnZaOrqehraWYpqOUra2VrK+Sq7CSrLCXpq6JsLigsLaaq7KRrLCVrLCVq6+UrLCVX2BAnaGGpKqOq7GXrLCVrLCVrLCVrbCTtLynu7++x8zGqbCPrLCVrbGWrbGWrLCVrLCVp6uQsbSjcX1Xl79ertCEr9GHsNKIsNKIsNKIrc+FrdKFr9GEstSHstWDstSHsNODsdSEr9SGsdOGq82Ai61job1zrsp9s9KGs9OHrs6CqMh9msBrZnBVpaOXpJ2VqKOdq6uTrLCVrbGWrbKUrbKUq6+Wsri4vsO/wMK9qbCOrLCVqa2SrLCVrLCVanJJpaqKqq6TrLCVrLCVrLCVrLCVrrKXtrnArrappKuJpayLq6+WrbGWrbGWq6+UrbGWq6+UpamOY21SmL9kqcuBq82Drs+Isc+HsNCHstKJjKpkzeSwy+Opm7R70eqz0eiylq11sNODpMhmo8xkqNhqueR4osBmeZRPqcd/q8mBr8qDoMNxanNeoaOOpqiQqa2Sqq2QrKyQqa6Qqa6Qqa2Sp6uQlpuHmaGJnqeKoauJq7KTrLCVrLCVrLCVaXhPoqmIrLCVrLGTrLCVrLCVrLCVo6eQlZqEl5qHpKuKpq2Mq7CSrbGWrbGWq6+Up6uQrLCVpqqPaHdgnsVqrM6Bqsx/rM6Crc+FsNCHp8d+or99yuCvyN+r0eiwyN6vvdOi0ee5rc+FwOOHvOZ4xe+DyOyCx+mIaogyqMZ8rMqCrciBlrllfIdpqqyUoqiMq7GVrLCXrLCXrLCXrLCXrLCVq6+UqK2PmZ2Cm6SJoKyIqbORrLCVoqaLqa2SaXZKoKqIpK2SqKyRrLCVrLCVrLCVqa2SpqqPpqqTo6iKp66NqrGQrbGWrbGWqq6To6eQqq6Xq6+WbIVelsFlmcRrmsVsmMRlmMVgmMZjmMRlcpJGutCfx9qsb4dNwducw92gcIlSmLdprM9nveN2veJ4tt1zuuB7a446l7ljl7pmm79nnMFic31bqKiOq7CSqq6TnaSCn6SGq6+UrLCVrLCVrLCVrLCVrLCVq6+Uq6+UpqqPp6uQpqqPp6uQY3BEoauJq6+Yqq6Tq6+UpKiNrLCVqq6Tq66TqqyWrq2ZrK+aqLKQrbKUrbGYrbGWq6+Uq6+Uqq6TaX9YmcVkl8Nkl8NkmcVml8Vil8Fdlb5enMVnlbdgocRmm79fnsFnncFhnLxnmbprgaJLm8BWosxed6E7j7RVcZRAoMRqncRnmcFhl79fZ2dPoaiWqa6XrLCVpaqToaeNq6+Uq6+Uq6+Uq6+Uq6+Uq6+Uqa+ToaeLpqyQqKyRqKyTqKyTa3lGoa2Jp6yVqa6Yqa6YpquVqK2XrbKboqWQnZuMpqOcraiipqeVrrOVrbGWrLCXq6+Wq6+Uq6+WaHpSmsdgm8dlnMhmm8hjm8hjmcZhlsNemMRinMlkm8hhm8hjm8Vfm8hhmMJel75hmL9ilLtgkLldkbxgmMFjmsNjncdjncdjm8VjlsJhbHxNpq6ZpqySqq6Tqq6Tqq6TrK+UrK+Uq66Tq66TqK6SpqqPpqySoquQp7CVpq+SqKyVqKyVZXJEo6+LpquUqK2Xo6iSpaqUpaqUpaqUoqqToaSPnJ2PpqKWqKaXqKyRpqmWqq2aq66bqKuYp6uSlZ99mrZplblil7tklbtkl7tkk7dglrpjkrZfk7dgk7tllbtmlrxnlLxmmMBqmL5plLpllLpllLpnlbtolLlplbpqlrpjlrpjl7tkl75ljZZ7lJWPq6yaqa2Sqq6Tqq6TrK6Zp6mUn6KHoKOIpKeMpaiTp6qVo6iSpqmWp6qXp6uUqKyVa2xMucChwMWvxMmzwsa3w8e4wcW2wMS1wcW2xMi3xMi5xMi5wMS1w8W3wsS2yMm5xMW1xMW1xMW1yMm7wsCxwsa3wMS2vsK0wsO1wcK0wcG1w8O3v8G0wcW3vsK0wMS1wMK3vMCyvMCywMS2w8O3trqrtr6pubqsur+ptrult7you7yqwL+rxcmywsK4xca2xca4xca4xMW3x8i6xMW3wcG1wsK2x8e7xsa6xsa6ycm9x8i6wsOzx8W2v8KtcmdHiotrpamQlqOJm6WKnKWImqOElZ5/mKODmaKHlp+El52BmJyBoKSNp6uUoaWMpqmWqayZpqiaqaqao6SUoKKNo6WPqKqVoaONra+ZqauWqauVp6mUpqiap6uUpqmUpaiToKOQpqqTpamSqq6XqqyXp6qfq6ujoqOVqa2Wqa2WsLGhq6iVqKqUp6iWpqeVqaqcqaeYpamYoaaSmp6HmZ2GlZp8mJ1/mZ2CmJyBnKCFm52InKCHoaSFsLOU")
    private val stone=Scene(560,310,480,236,"aVhIbFtLb19PbmFOc2RRd2hTfm5XhHRdjHxjlIVonI1up5h3s6WAva+KxLWOx7uRzL+cysGWzcSbz8OZzsKaz8GazMCWy76UyLqTxLaPvrCLs6aEpZt4nY5xkYNohnpifXBddmlWbWJQaV1PY1lNX1VJWVFEVk5DaVhIbFtLbFxMcGBQc2NTd2hTfm9YhnZdjHxik4Rlno9wqZl1r599b1s2wIpwiaaSd5N8d493gIludYdxc4lybYNscIRrb4VudY5xc4trcYRksaSBp5p4nI1ukoNmiHxifnJad2pZbmNRa15OZlpMX1ZHW1NGWFBDZlhLaVtObFxMb19Pc2NTd2hTfm9YhnZdjHxilYZnnI1ukoBcjHZRk31Y5v3g5v/l2/XaiaWMhp6IhpyHgpiBgZeCgJyFfpaAfI98jquVZ2xV6fLX5evPwcSpkIVnh3thgHRaeGxWbmNRaF9OY1pLX1ZHWVNFWFBDZVhIaVxMalxPbWBPcGVTd2hTfm9YhXVcjX1jk4RlekkonFMzm1Eq0o5dyNG2u72nzcu08aVn7aNk3Zhh8adq96do+Ktn+Klm+apo+Khr1Jpqs7mftraeta6blYJhh3thf3NbeGtYb2NTal5OY1pJX1VJW1NGWFBDZVlLZ1lMaFxMbGFPcWRRdGhSe29VgnRainxhk4Jme0YmVjAblVEu4ZpYp7Cbs7mrtbeitnhF0ItQ8rNk+Llq+Llq+Ltr+bpq97Zk9bJjwYBKr7ijm52IuLCdl39biXtgfXFXdWpUcGNSaV1NYllKXldHXFNEWE5CcV9Lc2BPc2JOeGhRfGxTgHBXhXRai3pekn9hl4dlpHVXSysUj08s7aNmeXtmoquM5N/M3qJjwaBdmWcqhVMgeUwjj1kznmM5pGY3k1gsWy0Lc25boaWKvLCWmIVbjH1gg3VafW5XdWZPb2NNa1xJZVlJYVVFXlJGbl5Ob2BLdWRQdmVReWlQfW1UgnFXiHdbkX5gl4dlZUAjXT0kgkMgtH1Wpa6djI19ioh8f147pamSra+Xl5aCpaOOp6KPnpmFpKOPn5+Hm5qGjpB6jYZ0nZaElIJeintegXNYemtUdmdQbGBKaVpHZFhIYFREWU9DbFxMbl5Ob2BNc2RPeWhUfGxTgHBWhndajXxek4NhSjogTkctVkgr2tjDw+HHv+DDy+PLSlhHkZR/mJeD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")
    private val chest=Scene(600,310,380,240,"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")

    fun buildAllowed(b:android.graphics.Bitmap)=inputEnabled() && !busyMark.ok(b) && !finishPrompt.ok(b) && !Protection.danger(b)
    fun allowed(b:android.graphics.Bitmap,x:Int,y:Int):Boolean {
        if(!inputEnabled() || busyMark.ok(b) || finishPrompt.ok(b) || Protection.danger(b)) return false
        if(!Protection.recheck(b,x,y)) return false
        if(x==1165 && y==623) return Tower.verifiedCost(b)
        if(!Protection.green(b,x,y)) return true
        return when(x to y) {
            1165 to 623 -> Tower.verifiedCost(b)
            1145 to 619 -> true
            825 to 590 -> welcomeMark.ok(b) && okayMark.ok(b)
            810 to 565 -> bonusMark.ok(b) && claimBonusMark.ok(b)
            814 to 602 -> storedMark.ok(b) && continueItemMark.ok(b)
            800 to 588 -> giftMark.ok(b) && goMark.ok(b)
            806 to 620 -> backMark.ok(b) || (claimMark.ok(b) && winMark.ok(b))
            1364 to 590 -> armyMark.ok(b)
            else -> (x==1302 && y in 452..612) || surrenderMark.ok(b) || (endMark.ok(b) && nextMark.ok(b))
        }
    }

    private suspend fun loop() {
        val jobs=Jobs(this)
        var tower=jobs.p.getInt("tower",0)
        if(tower!=0 && !jobs.p.edit().remove("tower").commit()) return
        val chain=jobs.p.getBoolean("chain",false)
        var jobsOnly=jobs.names.indices.any { jobs.p.getBoolean("enabled$it",false) }
        var stable=""
        var reward=false
        var welcomed=false
        var homeSince=0L
        val taps=mutableMapOf<String,Int>()
        earned=0L
        var afterBattle=false
        val goal=jobs.p.getInt("goal",0)
        var calibrationAttempts=0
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
            if (ss == null) { if (++failures >= 6) { BotLogger.error("No game frames received. Restart single-app sharing."); return }; BotLogger.warning("Waiting for game frame $failures/6"); delay(2000); continue }

            failures = 0
            val align=ScreenCaptureService.getInstance()?.alignment ?: return
            if(align.locked==null){
                val m=try { align.calibrate(ss) } finally { ss.recycle() }
                if(m!=null) {
                    BotLogger.system("Aligned "+m.label+" • x "+m.dx+" y "+m.dy)
                    if(tower==9) return
                } else if(++calibrationAttempts>=60){
                    BotLogger.warning("60 frames received but no stable match. Try the open Buildings & Heroes list in alignment check mode.")
                    return
                }
                if(m==null && calibrationAttempts%10==0) BotLogger.system("Receiving frames, checking layout $calibrationAttempts/60")
                delay(350)
                continue
            }
            if(tower==9) { ss.recycle(); return }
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
            if(busyMark.ok(ss) || finishPrompt.ok(ss)){
                ss.recycle()
                BotLogger.warning("Busy builder or finish prompt. Check manually.")
                return
            }
            if(tower!=0) {
                ss.recycle()
                if(tower in 7..8){ Tower.buildList(acc,jobs.p,tower==8,loot); return }
                if(tower in 4..6) { Protection.run(acc,tower); return }
                if(tower !in 1..3) return
                var sent=false
                Tower.run(acc,tower>=2,{ !inputEnabled() || busyMark.ok(it) || finishPrompt.ok(it) }){ sent=true }
                if(!sent || tower!=3 || jobsOnly) return
                tower=0
                delay(2500)
                continue
            }
            val home = patch(49,687,'Y') && (patch(1470,646,'Y') || Tower.village(ss))
            if (jobsOnly && (home || !welcomeMark.ok(ss) || welcomed)) {
                val ready=home && Tower.village(ss)
                ss.recycle()
                if (!ready) { stable=""; if (++misses>=12) return; delay(500); continue }
                if(stable!="JobHome"){ stable="JobHome"; delay(450); continue }
                if (!jobs.runJobs(acc){ !inputEnabled() || busyMark.ok(it) || finishPrompt.ok(it) }) {
                    BotLogger.warning("Job interrupted. Check the game.")
                    return
                }
                if(!chain) return
                jobsOnly=false
                stable=""
                misses=0
                BotLogger.system("Jobs finished • checking village again")
                continue
            }
            val overlay=when {
                !welcomed && !afterBattle && welcomeMark.ok(ss) && okayMark.ok(ss) -> "Welcome"
                !afterBattle -> ""
                bonusMark.ok(ss) && claimBonusMark.ok(ss) -> "Star bonus"
                storedMark.ok(ss) && continueItemMark.ok(ss) -> "Builder Bite"
                giftMark.ok(ss) && goMark.ok(ss) && patch(690,580,'G') -> "Stored item"
                reward && stone.ok(ss) -> "Common chest"
                reward && chest.ok(ss) -> "Star chest"
                else -> ""
            }
            if(overlay.isNotEmpty()){
                ss.recycle()
                homeSince=0L
                if(stable!=overlay){ stable=overlay; delay(320); continue }
                stable=""
                val times=taps[overlay] ?: 0
                if(times >= (if(overlay.endsWith("chest")) 5 else 1)){
                    BotLogger.warning("Check reward manually • "+overlay)
                    return
                }
                taps[overlay]=times+1
                if(!acc.gameVisible() || !inputEnabled()) return
                BotLogger.info("Recognized "+overlay)
                val sent=when(overlay){
                    "Welcome" -> { welcomed=true; acc.tap(825f,590f) }
                    "Star bonus" -> { reward=true; acc.tap(810f,565f) }
                    "Builder Bite" -> acc.tap(814f,602f)
                    "Stored item" -> acc.tap(800f,588f)
                    "Common chest","Star chest" -> acc.tap(806f,395f)
                    else -> false
                }
                if(!sent) return
                misses=0
                delay(if(overlay.endsWith("chest")) 600L else 1400L)
                continue
            }
            if(afterBattle && (!home || !Tower.village(ss))) homeSince=0L
            if(afterBattle && home && Tower.village(ss)){
                ss.recycle()
                val now=android.os.SystemClock.elapsedRealtime()
                if(homeSince==0L) homeSince=now
                if(now-homeSince<3200L){ delay(400); continue }
                homeSince=0L
                taps.clear()
                reward=false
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
    private fun resourceColor(pixel:Int,gold:Boolean):Boolean {
        val g=pixel shr 8 and 255
        val blue=pixel and 255
        return (pixel shr 16 and 255)>175 && if(gold) g>120 && blue<90 else g<130 && blue>135
    }
    private fun bubble(frame:android.graphics.Bitmap,mark:ByteArray):android.graphics.PointF? {
        val data=IntArray(1612*720)
        frame.getPixels(data,0,1612,0,0,1612,720)
        val gold=mark===bubbles[0]
        var best=351*25
        var point:android.graphics.PointF?=null
        for(y in 90 until 570) candidate@ for(x in 250 until 1350){
            val mid=data[y*1612+x]
            if(!resourceColor(mid,gold)) continue
            var hits=0
            for(j in -6..6 step 3) for(i in -6..6 step 3) if(resourceColor(data[(y+j)*1612+x+i],gold)) hits++
            if(hits<16) continue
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
        suspend fun collect(frame:android.graphics.Bitmap,p:android.graphics.PointF,check:(android.graphics.Bitmap)->Boolean){
            val x=p.x.toInt()
            val y=p.y.toInt()
            if(!buildAllowed(frame)){ BotLogger.warning("Collection stopped • busy or protected screen"); pauseBot(); return }
            if(!allowed(frame,x,y)){
                BotLogger.warning("Skipped ambiguous collector at $x,$y • green area or reserved control")
                return
            }
            if(acc.buildTap(x,y){ fresh ->
                val valid=Tower.village(fresh) && allowed(fresh,x,y) && check(fresh)
                if(!valid) BotLogger.warning("Collector changed or blocked at $x,$y on second frame")
                valid
            }){
                count("taps")
                delay(800)
            }
        }
        for((index,mark) in bubbles.withIndex()){
            if(!inputEnabled()) return
            val frame=if(index==0) ss else ScreenCaptureService.getInstance()?.captureScreen() ?: break
            try {
                val point=if(Tower.village(frame)) bubble(frame,mark) else null
                if(point!=null) collect(frame,point){ fresh ->
                    val center=point.x.toInt()
                    val row=point.y.toInt()
                    var hits=0
                    for(j in -6..6 step 3) for(i in -6..6 step 3) if(resourceColor(fresh.getPixel(center+i,row+j),index==0)) hits++
                    var error=0
                    var n=0
                    for(j in -12..12 step 3) for(i in -18..18 step 3){
                        val pixel=fresh.getPixel(center+i,row+j)
                        for(shift in 16 downTo 0 step 8)
                            error+=kotlin.math.abs((pixel shr shift and 255)-(mark[n++].toInt() and 255))
                    }
                    hits>=16 && resourceColor(fresh.getPixel(center,row),index==0) && error<351*25
                }
            } finally { if(frame!==ss) frame.recycle() }
        }
        if(!inputEnabled()) return
        // Dark templates lack a verified colour signature. Never tap them in this build.
        BotLogger.info("Gold and elixir scan complete")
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
