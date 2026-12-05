package com.ultron.assistant

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*

class UltronOrbView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private data class Vec3(val x: Float, val y: Float, val z: Float)
    private var angleY = 0f
    private var angleX = 0.35f
    private var pulsePhase = 0f
    private var isSpeaking = false
    private var isListening = false
    private var isJarvisTheme = false
    private val nodes = mutableListOf<Vec3>()
    private val edges = mutableListOf<Pair<Int, Int>>()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 6000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            val v = it.animatedValue as Float
            angleY = v
            pulsePhase = v * 4f
            invalidate()
        }
    }
    init {
        val count = 36
        val goldenAngle = (Math.PI * (3.0 - sqrt(5.0))).toFloat()
        for (i in 0 until count) {
            val y = 1f - (i / (count - 1f)) * 2f
            val radius = sqrt(max(0f, 1f - y * y))
            val theta = goldenAngle * i
            nodes.add(Vec3(cos(theta) * radius, y, sin(theta) * radius))
        }
        for (i in 0 until count) for (j in i + 1 until count) {
            val a = nodes[i]; val b = nodes[j]
            val distSq = (a.x-b.x)*(a.x-b.x)+(a.y-b.y)*(a.y-b.y)+(a.z-b.z)*(a.z-b.z)
            if (distSq < 0.72f) edges.add(Pair(i,j))
        }
        animator.start()
    }
    fun setState(speaking: Boolean, listening: Boolean, jarvisTheme: Boolean = isJarvisTheme) {
        isSpeaking = speaking; isListening = listening; isJarvisTheme = jarvisTheme; invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx=width/2f; val cy=height/2f; val baseR=minOf(cx,cy)*0.62f
        val boost=if(isSpeaking) 1f+0.14f*abs(sin(pulsePhase*1.8f)) else if(isListening) 1f+0.04f*sin(pulsePhase) else 1f
        val r=baseR*boost
        val mainColor=if(isJarvisTheme) Color.parseColor("#38BDF8") else Color.parseColor("#EF4444")
        val coreHot=if(isJarvisTheme) Color.parseColor("#E0F2FE") else Color.parseColor("#FCA5A5")
        val glowMid=if(isJarvisTheme) Color.parseColor("#550EA5E9") else Color.parseColor("#66DC2626")
        glowPaint.shader=RadialGradient(cx,cy,r*1.35f,intArrayOf(coreHot,glowMid,Color.TRANSPARENT),floatArrayOf(0f,0.35f,1f),Shader.TileMode.CLAMP)
        canvas.drawCircle(cx,cy,r*1.35f,glowPaint)
        val hudR=minOf(cx,cy)*0.88f; val deg=Math.toDegrees(angleY.toDouble()).toFloat()
        hudPaint.color=mainColor; hudPaint.alpha=if(isSpeaking)220 else 130; hudPaint.strokeWidth=4f
        val rect=RectF(cx-hudR,cy-hudR,cx+hudR,cy+hudR)
        for(k in 0 until 4) canvas.drawArc(rect,deg+k*90f,52f,false,hudPaint)
        val innerR=minOf(cx,cy)*0.78f; val rect2=RectF(cx-innerR,cy-innerR,cx+innerR,cy+innerR)
        hudPaint.alpha=if(isSpeaking)180 else 90; hudPaint.strokeWidth=2f
        for(k in 0 until 6) canvas.drawArc(rect2,-deg*1.4f+k*60f,32f,false,hudPaint)
        val cosY=cos(angleY); val sinY=sin(angleY); val cosX=cos(angleX); val sinX=sin(angleX)
        val projected=Array(nodes.size){FloatArray(3)}
        for(i in nodes.indices){
            val n=nodes[i]; val rx=n.x*cosY-n.z*sinY; val rz1=n.x*sinY+n.z*cosY
            val ry=n.y*cosX-rz1*sinX; val rz=n.y*sinX+rz1*cosX
            projected[i][0]=cx+rx*r; projected[i][1]=cy+ry*r; projected[i][2]=(rz+1f)/2f
        }
        linePaint.color=mainColor
        for((i,j) in edges){
            val d=(projected[i][2]+projected[j][2])/2f
            linePaint.alpha=(45+d*(if(isSpeaking)190 else 140)).toInt().coerceIn(20,255)
            canvas.drawLine(projected[i][0],projected[i][1],projected[j][0],projected[j][1],linePaint)
        }
        for(p in projected){
            val d=p[2]; nodePaint.color=if(d>0.65f)coreHot else mainColor
            nodePaint.alpha=(80+d*175).toInt().coerceIn(50,255)
            val nodeR=2.5f+d*(if(isSpeaking)4.5f else 3.2f)
            canvas.drawCircle(p[0],p[1],nodeR,nodePaint)
        }
    }
    override fun onDetachedFromWindow(){ animator.cancel(); super.onDetachedFromWindow() }
}