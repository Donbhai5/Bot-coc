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
    fun village(b:Bitmap)=home.near(b) || com.cocbot.service.ScreenCaptureService.getInstance()?.alignment?.villageLabels(b)==true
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
    fun names()=(options+newRows).map { it.label }
    fun plan(b:Bitmap,g:Int,e:Int,reserve:Int,order:Int,keep:Boolean=false,priority:String="",includeNew:Boolean=false):String {
        if(lab.near(b) && lock.near(b)) return "Research locked • upgrade your Laboratory first."
        if(!panel.near(b)) return "Choose a full landscape Buildings & Heroes screenshot."
        if(!builders.near(b,7)) return "Could not verify two free builders. Check again later."
        val all=options+if(includeNew) newRows else emptyList()
        val visible=all.mapNotNull { item -> find(b,item)?.let { item to it } }
        val seen=(if(order==3) visible.sortedBy{it.second} else visible).map{it.first}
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
    private val one=Mark(1124,679,46,21,"AAAAHDPgGGDAMYOAZhwAmDABMHgAAAAAAAAAAAAAAAA=")
    private val mine=Mark(1170,368,132,20,"AAAAAAAAAAAAAAAAAAAAAAHwAwMHHMAAAMD4wMHvA5Hwd3Mz8H/N5Mwc3M3MG7N/fwf3M3MGzNncADz4z8GTNnHgAAAAAAAAAAAAAAAAAAAAAAA=")
    private val pump=Mark(1170,155,177,20,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAB+ZACAAfADMAAGABwydm/AwfmZ8+fPj5keNnDgzM3dgY5nDI8b8HBmZvzAxzPmRsm4PzczeHBjuAAGAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val fresh=Mark(1203,391,64,17,"AAAAADzAAAA+w8jIPszN2Dffz/gz3A94M8+PcAAAAAAAAAAA")
    private val tiny=Mark(1522,391,48,18,"DPh4DMH8DOHMDD3MDB3MBPD8AAAAAAAAAAAA")
    private val tinyGold=Mark(1522,175,48,18,"AAAABHgADMH8DMHMDH3MDB3MDPn8AAAAAAAA")
    private val lab3=Mark(420,32,771,33,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4AAAAAAAAIAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA4AMADw+AAAAAAAAAAAeAAAD4AAAeAAAAAAAAAeAAAAAAAAAHgAAAD4AAAAAAADwA/4f4B8PgAAB/AAAAAAHgAAA+AAAHgAAAAAAAAHgAAAAAAAAB4AAAB+AAAAAAAA8AP+P/AfD5/8H/z/4P/AB4f+APgD/x4AP/D/4f+D4D/x/8eHgA+A/8AfAD/jw8f+PAAHwHwHw+f/j58+/D/wP+P/gD4A/8f+H/4/+H/n/5/+ffnzwB/+f/gDwB/88OP/jwAB4B4B8Pnx4+fPj4B8f/nx4A+AAPH/58fPHwB5/w+Hnh4/4Af8Pj4A8A+PPHnx48AD8B8AfD58fPHz4+H/Hj58/APgB/x4+eHzx8P/D4Ph54eH8AA+D4eAPAPnx5x8+PAA/w8ADw+fHjx8/+H/z4+f/wD4B+8ePnh8/+P3w+D4ef/A+AAPg+HgDwD/8e4f/zwAB8PAA+fn/4//P/j48+PnwAA+AePnj54fP/Dx8Pg+Hn/wPgAD4Ph4A+A+AD+HwA8AAfAAAP/5/4P/z74+PPj5/AAP/vj55+fPzz48fD4Pj558B4AA+D4+AP/P4A/B/APAB/wYAB/8fAAB8+fH/x/+P/AD/5/8f/D/48fP/weB/8ePgcAAHgf/AD/x/4HwP/DwB/4PAAAAHgAA+GAA+AH/AAAAAAPwAAAAAMCA+AAAAADAAAAAAAAAAAAAAAAAAAAAAPADAAAAB4AH/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAIAB4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val lab3Cost=Mark(1074,628,128,24,"AAAAAAAAAAAP4PAA8B4B4B/n+Af4/4/wHA88Dz3jnngfDzwPPeOeeB/uPA894554Ae48Dz3jnngP7/wP/f+f+B8H+Af4/w/wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val cannon6=Mark(469,32,670,33,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAeAYAfD4AAAAAAAAAADwAAAD/gAAAAAAAAAAAAAHgAAAD4AAAAAAAD4Af+P+A+HgAAA/AAAAAAHgAAAf/AAAAAAAAAAAAAAPAAAAHwAAAAAAAHwB/gf8B8PH/w/+P/h/4APD/wA+AH/H4c/jh/w/HgA/A/8APgD/zw8P+PgD4AB8D4eP/h88ffj/wH+P/wB8AP/P45/HP/x/PAP/z/8AfAP/nhx/8fAHgADwHw8ePnx48fAHh/8fHgH4AA+f7z/OfHz+eAf8Hh4A+A+PHnjw8+AP/g+APh48PPjx4+H/nx48fAPwA/8/3n+8+Pn+8ADwPDwB8B8/POHj58Af/h4AfDx4+fHj/4/fPDz/+AfgH/5//P/58fP/4AHgeHgD4D/+f8f/z4A8PDwA+Pj/4//H/h4++HnwAA/APjzn+e/z4+c/wAPA8PAHwHwAfw+AHwB4eAAB//H/g/+PPj588PH8AA/+fPnH84/nx84/gAeB4+AP/v4A/g/APgD/8GAB/8PAAB8ePn/4/+P/AA/8f/OH54/H/xw/AA8D/4Af+P/A+B/4fAH/weAAAAeAAD44ID4Af4ACAAAAfAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAwAAAA8AH/gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val cannon6Cost=Mark(1078,625,124,25,"/+ff//////69AHtXzvj+8ADAIQAgGACL+P5B/H+P5i4H/C/7/n/Qvh5wOO89x0D/ecDjvPcdA53nI47z3HQP97wv+d97wJ8P4B/H+P4AAIAAAEAAAAAMAIAAgGAAAAAAAAAAAAA=")
    private val wall5=Mark(507,32,596,33,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAMAB4fAAAAAAAAAAAfAAAB8fHgAB48AB4AAAA8AAAAAAAA8AP/H+APh8AAAP4AAAAAB8AAAHx8eAAHjwAHgAAADwAAAAAAADwB/8/8A+Hz/4P/n/wf8AHw/8AfP54/8ePAA+A/8APAD/jw8f+PAHwAHwD4fP/x8+ffh/4H/H/wA8/vD/x48Af/n/4A8Af/PDj/48AfAAeAPh8+PHz58eAPj/8+PAD//8APHjwB/w+PgDwD48cefHjwB/wHwA+Hz4+ePnx8P+PHz5+AP//wf8ePAA+D4eAPAPnx5x8+PAH/w8AD4fPjx4+f/D/58fP/4A/7/H7x48AD4Ph4A8A//H/H/48AAfDwAPx8//H/5/8fHnx8+AAD/P8+PHjwAPg+HgD4D4AP4fADwAB8AAAf/z/wf/n3x8efHz+AAH8/j48ePAA+D4+AP/P4A/B/APAB/wYAA/+PgAA+fPj/4//H/gAfh+H/x48AB4H/wA/8f+B8D/w8AP8DwAAAA8AAHwwAHwAf4AEAAEAAPgAAAAAAAAAAAAAAAAAAAAA4AMAAAADwAP+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val wall5Cost=Mark(1074,628,128,24,"AAAAAAAAAAAPwfAB4B4BwB/P+A/4/x/wAO88Dz3nnngDzjwOPeeceB+OPA49x514HA48Dj3nnHgf7/gP/e+e+B/H+Af4/w/wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val barracks7=Mark(420,32,770,33,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4AAAA/gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADAAAAAAHh8AAAAAAAAAAA8AAAH/+AAAAAAAAAAAB4AAAAD4AAAB8AAAAAAAA8Af/P+AAAAAHw+AAAH8AAAAAAeAAAD8fAAAAAAAAAAAA8AAAAB8AAAA+AAAAAAAAeAP/v/AAAAAD4fP/g/+f/B/4APD/wA+Pg/4/+P/g/8P8+PH/AA+A/4AfAD/jg4f8PAAPgPgAAAAB8Pn/4+fP/w/8D/j/4AfHgf+ffn/4f+P+fPD/gD/9/+APgH/548//HgAHwHwAAAAA+Hz48fPnx8A+P/z48AP/gAfPDz4+APPgPvj4AB/g+PgHwDw88cfHjwAHwPgAAAAAfD58fPHz4+H/Hh58/AH/8H/nh58fD/nwH/h+AAHgfHwD4B4+OePHx4AHwPgAAAAAPh8+Pnj5/8P/nw8//gD4fP/z/4//H7z4D/g/+ADwPj4B8A//HuH/48ADwHgAAAAAH4+f/j/8/+Pjz4efAAB8Pnx5/8f/Dx58B/4AfAB4Hx8A+AeAD/DwAeAD4AAAAAAAB//P/h/+ffHx58fP4AA+Pz488+Pvz48/w++AfgA8D5+Af/PwA/B+APAD4AYAAAAAAf/HwAAfPnx/8f/j/wAf/w/+ePjx4/+P/fPj/AAeA/+AP/n/gfg/8HgB4A+AAAAAAAADwAAfDAAfAB/gAAAP+APgGCBgAPgAAAABwAAAAAAAAAAAAAAAAAAAAAYAAAAAAAAB4AH/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val barracks7Cost=Mark(1066,628,144,24,"AAAAAAAAAAAAH9/A8ADwHgHgH9/n+Af4/4/wAcHPPA894554B8PPHA8d4554HwePHA8d4554HAcPHA8d4554P84P/A/8/5/4H84H+Af4/w/wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val wAction=Mark(904,537,103,20,"//////////vf////gf/PY4eO9++Nm+3btv/7mbzc82//4Zvt3zb//983z59mL4AHAAAHAP//////+A//8D////8=")
    private val wButton=Mark(896,594,109,22,"//////AH///////YHb+JfcP9YNO+9vj758mPf+2bdmGfNnubNu+fZvz/98/bds3B8AwDAAA4A+AAAAAAAABDgAAIARQmoAgAgAALqA==")
    private val wTitle=Mark(666,499,283,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAPHjwADjwB58AAAAAAB4AH4eA8fPAAOPAPHwAAAAAAHgA/g8B784/448A8fAP8cOP8eAH+DwHv7ifjjwDh8D/51x/54A84PYf/+AeOPAOHwPHnnPHngDnh9x//4/448A4fA/+e4/+eAf/L3H8/njjjwDh8D/A/j+B4B/+vcPz8eOOPAOH/PAL8PAHgAHi9g/Px/468A+f8/9nw/8eAAePnD4AD+AAAAQAADmcADgAAAAY8AAAAAAAAAAAAAcAAAAAAAADwAAAAAAAAAAAADwAAAAAAAwgA")
    private val wPanelPrice=Mark(430,593,95,20,"///////4//////8M5oeDDBzy4398++n45s9nm2v8+M9vm2v87nk888gA4AMAABwA//x///4E//Af///8")
    private val wPanelButton=Mark(421,646,93,18,"/////4D//////4H/fgQAQc4O/ebfPDvt+m22ezbb5599tmwyCAbJx4bwRwAAAAD/jw///FI=")
    private val tick=Mark(746,109,77,53,"Af///4AaAAAAwGd+AQABP////gB////8AP//wPgB//888AP//PxgB//z/kAP8c/8gA+IP+MAGHh/iAAD+f4AAAf/+AAAB//gAAAH/4AAAAf/AAAAB/wAAAAH+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val cancel=Mark(624,109,77,53,"AH///gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA+D4AAAD4+AAAAfvgAAAB/4AAAAH+AAAAA/wAAAAH+AAAAB/4AAAAfvgAAAH4+AAAB+D4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val tick2=Mark(1000,165,60,43,"AAAAAD///4Fu+/8L///6D//j4D//J4B/8+YB/9/AB8b/ABjj8QAP35gAP/wAAH/gAAD/gAAB/AAAA+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val cancel2=Mark(907,165,60,43,"AAAAAD///wAAAAAAAAAAAAAAAAAAAAAAAAAAHh4AADzwAAD/gAAB/AAAA+AAAB/AAAD3gAAHjwAAHAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")

    private val freshPump=Mark(1203,176,64,17,"AAAAAAAAAAA8wAAAPsfMyD7Mzdg338/4M9wPeDHHjnAAAAAA")
    private val labDigit=Mark(1077,629,25,20,"AAH8TgZwd/uD3B7n4yAAAAA=")
    private val wallDigit=Mark(1077,629,25,20,"AAH8wO4PcfOeHODn8wAAAAA=")
    private val cannonDigit=Mark(1080,626,25,20,"/8OAg/S+BcCP9HOjnR/AAAA=")
    private val newRows=listOf(
        Candidate("New Gold Mine",150,true,399,mine,tiny),
        Candidate("New Elixir Collector",150,false,183,pump,tinyGold))
    private val supported=setOf("Laboratory","Cannon","Wall","Barracks","Archer Tower")
    private fun icon(b:Bitmap,x:Int,y:Int,pink:Boolean):Boolean {
        if(!pink) return gold(b,x,y)
        val c=b.getPixel(x,y)
        return Color.red(c)>110 && Color.green(c)<115 && Color.blue(c)>175
    }
    private fun find(b:Bitmap,c:Candidate):Int? {
        val freshRow=c in newRows
        return (106..610).firstOrNull { y ->
            val d=y-c.cy
            icon(b,1584,y,c.elixir) && c.nameMark.at(b,d,9) && c.priceMark.at(b,d,7) &&
                (!freshRow || (if(c.elixir) fresh else freshPump).at(b,d,9))
        }
    }
    private fun countFree(b:Bitmap)=when {
        builders.near(b,6) -> 2
        one.near(b,6) -> 1
        else -> 0
    }
    private fun verified(b:Bitmap,c:Candidate):Boolean {
        if(!icon(b,1270,639,c.elixir) || Color.green(b.getPixel(1050,622))<170) return false
        return when(c.label) {
            "Archer Tower" -> verifiedCost(b)
            "Wall" -> wallDigit.near(b,8) && wall5.near(b,7) && wall5Cost.near(b,6)
            "Cannon" -> cannonDigit.near(b,8) && cannon6.near(b,7) && cannon6Cost.near(b,6)
            "Laboratory" -> labDigit.near(b,8) && lab3.near(b,7) && lab3Cost.near(b,6)
            "Barracks" -> barracks7.near(b,7) && barracks7Cost.near(b,6)
            else -> false
        }
    }
    private fun placement(b:Bitmap,c:Candidate):Boolean {
        val mineRow=c.label=="New Gold Mine"
        val x=if(mineRow) 984 else 724
        val y=if(mineRow) 269 else 242
        val pair=if(mineRow) tick2.near(b,8) && cancel2.near(b,8) else tick.near(b,8) && cancel.near(b,8)
        if(!pair) return false
        var hits=0
        for(i in -90..90 step 3) for(j in -35..35 step 3){
            val p=b.getPixel(x+i,y+j)
            if(Color.green(p)>145 && Color.green(p)>Color.red(p)+55 && Color.green(p)>Color.blue(p)+65) hits++
        }
        return hits>140
    }
    private fun next(b:Bitmap,c:Candidate,stage:Int):Pair<Int,Int>? {
        if(c in newRows) return if(placement(b,c)) (if(c==newRows.first()) 1030 to 186 else 784 to 135) else null
        if(verified(b,c)) return 1165 to 623
        if(stage>1) return null
        if(c.label=="Wall"){
            if(wall.near(b) && wPanelPrice.near(b,8) && wPanelButton.near(b) && gold(b,512,603)) return 466 to 633
            if(wTitle.near(b) && wAction.near(b) && wButton.near(b) && gold(b,1002,544)) return 949 to 579
        }
        if(c.label=="Archer Tower" && title.near(b) && button.near(b) && small.near(b,8) && gold(b,857,546)) return 806 to 580
        return null
    }
    suspend fun buildList(acc:AccessibilityBot,p:android.content.SharedPreferences,spend:Boolean,scanner:com.cocbot.vision.LootScanner){
        val priority=p.getString("priority","").orEmpty().split(",").map{it.trim().lowercase()}.filter{it.isNotEmpty()}
        val reserve=p.getInt("pr",10000)
        val keep=if(p.getBoolean("keepOne",false)) 1 else 0
        val order=p.getInt("po",0)
        val rows=options.filter { it.label in supported } + if(p.getBoolean("newRows",false)) newRows else emptyList()
        val automatic=p.getBoolean("liveWallet",true)
        var wallet:Pair<Int,Int>?=null
        var readings=0
        var opened=false
        var villageFrames=0
        fun pick(b:Bitmap):Pair<Candidate,Int>? {
            if(!panel.near(b) || countFree(b)<=keep) return null
            val visible=rows.mapNotNull { c ->
                val balance=if(automatic) (if(c.elixir) wallet?.second else wallet?.first) ?: 0 else p.getInt(if(c.elixir) "pe" else "pg",0)
                if(balance-c.amount<reserve) null else find(b,c)?.let { c to it }
            }
            return visible.sortedBy { (c,y) -> when(order){1->c.amount;2->-c.amount;3->y;else->0} }
                .minByOrNull { (c,_) -> priority.indexOf(c.label.lowercase()).let { if(it<0) Int.MAX_VALUE else it } }
        }
        var chosen:Candidate?=null
        var stage=0
        var last=""
        repeat(28){
            delay(460)
            if(!acc.gameVisible()) return
            val b=ScreenCaptureService.getInstance()?.captureScreen() ?: return@repeat
            if(stage==0 && !panel.near(b)){
                villageFrames=if(!opened && village(b) && !title.near(b)) villageFrames+1 else 0
                b.recycle()
                last=""; readings=0; wallet=null
                if(villageFrames>=2){
                    if(!acc.buildTap(1476,581){ village(it) && !panel.near(it) && !title.near(it) }) return
                    opened=true
                    delay(1200)
                }
                return@repeat
            }
            if(stage==0 && automatic){
                val current=try { scanner.wallet(b) } catch(e:Exception){ null }
                readings=if(current==null) 0 else if(current==wallet) readings+1 else 1
                if(current!=wallet) last=""
                wallet=current
                if(readings<2){
                    b.recycle()
                    if(it>=9) { BotLogger.warning("Balances uncertain. No upgrade.");return }
                    return@repeat
                }
                if(readings==2) BotLogger.info("Read gold "+current?.first+" and elixir "+current?.second)
            }
            val row=if(stage==0) pick(b) else null
            val c=chosen ?: row?.first
            val point=if(stage==0) row?.let { 1300 to (it.second-16) } else c?.let { next(b,it,stage) }
            b.recycle()
            if(c==null || point==null){last="";return@repeat}
            val id=c.label+point
            if(last!=id){last=id;return@repeat}
            last=""
            val final=point==(1165 to 623) || (stage>0 && c in newRows)
            BotLogger.system(c.label+" • "+c.amount+(if(c.elixir) " elixir" else " gold"))
            if(final && !spend){BotLogger.system("Preview complete • stopped before spending");return}
            val ok=acc.buildTap(point.first,point.second){ frame ->
                if(stage==0) pick(frame)==row else next(frame,c,stage)==point
            }
            if(!ok || final){BotLogger.system(if(ok) "One confirmation sent. Verify in game." else "Screen changed. Stopped.");return}
            chosen=c
            stage++
            delay(1400)
        }
        BotLogger.warning("No verified affordable row or supported next screen. Stopped.")
    }
}
