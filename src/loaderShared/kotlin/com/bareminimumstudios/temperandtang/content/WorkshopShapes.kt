package com.bareminimumstudios.temperandtang.content

/** Collision boxes follow the adapted workstation geometry, in sixteenths of a block. */
internal object WorkshopShapes {
    fun parts(kind:String):List<DoubleArray> = when(kind) {
        "jeweler" -> listOf(
            doubleArrayOf(0.0,10.0,0.0,32.0,16.0,16.0),
            doubleArrayOf(2.0,0.0,0.0,6.0,10.0,16.0),
            doubleArrayOf(26.0,0.0,0.0,30.0,10.0,16.0),
            doubleArrayOf(5.0,3.0,0.0,27.0,4.0,15.0)
        )
        "forge" -> listOf(
            doubleArrayOf(3.0,0.0,2.8,13.0,4.140625,13.2),
            doubleArrayOf(1.0,0.0,1.5,5.5,1.65625,14.5),
            doubleArrayOf(10.5,0.0,1.5,15.0,1.65625,14.5),
            doubleArrayOf(4.0,4.140625,3.45,12.0,4.96875,12.55),
            doubleArrayOf(13.5,7.453125,3.45,16.0,13.25,12.55),
            doubleArrayOf(0.0,7.453125,3.45,2.5,13.25,12.55),
            doubleArrayOf(2.5,4.96875,2.15,13.5,13.25,13.85)
        )
        "finishing" -> listOf(
            doubleArrayOf(12.5,13.5,12.25,16.0,14.0,15.75),
            doubleArrayOf(3.0,0.0,2.8,13.0,4.453125,13.2),
            doubleArrayOf(1.0,0.0,1.5,5.5,1.78125,14.5),
            doubleArrayOf(10.5,0.0,1.5,15.0,1.78125,14.5),
            doubleArrayOf(4.0,4.453125,3.45,12.0,5.34375,12.55),
            doubleArrayOf(13.5,8.015625,3.45,16.0,14.25,12.55),
            doubleArrayOf(0.0,8.015625,3.45,2.5,14.25,12.55),
            doubleArrayOf(2.5,5.34375,2.15,13.5,14.25,13.85)
        )
        "alloy_forge", "nether_alloy_forge" -> listOf(
            doubleArrayOf(4.0,0.0,5.625,12.0,10.0,13.625), // Body
            doubleArrayOf(4.75,0.0,2.375,11.25,2.75,5.625), // Basin
            doubleArrayOf(4.5,10.0,6.125,11.5,11.0,13.125), // Hood
            doubleArrayOf(4.5,9.75,3.5,11.5,10.25,6.5), // Awning
            doubleArrayOf(5.5,5.25,5.1125,10.5,8.75,5.625), // Door
            doubleArrayOf(7.0,1.75,4.8375,9.0,3.75,5.8375), // Spout
            doubleArrayOf(6.125,11.0,7.75,9.875,12.0,11.5), // Chimney base
            doubleArrayOf(6.375,12.0,8.0,9.625,14.0,11.25),
            doubleArrayOf(6.125,14.0,7.75,9.875,15.0,11.5)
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
            doubleArrayOf(0.812,0.1088,3.904,10.028,3.7952,12.096),
            doubleArrayOf(1.196,3.7952,4.416,9.644,4.4096,5.44),
            doubleArrayOf(1.196,3.7952,10.56,9.644,4.4096,11.584),
            doubleArrayOf(1.196,3.7952,5.44,1.964,4.4096,10.56),
            doubleArrayOf(8.876,3.7952,5.44,9.644,4.4096,10.56),
            doubleArrayOf(2.156,4.4096,4.928,8.684,4.7168,11.072),
            doubleArrayOf(10.989635,4.568298,6.944,14.253635,6.296298,9.056),
            doubleArrayOf(13.869635,3.032298,5.888,14.445635,4.760298,6.464),
            doubleArrayOf(9.453635,3.032298,7.712,10.029635,4.376298,8.288),
            doubleArrayOf(14.061635,3.800298,6.464,14.253635,4.376298,9.536),
            doubleArrayOf(10.989635,4.376298,6.7472,14.637635,4.760298,9.2528),
            doubleArrayOf(9.261635,4.376298,7.424,10.413635,4.952298,8.576),
            doubleArrayOf(10.872314,4.707338,6.752,14.389577,6.458137,9.248),
            doubleArrayOf(10.413635,4.376298,6.656,10.989635,5.144298,9.344),
            doubleArrayOf(14.240843,6.101155,7.808,15.629487,6.970251,8.192),
            doubleArrayOf(8.301635,4.472298,7.808,9.261635,4.856298,8.192),
            doubleArrayOf(13.869635,3.032298,9.536,14.445635,4.760298,10.112),
            doubleArrayOf(10.796,2.9504,5.543,15.02,3.0336,6.167),
            doubleArrayOf(10.796,2.9504,7.259,15.02,3.0336,7.883),
            doubleArrayOf(10.796,2.9504,9.833,15.02,3.0336,10.457),
            doubleArrayOf(10.796,2.9504,6.401,15.02,3.0336,7.025),
            doubleArrayOf(10.796,2.9504,8.117,15.02,3.0336,8.741),
            doubleArrayOf(10.796,2.9504,8.975,15.02,3.0336,9.599),
            doubleArrayOf(10.796,2.6176,5.543,15.02,2.7008,6.167),
            doubleArrayOf(10.796,2.6176,6.401,15.02,2.7008,7.025),
            doubleArrayOf(10.796,2.6176,7.259,15.02,2.7008,7.883),
            doubleArrayOf(10.796,2.6176,8.117,15.02,2.7008,8.741),
            doubleArrayOf(10.796,2.6176,8.975,15.02,2.7008,9.599),
            doubleArrayOf(10.796,2.6176,9.833,15.02,2.7008,10.457),
            doubleArrayOf(11.06,2.7008,5.621,11.192,2.9504,10.379),
            doubleArrayOf(11.159,2.7424,5.816,14.657,2.9088,5.972),
            doubleArrayOf(14.624,2.7008,5.621,14.756,2.9504,10.379),
            doubleArrayOf(11.159,2.7424,10.028,14.657,2.9088,10.184),
            doubleArrayOf(10.892,0.0,5.728,11.532,2.6176,6.368),
            doubleArrayOf(10.892,0.0,9.568,11.532,2.6176,10.208),
            doubleArrayOf(14.284,0.0,5.728,14.924,2.6176,6.368),
            doubleArrayOf(14.284,0.0,9.568,14.924,2.6176,10.208),
            doubleArrayOf(10.956,1.024,6.336,11.468,1.504,9.664),
            doubleArrayOf(14.348,1.024,6.336,14.86,1.504,9.664)
        )
        else -> listOf(doubleArrayOf(0.0,0.0,0.0,16.0,16.0,16.0))
    }
}
