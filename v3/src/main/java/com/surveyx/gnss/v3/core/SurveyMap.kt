package com.surveyx.gnss.v3.core

import kotlin.math.*

data class GridPoint(val e:Double,val n:Double)
data class MapPixel(val x:Double,val y:Double)
data class MapViewport(val center:GridPoint,val pixelsPerMetre:Double) {
    init { require(center.e.isFinite() && center.n.isFinite() && pixelsPerMetre.isFinite() && pixelsPerMetre>0) }
    fun toPixel(p:GridPoint,width:Double,height:Double)=MapPixel(width/2+(p.e-center.e)*pixelsPerMetre,height/2-(p.n-center.n)*pixelsPerMetre)
    fun toGrid(p:MapPixel,width:Double,height:Double)=GridPoint(center.e+(p.x-width/2)/pixelsPerMetre,center.n-(p.y-height/2)/pixelsPerMetre)
    fun transform(anchor:MapPixel,dx:Double,dy:Double,zoom:Double,width:Double,height:Double):MapViewport {
        if(!zoom.isFinite() || zoom<=0 || !dx.isFinite() || !dy.isFinite() || !anchor.x.isFinite() || !anchor.y.isFinite())return this
        val world=toGrid(anchor,width,height)
        val scale=(pixelsPerMetre*zoom).coerceIn(.0001,1000.0)
        return MapViewport(GridPoint((world.e-(anchor.x+dx-width/2)/scale).coerceIn(-1e8,1e8),(world.n+(anchor.y+dy-height/2)/scale).coerceIn(-1e8,1e8)),scale)
    }
    companion object {
        fun fit(points:List<GridPoint>,width:Double,height:Double):MapViewport {
            val valid=points.filter{it.e.isFinite() && it.n.isFinite()}
            if(valid.isEmpty())return MapViewport(GridPoint(0.0,0.0),1.0)
            val minE=valid.minOf{it.e};val maxE=valid.maxOf{it.e};val minN=valid.minOf{it.n};val maxN=valid.maxOf{it.n}
            val scale=min((width-64).coerceAtLeast(1.0)/(maxE-minE).coerceAtLeast(20.0),(height-64).coerceAtLeast(1.0)/(maxN-minN).coerceAtLeast(20.0)).coerceIn(.0001,1000.0)
            return MapViewport(GridPoint((minE+maxE)/2,(minN+maxN)/2),scale)
        }
        fun gridStep(scale:Double):Double {
            require(scale.isFinite() && scale>0)
            val target=80/scale
            val base=10.0.pow(floor(log10(target)))
            return listOf(1.0,2.0,5.0,10.0).first{it*base>=target}*base
        }
    }
}
object SurveyMap {
    fun points(project:LocalProject?):List<SurveyPoint> = project?.points?.filter{!it.deleted && it.crs==project.crs && it.e.isFinite() && it.n.isFinite()} ?: emptyList()
    fun live(project:LocalProject?,position:PositionStatus):GridPoint? {
        if(project?.crs==null || position.crs!=project.crs || position.fix==FixState.NO_FIX)return null
        val e=position.easting ?: return null; val n=position.northing ?: return null
        return if(e.isFinite() && n.isFinite())GridPoint(e,n) else null
    }
    fun nearest(points:List<SurveyPoint>,viewport:MapViewport,pixel:MapPixel,width:Double,height:Double,tolerance:Double):SurveyPoint? =
        points.asSequence().map{p->p to viewport.toPixel(GridPoint(p.e,p.n),width,height).let{hypot(it.x-pixel.x,it.y-pixel.y)}}.filter{it.second<=tolerance}.minByOrNull{it.second}?.first
}
