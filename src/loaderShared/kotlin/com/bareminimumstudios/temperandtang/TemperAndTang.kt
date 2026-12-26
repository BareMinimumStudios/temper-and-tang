package com.bareminimumstudios.temperandtang
import com.bareminimumstudios.temperandtang.station.FinishingStation
import com.bareminimumstudios.temperandtang.station.BowyerStation
import com.bareminimumstudios.temperandtang.station.JewelerStation
import com.bareminimumstudios.temperandtang.station.ThermalStations
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import org.slf4j.LoggerFactory

object TemperAndTang {
    const val MOD_ID = "temperandtang"
    val logger = LoggerFactory.getLogger(MOD_ID)
    var config = TemperConfig()
        private set
    var modLoaded: (String) -> Boolean = { false }
    fun id(path: String): ResourceLocation = ResourceLocation.fromNamespaceAndPath(MOD_ID, path)
    fun initialize(presence: (String) -> Boolean) {
        modLoaded = presence
        config = ConfigApi.registerAndLoadConfig(::TemperConfig)
        FinishingStation.register()
        JewelerStation.register()
        BowyerStation.register()
        ThermalStations.register()
        logger.info("Temper & Tang ready: standalone craftsmanship workshop; Simply Swords={}, Epic Knights={}",
            presence("simplyswords"), presence("magistuarmory"))
    }
}
