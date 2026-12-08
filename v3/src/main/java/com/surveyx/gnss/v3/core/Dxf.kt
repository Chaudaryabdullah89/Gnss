package com.surveyx.gnss.v3.core
data class CadShape(val layer:String,val vertices:List<GridPoint>,val closed:Boolean=false)
data class CadDrawing(val shapes:List<CadShape>,val skipped:Int,val units:Int?)
object Dxf {
    // ASCII DXF ENTITIES only; no blocks, transforms, arc approximation or DWG decoding.
    fun parse(text:String):CadDrawing {
        require(text.length<=4_000_000){"DXF exceeds 4 MB text limit"}
        val lines=text.removePrefix("\uFEFF").lines().let{if(it.lastOrNull()==""&&it.size%2==1)it.dropLast(1)else it}
        require(lines.size%2==0){"Incomplete ASCII DXF code/value pair"}
        val pairs=lines.chunked(2).map{(a,b)->(a.trim().toIntOrNull()?:error("Not an ASCII DXF file")) to b.trim()}
        var section="";var i=0;var skipped=0;var units:Int?=null
        val result=mutableListOf<CadShape>()
        while(i<pairs.size){
            val (code,value)=pairs[i++]
            if(code==0&&value=="SECTION"){section=pairs.getOrNull(i)?.takeIf{it.first==2}?.second?:error("Invalid section");i++;continue}
            if(code==0&&value=="ENDSEC"){section="";continue}
            if(section=="HEADER"&&code==9&&value=="\$INSUNITS"){units=pairs.getOrNull(i)?.takeIf{it.first==70}?.second?.toIntOrNull();continue}
            if(section!="ENTITIES"||code!=0)continue
            val start=i
            while(i<pairs.size&&pairs[i].first!=0)i++
            val fields=pairs.subList(start,i)
            fun first(k:Int)=fields.firstOrNull{it.first==k}?.second
            fun coord(s:String?):Double=s?.toDoubleOrNull()?.takeIf{it.isFinite()&&kotlin.math.abs(it)<=1e9}?:error("Invalid DXF coordinate")
            val layer=first(8)?:"0"
            // Reject non-default extrusion, nonzero bulges and other unsupported geometry rather than misdraw.
            val extrusionOk=(first(210)?.toDoubleOrNull()?:0.0)==0.0&&(first(220)?.toDoubleOrNull()?:0.0)==0.0&&(first(230)?.toDoubleOrNull()?:1.0)==1.0
            val shape=if(!extrusionOk)null else when(value){
                "LINE"->CadShape(layer,listOf(GridPoint(coord(first(10)),coord(first(20))),GridPoint(coord(first(11)),coord(first(21)))))
                "POINT"->CadShape(layer,listOf(GridPoint(coord(first(10)),coord(first(20)))))
                "LWPOLYLINE"->{
                    if(fields.any{it.first==42&&it.second.toDoubleOrNull()!=0.0})null else {
                        val xs=fields.filter{it.first==10}.map{coord(it.second)}
                        val ys=fields.filter{it.first==20}.map{coord(it.second)}
                        require(xs.size==ys.size && xs.size in 2..10000){"Invalid polyline"}
                        CadShape(layer,xs.zip(ys){x,y->GridPoint(x,y)},((first(70)?.toIntOrNull()?:0) and 1)!=0)
                    }
                }
                else->null
            }
            if(shape==null)skipped++ else {require(result.size<10000){"Too many entities"};result.add(shape)}
        }
        require(pairs.any{it.first==0&&it.second=="EOF"}){"DXF missing EOF"}
        return CadDrawing(result,skipped,units)
    }
}
