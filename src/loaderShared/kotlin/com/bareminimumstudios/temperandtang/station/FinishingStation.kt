package com.bareminimumstudios.temperandtang.station

import com.bareminimumstudios.temperandtang.WorkshopMilestone
import com.bareminimumstudios.temperandtang.platform.compoundOrEmpty
import com.bareminimumstudios.temperandtang.platform.workshopMessage
import com.bareminimumstudios.temperandtang.platform.workshopServer

import com.bareminimumstudios.temperandtang.TemperAndTang
import com.bareminimumstudios.temperandtang.content.TemperContent
import com.bareminimumstudios.temperandtang.content.WorkshopBlock
import com.bareminimumstudios.temperandtang.content.bindWorkshopItems
import com.bareminimumstudios.temperandtang.smithing.*
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.state.*
import com.pockyl.diegesis.api.station.*
import kotlin.math.abs
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object FinishingStation {
    val WEAPON=SlotRef.of("weapon");val MATERIAL=SlotRef.of("material");val HAMMER=SlotRef.of("hammer");val FINISHED=SlotRef.of("finished")
    private val hammerTag=TagKey.create(Registries.ITEM,TemperAndTang.id("smithing_hammers"))
    fun isHammer(stack:ItemStack)=!stack.isEmpty && stack.isDamageableItem && stack.`is`(hammerTag)
    fun hammerReady(stack: ItemStack, blows: Int = TemperAndTang.config.requiredStrikes.get()) =
        isHammer(stack) && stack.maxDamage - stack.damageValue >= blows
    fun blows(gear:ItemStack) = (TemperAndTang.config.requiredStrikes.get() +
        WorkshopRhythm.profile(gear).extraStrikes).coerceAtMost(40)
    fun acceptsMaterial(stack: ItemStack) = WeaponFinishes.ingredient(stack) != null || MiningEdge.accepts(stack) || Maintenance.accepts(stack)

    fun register() {
        Diegesis.station(TemperAndTang.id("finishing_anvil")).block {TemperContent.block("finishing_anvil")}
            .anchor(WorkshopBlock::anchor)
            .schema(StationSchema.builder()
                .slots("weapon",1,SlotRules.DEFAULT.kept().maxStack(1).accepts(WeaponFinishes::accepts))
                .slots("material",1,SlotRules.DEFAULT.kept().accepts(::acceptsMaterial))
                .slots("hammer",1,SlotRules.DEFAULT.kept().maxStack(1).accepts(::isHammer))
                .slots("finished",1,SlotRules.DEFAULT.kept().maxStack(1).accepts {false})
                .control("rework",ControlSpec.range(0f,1f,0f).locked())
                .control("unreachable",ControlSpec.range(0f,1f,0f).locked())
                .control("required",ControlSpec.range(0f,40f,0f).locked())
                .control("strike",ControlSpec.button()).control("progress",ControlSpec.range(0f,40f,0f).locked())
                .control("weapon_level", ControlSpec.range(0f, 20f, 0f).locked())
                .control("armor_level", ControlSpec.range(0f, 20f, 0f).locked())
                .control("tool_level", ControlSpec.range(0f, 20f, 0f).locked())
                .control("target",ControlSpec.range(0f,120f,0f).locked())
                .control("period",ControlSpec.range(0f,120f,0f).locked())
                .control("perfect_window",ControlSpec.range(0f,8f,0f).locked())
                .control("phrase_size",ControlSpec.range(0f,3f,0f).locked())
                .control("phrase_step",ControlSpec.range(0f,3f,0f).locked())
                .control("next_gap",ControlSpec.range(0f,120f,0f).locked())
                .control("combo",ControlSpec.range(0f,40f,0f).locked()).control("phase",ControlSpec.range(0f,1f,0f).locked())
                .control("beat",ControlSpec.range(0f,1f,0f).locked()).control("accuracy",ControlSpec.range(0f,100f,0f).locked())
                .control("window",ControlSpec.range(0f,10f,0f).locked())
                .control("last_score",ControlSpec.range(0f,1f,0f).locked()).output("result").build())
            .exclusive().openWhen {player,pos,state->!player.isSpectator && TemperAndTang.config.enabled.get() && WorkshopBlock.ensureSpace(player.level(),pos,state,player)}.logic { context -> bindWorkshopItems(context); Logic() }.register()
    }
    private val trades = mapOf(Specialty.TOOLS to "tool_level", Specialty.WEAPONS to "weapon_level", Specialty.ARMOR to "armor_level")
    fun levelKey(gear: ItemStack) = trades.getValue(Specialty.forGear(gear))

    private class Logic:StationLogic {
        private val progress=AnvilProgress()
        private var rework = false
        private val pattern get() = if (rework) "finish_rework" else "finish"
        private val timing=WorkshopRhythm.Measurement()
        override fun onOpen(s:StationContext,player:Player) {
            WorkshopRecovery.opened(s,player)
            timing.begin(s)
            if (!s.isClientSide) {
                coolEquipment(s)
                val resume = progress.open(s, player)
                rework = resume == "finish_rework"
                syncLevels(s, player)
                if (resume != null) {
                    updateOutputs(s)
                    progress.restore(s,work,pattern)
                    updateOutputs(s)
                }
            }
        }

        override fun mayTake(s: StationContext, player: Player, slot: SlotRef) =
            HotMetalHandling.allowPickup(player, s.state().getItem(slot))

        private fun coolEquipment(s: StationContext) {
            val gear = s.state().getItem(WEAPON)
            val cooled = ThermalState.normalize(gear, s.level())
            if (cooled !== gear) s.state().setItem(WEAPON, cooled)
        }

        private fun syncLevels(s: StationContext, player: Player) {
            val skills = SmithingProgress.get(player.workshopServer() ?: return).specialties
            for ((trade, control) in trades) s.state().setControl(control, skills.level(player.uuid, trade).toFloat())
            syncStudies(s, player)
        }

        // Only send the locks relevant to this book and the current piece, never the player's journal.
        private fun syncStudies(s: StationContext, player: Player) {
            val state = s.state()
            val gear = state.getItem(WEAPON)
            val locks = CompoundTag()
            val retry = if (rework) WeaponFinishes.ingredient(state.getItem(MATERIAL)) else null
            val profile = FinishProfile.read(Craftsmanship.root(gear)).associateBy { it.finish }
            for (finish in Finish.entries) {
                val rank = (profile[finish]?.rank ?: 0) + (if (finish == retry) 0 else 1)
                if (rank !in 1..finish.ranks) continue
                val step = FinishStep(finish, rank)
                BlueprintStudies.missing(player, null, step, gear)?.let { locks.putString(finish.key, it) }
            }
            for (edge in MiningEdge.entries) {
                BlueprintStudies.missing(player, edge, null, gear)?.let { locks.putString(edge.key, it) }
            }
            val data = state.data()
            if (locks != data.compoundOrEmpty("study_locks")) {
                state.setData(data.copy().also { it.put("study_locks", locks) })
            }
        }

        private fun unlocked(player: Player, gear: ItemStack, material: ItemStack): Boolean {
            val step = WeaponFinishes.ingredient(material)?.let { WeaponFinishes.step(gear, it, rework) }
            return BlueprintStudies.missing(player, MiningEdge.next(gear, material), step, gear) == null
        }
        override fun onClose(s: StationContext, player: Player) {
            progress.close(s,work)
            work = null
            WorkshopRecovery.closed(s, player)
        }
        private var work:HammerWork?=null
        private fun valid(s:StationContext):Boolean {
            val state = s.state()
            if (!hammerReady(state.getItem(HAMMER), work?.requiredBlows ?: blows(state.getItem(WEAPON)))) return false
            val gear = state.getItem(WEAPON)
            val material = state.getItem(MATERIAL)
            if (gear.isEmpty || material.isEmpty || ThermalState.pending(gear)) return false
            val player = s.users().firstOrNull() ?: return false
            if (!unlocked(player, gear, material)) return false
            val finish = WeaponFinishes.ingredient(material)
            if (finish != null) {
                val step = WeaponFinishes.step(gear, finish, rework) ?: return false
                return WeaponFinishes.problem(gear, material, step, state.getControl(levelKey(gear)).toInt(), rework) == null
            }
            val edge = MiningEdge.next(gear, material) ?: return Maintenance.problem(gear, material) == null
            return edge.problem(gear, material, state.getControl("tool_level").toInt()) == null
        }

        private fun result(s: StationContext, player: Player, accuracy: Double): ItemStack {
            val gear = s.state().getItem(WEAPON)
            val material = s.state().getItem(MATERIAL)
            val finish = WeaponFinishes.ingredient(material)
            if (!unlocked(player, gear, material)) return ItemStack.EMPTY
            val skills = SmithingProgress.get(player.workshopServer() ?: return ItemStack.EMPTY).specialties
            if (finish != null) return WeaponFinishes.apply(gear, material, skills.level(player.uuid, Specialty.forGear(gear)), accuracy, rework)
            val edge = MiningEdge.next(gear, material) ?: return Maintenance.repair(gear, material, accuracy)
            return edge.apply(gear, material, skills.level(player.uuid, Specialty.TOOLS), accuracy)
        }
        override fun onSlotChanged(s:StationContext,slot:SlotRef) {
            if (!s.isClientSide && (slot == MATERIAL || slot == WEAPON)) rework = false
            if (!s.isClientSide) s.users().firstOrNull()?.let {
                syncLevels(s, it)
            }
            if(s.state().getItem(FINISHED).isEmpty) {work=null;s.state().setControl("progress",0f)}
        }
        private fun unreachable(s: StationContext, job: HammerWork): Boolean {
            if (job.hits == 0 || job.ready) return false
            val gear = s.state().getItem(WEAPON)
            val stock = s.state().getItem(MATERIAL)
            val finish = WeaponFinishes.ingredient(stock)
            if (finish == null) {
                val edge = MiningEdge.next(gear, stock) ?: return false
                return job.bestPossible < edge.accuracy / 100.0
            }
            val step = WeaponFinishes.step(gear, finish, rework) ?: return false
            val previous = if (rework) WeaponFinishes.reworkable(gear, finish)?.accuracy else null
            return !step.beats(job.bestPossible, previous)
        }

        private fun fail(s: StationContext, player: Player) {
            progress.discard(s)
            work = null
            val state = s.state()
            val improving = rework
            if (!player.isCreative) {
                state.setItem(MATERIAL, state.getItem(MATERIAL).copy().also { it.shrink(1) })
                val hammer = state.getItem(HAMMER).copy().also { it.damageValue++ }
                state.setItem(HAMMER, if (hammer.damageValue >= hammer.maxDamage) ItemStack.EMPTY else hammer)
            }
            rework = improving && !state.getItem(MATERIAL).isEmpty
            syncStudies(s, player)
            player.workshopMessage(Component.translatable(if (player.isCreative)
                "temperandtang.edge.practice" else "temperandtang.edge.retry"), true)
        }

        override fun onCustomAction(s:StationContext,player:Player,action:String,data:CompoundTag) {
            if (action=="retry_finish") {
                if (s.isClientSide || !progress.current(s) || !s.operatedBy(player) || !player.isAlive ||
                    !player.inventoryMenu.carried.isEmpty || !TemperAndTang.config.enabled.get() ||
                    !s.state().getItem(FINISHED).isEmpty) return
                val job = work
                if (job == null || job.hits == 0) {
                    // Allow switching even when the NEXT rank is locked or already at maximum.
                    val gear = s.state().getItem(WEAPON)
                    val finish = WeaponFinishes.ingredient(s.state().getItem(MATERIAL)) ?: return
                    if (WeaponFinishes.reworkable(gear, finish) == null) return
                    rework = !rework
                    work = null
                    syncStudies(s, player)
                } else {
                    if (!valid(s) || !unreachable(s, job)) return
                    fail(s, player)
                }
                updateOutputs(s)
                return
            }
            if (WorkshopRhythm.aim(s, player, action, work)) return
            if (action == "timing_ack") timing.acknowledge(s, player, data)
            else if (action == "strike") onButton(s, player, action)
        }
        override fun onButton(s:StationContext,player:Player,control:String) {
            if(!progress.current(s) || control!="strike" || !s.operatedBy(player) || !player.inventoryMenu.carried.isEmpty || !TemperAndTang.config.enabled.get() || !s.state().getItem(FINISHED).isEmpty)return
            updateOutputs(s)
            if(!valid(s))return
            val job=work?:return
            if(job.ready) {commit(s,player);updateOutputs(s);return}
            val score=job.strike(WorkshopRhythm.evaluationTick(s.level().gameTime,player),TemperAndTang.config.strikeIntervalTicks.get(),s.level().gameTime)?:return
            val failed = job.ready && !commit(s,player)
            if(work===job && s.state().getItem(FINISHED).isEmpty)progress.save(s,job,pattern)
            SmithingFeedback.strike(s,"weapon",score,job,failed)
            updateOutputs(s)
        }
        private fun commit(s:StationContext,player:Player):Boolean {
            val state=s.state();val job=work?:return false
            if (!progress.current(s) || !player.isAlive || !player.inventoryMenu.carried.isEmpty ||
                !state.getItem(FINISHED).isEmpty || !job.ready || !valid(s)) return false
            val gear = state.getItem(WEAPON)
            val material = state.getItem(MATERIAL)
            val step = WeaponFinishes.ingredient(material)?.let { WeaponFinishes.step(gear, it, rework) }
            val edge = if (step == null) MiningEdge.next(gear, material) else null
            val target = step?.accuracy ?: edge?.accuracy ?: 0
            val previous = if (rework) step?.let { WeaponFinishes.reworkable(gear, it.finish)?.accuracy } else null
            if (step?.beats(job.accuracy, previous) == false || job.accuracy < target / 100.0) {
                fail(s, player)
                return false
            }
            val config=TemperAndTang.config
            if(!player.isCreative && player.experienceLevel<config.finishCost()) {
                player.workshopMessage(Component.translatable("temperandtang.station.experience",config.finishCost()),true);return false
            }
            val result = result(s, player, job.accuracy)
            if (result.isEmpty) {
                progress.discard(s)
                work = null
                player.workshopMessage(Component.translatable("temperandtang.short.finish_repair"), true)
                return false
            }
            val improving = rework
            progress.discard(s)
            if(!player.isCreative)player.giveExperienceLevels(-config.finishCost())
            state.setItem(WEAPON,ItemStack.EMPTY);state.setItem(MATERIAL,state.getItem(MATERIAL).copy().also {it.shrink(1)})
            val hammer=state.getItem(HAMMER).copy().also {it.damageValue+=job.requiredBlows}
            state.setItem(HAMMER,if(hammer.damageValue>=hammer.maxDamage)ItemStack.EMPTY else hammer)
            state.setItem(FINISHED,result)
            if (edge != null) WorkshopMilestone.EDGE.award(player)
            else if (step != null) WorkshopMilestone.FINISH.award(player)
            // Changing a fitting back and forth must not be a source of mastery.
            val advances = edge != null || step != null && FinishProfile.advances(Craftsmanship.root(gear), step)
            if (!player.isCreative && !improving && advances) {
                val trade = if (edge != null) Specialty.TOOLS else Specialty.forGear(gear)
                val gain = 4 + target / 5 + (job.accuracy * 6).toInt()
                player.workshopServer()?.let {
                    val progress = SmithingProgress.get(it)
                    val earned = com.bareminimumstudios.temperandtang.smithing.CraftRules.trainingXp(
                        gain, job.accuracy, progress.specialties.level(player.uuid, trade))
                    if (earned > 0) progress.award(player.uuid, earned, trade)
                }
                syncLevels(s, player)
            }

            return true
        }
        override fun tick(s:StationContext) {
            if(s.isClientSide || !progress.current(s))return
            if (work == null) coolEquipment(s)
            if (s.level().gameTime % 20L == 0L) s.users().firstOrNull()?.let { syncStudies(s, it) }
            if(!valid(s) && s.state().getItem(FINISHED).isEmpty) {progress.discard(s);work=null}
            if(work?.tick(WorkshopRhythm.evaluationTick(s.level().gameTime,s.users().firstOrNull()))==true)progress.save(s,work)
            updateOutputs(s)
        }
        override fun updateOutputs(s:StationContext) {
            val state=s.state();val actual=state.getItem(FINISHED)
            if(work==null && actual.isEmpty && TemperAndTang.config.enabled.get() && !s.isClientSide && valid(s)) {
                val gear = state.getItem(WEAPON)
                val material = state.getItem(MATERIAL)
                val advanced = MiningEdge.accepts(material) ||
                    (WeaponFinishes.ingredient(material)?.let { WeaponFinishes.step(gear, it, rework)?.level } ?: 0) >= 2
                work = WorkshopRhythm.create(blows(gear),
                    WorkshopRhythm.profile(gear), s.level().gameTime, advanced)
            }
            val job=work
            state.setControl("rework", if (rework) 1f else 0f)
            state.setControl("unreachable", if (job != null && unreachable(s, job)) 1f else 0f)
            state.setControl("required",(job?.requiredBlows ?: blows(state.getItem(WEAPON))).toFloat())
            WorkshopRhythm.sync(state,job,WorkshopRhythm.profile(state.getItem(WEAPON)))
            val smith = s.users().firstOrNull()
            state.setOutput("result", when {
                !actual.isEmpty -> actual.copy()
                job?.ready == true && smith != null && !s.isClientSide -> result(s, smith, job.accuracy)
                else -> ItemStack.EMPTY
            })
            state.setControl("progress",job?.hits?.toFloat()?:0f);state.setControl("accuracy",((job?.accuracy?:0.0)*100).toFloat())
            state.setControl("window",job?.window?.toFloat()?:0f)
            state.setControl("target",((job?.target?:s.level().gameTime)-s.level().gameTime).toFloat().coerceIn(0f,120f))
            state.setControl("phase",job?.phase(s.level().gameTime)?:0f);state.setControl("last_score",job?.lastScore?.toFloat()?:0f)
            state.setControl("beat",if(job!=null && abs(s.level().gameTime-job.target)<=job.perfectWindow)1f else 0f)
        }
        override fun takeOutput(s:StationContext,player:Player,output:String):ItemStack {
            if (!progress.current(s)) return ItemStack.EMPTY
            if(output!="result" || !s.operatedBy(player) || !TemperAndTang.config.enabled.get())return ItemStack.EMPTY
            if (s.state().getItem(FINISHED).isEmpty && !commit(s, player)) return ItemStack.EMPTY
            val result=s.state().getItem(FINISHED).copy()
            if(!result.isEmpty) {s.state().setItem(FINISHED,ItemStack.EMPTY);work=null;s.state().setControl("progress",0f)}
            return result
        }
    }
}
