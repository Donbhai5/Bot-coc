package com.cocbot.service
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64

class Alignment {
    private class Anchor(val x:Int,val y:Int,val w:Int,val h:Int,s:String,val lettering:Boolean=false){
        val bits=Base64.decode(s,0)
        fun score(pixels:IntArray,dx:Int,dy:Int):Int {
            var errors=0
            var i=0
            val size=((w+1)/2)*((h+1)/2)
            for(j in 0 until h step 2) for(k in 0 until w step 2){
                val v=pixels[(y+j+dy)*1612+x+k+dx]
                val bright=if(lettering) (v and 255)>125 else (v shr 16 and 255)>201 && (v shr 8 and 255)>186
                val expected=(bits[i/8].toInt() and (128 shr (i%8)))!=0
                if(bright!=expected && ++errors*100>size*10) return 999
                i++
            }
            return errors*1000/size
        }
    }
    private class Layout(val label:String,val a:Anchor,val b:Anchor)
    private val villageText=Layout("Village",Anchor(50,680,95,21,"AAAAAAAAAAAAAAAAP8ADg44APeADg44AHcfv/+5+H8Dvj47nHO/jg47/HO5jg47wH+fjg45+AAAAAAAAAAAAAAAA",true),Anchor(1472,680,90,21,"AAAAAAAAAAAEAAAD/ABnA4AO9zA4HAB/OdnP4AP9zs7nABzudnc4AP9/M7/AAwAAABgAAAAAAAAAAAAAAAA=",true))
    fun villageLabels(b:Bitmap):Boolean {
        val pixels=IntArray(1612*720)
        b.getPixels(pixels,680*1612,1612,0,680,1612,21)
        return villageText.a.score(pixels,0,0)<=100 && villageText.b.score(pixels,0,0)<=100
    }
    private val layouts=listOf(
        villageText,
        Layout("Village",Anchor(50,680,95,21,"AAAAAAAAAAAAAAAAH8AAAAAAPeADg44AHMfv7+5+H8Djg47mHOZjgw7+HO5jgw7gH8fjgw48AAAAAAAAAAAAAAAA"),Anchor(1472,680,90,22,"AAAAAAAAAAAAAAAD/ABmAwAOYAAwGAB+OZmPwAOdzMzmABzuZmcwAP8/Mx+AAAAAAAAAAAAAAAAAAAAAAAA=")),
        Layout("Builders",Anchor(1224,16,241,21,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAD+AG4GYAAAAOBzAAAAAAAzMQcDB7PzwOA5j78fHz4fGdufm9u7gHgfzNnZ3dgc7O3czf3d8HAP7+/M7++Od3buZt7+HB8HNwfmdwDH8fMz8mYGeAIDmPM58POAAAAAAAAfAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="),Anchor(1557,12,42,28,"AAAAAAAAAAAHjgAe4AB+AAPwAB+AAf4ADnAA4cAAAAAAAAAAAA==")),
        Layout("Research",Anchor(539,34,522,31,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAfgAAAAAAAAAAAAAAAAAAeAAeAAAAAAAAAAAAAAADwAA/8AAAAAAAAAAAAAAAAAADwADwAAAAAAAAAAAAAAAeAAHwPDh/h/gfwfwDx5zx4/weAAeB/gAAA/4P/f+D/ADwfx8B4c/+f+P8f+AOfOePH+f/Af+f+AOHH/j77/4/4D+P/PgPHnjzx54Dx4B79zx4D7/AD+Dx4Bw48eefePAPn/z558B/88eePPwefAP/+f/H/DwADwePAOHHjzzzx4f88effPgP/njzx4/3/wB//z/754eAAeDx4Bw48+eef+Pnnjz/5+B4c8eePAeeAAH78ePePDwADwePAPPH/j/z/x498eeAH/vDn/z/w/z/gA+fjx7/4eAAeD/wB/4/gD+efP/n/z/wD44cf8P8PgD8AHx8ePP+DwADgP8AH+HAADzx4/4f+B+AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA4AP8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHAB8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),Anchor(1364,26,60,48,"AAAAAAAAAAAAAAAAAAAAAAAAAAHwfgAH4/AAD9+AAD/8AAB/4AAA/wAAA/wAAB/4AAD/8AAD9+AAH4+AAPwfAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")),
        Layout("Laboratory",Anchor(590,511,431,30,"PAD+f+P/nvh/3/3/z3zzgDx99/545/54ADwcPAAef/PHnjgH38Hjzh5/ADh97x55z554APgcPAP+ePPHnnj/w8Hjzzw/ADh97/45z/54AD4cPAeeePPHn/Djw8Hrz/geADh8D/A/j/B4AB4cP+eeePPHn/Hjw8Hjz3geADw/74A/D4A4AD48P+f+f+P/Hnj/w8H/jzwcAD4/5/wfB/w4B/x8AAP4HgB8HDB+AwB+DhgAAAYAADgAADwAA+BgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAAAAAAADAAAAAAAAAAAAAAAAAAAAEAAAAD/AAAAAAAAAAAAAAAAAAAAAAA////8AAAAAAEDwAAAAAf////////8AAf/////////AAAAAAB74AAAAB//////////AB//////////gAAAAAb78AAAAB//////3/+BAB/////"),Anchor(964,605,112,19,"35gOw7fMM/3fPPn2b7LgAAAAAAAA9UGAQDBmAO1AgIAgAAB4ABUAAAAA/gABgAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAA==")),
        Layout("Achievements",Anchor(211,394,337,23,"////////////////////////////8x/////+f////////5//////////9u////7Wzf/w//ff/7f///////b/+zPnOPd+Bv+fn3vp7sH2p8577mMPffub/N/bM3js2b29hm3Zt2d7N7fMPv3N/v/vGbv27939w/b80/f9+/jH32bu23D3rN+79w7+4ZtwecN24b1477c+YYd9kET4OG/DBu0O2hqDDcClx8IACQA+GIgB8geMABAgYYEAAIDGB///////////gf////////////////////////////////////////////////////////////////////////A="),Anchor(180,72,163,23,"////////////+D/////////////8ED/8AP//8AA//3nhj3+gPDnubw/e+43Od/Hy4Bh95/52c53M7n7md3v/jz7+c7mOOZ3e7umfvB/MY45nB7mab+wHc/rtmfngAMP4fAAAgwAA+AQw/g8AACDAID//////////////")),
        Layout("Welcome",Anchor(520,72,574,46,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHg8AAAAAAAAAAAAAAAAAH/+AAAAAAAAAAAGAAAPAAAAfx+H4fj4AAD8AAAAAAAAAAAAA//8AAAAAHwAAA/+AAA+AAAD/z8Hx/HwAAH4AAAAAAAAAAAAB/38AAAAAPgAAH/8AAB8AAAH4HwPz/Pgf8PwH8H/g/h/AP+AB+H4P/gH8fDwAP8B8HgAD/gPgPgfn+fH/8fj/4f/x/D/H/8AB8Pwf/j/8+PwA/gD4PHx//A/AfA/f+8fz4/P8B//j/P+P78AD8+AA/H8B8/AB+AHwePj+/P/4+B///4/Hx+fgD4fn+/8fD4AP/8AB+PgD78AD8APh8fPw+f/x8B///x8fz8/AHw/P//5+PwAf/+B/8/AH/wAH4Af/4+fj8/4DwD/3/j//n58APh+f//z//gA/D+P/5+AP/AAPwA//x8//4PwDgH/P/H4APz4AfD89/Pn4AAB+H8/Hz8Af/AAfgB//j5+AAfgAAP+P8PwAfn4A+H758fPwAAD8P58Pn4A+/AA//j4PHz8AA/AAAP8f4f/w/P/x//nz4+f/wAH//j//P/58/AB//nwePn/8B+A8Afw/wf/h+P/h/+Pjh8P/gAP//D/+H/z4/AA//Ph8fD/4D8B8AAAAAAAAAAAAAAAAAAAAAAP/AD8AAAAAAAAAAfAAAAAAAADwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Anchor(780,572,94,36,"////////////////////////////////////////v//////3gBG//eAA/zAAAAABz2c/cwADnvwOfAAHPfH8cAAOe3OY4AAf5nPxwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==")),
        Layout("Battle menu",Anchor(207,474,208,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAAAAAHAAAAAAD+YAAHAAAHjwADAAAA4AeMBwH8B98fhwHmOOBnzH8AHA//Ad/nBjj+Z9znAHwP/wfHDgf44Gb9xwGcDvc5xw4H+OBmfccDnA5nuccPBjjgZjz/AfwOY5/DA+Y4AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),Anchor(96,666,86,35,"AAAAAAAAH4GY4AADgDAcAAB+fmOAAA4czHAAAcOZjgAAPz8RgAAAAAAAAAAAAAAAAAAAAAAAHwAAAAADc/Oc5gDOZnvNgB3Nz/jgB/m5MxgAw7MgYQAAAAAAAAAAAAAAAA==")),
        Layout("Army",Anchor(1320,572,150,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/g4HAAAHAcAAH8HA4AAA4DgAAzn+/z+fnOcAAOePB4Bzg7jAABzwwHH+4H4YAAf+GA453A7gAADhwwHHOf3MYAAAAAAAAAAADAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),Anchor(307,118,128,18,"AAAAAAAAAAAAAAAAAAAAAAc8AAfAAAAAB7zMBufnOZgH/HgM5mf48AzMMA/nx9hgDMwwHGbE2GAEAAAAAAAAAAAAAAAAAAAA")),
        Layout("Scout",Anchor(1455,513,104,32,"///////////////////////////////////wCD///8D/frv///3v9/OgYYYeH385/xzn/ff/nnH8f99/+89PgeH3P7/k+R4/cfvAX83v9x+f687e/wQAALgED/BAAAggQP////+DP/8="),Anchor(33,552,144,30,"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAIAAQDAAAAAAB4AAwcwAYY4ABw9hwMx9/+78B89uwPw84Y7MBw3swM7MYY7AB+3vwPz8YY74AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")),
        Layout("Result",Anchor(702,184,210,44,"//gAAD/////+AAAP///8AAB//////8AAB////wAB///////8AAf///+AA////////4AD////4A/////////4A///wOBA//+A/////////4d3j3//33/////////Pk8e//++///4A/jw/58vgGABnwwAMfAAIB/Hx4An/B/4/8P/x4fPQ+PDx/5//f/x+/PjwgHzwefgP/j4fPj4+8AAfeDz4AHwfD58Pj/AAD/iefDg+D4fP/4PwAAf8Dz58H3fb5/+A8AAB/AefgM+74fPvwHgAAP4Dz/9n3P/x8/A8AAA+AcD/M84/8Pj4HgAAAAAAAAgHAAAAAAAAAAAAAAAAAYAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="),Anchor(752,596,110,59,"/////////vz/83/////+gG7CAAgHnP4/Nd/PnznO/mu53z/n/HDXc7//zwDpjv53u8/F2/neZ2IBmyADmIAAADBgAAAAIADh8eCI+AccAAAAAAAOOPjzweAAH/f555/gAD/uc/85wABx3Gf+f4AA47nNzOAAAcc/mRj8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA")),

    )
    data class Match(val label:String,val dx:Int,val dy:Int)
    @Volatile var locked:Match?=null
        private set
    private var previous:Match?=null
    fun measure(b:Bitmap):Match? {
        val pixels=IntArray(1612*720)
        b.getPixels(pixels,0,1612,0,0,1612,720)
        var best=201
        var result:Match?=null
        for(l in layouts) for(y in -8..8) for(x in -8..8){
            val first=l.a.score(pixels,x,y)
            if(first>100) continue
            val second=l.b.score(pixels,x,y)
            if(second>100) continue
            if(first+second<best){
                best=first+second
                result=Match(l.label,x,y)
            }
        }
        return result
    }
    fun calibrate(b:Bitmap):Match? {
        val m=measure(b)
        val prior=previous
        if(m!=null && prior!=null && prior.label==m.label && kotlin.math.abs(prior.dx-m.dx)<=1 && kotlin.math.abs(prior.dy-m.dy)<=1) locked=m
        previous=m
        return locked
    }
    fun correct(b:Bitmap):Bitmap {
        val m=locked ?: return b
        if(m.dx==0 && m.dy==0) return b
        val out=Bitmap.createBitmap(1612,720,Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b,-m.dx.toFloat(),-m.dy.toFloat(),null)
        b.recycle()
        return out
    }
}