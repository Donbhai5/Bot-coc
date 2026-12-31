package com.cocbot
import android.graphics.Bitmap
import android.graphics.Color
import com.cocbot.service.*
import kotlinx.coroutines.delay

object Protection {
    private val labName=Tower.Mark(590,511,431,30,"PAD+f+P/nvh/3/3/z3zzgDx99/545/54ADwcPAAef/PHnjgH38Hjzh5/ADh97x55z554APgcPAP+ePPHnnj/w8Hjzzw/ADh97/45z/54AD4cPAeeePPHn/Djw8Hrz/geADh8D/A/j/B4AB4cP+eeePPHn/Hjw8Hjz3geADw/74A/D4A4AD48P+f+f+P/Hnj/w8H/jzwcAD4/5/wfB/w4B/x8AAP4HgB8HDB+AwB+DhgAAAYAADgAADwAA+BgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAAAAAAADAAAAAAAAAAAAAAAAAAAAEAAAAD/AAAAAAAAAAAAAAAAAAAAAAA////8AAAAAAEDwAAAAAf////////8AAf/////////AAAAAAB74AAAAB//////////AB//////////gAAAAAb78AAAAB//////3/+BAB/////")
    private val research=Tower.Mark(964,605,112,19,"35gOw7fMM/3fPPn2b7LgAAAAAAAA9UGAQDBmAO1AgIAgAAB4ABUAAAAA/gABgAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val choose=Tower.Mark(540,32,525,31,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAf8AAAAAAAAAAAAAAAAAADwADwAAAAAAAAAAAAAAAeAAB/4A4AAAAAAAAAAAAAMAAHgAHgAAAAAAAAfgAAAAA8AADwHjx/w/4/4/4B48548/4f8A/4/4A4cf+P/P/D/gB4/4PgPDnzz754D7wBz5zx4Dz/4D/z74Dw488eeePAPD/z54fAf/PHnjzwHjwD37n/wPw8AB8PjwHhx48888eA/Pvnjw+A/+ePPHv/f/gH//P/n/h4AB4eHgHDjx55578f+ePP/h8B888ecPA++AAP78fPePDwADw8PAOHHvj7z/x494eeAD/7x5488eB98AAP348c8eHgAHh8+Af+P+H/nvjx748+AD/3jx/x/4/x/wAfHx45/8PAAPB/4A/8eAAPPHn/z/5/4AAHAAAAABgAAAAAADgA4AAAAAAAAAAA4AA+AADgA/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABwAf4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val goblin=Tower.Mark(446,564,124,56,"AAAAAAAA/AAAAAAAAAf4BAAAAAAAf+AwAAAAAAH/wAAAAAAAAD8AAAAAAAAABAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAfAAAAAAAAAwAAAAAAAAAIAAAAAAAAACGAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAAAAAAAQQAAAAAAAAIAAAAAAAAD4AAAAAAAOAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABhg4A4ODgAAb+/h/P38AAGxs4c3NzAAA==")
    private val price=Tower.Mark(445,617,105,19,"GZuYM7OzgMzcwZ2dnAZm5gzs7OAz8/B+fn4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val title=Tower.Mark(485,31,644,35,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAeAAAAH8AAB4APHgAAADwAAAB8AAAAAAAB8Af8P+AfD4AAAAAAAAAAD4AAAD/wAAHgB8eAAAAPAAAAHwAAAAAAAHwB/4/4B8Pj/wP/P/A/4APgPwAfwAfweAHwAeDAA8AfwAfAAfAgwB8fAAPnPgHw+f/B/8//D/wA+P/gB8AH/h/wfHn8cAf/P/gB8A/+eHn/x8AA+A+AfD58ePnz48AfD/5+eAPh4+PH/x8efxwD/9+fAHwHx48cfPnwAHgHwB8Pnx8+fPj4D8fPnx4A+fjw8ePnx5/vAA8Hw8AfAfHjzz4+fAB/B8AHw+fHzx8+/H/z4+f/wD4fPDx4+fHn/8ADwfDwB8B/+POP/58AA/HwAfD58+Pnz/4+PPj5/gAPh88PHj58ee/wAPB8PAHwH+Af4/wHwAB8AAA//n/w//P/j48+PnwAA//zw8ePjx55/AA8Hx8Af+fAB/D4AfAAPgAAD/8f4Af8+fP/x/+f/AB//P/x/8PHHH8ADwP/wB/5/8D4H/h8Af+HwAH/h4AAHj48f/D/4P8AA/8f+H/g8ccPgAPAf8AH/g/wPgH+HwB/gfAAAAHgAf+AAAAAAAAAAAAHwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAeAB/gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val confirm=Tower.Mark(1094,576,144,22,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/////////////////////////////////////4P//+AH////+Hv//8+z////+/gAAFwAAAmf+4H88xwz+Off")
    private val amount=Tower.Mark(1066,633,144,23,"Dn/P+A/9/5/wDvHOPA4945x4DvHOPA4945x4DvXOPA4945x4DvHOPA4955x4Dn/P+A/4/5/wAA4BwAHAPAPAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val finish=Tower.Mark(1080,589,171,25,"/////////////////////////////AAf+H///wZ////383/t///xxP///9/MACAAAd8wAAAPODfMz8xnfs/nO7z83zN4OZ3/Od3s84N/zfz+d3znP/PODd8wc5nd85z/3zs3PM/MZ3PP8898DAAAAAAcAAAAAfAwAAACAHAAAIAH//////////////w=")
    private val progress=Tower.Mark(577,32,453,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHAAAAAAAAAAAAAAAAAAAAA8PAAAAAAAAAAeAAAeAAAAAAAAAAAAAAAAAAAAB4eAAA/gAAAAA8AAAQAAAAAAAAAAH4AAAAAAAADw8/8P/P/D/gB5/4AZ+OAf+P/D/j/5/4/8f4/wHh5548eefAPD/z7wDz+cA88ePPvnnzzx958D4APDzx5488eA+P/vngHn84B488eePPPHj3jzwHgAeHnjzx574/88Pf/APP/wDx5748eeePfP/n/P+A8PPfH3z/h554e+AAec/gHvj/h48+8f8fAAfA8B/+f8P/nvnzzx58AA85/AP+Hvjx5/498+AA8B4B/48AAePPH/j/x/wA5x+AeAPPn/gDx54/4/5/gAAB4AB8AADAA/AAAAAAAA4AAAAAAPgAAAAwBgAAADwA/wAAAAAAAAAAAAABwAAAAAH+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")
    private val builder=Tower.Mark(604,205,398,70,"/////////////////////////////////gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/4PDgB4AAADx4APAAAAAAAAAAAAAAAAAA/+Hj4A8AAAB48AHgAAAAAAAAAAAAAAAAAf/Dx4AeAAAAAeADwB8f+APgA/wf8AHgAAPvh48AP/D4+ePAB4f+P/h/wAf+f/j/4AAHj48eAH/x8fPHh/8fvnj5+AAAfPjx88AAHx8ePAD78+Pnjx/+PDzw8+AAAPnh98fAAD4+PHgB4ffHzx48PH/54+f8AH/z58//gAD//HjwA8PPj548+Hj/w/+B/gHx5/8f/AAB//zx4AePnx88efDx4Af/AHwD48/+PgAAA8D548AP/x/8ePH/4/+PPg/wB/+fPn/wAA+B88eAH/wf8PHh/8H/Hh4/gAf/Pjwf4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAHgAAAAAAAAAAAAAAAAAAAAAAPAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAHgAAAAAAAB4AAAAAAAAAAAAAAAAAAAAAADwg+Pn/Hhw8AAAAAAAAAAAAAAAAAAAAAAB/8fHz8D54cAAAAAAAAAAAAAAAAAAAAAAA//Pjz4A/4OAAAAAAAAAAAAAAAAAAAAAAAeHnx5/gP4HAAAAAAAAAAAAAAAAAAAAAAAPDz48f+D4AAAAAAAAAAAAAAAAAAAAAAAAHj58eAfB4AAAAAAAAAAAAAAAAAAAAAAAAD/8f/A/A8A4AAAAAAAAAAAAAAAAAAAAAAB/8P/D/AeA8AAAAAAAAAAAAAAAAAAAAAAAAAAABAAAAMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")
    private val instant=Tower.Mark(910,590,78,30,"AAAAAAAfsAwAABgOwezAPN22GYBhr2O/AMNOz2YAAAAAAAAAAAAAAHIAAAAA9Pk2AAH7M/wAAnZneAAE587gAAAAAAAAAAAAAAA=")
    private val ach=Tower.Mark(211,394,337,23,"////////////////////////////8x/////+f////////5//////////9u////7Wzf/w//ff/7f///////b/+zPnOPd+Bv+fn3vp7sH2p8577mMPffub/N/bM3js2b29hm3Zt2d7N7fMPv3N/v/vGbv27939w/b80/f9+/jH32bu23D3rN+79w7+4ZtwecN24b1477c+YYd9kET4OG/DBu0O2hqDDcClx8IACQA+GIgB8geMABAgYYEAAIDGB///////////gf////////////////////////////////////////////////////////////////////////A=")
    private val claim=Tower.Mark(1224,446,169,20,"/////////////////5//w//////409t7fDP3/3+f/zZw34OdHceTJ8+xw4YO3uDm7N0G7n4cM/b/B+f3+ffmYP27ttg7uD3dvzMA7PgwwMg4zHyY+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val reward=Tower.Mark(918,428,145,22,"AAAAAAAAAAAAIAAAAAAAAAAAA/gBAQQgAHAgAf4AAAEAAjgBAOc/s7Pz+Dz4AHe539g5nO5w4D+fz/zO/OcfAB3vA97nbjODkA5g8c4/M5/PHAAAAAAAAAAAAAAAAAAAAAAAAAA=")
    private val profile=Tower.Mark(180,72,163,23,"////////////+D/////////////8ED/8AP//8AA//3nhj3+gPDnubw/e+43Od/Hy4Bh95/52c53M7n7md3v/jz7+c7mOOZ3e7umfvB/MY45nB7mab+wHc/rtmfngAMP4fAAAgwAA+AQw/g8AACDAID//////////////")

    private fun purple(b:Bitmap,x:Int,y:Int):Boolean {
        var hits=0
        for(i in -5..5) for(j in -4..4) {
            val c=b.getPixel(x+i,y+j)
            if(Color.blue(c)>145 && Color.red(c)>120 && Color.green(c)<110) hits++
        }
        return hits>=55
    }
    private fun gem(b:Bitmap,x:Int,y:Int):Boolean {
        var hits=0
        for(i in -8..8 step 2) for(j in -6..6 step 2) {
            val c=b.getPixel(x+i,y+j)
            if(Color.green(c)>178 && Color.red(c)>112 && Color.green(c)>Color.blue(c)+65 && Color.green(c)>Color.red(c)) hits++
        }
        return hits>=36
    }
    fun danger(b:Bitmap)=builder.near(b,8) || progress.near(b,8) ||
        (finish.near(b,9) && gem(b,1229,660)) || (instant.near(b,8) && gem(b,950,572))
    fun green(b:Bitmap,x:Int,y:Int):Boolean {
        var hits=0
        for(i in -42..42 step 3) for(j in -16..16 step 2) {
            val c=b.getPixel((x+i).coerceIn(0,1611),(y+j).coerceIn(0,719))
            if(Color.green(c)>174 && Color.green(c)>Color.red(c)+12 && Color.green(c)>Color.blue(c)+42) hits++
        }
        return hits>165
    }
    private fun rewardRow(b:Bitmap):Int {
        if(!profile.near(b,9) || !ach.near(b,9)) return -1
        for(n in 0..2) for(y in (n*77-3)..(n*77+3)) {
            if(claim.at(b,y,9) && reward.at(b,y,9) && gem(b,1070,466+y) && green(b,1229,455+y)) return 455+y
        }
        return -1
    }
    private fun labStep(b:Bitmap):Int = when {
        labName.near(b,8) && research.near(b,9) -> 1
        choose.near(b,8) && goblin.near(b,5) && price.near(b,8) && purple(b,568,628) -> 2
        title.near(b,7) && confirm.near(b,8) && amount.near(b,6) && purple(b,1272,645) -> 3
        else -> 0
    }
    suspend fun run(acc:AccessibilityBot,mode:Int) {
        var stage=0
        var previous=-1
        var misses=0
        val claimed=mutableSetOf<Int>()
        repeat(42) {
            delay(450)
            if(!acc.gameVisible()) return
            val b=ScreenCaptureService.getInstance()?.captureScreen() ?: return@repeat
            val code=try {
                if(danger(b)) { BotLogger.warning("Busy or premium screen • stopped"); return }
                if(mode==6) rewardRow(b) else labStep(b)
            } finally { b.recycle() }
            if(code<=0 || (mode!=6 && (code<=stage || (stage==0 && code==3)))) {
                previous=-1
                if(++misses>=10) { BotLogger.info("No further verified action • stopped"); return }
                return@repeat
            }
            if(code!=previous){ previous=code; return@repeat }
            previous=-1; misses=0
            if(mode==6) {
                val row=(code-455+3)/77
                if(!claimed.add(row) || !acc.tap(1302f,code.toFloat())) return
                BotLogger.info("Achievement claim sent • row "+(row+1))
            } else {
                if(code==3 && mode==4){ BotLogger.info("Preview • Goblin 3 costs 100,000 elixir"); return }
                val ok=when(code){
                    1 -> acc.tap(1018f,591f)
                    2 -> acc.tap(510f,565f)
                    3 -> acc.tap(1145f,619f)
                    else -> false
                }
                if(!ok) return
                stage=code
                if(stage==3){ BotLogger.info("Goblin research confirmation sent once • check progress"); return }
            }
            delay(1900)
        }
    }
    fun recheck(b:Bitmap,x:Int,y:Int):Boolean = when {
        x==1145 && y==619 -> labStep(b)==3
        x==1018 && y==591 -> labStep(b)==1
        x==510 && y==565 -> labStep(b)==2
        x==1302 && y in 452..612 -> kotlin.math.abs(rewardRow(b)-y)<=3
        else -> true
    }
}