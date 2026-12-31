package com.cocbot
import android.graphics.Bitmap
import android.graphics.Color
import com.cocbot.service.*
import kotlinx.coroutines.delay

object Tower {
    class Mark(val x:Int,val y:Int,val w:Int,val h:Int,data:String) {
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
    fun verifiedCost(b:Bitmap)=confirm.near(b) && level.near(b,7) && cost.near(b,5) && gold(b,1270,640)
    fun village(b:Bitmap)=home.near(b)
    private fun gold(b:Bitmap,x:Int,y:Int):Boolean {
        var count=0
        for(i in -4..4) for(j in -4..4) {
            val p=b.getPixel(x+i,y+j)
            if(Color.red(p)>220 && Color.green(p)>150 && Color.blue(p)<120) count++
        }
        return count>=40
    }
    private data class Candidate(val label:String,val amount:Int,val elixir:Boolean,val cy:Int,val nameMark:Mark,val priceMark:Mark)
    private val options=listOf(
        Candidate("Laboratory",50000,true,463,Mark(1172,434,150,17,"AAAAAAAAAAAAAAAIAAAAAAAAAMADAAAAAwAAABg+fH7uffn78yMBzNzcw4xzZzxh2Zub8zGOb8cPvz8/d34w/ZhgAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,454,108,18,"AAAAAAAAAAHx8B8Pj4AGD+D+/38AGHODO53MAD3ODO53OAA3ODO53OAHj8D8fj8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Army Camp",250000,true,526,Mark(1172,497,150,17,"AAAAAAAAAAAAAAAAAAAAAAAAAHwAAAAD4AAAAA3P3vdg4PnOfgO5m/54HAO/zMB/Pn/GA4N3/Zgcds2YwH7u274AAAAAAAAEAAYAAAAAAAAAAACAAA=="),Mark(1462,517,108,18,"AAAAAAAAAPnw4AYHA4BmD+D+f38DmHODO53MPH3ODO53OMA3ODO53OPnj8D8fn8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Barracks",270000,true,590,Mark(1172,561,150,17,"AAAAAAAAAAAAB/AAAAAAMAAAAO58/Pj4diHAAB+B2ZmDuMzgAAO5+zMz9h8eAABzM3587sPwYAAP5+zMz99meAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,581,108,18,"AAAAAAAAAP3z8D8fj8Bx3ODO53MDhnODO53OODnODO53OP3DODO53cAAD8D8fj4AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Elixir Collector",700,false,90,Mark(1172,62,150,17,"AAAAAAAAAAAAB+7AGAAPAGYAAOHBmD4Hg4zBwZ47Pmbg4d2Z24OHY4zcGDOzP3Bw7HmfA4Z2Zg4P3ZmzcD78zPj4AAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,81,108,18,"AAAAAAAAAAAAAA+DAYAAAAAGfz8AAAAAOY3OAAAAAcY3OAAAAAYZ3OAAAAA4fz8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Elixir Storage",100000,false,153,Mark(1172,125,150,17,"AAAAAAAAAAAAB+7AGAAPGAAAAOHBmD4HgwMfDx47Pmbg4fu7MHOHY4zcH4xnZj5w7HmfAHGM78zP3ZmzcHww+Zn4AAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,144,108,18,"AAAAAAAAADBAIAIBAAHfz+D+fz8Hc7GDGY3OHc7GDGY3OHc7GDGZ3ODfz+D+fz8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Air Defense",210000,false,216,Mark(1172,188,150,17,"AAAAAAAAAAAAA+MAD/AB4AAAAH4PwOceMHnMeIzNnBzsz5m9uHO5uwOd+Mf3985/t+BzsBjg3h2cdswP48MHmd4YAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,207,108,18,"AAAAAAAAAB8x8B8Ph8AMz+D+f3+AczGDGY3OBwzGDGY3OBgzODGZ3OB8z+D+fj8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Mortar",90000,false,279,Mark(1172,251,150,17,"AAAAAAAAAAAABxwAAGAAAAAAAPePHwx8/AAAAB/3N3fh2YAAAAP25u4x+zAAAABs3N+Gc34AAAAMmfO4x+zAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,270,108,18,"AAAAAAAAAAHx8B8Ph8AOz+D+f3+AOzGDGY3OAP7GDGY3OAAzODGZ3OAHj+D+fj8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Archer Tower",70000,false,341,Mark(1172,313,150,17,"AAAAAAAAAAAAAAAAAAAAAAAAAH4AAAgAAH8AAA3NzzM/dwGP7OOZm4fmbOAxzf5/vnDMwfgGOZ/Mdu/ZnzMAw/OYAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,332,108,18,"AAAAAAAAAABwAAAAAAAA7+D+fz8ABzGDGY3OABjGDGY3OADjGDGY3OADD+D+fz8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Cannon",60000,false,404,Mark(1172,376,150,17,"AAAAAAAAAAAAAEAAAAAAAAAOAPwAAAAAAAAG4BwHe3k/OYNgHAMB7+/mZ7B4DwBgzb28zL4PA4AP37Ozn5PBsH4AAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,395,108,18,"AAAAAAAAAABwAAAAAAAPD+D+fz8AMDGDGZ3OAP7GDGY3OAMzGDGY3OAPz+D+fz8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Bomb",1000,false,467,Mark(1172,439,150,17,"AAAAAAAAAAAAB/AAAMAAA+AAAOYcM5gDMA4AAB2OzvPgPgHAAAP5mf5mB4HgAABzs27cwPAwAAAP5+yZ+DMHwAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,458,108,18,"AAAAAAAAAAAAGAIBAQAAAOD+fz8AAAGDGY3OAAAGDGY3OAAAGDGZ3OAAAGD+fz8AAAAAAAAAAAAAAAAAAA==")),
        Candidate("Wall",20000,false,530,Mark(1172,502,150,17,"AAAAAAAAAAAABmYAzAAD58AAAM7PGYMwDsAAAB/YMzA+A5gAAAP/PmYHgGPwAAA97MzA8BgMAAAHOfmYMwcPAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Mark(1462,521,108,18,"AAAAAAAAAADwAAAAAAAA7+D+fz8AA7GDGY3OAHjGDGY3OAGDGDGY3OAH7+D+fz8AAAAAAAAAAAAAAAAAAA==")),
    )
    fun names()=options.map { it.label }
    fun plan(b:Bitmap,g:Int,e:Int,reserve:Int,order:Int,keep:Boolean=false,priority:String=""):String {
        if(lab.near(b) && lock.near(b)) return "Research locked • upgrade your Laboratory first."
        if(!panel.near(b)) return "Choose a full landscape Buildings & Heroes screenshot."
        if(!builders.near(b,7)) return "Could not verify two free builders. Check again later."
        val seen=options.filter { item ->
            (85..608).any { y ->
                val shift=y-item.cy
                val px=b.getPixel(1584,y)
                val currency=if(item.elixir) Color.blue(px)>175 && Color.red(px)>110 && Color.green(px)<115
                    else Color.red(px)>220 && Color.green(px)>150 && Color.blue(px)<115
                currency && item.nameMark.at(b,shift,9) && item.priceMark.at(b,shift,7)
            }
        }
        val preferences=priority.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        val fallback=when(order) {
            1 -> seen.sortedBy { it.amount }
            2 -> seen.sortedByDescending { it.amount }
            else -> seen
        }
        val list=fallback.sortedBy { item -> preferences.indexOf(item.label.lowercase()).let { if(it<0) Int.MAX_VALUE else it } }
        var goldLeft=g
        var pinkLeft=e
        val capacity=if(keep) 1 else 2
        var free=capacity
        val lines=mutableListOf<String>()
        for(item in list) {
            val wallet=if(item.elixir) pinkLeft else goldLeft
            val cost=item.amount
            val unit=if(item.elixir) "elixir" else "gold"
            val tag=when {
                wallet-cost<reserve -> "Hold"
                free==0 -> "Later"
                else -> {
                    if(item.elixir) pinkLeft-=cost else goldLeft-=cost
                    free--
                    "Pick "+(capacity-free)
                }
            }
            lines.add("$tag • ${item.label} • $cost $unit")
        }
        if(lines.isEmpty()) return "No calibrated upgrade and price matched. No action taken."
        return lines.joinToString("\n")+"\nEstimated remaining • $goldLeft gold / $pinkLeft elixir\nOnly recognized rows on this page count. Verify prices in game."
    }
    private fun findRow(b:Bitmap):Int {
        for(d in -248..260) if(row.at(b,d) && price.at(b,d,8) && gold(b,1584,341+d)) return 323+d
        return -1
    }
    suspend fun run(acc:AccessibilityBot,spend:Boolean,blocked:(Bitmap)->Boolean,onSent:()->Unit={}) {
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
                if(blocked(b)) { BotLogger.warning("Upgrade interrupted"); return }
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
                    else if(acc.tap(1165f,623f)) { onSent(); BotLogger.system("One 70,000 gold confirmation sent. Check builder status.") }
                    return
                }
                else -> { BotLogger.warning("Stopped at "+action); return }
            }
            if(!ok) return
            delay(1500)
        }
    }
}