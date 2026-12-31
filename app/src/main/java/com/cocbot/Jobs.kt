package com.cocbot

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.widget.*
import android.app.AlertDialog
import android.view.MotionEvent
import com.cocbot.service.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.abs

class Jobs(val c: Context) {
    val p = c.getSharedPreferences("village_jobs",0)
    val names = listOf("Buildings and heroes","Walls","Laboratory research","Saved army recipe","Builder Base trip","Clan Castle request","Donate troops","Loot cart","Capital Gold","Achievements","Challenges","Helpers","Pets","Clear obstacles","New buildings","Switch saved village")
    fun key(i:Int) = "job$i"
    fun count(i:Int) = p.getInt(key(i),0)
    fun file(i:Int,j:Int,k:Int) = File(c.filesDir,"job_${i}_${j}_$k.png")
    fun clear(i:Int) {
        val e=p.edit().remove(key(i)).remove("enabled$i")
        for(j in 0 until count(i)) for(k in 0..1) {
            val f=file(i,j,k)
            e.remove(f.name); f.delete()
        }
        e.apply()
    }
    fun teach(activity:MainActivity,uri:Uri,i:Int,done:()->Unit) {
        if(i !in names.indices || count(i)>=32) return
        val b=runCatching {
            val o=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it,null,o) }
            require(o.outWidth in 800..5000 && o.outHeight in 400..3200 && o.outWidth>o.outHeight)
            val src=c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it)!! }
            Bitmap.createScaledBitmap(src,1612,720,true)
        }.getOrNull() ?: run { Toast.makeText(c,"Choose a landscape game screenshot",Toast.LENGTH_LONG).show(); return }
        val view=ImageView(c).apply { setImageBitmap(b); scaleType=ImageView.ScaleType.FIT_CENTER }
        val d=AlertDialog.Builder(activity).setTitle("1. Tap the intended control").setView(view)
            .setNegativeButton("Cancel",null).create()
        val points=mutableListOf<Point>()
        view.setOnTouchListener { _,ev ->
            if(ev.action==MotionEvent.ACTION_UP && points.size<2) {
                val inv=Matrix()
                view.imageMatrix.invert(inv)
                val xy=floatArrayOf(ev.x,ev.y)
                inv.mapPoints(xy)
                val pt=Point((xy[0]*1612/view.drawable.bounds.width()).toInt(),(xy[1]*720/view.drawable.bounds.height()).toInt())
                if(pt.x !in 0..1611 || pt.y !in 0..719) return@setOnTouchListener true
                if(points.isNotEmpty() && abs(pt.x-points[0].x)<96 && abs(pt.y-points[0].y)<48) {
                    Toast.makeText(c,"Pick a separate label, price or heading",Toast.LENGTH_SHORT).show()
                    return@setOnTouchListener true
                }
                points.add(pt)
                if(points.size==1) d.setTitle("2. Tap a different identifying label or price")
                else {
                    val j=count(i)
                    val e=p.edit()
                    val ok=runCatching {
                        points.forEachIndexed { k,a ->
                            val f=file(i,j,k)
                            val crop=Bitmap.createBitmap(b,(a.x-48).coerceIn(0,1516),(a.y-24).coerceIn(0,672),96,48)
                            require(detailed(crop))
                            f.outputStream().use { check(crop.compress(Bitmap.CompressFormat.PNG,100,it)) }
                            e.putInt(f.name,a.y*1612+a.x)
                        }
                        e.putInt(key(i),j+1).putBoolean("enabled$i",false).apply()
                    }.isSuccess
                    if(!ok) Toast.makeText(c,"Choose detailed icons or text, avoiding plain backgrounds",Toast.LENGTH_LONG).show()
                    d.dismiss(); done()
                }
            }
            true
        }
        d.show()
    }
    private fun detailed(b:Bitmap):Boolean {
        var edges=0
        for(y in 0 until 48 step 2) for(x in 2 until 96 step 2)
            if(abs(Color.green(b.getPixel(x,y))-Color.green(b.getPixel(x-2,y)))>60) edges++
        return edges>=20
    }
    private fun matches(b:Bitmap,t:Bitmap,a:Int):Boolean {
        val x=(a%1612-48).coerceIn(0,1516)
        val y=(a/1612-24).coerceIn(0,672)
        var bad=0
        for(v in 0 until 48) for(u in 0 until 96) {
            val q=b.getPixel(x+u,y+v); val r=t.getPixel(u,v)
            if(abs(Color.red(q)-Color.red(r))+abs(Color.green(q)-Color.green(r))+abs(Color.blue(q)-Color.blue(r))>75 && ++bad>138) return false
        }
        return true
    }
    suspend fun runJobs(acc:AccessibilityBot,blocked:(Bitmap)->Boolean):Boolean {
        val queue=names.indices.filter { p.getBoolean("enabled$it",false) }
        val edit=p.edit()
        queue.forEach { edit.remove("enabled$it") }
        if(!edit.commit() || queue.isEmpty() || queue.any { count(it) !in 1..32 }) return false
        for(i in queue) {
            BotLogger.info("Starting "+names[i])
            for(j in 0 until count(i)) {
                val files=(0..1).map { file(i,j,it) }
                val a=files.map { p.getInt(it.name,-1) }
                val crops=files.map { BitmapFactory.decodeFile(it.path) ?: return false }
                if(a.any { it !in 0 until 1612*720 }) return false
                var streak=0
                for(n in 1..24) {
                    delay(450)
                    if(!acc.gameVisible()) return false
                    val frame=ScreenCaptureService.getInstance()?.captureScreen()
                    val good=try {
                        if(frame!=null && blocked(frame)) return false
                        frame!=null && (0..1).all { matches(frame,crops[it],a[it]) }
                    } finally { frame?.recycle() }
                    streak=if(good) streak+1 else 0
                    if(streak>=2) break
                }
                crops.forEach { it.recycle() }
                if(streak<2 || !acc.gameVisible() || !acc.tap((a[0]%1612).toFloat(),(a[0]/1612).toFloat())) {
                    BotLogger.warning("Stopped at "+names[i]+" step "+(j+1))
                    return false
                }
                delay(1300)
            }
            var home=0
            for(n in 1..24) {
                delay(450)
                if(!acc.gameVisible()) return false
                val b=ScreenCaptureService.getInstance()?.captureScreen()
                try {
                    if(b!=null && blocked(b)) return false
                    home=if(b!=null && Tower.village(b)) home+1 else 0
                } finally { b?.recycle() }
                if(home>=2) break
            }
            if(home<2) { BotLogger.warning("Home missing after "+names[i]); return false }
            BotLogger.system(names[i]+" steps sent • Home detected")
        }
        return true
    }
}