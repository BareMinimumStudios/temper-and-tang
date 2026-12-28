package com.bareminimumstudios.temperandtang.content

import com.bareminimumstudios.temperandtang.legacy.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.item.ItemStack
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.ai.attributes.AttributeModifier as Vanilla

// Only the strongest stone in each slot type contributes to each attribute.
internal class JewelryBonuses(private val player: Player) {
    companion object {
        private val stats = with(Attributes) { listOf(ARMOR, LUCK, MINING_EFFICIENCY, ATTACK_SPEED,
            KNOCKBACK_RESISTANCE, SAFE_FALL_DISTANCE, WATER_MOVEMENT_EFFICIENCY, OXYGEN_BONUS,
            SUBMERGED_MINING_SPEED, MOVEMENT_SPEED) }
        private val ids = listOf("ring","necklace").associateWith { kind ->
            java.util.UUID.nameUUIDFromBytes("temperandtang:$kind/gem".toByteArray())
        }
    }

    private val best=mutableMapOf<Pair<String,Attribute>,Vanilla>()
    fun add(kind:String, stack:ItemStack) {
        val stone=stack.tag?.getCompound("temperandtang:jewel") ?: return
        val key=ResourceLocation.tryParse(stone.getString("attribute")) ?: return
        val attr=BuiltInRegistries.ATTRIBUTE.get(key) ?: return
        val mod=Vanilla.load(stone) ?: return
        if (mod.id != ids[kind] || mod.name!="temperandtang:$kind/gem") return
        val pair=kind to attr
        if ((best[pair]?.amount ?: 0.0)<mod.amount) best[pair]=mod
    }
    fun apply() {
        for((kind,id) in ids) {
            for(attr in stats) {
                val stat=player.getAttribute(attr) ?: continue
                val current=stat.getModifier(id)
                val target=best[kind to attr]
                if(current?.amount==target?.amount && current?.operation==target?.operation)continue
                if(current!=null) stat.removeModifier(id)
                if(target!=null) stat.addTransientModifier(target)
            }
        }
    }
}
