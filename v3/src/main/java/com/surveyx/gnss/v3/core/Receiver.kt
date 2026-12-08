package com.surveyx.gnss.v3.core
data class ReceiverDevice(val name:String,val address:String)
data class ReceiverState(val connecting:Boolean=false,val connected:Boolean=false,val message:String="Disconnected",val position:PositionStatus=PositionStatus(source="Receiver"),val correction:String="Corrections stopped",val correcting:Boolean=false,val correctionBytes:Long=0)
data class Caster(val host:String,val port:Int,val mount:String,val username:String,val password:String,val tls:Boolean,val sendGga:Boolean) {
    fun validate(){
        require(host.matches(Regex("[A-Za-z0-9.-]{1,253}")) && port in 1..65535){"Invalid caster host or port"}
        require(mount.matches(Regex("[-A-Za-z0-9_.~]{1,150}"))){"Invalid mountpoint"}
        require(username.length<=200 && password.length<=200 && ':' !in username && username.none{it.code<32} && password.none{it.code<32}){"Invalid credentials"}
        require(tls || (username.isEmpty() && password.isEmpty())){"Credentials require TLS"}
    }
}
