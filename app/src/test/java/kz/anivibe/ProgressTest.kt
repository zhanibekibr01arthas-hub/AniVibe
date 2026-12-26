package kz.anivibe
import org.junit.Assert.*
import org.junit.Test
class ProgressTest {
    @Test fun firstEpisode(){assertEquals(Progress(1,0),advance(0,2,12,1,null))}
    @Test fun completed(){assertEquals(Progress(12,1),advance(11,0,12,1,null))}
    @Test fun unknownTotal(){assertEquals(Progress(41,0),advance(40,0,0,1,null))}
    @Test fun lowerBound(){assertEquals(0,bounded(-1,5))}
    @Test fun upperBound(){assertEquals(12,bounded(20,12))}
    @Test fun markFinished(){assertEquals(Progress(20,1),advance(4,0,20,0,1))}
    @Test fun resume(){assertEquals(Progress(9,0),advance(10,1,10,-1,null))}
}
