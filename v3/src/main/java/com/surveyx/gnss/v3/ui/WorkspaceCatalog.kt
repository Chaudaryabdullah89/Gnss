package com.surveyx.gnss.v3.ui

import com.surveyx.gnss.v3.core.Destination

enum class Workspace(
    val title: String, val subtitle: String, val tab: Destination, val phase: Int,
    val fields: List<String>, val action: String
) {
    POINT("Collect point","Manual observations, codes and quality gates",Destination.SURVEY,5,listOf("Point ID","Feature code","Antenna height (m)","Accuracy threshold (m)"),"Record point"),
    CONTINUOUS("Continuous survey","Time or distance-based recording",Destination.SURVEY,5,listOf("Interval (seconds)","Minimum distance (m)","Point prefix"),"Start recording"),
    GNSS("Live GNSS","Position source and solution quality",Destination.SURVEY,4,listOf(),"Start GNSS"),
    SATELLITES("Satellite monitor","Skyplot, constellation and signal quality",Destination.SURVEY,4,listOf(),"Start monitoring"),
    RECEIVER("Receiver manager","Bluetooth, USB and TCP connections",Destination.SURVEY,7,listOf("Receiver name","Connection type"),"Connect receiver"),
    NTRIP("NTRIP corrections","Caster configuration and correction stream",Destination.SURVEY,7,listOf("Caster host","Port","Mountpoint","Username","Password"),"Start corrections"),
    QA("Quality assurance","Review observation quality and tolerance",Destination.SURVEY,8,listOf("Horizontal tolerance (m)","Vertical tolerance (m)"),"Validate observations"),
    BASEMAP("Map layers","Basemap, offline regions and survey layers",Destination.MAP,6,listOf("Region name"),"Download region"),
    CAD("CAD viewer","Inspect design drawings and survey overlays",Destination.MAP,9,listOf(),"Open drawing"),
    STAKEOUT("Point stakeout","Navigate to a design coordinate",Destination.TOOLS,8,listOf("Target easting (m)","Target northing (m)","Design elevation (m)","Tolerance (m)"),"Start stakeout"),
    DISTANCE("Distance & bearing","Inverse coordinate geometry",Destination.TOOLS,8,listOf("Point A","Point B"),"Calculate"),
    AREA("Area & perimeter","Polygon measurements",Destination.TOOLS,8,listOf("Polygon or point sequence"),"Calculate area"),
    TRAVERSE("Traverse adjustment","Closure and Bowditch adjustment",Destination.TOOLS,8,listOf("Traverse name","Closure tolerance"),"Adjust traverse"),
    INTERSECTION("Intersections","Line and circle geometry",Destination.TOOLS,8,listOf("Geometry A","Geometry B"),"Calculate intersection"),
    CALIBRATION("Site calibration","Local grid alignment",Destination.TOOLS,8,listOf("Control point set","Transformation"),"Solve calibration"),
    ROAD("Road surveying","Chainage, offsets and cross-sections",Destination.TOOLS,9,listOf("Alignment","Chainage (m)","Offset (m)"),"Calculate offset"),
    EARTHWORKS("Earthworks","Cut, fill and surface volumes",Destination.TOOLS,9,listOf("Existing surface","Design surface"),"Calculate volume"),
    CONTOURS("Contours","TIN and elevation contours",Destination.TOOLS,9,listOf("Surface","Contour interval (m)"),"Generate contours"),
    NEW_PROJECT("Create project","Project metadata and survey reference",Destination.PROJECTS,3,listOf("Project name","Description","Coordinate system"),"Create project"),
    CRS("Coordinate reference","Datum, projection and height reference",Destination.PROJECTS,3,listOf("Datum","Projection","UTM zone","Height reference"),"Save reference"),
    DATA("Data manager","Import, export, backup and restore",Destination.PROJECTS,10,listOf(),"Choose file"),
    REPORTS("Survey reports","Project documentation and observations",Destination.PROJECTS,10,listOf("Report title"),"Generate report"),
    DIAGNOSTICS("Diagnostics","Connection and build information",Destination.SURVEY,7,listOf(),"Start logging");

    companion object {
        fun forTab(tab: Destination, query: String = ""): List<Workspace> = entries.filter {
            it.tab == tab && (query.isBlank() || it.title.contains(query.trim(),true) || it.subtitle.contains(query.trim(),true))
        }
    }
}
