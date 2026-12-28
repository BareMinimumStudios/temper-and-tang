package com.bareminimumstudios.temperandtang.legacy

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.TemperConfig
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import me.fzzyhmstrs.fzzy_config.api.FileType
import net.peanuuutz.tomlkt.TomlTable
import java.io.IOException

// On 1.20.1 Fzzy Config 0.7.7 leaves a non-daemon worker alive after automatic
// file creation or repair. Use its synchronous save API before registration.
@Suppress("DEPRECATION")
internal fun loadLegacyConfig(): TemperConfig {
    val config = TemperConfig()
    val format = config.fileType()
    val type = (listOf(format) + FileType.entries).firstOrNull {
        config.getDir().resolve(config.name + it.suffix()).exists()
    }
    if (type == null) {
        config.save()
    } else {
        val file = config.getDir().resolve(config.name + type.suffix())
        try {
            val decoded = type.decode(file.readText()).log()
            val input = decoded.get() as? TomlTable
            if (!decoded.isError() && input != null) {
                val defaults = ConfigApi.serializeToToml(config).get() as TomlTable
                val complete = TomlTable(defaults + input)
                val result = ConfigApi.deserializeFromToml(config, complete, "Error reading $file").log()
                // Preserve invalid values and unknown keys on disk for the pack author.
                if (!result.isError() && (type != format || !input.keys.containsAll(defaults.keys))) {
                    config.save()
                }
            } else {
                TemperAndTang.logger.warn("Could not parse {}. Using defaults without overwriting the file.", file)
            }
        } catch (e: IOException) {
            TemperAndTang.logger.warn("Could not read {}. Using defaults.", file, e)
        }
    }
    return ConfigApi.registerConfig(config, ::TemperConfig)
}
