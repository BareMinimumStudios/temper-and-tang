package com.bareminimumstudios.temperandtang.content

/** Collision boxes follow the adapted workstation geometry, in sixteenths of a block. */
internal object WorkshopShapes {
    private val anvilBase = listOf(
        doubleArrayOf(2.0, 0.0625, 2.0, 14.0, 4.0, 14.0),
        doubleArrayOf(1.75, 0.55, 1.75, 14.25, 1.65, 14.25),
        doubleArrayOf(1.0, 0.0, 1.35, 4.5, 1.7, 14.65),
        doubleArrayOf(11.5, 0.0, 1.35, 15.0, 1.7, 14.65),
        doubleArrayOf(1.52, 3.42, 1.55, 14.48, 4.55, 14.45),
        doubleArrayOf(2.6, 4.55, 2.55, 13.4, 5.5, 13.45),
        doubleArrayOf(4.0, 5.5, 3.4, 12.0, 9.25, 12.6),
        doubleArrayOf(3.0, 9.25, 2.75, 13.0, 10.77, 13.25)
    )

    fun parts(kind:String):List<DoubleArray> = when(kind) {
        "bowyer" -> listOf(
            doubleArrayOf(0.0, 12.0, 0.0, 32.0, 16.0, 16.0),
            doubleArrayOf(1.0, 0.0, 1.0, 4.0, 12.0, 15.0),
            doubleArrayOf(28.0, 0.0, 1.0, 31.0, 12.0, 15.0),
            doubleArrayOf(4.0, 2.0, 3.0, 28.0, 3.0, 14.0)
        )
        "jeweler" -> listOf(
            doubleArrayOf(0.0,10.0,0.0,32.0,16.0,16.0),
            doubleArrayOf(2.0,0.0,0.0,6.0,10.0,16.0),
            doubleArrayOf(26.0,0.0,0.0,30.0,10.0,16.0),
            doubleArrayOf(5.0,3.0,0.0,27.0,4.0,15.0)
        )
        "trough" -> listOf(
            doubleArrayOf(11.8,15.2,5.5,13.7,15.95,5.9),
            doubleArrayOf(11.8,15.2,10.1,13.7,15.95,10.5),
            doubleArrayOf(2.4,0.0,2.4,13.6,1.6,13.6),
            doubleArrayOf(2.0,1.6,2.0,4.0,15.2,14.0),
            doubleArrayOf(12.0,1.6,2.0,14.0,15.2,14.0),
            doubleArrayOf(4.0,1.6,2.0,12.0,15.2,4.0),
            doubleArrayOf(4.0,1.6,12.0,12.0,15.2,14.0)
        )
        "hearth" -> listOf(
            doubleArrayOf(1.64,0.0,1.9,20.0,7.68,15.94),
            doubleArrayOf(6.81,1.0,0.13,15.0,5.78,1.9),
            doubleArrayOf(2.39,7.68,2.79,19.29,9.41,15.05),
            doubleArrayOf(20.0,7.5,7.4,22.1,10.3,10.48),
            doubleArrayOf(21.48,5.04,4.67,30.15,6.08,13.16),
            doubleArrayOf(21.8,6.08,5.27,29.39,11.26,12.6),
            doubleArrayOf(21.78,0.0,5.03,23.060000000000002,5.04,6.130000000000001),
            doubleArrayOf(21.78,0.0,11.66,23.060000000000002,5.04,12.76),
            doubleArrayOf(28.57,0.0,5.03,29.85,5.04,6.130000000000001),
            doubleArrayOf(28.57,0.0,11.66,29.85,5.04,12.76)
        )
        "alloy_forge", "nether_alloy_forge" -> listOf(
            doubleArrayOf(0.0,0.0,0.0,16.0,1.55,32.0),
            doubleArrayOf(0.16,1.55,11.25,15.84,20.0,27.25),
            doubleArrayOf(1.63,1.55,4.75,14.37,5.5,11.25),
            doubleArrayOf(5.1,5.5,9.0,10.9,8.6,11.26),
            doubleArrayOf(1.2,10.4,8.1,14.8,19.1,11.25),
            doubleArrayOf(1.0,20.0,12.3,15.0,21.88,26.2),
            doubleArrayOf(3.85,21.88,15.16,12.15,30.2,23.56)
        )
        "forge" -> anvilBase + listOf(
            doubleArrayOf(0.13, 10.75, 2.5, 13.5, 13.25, 13.5),
            doubleArrayOf(13.5, 10.75, 4.05, 14.75, 13.25, 11.95),
            doubleArrayOf(14.75, 11.37, 5.18, 16.0, 13.22, 10.82)
        )
        "finishing" -> anvilBase + listOf(
            doubleArrayOf(0.0, 10.75, 2.5, 16.0, 13.25, 13.5)
        )
        else -> listOf(doubleArrayOf(0.0,0.0,0.0,16.0,16.0,16.0))
    }
}
