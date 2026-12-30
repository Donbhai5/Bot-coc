package com.cocbot
import android.graphics.Bitmap
import android.graphics.Color
import com.cocbot.service.*
import kotlinx.coroutines.delay

object Tower {
    private class Mark(val x:Int,val y:Int,val w:Int,val h:Int,data:String) {
        val bits=android.util.Base64.decode(data,0)
        fun at(b:Bitmap, shift:Int=0, limit:Int=10):Boolean {
            val max=((w+1)/2)*((h+1)/2)*limit/100
            for(dx in -1..1) {
                var n=0
                var errors=0
                outer@ for(v in 0 until h step 2) for(u in 0 until w step 2) {
                    val rgb=b.getPixel(x+dx+u,y+shift+v)
                    val lit=Color.red(rgb)>201 && Color.green(rgb)>186
                    val expected=bits[n/8].toInt() and (128 shr (n%8)) != 0
                    n++
                    if(lit!=expected && ++errors>max) break@outer
                }
                if(errors<=max) return true
            }
            return false
        }
        fun near(b:Bitmap,limit:Int=10)=(-3..3).any { at(b,it,limit) }
    }
    private val panel=Mark(1224,16,241,21, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAD+AGYGYAAAAGBzAAAAAAAzsYMDB5Pz4OA5j58fH54fmNmfm8mbgDgfzMzc3NwM7GzMzf3N+DAOZ+fOb+/Gd3ZmZs5+HB8HMwNnNwDj8fIx8iYHOAMDmHGZ8HOAAAAAAAAeAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val builders=Mark(1124,679,46,21, "AAAAHgzwDDBgOMDB4Y8DBhgH2D4AAAAAAAAAAAAAAAA=")
    private val row=Mark(1172,313,181,17, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB+AAAIAAB/AAAAAA3NzzM/dwGP7O37s5mbh+Zs4DHN/zN2f75wzMH4Bjmf7g/Mdu/ZnzMAw/Oc+dgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val price=Mark(1475,332,93,18, "AAAAAAAAHAAAAAAAHPwPx+fwO5w53Oxg5zhzudjBjnDnc7GGD8D8/n8AAAAAAAAAAAAAAAA=")
    private val title=Mark(560,499,490,30, "AAAAADgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAMQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAR8AAAAAAAAAAAAP8AAAAAAAA4AAAAAAAAAAAAAP8AAwAAAAAAAAH/wB/8AAAAAAAceAAAAAAAcAD8OA/8AAgAAAAAAAAP/gAYIAAAAAAB59gAAAAAB4AP8PA/4/4H84cP8f8Af4H+XXnD/H/AHj7g/jhw/jwA/4ODzx/4/5w5/4/8AHwf/PPOf+P/AvPwH/nDn/ngBzwcHnzx54Djzx5x4APg8ee/c8eceBe/ofPPOPPPAHng4ePnjzwP/nvzjwAfB48//57848A5/Q/+Oc/+eAePBw//P+Hgf/P/H/AA+D14/fz/x/wB3eh/4fx/48A//Dj//f+PA8OeAP+AB8Hjx+/HgD/gD2/74A/j4A4A/8PHg+88f84c/4c+AD4P/D4+P+HPgHx/3/g+D/hwAB4+PA944B5w4Hw4YADgP8Hx4B8OOADjwAfB4AfDgADBwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAGAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val button=Mark(757,596,99,17, "4AD///A/4AB///4X/7PTzlz/C+2bNmGftvtmzbvu7+/fP3zbuwvGAZk+fDoBncAAAAD/DwP///TA")
    private val small=Mark(770,538,73,16, "//////wf////333fvn43bZs2bz/s2bNa32bNmjeZ48eRweBAgQ==")
    private val confirm=Mark(394,33,821,34, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAD4AAAB/wAAAAAAAAAAAAB/+AAAAAAAAAAAAfAAAAHgAAAAAAAHgA/4/z4fAAAAAAAAAAAfAAAAf/AAAAAAAAAAAAAf/wAAAAAAAAAAAD4AAAA8AAAAAAAA8Af/P+fD5/4D/z/wP8AD4D8AD/4f+APnx4B8P/AD/+B+Dh44D8P/AAfAP4AHgAHwAIAeHgD4Bn74fP/h/+f/D/wAfH/wAffD/4f8+PH/x/8AB+B/8efHH/z/8Af/n/wA8Af+PDj/48AfAAffD58+Pnzx8AfH/58eADx8ePnwHx4+ePHwAPwfHzz858+fHgD/58eAHgHz548+PHgD4AHj4fPDx4+eHgH5+/PjwA+Pjx8+A//Pj74+AB8D4+efvPDz4+AD4PD4A8A8PHnHx48Af/D4fD54efHz78f/Pj5/+AHx8efHgH/5//PPgAPgfHz//5/+fPgAeB4fAHgH/494//HgAf4eD4fPPz8+f+Hz54fP8AB//j/w8A//P+B/4AB8D4+P7+P8D/4ADwPD4A8B+AH+H4A8AAfAAf/5/8P/z/4+PPD58AAP/+f/HwHx58APfAAPgfHx/fx8Af/AAeB4fAH/ngAfw+AHgAH4AB/+P8AP8efH/5//P/gD4Hzz4/88PP/h58AB8B/8Px+P/j58ADwP/wA/8/8D8H/w8AP+DwH/h4AAPjw8f/H/wP8AeA+ePg/nh4P8PHwAPgP/B+PwP8PHgAeA/8AH+A/gPAD+HgB+AeAAAPAA/4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4AH+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val level=Mark(1031,34,184,30, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA+AAAAAAAA8AP/H/PgAAAAAAAPAD/x/z4A/88HD/jwA8AB8+Af/HDz/48APAAfPgPjx448PPAD+AfD4D48ecPHzwA/8Pg+A//D3H/88AAfj4PgPgA/h8APAAHwAD/z8AH4PwDwAP8CA/8f+B8D/w8AP8D4AAAAAAAAAAADgAQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val cost=Mark(1076,626,121,23, "AAAAAAAAAAAAAAAAAAAAB+AAAAAAAAB/n+Af4/w/wDnngee+888DzjwOPeOceBxx4HHvHOPBw48Dj3jnHh4eeB57zzzw4H+Af4/w/wAAAAAAAAAAAAAAAAAAAAA=")
    private val wall=Mark(402,453,275,27, "AAAAAP4AAACAAAAAAAAAAAAAAAAAD4AAAAQAAAAAAAAAAAePHgAHXgBx4AAAAAABwAPg4ePngAHHgHz4AAAAAADwAfwefPnn/HHgHj4AfjpwfjwA/wePf3H/HHgHD4D/zrz/zwA54OPf/APHHgHD4HjzznzzwBx4OP//D/HHgHD4Hnz3nnzwDz4eP5/PvHHgHD4H/x/H/zwD/8eH5+PHHHgHD/ngB+HgDwD/4eH5+P/HHgHj/3/g+H/jwABw8Hx+H/HHgBx/A/g8A/jwABw4AAAAAAAAAAAAAAAAAIAAAAAAAAAAAAAAAAAAAAAAIAAAAAA=")
    private val lab=Mark(539,34,522,31, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAfgAAAAAAAAAAAAAAAAAAeAAeAAAAAAAAAAAAAAADwAA/8AAAAAAAAAAAAAAAAAADwADwAAAAAAAAAAAAAAAeAAHwPDh/h/gfwfwDx5zx4/weAAeB/gAAA/4P/f+D/ADwfx8B4c/+f+P8f+AOfOePH+f/Af+f+AOHH/j77/4/4D+P/PgPHnjzx54Dx4B79zx4D7/AD+Dx4Bw48eefePAPn/z558B/88eePPwefAP/+f/H/DwADwePAOHHjzzzx4f88effPgP/njzx4/3/wB//z/754eAAeDx4Bw48+eef+Pnnjz/5+B4c8eePAeeAAH78ePePDwADwePAPPH/j/z/x498eeAH/vDn/z/w/z/gA+fjx7/4eAAeD/wB/4/gD+efP/n/z/wD44cf8P8PgD8AHx8ePP+DwADgP8AH+HAADzx4/4f+B+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA4AP8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHAB8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val lock=Mark(235,431,121,50, "EGAAAf///gAAAAAAAAAAAACAAAIJgAAABDwT0AgAAAAhJJKAQAAAAYgohDMAAAAPWMeg4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQBAAACAAAAIMwAAZgAAAEBZTSCwklECNooobRTQyBm20kJtpIPAAAAAAAAAAgAAAAAAAAAAAAAAAAAAAAABgAAEAAAAADIAAAAAEAABkktFZZeAAA+2iikNoAAAZoZZSEEgAAACBgAAgAAAAAAQAAAAAA=")
    private val home=Mark(50,680,95,21, "AAAAAAAAAAAAAAAAH8AAAAAAPeADg44AHMfv7+5+H8Djg47mHOZjgw7+HO5jgw7gH8fjgw48AAAAAAAAAAAAAAAA")
    fun village(b:Bitmap)=home.near(b)
    private fun gold(b:Bitmap,x:Int,y:Int):Boolean {
        var count=0
        for(i in -4..4) for(j in -4..4) {
            val p=b.getPixel(x+i,y+j)
            if(Color.red(p)>220 && Color.green(p)>150 && Color.blue(p)<120) count++
        }
        return count>=40
    }
    private fun findRow(b:Bitmap):Int {
        for(d in -248..260) if(row.at(b,d) && price.at(b,d,8) && gold(b,1584,341+d)) return 323+d
        return -1
    }
    suspend fun run(acc:AccessibilityBot,spend:Boolean) {
        var stage=0
        var scrolls=0
        var last=""
        var misses=0
        repeat(56) {
            delay(420)
            if(!acc.gameVisible()) return
            val b=ScreenCaptureService.getInstance()?.captureScreen() ?: return@repeat
            var y=-1
            val action=try {
                when {
                    lab.near(b) && lock.near(b) -> "Locked research"
                    stage==0 && village(b) && !panel.near(b) && !title.near(b) -> "Builders"
                    stage<=1 && panel.near(b) && builders.near(b,7) -> {
                        y=findRow(b)
                        if(y>0) "Row $y" else if(wall.near(b)) "Wall selected" else "Scroll"
                    }
                    stage==2 && title.near(b) && button.near(b) && small.near(b,8) && gold(b,857,546) -> "Upgrade"
                    stage==3 && confirm.near(b) && level.near(b,7) && cost.near(b,5) && gold(b,1270,640) && Color.green(b.getPixel(1050,641))>170 -> "Confirm"
                    else -> ""
                }
            } finally { b.recycle() }
            if(action.isEmpty()) { last=""; if(++misses>=10) { BotLogger.warning("Tower screen mismatch. Stopped."); return } else return@repeat }
            if(action!=last) { last=action; return@repeat }
            last=""; misses=0
            if(!acc.gameVisible()) return
            val ok=when {
                action=="Builders" -> { stage=1; acc.tap(1476f,581f) }
                action=="Scroll" && scrolls++<4 -> { stage=1; acc.swipe(1390f,505f,1390f,234f,700) }
                action.startsWith("Row ") -> { stage=2; acc.tap(1280f,y.toFloat()) }
                action=="Upgrade" -> { stage=3; acc.tap(806f,580f) }
                action=="Confirm" -> {
                    if(!spend) BotLogger.system("Preview complete. No confirmation sent.")
                    else if(acc.tap(1165f,623f)) BotLogger.system("One 70,000 gold confirmation sent. Check builder status.")
                    return
                }
                else -> { BotLogger.warning("Stopped at "+action); return }
            }
            if(!ok) return
            delay(1500)
        }
    }
}