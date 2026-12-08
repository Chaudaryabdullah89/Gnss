package com.surveyx.gnss.v3.core

import kotlin.math.*

data class InverseResult(val distance:Double,val bearing:Double?,val deltaE:Double,val deltaN:Double,val deltaH:Double?,val slope:Double?)
data class PolygonResult(val area:Double,val perimeter:Double)
data class TraverseLeg(val distance:Double,val bearing:Double)
data class TraverseResult(val rawEnd:GridPoint,val errorE:Double,val errorN:Double,val closure:Double,val length:Double,val ratio:Double?,val adjusted:List<GridPoint>)
data class CalibrationPair(val source:GridPoint,val target:GridPoint)
data class Similarity(val origin:GridPoint,val targetOrigin:GridPoint,val a:Double,val b:Double,val rms:Double,val residuals:List<Double>) {
    val scale get()=hypot(a,b)
    val rotationDegrees get()=Math.toDegrees(atan2(b,a))
    fun apply(p:GridPoint):GridPoint {
        val x=p.e-origin.e;val y=p.n-origin.n
        return GridPoint(targetOrigin.e+a*x-b*y,targetOrigin.n+b*x+a*y)
    }
}
data class LineOffset(val chainage:Double,val offsetRight:Double,val nearest:GridPoint,val segmentDistance:Double)
object Engineering {
    private fun valid(vararg p:GridPoint){require(p.all{it.e.isFinite() && it.n.isFinite() && abs(it.e)<=1e9 && abs(it.n)<=1e9}){"Invalid grid coordinate"}}
    private fun norm(d:Double):Double=((d%360)+360)%360
    private fun distance(a:GridPoint,b:GridPoint)=hypot(b.e-a.e,b.n-a.n)
    private fun cross(x:Double,y:Double,u:Double,v:Double)=x*v-y*u
    fun inverse(a:GridPoint,b:GridPoint,ha:Double?=null,hb:Double?=null):InverseResult {
        valid(a,b);require(ha==null||ha.isFinite());require(hb==null||hb.isFinite())
        val de=b.e-a.e;val dn=b.n-a.n;val d=hypot(de,dn)
        val dh=if(ha!=null && hb!=null)hb-ha else null
        return InverseResult(d,if(d>0)norm(Math.toDegrees(atan2(de,dn)))else null,de,dn,dh,dh?.let{hypot(d,it)})
    }
    fun forward(a:GridPoint,distance:Double,bearing:Double):GridPoint {
        valid(a);require(distance.isFinite()&&distance>=0&&distance<=1e9&&bearing.isFinite()){"Invalid distance or bearing"}
        val r=Math.toRadians(norm(bearing))
        return GridPoint(a.e+distance*sin(r),a.n+distance*cos(r)).also{valid(it)}
    }
    private fun onSegment(a:GridPoint,b:GridPoint,p:GridPoint,eps:Double):Boolean =
        abs(cross(b.e-a.e,b.n-a.n,p.e-a.e,p.n-a.n))<=eps && p.e>=min(a.e,b.e)-1e-8 && p.e<=max(a.e,b.e)+1e-8 && p.n>=min(a.n,b.n)-1e-8 && p.n<=max(a.n,b.n)+1e-8
    private fun intersects(a:GridPoint,b:GridPoint,c:GridPoint,d:GridPoint):Boolean {
        val eps=1e-8*max(1.0,max(distance(a,b),distance(c,d)))
        val x=cross(b.e-a.e,b.n-a.n,c.e-a.e,c.n-a.n)
        val y=cross(b.e-a.e,b.n-a.n,d.e-a.e,d.n-a.n)
        val z=cross(d.e-c.e,d.n-c.n,a.e-c.e,a.n-c.n)
        val w=cross(d.e-c.e,d.n-c.n,b.e-c.e,b.n-c.n)
        return ((x>eps&&y< -eps||x< -eps&&y>eps)&&(z>eps&&w< -eps||z< -eps&&w>eps)) ||
            onSegment(a,b,c,eps)||onSegment(a,b,d,eps)||onSegment(c,d,a,eps)||onSegment(c,d,b,eps)
    }
    fun polygon(input:List<GridPoint>):PolygonResult {
        val p=if(input.size>1 && input.first()==input.last())input.dropLast(1)else input
        require(p.size in 3..500){"Enter 3–500 perimeter vertices"};p.forEach{valid(it)}
        require(p.distinct().size==p.size){"Duplicate polygon vertex"}
        for(i in p.indices){
            val ni=(i+1)%p.size
            require(distance(p[i],p[ni])>1e-8){"Zero-length edge"}
            for(j in i+1 until p.size){
                val nj=(j+1)%p.size
                if(j==ni||nj==i)continue
                require(!intersects(p[i],p[ni],p[j],p[nj])){"Polygon edges cross or touch"}
            }
        }
        val origin=p.first();var area=0.0;var perimeter=0.0
        for(i in p.indices){
            val a=p[i];val b=p[(i+1)%p.size]
            area+=cross(a.e-origin.e,a.n-origin.n,b.e-origin.e,b.n-origin.n)
            perimeter+=distance(a,b)
        }
        require(abs(area)>1e-10){"Polygon area is zero"}
        return PolygonResult(abs(area)/2,perimeter)
    }
    fun lineIntersection(a:GridPoint,b:GridPoint,c:GridPoint,d:GridPoint):GridPoint {
        valid(a,b,c,d)
        val x=b.e-a.e;val y=b.n-a.n;val u=d.e-c.e;val v=d.n-c.n
        val denom=cross(x,y,u,v);val scale=hypot(x,y)*hypot(u,v)
        require(scale>0 && abs(denom)>1e-12*scale){"Parallel, coincident or zero-length lines"}
        val t=cross(c.e-a.e,c.n-a.n,u,v)/denom
        return GridPoint(a.e+t*x,a.n+t*y).also{valid(it)}
    }
    fun circles(a:GridPoint,r:Double,b:GridPoint,s:Double):List<GridPoint> {
        valid(a,b);require(r.isFinite()&&s.isFinite()&&r>0&&s>0&&r<=1e9&&s<=1e9){"Radii must be positive"}
        val d=distance(a,b);require(d>1e-9){"Concentric circles"}
        val eps=1e-10*max(1.0,max(r,s))
        if(d>r+s+eps||d<abs(r-s)-eps)return emptyList()
        val along=(r*r-s*s+d*d)/(2*d)
        val h=sqrt(max(0.0,r*r-along*along));val ux=(b.e-a.e)/d;val uy=(b.n-a.n)/d
        val mid=GridPoint(a.e+along*ux,a.n+along*uy)
        return if(h<=eps)listOf(mid)else listOf(GridPoint(mid.e-h*uy,mid.n+h*ux),GridPoint(mid.e+h*uy,mid.n-h*ux))
    }
    fun lineOffset(a:GridPoint,b:GridPoint,p:GridPoint):LineOffset {
        valid(a,b,p);val de=b.e-a.e;val dn=b.n-a.n;val len=hypot(de,dn)
        require(len>1e-8){"Line endpoints must differ"}
        val x=p.e-a.e;val y=p.n-a.n
        val ch=(x*de+y*dn)/len;val offset=(x*dn-y*de)/len
        val t=(ch/len).coerceIn(0.0,1.0)
        val near=GridPoint(a.e+t*de,a.n+t*dn)
        return LineOffset(ch,offset,near,distance(near,p))
    }
    fun bowditch(start:GridPoint,end:GridPoint,legs:List<TraverseLeg>):TraverseResult {
        valid(start,end);require(legs.size in 2..500){"Enter 2–500 legs"}
        require(legs.all{it.distance.isFinite()&&it.distance>0&&it.distance<=1e9&&it.bearing.isFinite()}){"Invalid traverse leg"}
        val deltas=legs.map{forward(GridPoint(0.0,0.0),it.distance,it.bearing)}
        val length=legs.sumOf{it.distance}
        val raw=GridPoint(start.e+deltas.sumOf{it.e},start.n+deltas.sumOf{it.n})
        val ee=raw.e-end.e;val en=raw.n-end.n;val closure=hypot(ee,en)
        var p=start;val adjusted=mutableListOf(start)
        legs.forEachIndexed{i,leg->
            val weight=leg.distance/length
            p=GridPoint(p.e+deltas[i].e-ee*weight,p.n+deltas[i].n-en*weight);adjusted.add(p)
        }
        return TraverseResult(raw,ee,en,closure,length,if(closure>1e-9)length/closure else null,adjusted)
    }
    fun calibration(pairs:List<CalibrationPair>):Similarity {
        require(pairs.size in 2..200){"Enter 2–200 matching control points"}
        pairs.forEach{valid(it.source,it.target)}
        val x=GridPoint(pairs.map{it.source.e}.average(),pairs.map{it.source.n}.average())
        val y=GridPoint(pairs.map{it.target.e}.average(),pairs.map{it.target.n}.average())
        var ss=0.0;var dot=0.0;var crossSum=0.0
        pairs.forEach{
            val a=it.source.e-x.e;val b=it.source.n-x.n;val c=it.target.e-y.e;val d=it.target.n-y.n
            ss+=a*a+b*b;dot+=a*c+b*d;crossSum+=a*d-b*c
        }
        require(ss>1e-12){"Control points lack horizontal separation"}
        val fit=Similarity(x,y,dot/ss,crossSum/ss,0.0,emptyList())
        require(fit.scale.isFinite()&&fit.scale>1e-12){"Degenerate target controls"}
        val residuals=pairs.map{distance(fit.apply(it.source),it.target)}
        return fit.copy(rms=sqrt(residuals.map{it*it}.average()),residuals=residuals)
    }
}
