package com.bareminimumstudios.temperandtang.client

import com.bareminimumstudios.temperandtang.smithing.CraftGrade
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent

/** Restrained workshop palette: meaning is still conveyed by words, not color alone. */
object WorkshopText {
    const val STAGE=0xFFD38A
    const val QUANTITY=0xA7D8EA
    const val BENEFIT=0x95EDC0
    const val COST=0xFF9381
    const val TEXT=0xFFF1D8
    const val MUTED=0xD3C3AC
    const val EMBER = 0xFFAD68
    const val LEATHER = 0xE71D130E.toInt()
    fun style(text:Component,color:Int,bold:Boolean=false):MutableComponent=text.copy().withStyle {it.withColor(color).withBold(bold)}
    fun number(value:Number)=style(Component.literal(value.toString()),QUANTITY)
    fun craftsmanship(grade: CraftGrade): MutableComponent {
        val color = when (grade) {
            CraftGrade.ROUGH -> 0xBFAFA4
            CraftGrade.SERVICEABLE -> TEXT
            CraftGrade.FINE -> 0x89DEA9
            CraftGrade.SUPERIOR -> 0x84CFF4
            CraftGrade.MASTERWORK -> 0xFFCC79
        }
        return style(Component.translatable("temperandtang.quality." + grade.key), color)
    }
    fun accuracy(value:Int)=style(Component.literal(value.toString()),when {value>=75->BENEFIT;value>=40->STAGE;else->COST})
}

internal fun MutableComponent.tint(rgb: Int) = withStyle { it.withColor(rgb) }
