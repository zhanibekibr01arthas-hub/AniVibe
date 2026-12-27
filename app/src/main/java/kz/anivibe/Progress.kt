package kz.anivibe

data class Progress(val count:Int,val state:Int)
fun advance(previous:Int,state:Int,total:Int,delta:Int,selected:Int?):Progress {
    val n=bounded(previous+delta,total)
    if(selected==1 && total>0) return Progress(total,1)
    val updated=selected?:when {
        delta==0 -> state
        n==total && n>0 -> 1
        else -> 0
    }
    return Progress(n,updated)
}
