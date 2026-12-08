package com.surveyx.gnss.v3.core

import kotlin.math.*

data class LevelPoint(val e:Double,val n:Double,val h:Double) {
    init { require(listOf(e,n,h).all{it.isFinite()&&abs(it)<=1e9}){"Invalid coordinate or elevation"} }
    val grid get()=GridPoint(e,n)
}
data class RoadPosition(val chainage:Double,val coordinate:LevelPoint,val bearing:Double,val segment:Int)
data class RoadProjection(val chainage:Double,val offset:Double,val distance:Double,val designHeight:Double,val segment:Int)
class RoadAlignment(private val vertices:List<LevelPoint>,val start:Double=0.0) {
    private val lengths:List<Double>
    private val stations:List<Double>
    val end:Double get()=stations.last()
    init {
        require(start.isFinite() && vertices.size in 2..500){"Enter 2–500 alignment vertices"}
        lengths=vertices.zipWithNext{a,b->hypot(b.e-a.e,b.n-a.n)}
        require(lengths.all{it>1e-8}){"Repeated alignment vertex"}
        stations=lengths.runningFold(start){s,d->s+d}
        require(stations.last().isFinite())
    }
    fun at(chainage:Double,offset:Double=0.0,crossfall:Double=0.0):RoadPosition {
        require(chainage.isFinite() && chainage in start..end && offset.isFinite() && crossfall.isFinite()){"Chainage outside alignment or invalid offset"}
        val i=lengths.indices.firstOrNull{chainage<stations[it+1]}?:lengths.lastIndex
        val a=vertices[i];val b=vertices[i+1];val length=lengths[i]
        val t=(chainage-stations[i])/length
        val de=(b.e-a.e)/length;val dn=(b.n-a.n)/length
        val p=LevelPoint(a.e+(b.e-a.e)*t+offset*dn,a.n+(b.n-a.n)*t-offset*de,a.h+(b.h-a.h)*t+abs(offset)*crossfall/100)
        return RoadPosition(chainage,p,Engineering.inverse(a.grid,b.grid).bearing!!,i+1)
    }
    fun project(p:GridPoint):RoadProjection {
        val candidates=lengths.indices.map{i->
            val a=vertices[i];val b=vertices[i+1]
            val r=Engineering.lineOffset(a.grid,b.grid,p)
            val d=r.chainage.coerceIn(0.0,lengths[i]);val t=d/lengths[i]
            RoadProjection(stations[i]+d,r.offsetRight,r.segmentDistance,a.h+(b.h-a.h)*t,i+1)
        }
        return candidates.minByOrNull{it.distance}!!
    }
    fun sample(interval:Double):List<RoadPosition> {
        require(interval.isFinite() && interval>0 && (end-start)/interval<=999){"Choose interval giving at most 1001 stations"}
        val list=mutableListOf<RoadPosition>()
        val count=floor((end-start)/interval).toInt()
        for(i in 0..count)list.add(at((start+i*interval).coerceAtMost(end)))
        if(list.last().chainage<end)list.add(at(end))
        return list
    }
}
data class Earthwork(val cut:Double,val fill:Double) {
    operator fun plus(o:Earthwork)=Earthwork(cut+o.cut,fill+o.fill)
}
data class SectionArea(val station:Double,val cut:Double,val fill:Double)
data class Triangle(val a:LevelPoint,val b:LevelPoint,val c:LevelPoint) {
    val area:Double get()=abs((b.e-a.e)*(c.n-a.n)-(b.n-a.n)*(c.e-a.e))/2
    init {require(area>1e-10){"Degenerate triangle"}}
    val vertices get()=listOf(a,b,c)
}
data class ContourSegment(val elevation:Double,val a:GridPoint,val b:GridPoint)
object AdvancedCivil {
    // Integrate positive and negative parts of a linear height difference across each strip.
    fun crossSection(rows:List<Pair<Double,Double>>):Earthwork {
        require(rows.size in 2..500 && rows.all{it.first.isFinite()&&it.second.isFinite()}){"Enter offset and existing minus design height"}
        require(rows.zipWithNext().all{(a,b)->b.first>a.first}){"Offsets must be strictly increasing"}
        var cut=0.0;var fill=0.0
        rows.zipWithNext().forEach{(a,b)->
            val w=b.first-a.first;val x=a.second;val y=b.second
            if(x>=0&&y>=0)cut+=w*(x+y)/2
            else if(x<=0&&y<=0)fill-=w*(x+y)/2
            else {
                val first=w*abs(x)/(abs(x)+abs(y))
                if(x>0){cut+=first*x/2;fill+=(w-first)*-y/2}
                else{fill+=first*-x/2;cut+=(w-first)*y/2}
            }
        }
        require(cut.isFinite()&&fill.isFinite())
        return Earthwork(cut,fill)
    }
    fun endArea(sections:List<SectionArea>):Earthwork {
        require(sections.size in 2..1000 && sections.all{it.station.isFinite()&&it.cut.isFinite()&&it.fill.isFinite()&&it.cut>=0&&it.fill>=0}){"Invalid section areas"}
        var result=Earthwork(0.0,0.0)
        sections.zipWithNext().forEach{(a,b)->
            val d=b.station-a.station;require(d>0){"Chainages must increase"}
            result+=Earthwork(d*(a.cut+b.cut)/2,d*(a.fill+b.fill)/2)
        }
        require(result.cut.isFinite()&&result.fill.isFinite())
        return result
    }
    private fun interpolate(a:LevelPoint,b:LevelPoint,h:Double):LevelPoint {
        val t=(h-a.h)/(b.h-a.h)
        return LevelPoint(a.e+(b.e-a.e)*t,a.n+(b.n-a.n)*t,h)
    }
    // Clip triangle at zero difference; integrate each sign separately, exactly for a linear surface.
    private fun clip(points:List<LevelPoint>,positive:Boolean):List<LevelPoint> {
        val out=mutableListOf<LevelPoint>()
        fun inside(p:LevelPoint)=if(positive)p.h>=0 else p.h<=0
        for(i in points.indices){
            val a=points[i];val b=points[(i+1)%points.size]
            if(inside(a))out.add(a)
            if(inside(a)!=inside(b))out.add(interpolate(a,b,0.0))
        }
        return out
    }
    private fun integral(p:List<LevelPoint>):Double {
        if(p.size<3)return 0.0
        var sum=0.0;val a=p.first()
        for(i in 1 until p.lastIndex){
            val b=p[i];val c=p[i+1]
            val area=abs((b.e-a.e)*(c.n-a.n)-(b.n-a.n)*(c.e-a.e))/2
            sum+=area*(a.h+b.h+c.h)/3
        }
        return sum
    }
    fun triangleVolume(delta:Triangle):Earthwork=Earthwork(integral(clip(delta.vertices,true)).coerceAtLeast(0.0),(-integral(clip(delta.vertices,false))).coerceAtLeast(0.0))
    fun contours(triangles:List<Triangle>,interval:Double):List<ContourSegment> {
        require(triangles.size in 1..1000 && interval.isFinite()&&interval>0){"Invalid triangles or contour interval"}
        val out=mutableListOf<ContourSegment>()
        for(t in triangles){
            val v=t.vertices;val low=v.minOf{it.h};val high=v.maxOf{it.h}
            if(high==low)continue // plateau has no unique contour
            val first=ceil(low/interval);val last=floor(high/interval)
            require(first.isFinite()&&last.isFinite()&&abs(first)<1e12&&abs(last)<1e12&&last-first<=1000){"Contour interval too small"}
            if(last<first)continue
            for(k in 0..(last-first).toInt()){
                val z=(first+k)*interval
                val hits=mutableListOf<GridPoint>()
                for(i in 0..2){
                    val a=v[i];val b=v[(i+1)%3]
                    if(a.h==z)hits.add(a.grid)
                    if((a.h<z&&b.h>z)||(a.h>z&&b.h<z))hits.add(interpolate(a,b,z).grid)
                }
                val unique=hits.distinct()
                if(unique.size==2&&unique[0]!=unique[1]){
                    require(out.size<20000){"Too many contour segments"}
                    val a=unique[0];val b=unique[1]
                    out.add(if(a.e<b.e||a.e==b.e&&a.n<=b.n)ContourSegment(z,a,b)else ContourSegment(z,b,a))
                }
            }
        }
        return out.distinct()
    }
}
