package com.surveyx.gnss.v3.data
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.surveyx.gnss.v3.core.*
import java.io.OutputStream
import java.util.Locale
object SurveyReport {
    fun write(project:LocalProject,title:String,out:OutputStream) {
        val document=PdfDocument()
        val rows=project.points.filter{!it.deleted}
        val batches=rows.chunked(24).ifEmpty{listOf(emptyList())}
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        fun clean(s:String)=s.replace(Regex("[\\p{Cntrl}]")," ")
        fun fit(s:String,width:Float):String {
            val v=clean(s);if(paint.measureText(v)<=width)return v
            val count=paint.breakText(v,true,width-12,null)
            return v.take(count)+"..."
        }
        try {
            batches.forEachIndexed{index,batch->
                val page=document.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create())
                val canvas=page.canvas
                paint.color=Color.rgb(8,21,37);canvas.drawRect(0f,0f,595f,96f,paint)
                paint.color=Color.WHITE;paint.textSize=21f;paint.typeface=Typeface.DEFAULT_BOLD
                canvas.drawText(fit(title.ifBlank{"Survey observations"},535f),30f,39f,paint)
                paint.textSize=12f;canvas.drawText("SURVEYX GNSS PRO / FIELD REPORT",30f,67f,paint)
                paint.color=Color.DKGRAY;paint.typeface=Typeface.DEFAULT;paint.textSize=11f
                canvas.drawText(fit("Project: "+project.name,535f),30f,119f,paint)
                canvas.drawText("CRS: "+(project.crs?:"Not set")+" | Points: "+rows.size,30f,137f,paint)
                canvas.drawText("Grid metres; height datum must be verified. Not a certified survey.",30f,155f,paint)
                val columns=floatArrayOf(30f,125f,218f,310f,388f,466f)
                val labels=listOf("ID","Easting","Northing","Height","H. accuracy","Source / fix")
                paint.color=Color.rgb(220,230,240);canvas.drawRect(26f,170f,569f,194f,paint)
                paint.color=Color.BLACK;paint.typeface=Typeface.DEFAULT_BOLD;paint.textSize=10f
                labels.forEachIndexed{i,s->canvas.drawText(s,columns[i],186f,paint)}
                paint.typeface=Typeface.DEFAULT;paint.textSize=9f
                fun num(v:Double?)=v?.let{String.format(Locale.ROOT,"%.3f",it)}?:"—"
                batch.forEachIndexed{i,p->
                    val y=210f+i*24
                    if(i%2==0){paint.color=Color.rgb(244,247,250);canvas.drawRect(26f,y-12,569f,y+8,paint)}
                    paint.color=Color.BLACK
                    val values=listOf(p.name,num(p.e),num(p.n),num(p.height),num(p.accuracy),p.source+"/"+p.fix)
                    values.forEachIndexed{j,v->canvas.drawText(fit(v,if(j==5)100f else columns[j+1]-columns[j]-5f),columns[j],y,paint)}
                }
                paint.color=Color.DKGRAY;paint.textSize=9f
                canvas.drawText("Unknown accuracy is not zero. Imported points are unverified.",30f,812f,paint)
                canvas.drawText("Page "+(index+1)+" / "+batches.size,480f,828f,paint)
                document.finishPage(page)
            }
            document.writeTo(out)
        }finally{document.close()}
    }
}
