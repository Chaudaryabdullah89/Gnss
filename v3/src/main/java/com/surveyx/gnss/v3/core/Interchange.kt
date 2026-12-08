package com.surveyx.gnss.v3.core
import java.util.Locale
import java.util.UUID

enum class PointFormat { CSV, PNEZD, PENZD, XYZ }
object Interchange {
    fun validCrs(crs:String)=Regex("EPSG:(326|327)(0[1-9]|[1-5][0-9]|60)").matches(crs)
    fun validate(s:LocalSurvey) {
        require(s.projects.map{it.key}.distinct().size==s.projects.size){"Duplicate project key"}
        require(s.activeKey==null||s.projects.any{it.key==s.activeKey}){"Unknown active project"}
        s.projects.forEach{p->
            require(p.key.isNotBlank()&&p.name.isNotBlank()&&p.name.length<=100&&p.description.length<=500)
            require(p.crs==null||validCrs(p.crs))
            require(p.points.map{it.key}.distinct().size==p.points.size && p.points.map{it.name.lowercase(Locale.ROOT)}.distinct().size==p.points.size){"Duplicate point identifiers"}
            p.points.forEach{x->
                require(x.key.isNotBlank()&&x.name.isNotBlank()&&x.name.length<=80&&x.code.length<=120)
                require(x.crs==p.crs&&validCrs(x.crs)){"Point CRS differs from project"}
                require(x.e.isFinite()&&x.n.isFinite()&&x.e in 0.0..1000000.0&&x.n in 0.0..10000000.0){"Invalid UTM coordinate"}
                require(x.height==null||x.height.isFinite())
                require(x.accuracy==null||x.accuracy.isFinite()&&x.accuracy>=0)
                require(x.samples>=0&&x.time>=0)
            }
        }
    }
    fun csvRows(text:String):List<List<String>> {
        val rows=mutableListOf<List<String>>();var row=mutableListOf<String>();val field=StringBuilder()
        var quoted=false;var ended=false;var i=0
        fun cell(){row.add(field.toString());field.setLength(0);ended=false}
        fun finish(){cell();if(row.any{it.isNotBlank()})rows.add(row);row=mutableListOf();require(rows.size<=50001){"Too many rows"}}
        val input=text.removePrefix("\uFEFF")
        while(i<input.length){
            val c=input[i++]
            if(quoted){
                if(c=='"'){
                    if(i<input.length&&input[i]=='"'){field.append('"');i++}else{quoted=false;ended=true}
                }else field.append(c)
            }else when(c){
                '"'->{require(field.isEmpty()&&!ended){"Unexpected quote"};quoted=true}
                ','->cell()
                '\n'->finish()
                '\r'->{if(i<input.length&&input[i]=='\n')i++;finish()}
                else->{require(!ended){"Unexpected text after quote"};field.append(c)}
            }
        }
        require(!quoted){"Unclosed CSV quote"}
        if(field.isNotEmpty()||row.isNotEmpty()||ended)finish()
        return rows
    }
    private fun csvCell(s:String):String="\""+s.replace("\"","\"\"")+"\""
    private fun row(values:List<String>)=values.joinToString(","){csvCell(it)}+"\r\n"
    private val header=listOf("id","easting","northing","height","code","crs","accuracy","source","fix","accuracy_kind","time_ms","samples")
    fun export(project:LocalProject,format:PointFormat):String=buildString {
        if(format==PointFormat.CSV)append(row(header))
        project.points.filter{!it.deleted}.forEach{p->
            val h=p.height?.toString()?:""
            when(format){
                PointFormat.CSV->append(row(listOf(p.name,p.e.toString(),p.n.toString(),h,p.code,p.crs,p.accuracy?.toString()?:"",p.source,p.fix,p.accuracyKind,p.time.toString(),p.samples.toString())))
                PointFormat.PNEZD,PointFormat.PENZD->{
                    require(p.height!=null){"PNEZD/PENZD require known heights; use CSV instead"}
                    require(listOf(p.name,p.code).none{it.contains(',')||it.contains('\n')||it.contains('\r')||it.contains('"')}){"Point ID/code contains separators; use CSV"}
                    val pair=if(format==PointFormat.PNEZD)listOf(p.n,p.e)else listOf(p.e,p.n)
                    append((listOf(p.name)+pair.map{it.toString()}+listOf(h,p.code)).joinToString(",")+"\n")
                }
                PointFormat.XYZ->{require(p.height!=null){"XYZ requires known heights; use CSV"};append(p.e.toString()+" "+p.n+" "+h+"\n")}
            }
        }
    }
    fun importPoints(text:String,format:PointFormat,crs:String,name:String):LocalProject {
        require(validCrs(crs)){"Choose WGS84 UTM EPSG:32601–32660 or 32701–32760"}
        require(name.isNotBlank()&&name.length<=100){"Enter project name"}
        val rows=if(format==PointFormat.XYZ)text.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.take(50001).map{it.trim().split(Regex("[,;\\s]+"))}.toList()else csvRows(text)
        val data=if(format==PointFormat.CSV){require(rows.firstOrNull()==header){"CSV must have the SurveyX header; use PENZD/PNEZD for five-column files"};rows.drop(1)}else rows
        require(data.size in 1..50000){"Import 1–50,000 points"}
        fun num(s:String):Double=s.trim().toDoubleOrNull()?.takeIf{it.isFinite()}?:error("Invalid number")
        val points=data.mapIndexed{i,r->
            try{
                val id:String;val e:Double;val n:Double;val h:Double?;val code:String
                when(format){
                    PointFormat.CSV->{require(r.size==12&&r[5]==crs){"CSV CRS mismatch or incorrect columns"};id=r[0];e=num(r[1]);n=num(r[2]);h=r[3].takeIf{it.isNotBlank()}?.let(::num);code=r[4]}
                    PointFormat.PNEZD,PointFormat.PENZD->{require(r.size==5){"Expected five columns"};id=r[0];e=num(r[if(format==PointFormat.PNEZD)2 else 1]);n=num(r[if(format==PointFormat.PNEZD)1 else 2]);h=num(r[3]);code=r[4]}
                    PointFormat.XYZ->{require(r.size==3){"Expected E N H"};id="P"+(i+1).toString().padStart(3,'0');e=num(r[0]);n=num(r[1]);h=num(r[2]);code=""}
                }
                SurveyPoint(UUID.randomUUID().toString(),id.trim(),code,e,n,h,null,crs,0,0,source="Imported",fix="UNVERIFIED",accuracyKind="Unknown (imported)")
            }catch(ex:Exception){throw IllegalArgumentException("Row "+(i+1)+": "+(ex.message?:"invalid point"))}
        }
        val p=LocalProject(UUID.randomUUID().toString(),name.trim(),"Imported coordinates; height reference must be confirmed",crs,points)
        validate(LocalSurvey(listOf(p),p.key))
        return p
    }
    fun mergeCopies(current:LocalSurvey,backup:LocalSurvey):LocalSurvey {
        validate(backup)
        val copies=backup.projects.map{p->p.copy(key=UUID.randomUUID().toString(),name=(p.name.take(85)+" (restored)"),points=p.points.map{it.copy(key=UUID.randomUUID().toString())})}
        return current.copy(projects=current.projects+copies,activeKey=copies.firstOrNull()?.key?:current.activeKey)
    }
    fun dxf(project:LocalProject):String=buildString {
        append("0\nSECTION\n2\nHEADER\n9\n\$INSUNITS\n70\n6\n0\nENDSEC\n0\nSECTION\n2\nENTITIES\n")
        project.points.filter{!it.deleted}.forEach{p->
            require(p.height!=null){"DXF export requires known heights; use CSV instead"}
            append("0\nPOINT\n8\nSURVEY_POINTS\n10\n"+p.e+"\n20\n"+p.n+"\n30\n"+p.height+"\n")
        }
        append("0\nENDSEC\n0\nEOF\n")
    }
}
