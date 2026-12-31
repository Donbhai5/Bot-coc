package com.cocbot.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import com.cocbot.*
import android.graphics.Path
import android.graphics.PointF
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AccessibilityBot : AccessibilityService() {

    companion object {
        private const val TAG = "AccessibilityBot"
        var instance: AccessibilityBot? = null
    }

    fun gameVisible(): Boolean {
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != "com.supercell.clashofclans") return false
        val bounds = android.graphics.Rect()
        root.getBoundsInScreen(bounds)
        val dm = resources.displayMetrics
        return dm.widthPixels > dm.heightPixels && bounds.width() >= dm.widthPixels * 0.95 &&
            bounds.height() >= dm.heightPixels * 0.95
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.d(TAG, "AccessibilityBot terhubung")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /**
     * Tap di koordinat tertentu
     */
    suspend fun tap(x: Float, y: Float, duration: Long = 50): Boolean {
        Log.d(TAG, "[ACTION] Tap di (${x.toInt()}, ${y.toInt()})")
        return performGesture(x, y, x, y, duration)
    }

    suspend fun tap(point: PointF, duration: Long = 50): Boolean {
        return tap(point.x, point.y, duration)
    }

    /**
     * Swipe dari satu titik ke titik lain
     */
    suspend fun swipe(
        startX: Float, startY: Float,
        endX: Float, endY: Float,
        duration: Long = 300
    ): Boolean {
        Log.d(TAG, "[ACTION] Swipe (${startX.toInt()},${startY.toInt()}) -> (${endX.toInt()},${endY.toInt()})")
        return performGesture(startX, startY, endX, endY, duration)
    }

    /**
     * Long press
     */
    suspend fun longPress(x: Float, y: Float, duration: Long = 800): Boolean {
        Log.d(TAG, "[ACTION] Long press di (${x.toInt()}, ${y.toInt()})")
        return performGesture(x, y, x, y, duration)
    }

    /**
     * Deploy pasukan — tap acak di area tertentu
     * Untuk COC, biasanya deploy di sekitar border base musuh
     */
    suspend fun deployTroops(
        count: Int,
        areaLeft: Float, areaTop: Float,
        areaRight: Float, areaBottom: Float,
        delayMs: Long = 100
    ) {
        Log.d(TAG, "[ACTION] Deploy $count troops di area ($areaLeft,$areaTop)-($areaRight,$areaBottom)")
        repeat(count) {
            val x = areaLeft + Math.random().toFloat() * (areaRight - areaLeft)
            val y = areaTop + Math.random().toFloat() * (areaBottom - areaTop)
            tap(x, y)
            delay(delayMs)
        }
    }

    /**
     * Deploy di 4 sisi base musuh (strategi umum farming)
     * Screen COC 720x1612, area game kira-kira tengah layar
     */
    suspend fun deployAllSides(troopsPerSide: Int = 5) {
        deployTroops(troopsPerSide,450f,110f,1100f,145f)
        deployTroops(troopsPerSide,450f,515f,1100f,555f)
        deployTroops(troopsPerSide,250f,210f,300f,460f)
        deployTroops(troopsPerSide,1280f,210f,1330f,460f)
    }

    suspend fun buildTap(x:Int,y:Int,check:(android.graphics.Bitmap)->Boolean)=
        performGesture(x.toFloat(),y.toFloat(),x.toFloat(),y.toFloat(),50,check)

    private suspend fun performGesture(
        startX: Float, startY: Float,
        endX: Float, endY: Float,
        duration: Long, verify:((android.graphics.Bitmap)->Boolean)?=null
    ): Boolean {
        for(attempt in 1..5) {
            if(!gameVisible()) return false
            val b=ScreenCaptureService.getInstance()?.captureScreen()
            if(b!=null) {
                val ok=try { if(verify==null) BotService.getInstance()?.allowed(b,startX.toInt(),startY.toInt())==true else BotService.getInstance()?.buildAllowed(b)==true && verify(b) }
                    finally { b.recycle() }
                if(!ok) {
                    BotLogger.warning("Blocked unverified gesture or premium prompt")
                    BotService.getInstance()?.pauseBot()
                    return false
                }
                return dispatchChecked(startX,startY,endX,endY,duration)
            }
            delay(65)
        }
        BotService.getInstance()?.pauseBot()
        return false
    }

    private suspend fun dispatchChecked(startX:Float,startY:Float,endX:Float,endY:Float,duration:Long):Boolean = suspendCancellableCoroutine { cont ->
        if (startX !in 0f..1611f || endX !in 0f..1611f || startY !in 0f..719f || endY !in 0f..719f || !gameVisible() || BotService.getInstance()?.inputEnabled() != true ||
            ScreenCaptureService.getInstance() == null) {
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val bounds=android.graphics.Rect()
        val root=rootInActiveWindow
        if(root?.packageName?.toString()!="com.supercell.clashofclans"){
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        root.getBoundsInScreen(bounds)
        if(bounds.height()<=0 || kotlin.math.abs(bounds.width()*720f/bounds.height()-ScreenCaptureService.SCREEN_WIDTH)>3f){
            BotLogger.warning("Game bounds do not match capture • "+bounds)
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val m=ScreenCaptureService.getInstance()?.alignment?.locked
        if(m==null || listOf(startX,endX).any { it+m.dx !in 0f..1611f } || listOf(startY,endY).any { it+m.dy !in 0f..719f }){
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val sx = bounds.width() / 1612f
        val sy = bounds.height() / 720f
        val path = Path().apply {
            moveTo(bounds.left+(startX+m.dx)*sx,bounds.top+(startY+m.dy)*sy)
            lineTo(bounds.left+(endX+m.dx)*sx,bounds.top+(endY+m.dy)*sy)
        }

        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        BotLogger.info("Gesture $startX,$startY → "+(bounds.left+(startX+m.dx)*sx).toInt()+","+(bounds.top+(startY+m.dy)*sy).toInt())
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription) {
                if (cont.isActive) cont.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription) {
                Log.w(TAG, "Gesture dibatalkan")
                if (cont.isActive) cont.resume(false)
            }
        }, null)

        if (!dispatched) {
            Log.e(TAG, "Gesture gagal di-dispatch")
            if (cont.isActive) cont.resume(false)
        }
    }

    private suspend fun delay(ms: Long) {
        kotlinx.coroutines.delay(ms)
    }
}
