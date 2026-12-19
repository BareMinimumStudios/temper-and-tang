package com.bareminimumstudios.temperandtang.client


import com.pockyl.diegesis.api.client.ScreenOverlay
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import com.bareminimumstudios.temperandtang.platform.WorkshopGraphics
import com.bareminimumstudios.temperandtang.platform.workshopText
import com.bareminimumstudios.temperandtang.platform.workshopItem
import com.bareminimumstudios.temperandtang.platform.ResourceLocation
import com.bareminimumstudios.temperandtang.platform.booleanOrFalse
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.decodeStack
import com.bareminimumstudios.temperandtang.platform.itemById
import com.bareminimumstudios.temperandtang.platform.listOrEmpty
import com.bareminimumstudios.temperandtang.platform.stringOrEmpty
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import com.mojang.blaze3d.platform.InputConstants
import com.bareminimumstudios.temperandtang.smithing.PatternSearch

/** A local recipe index. Only the server may select a current, idle forming recipe. */
class PatternPicker(private val view:StationView, data: CompoundTag):ScreenOverlay {
    companion object {
        var active:PatternPicker?=null; private set
        private var pendingRelease=-1
        fun consumeRelease(button:Int):Boolean {
            val consume=active?.open==true || pendingRelease==button
            if(pendingRelease==button)pendingRelease=-1
            return consume
        }
    }
    init {active=this}
    private var openingCharacter=true
    private data class Pattern(val id: ResourceLocation, val result: ItemStack, val ingredients: String) {
        val name = result.hoverName.string
        val search = PatternSearch(name, id.toString(), ingredients)
    }

    private val plans = data.listOrEmpty("patterns").mapNotNull {
        val entry = it as? CompoundTag ?: return@mapNotNull null
        val id = ResourceLocation.tryParse(entry.stringOrEmpty("id")) ?: return@mapNotNull null
        val output = decodeStack(view.level().registryAccess(), entry.compoundOrEmpty("result"))
        if (output.isEmpty) return@mapNotNull null
        val counts = entry.stringOrEmpty("ingredients").split(' ').mapNotNull(ResourceLocation::tryParse)
            .map { itemById(it).defaultInstance.hoverName.string }.groupingBy { it }.eachCount()
        val summary = counts.entries.joinToString(" · ") { (name, count) -> if (count > 1) "$count × $name" else name }
        val blueprint = if (entry.booleanOrFalse("blueprint")) " · " + Component.translatable("temperandtang.patterns.blueprint").string else ""
        Pattern(id, output, summary + blueprint)
    }
    private var selected = 0
    private var filtered=plans
    private var query=""
    private var offset=0
    private var left=0
    private var top=0
    private var width=260
    private var rows=8
    var open=true
        private set
    private fun filter() {
        val terms = PatternSearch.tokens(query)
        filtered = if (terms.isEmpty()) plans else plans.mapNotNull { plan ->
            plan.search.rank(terms)?.let { it to plan }
        }.sortedBy { it.first }.map { it.second }
        offset = 0
        selected = 0
    }

    private fun select(index: Int) {
        val plan = filtered.getOrNull(index) ?: return
        view.sendAction("select_pattern", CompoundTag().also { it.putString("pattern", plan.id.toString()) })
        close()
    }

    private fun move(delta: Int) {
        selected = (selected + delta).coerceIn(0, filtered.lastIndex.coerceAtLeast(0))
        offset = offset.coerceIn((selected - rows + 1).coerceAtLeast(0), selected)
    }
    fun close(){if(!open)return;open=false;if(active===this)active=null;view.showOverlay(null)}
    override fun onClosed(){close()}
    fun type(c:Char):Boolean {if(!open)return false;if(openingCharacter){openingCharacter=false;if(c=='f' || c=='F')return true};if(!c.isISOControl() && query.length<80){query+=c;filter()};return true}
    fun key(key:Int):Boolean {
        if(!open)return false
        when (key) {
            InputConstants.KEY_ESCAPE -> close()
            InputConstants.KEY_BACKSPACE -> { query = query.dropLast(1); filter() }
            InputConstants.KEY_DOWN -> move(1)
            InputConstants.KEY_UP -> move(-1)
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> select(selected)
        }
        return true
    }
    override fun mouseScrolled(x:Double,y:Double,delta:Double) {
        if (!open || delta == 0.0) return
        offset = (offset + if (delta > 0) -3 else 3).coerceIn(0, (filtered.size - rows).coerceAtLeast(0))
        selected = selected.coerceIn(offset, offset + rows - 1)
    }
    override fun mouseClicked(x:Double,y:Double,button:Int):Boolean {
        if(!open)return false
        pendingRelease=button
        if(button!=0)return true
        if(x<left || x>=left+width || y<top || y>=top+52+rows*24){close();return true}
        if(y>=top+44 && y<top+44+rows*24) {
            val row=((y-top-44)/24).toInt()
            select(offset + row)
        }
        return true
    }
    override fun render(g:WorkshopGraphics,mouseX:Int,mouseY:Int,partial:Float) {
        if(!open)return
        val mc=Minecraft.getInstance()
        val window=mc.window
        width=minOf(320,window.guiScaledWidth-24)
        val topMargin=44
        val bottomMargin=30
        rows=((window.guiScaledHeight-topMargin-bottomMargin-52)/24).coerceIn(1,10)
        left=(window.guiScaledWidth-width)/2
        top=topMargin+((window.guiScaledHeight-topMargin-bottomMargin-52-rows*24)/2).coerceAtLeast(0)
        g.fill(left-1,top-1,left+width+1,top+53+rows*24,0xFF9C855C.toInt())
        g.fill(left,top,left+width,top+52+rows*24,0xF01B1B1B.toInt())
        g.workshopText(mc.font,Component.translatable("temperandtang.patterns.title"),left+8,top+7,0xEBCB8B)
        g.workshopText(mc.font,mc.font.plainSubstrByWidth(Component.translatable("temperandtang.patterns.search",query+"_").string,width-16,true),left+8,top+23,0xE0E0E0)
        move(0)
        offset=offset.coerceAtMost((filtered.size-rows).coerceAtLeast(0))
        for (row in 0 until minOf(rows, filtered.size - offset)) {
            val plan = filtered[offset + row]
            val y=top+44+row*24
            if(mouseX in left until left+width && mouseY in y until y+24)g.fill(left+2,y,left+width-2,y+24,0xFF3A4035.toInt())
            if (offset + row == selected) g.fill(left+2,y+2,left+4,y+22,0xFFEBCB8B.toInt())
            val result=plan.result
            g.workshopItem(result,left+6,y+3)
            g.workshopText(mc.font,mc.font.plainSubstrByWidth(plan.name,width-35),left+28,y+2,0xECE6D8)
            g.workshopText(mc.font,mc.font.plainSubstrByWidth(plan.ingredients,width-35),left+28,y+13,0x9DA990)
        }
        if(filtered.isEmpty())g.workshopText(mc.font,Component.translatable("temperandtang.patterns.empty"),left+8,top+48,0xBBBBBB)
    }
}
