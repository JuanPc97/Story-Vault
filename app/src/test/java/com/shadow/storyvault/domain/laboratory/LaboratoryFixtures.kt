package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.ScriptGuide

internal object LaboratoryFixtures {

    fun paperSession(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "bestFriend")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "organization")
        return session
    }

    fun romanceSession(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "romance")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "loveTheme")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "protector")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "findPerson")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "romantic")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        return session
    }

    fun conflictSession(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "competition")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "ambition")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "power")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "proveWorthArc")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "win")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        return session
    }

    fun adventureSession(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "growth")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "freedom")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "adventurer")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "escape")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_ANTAGONIST_MODEL, "authority")
        return session
    }

    fun withType(session: GuideSession, choiceId: String): GuideSession =
        ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, choiceId)

    fun withTheme(session: GuideSession, choiceId: String): GuideSession =
        ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, choiceId)

    fun withNeeded(session: GuideSession, choiceId: String): GuideSession =
        ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, choiceId)

    fun mysteryRomance(): GuideSession =
        withNeeded(withTheme(withType(paperSession(), "romance"), "loveTheme"), "romantic")

    fun adventureRomance(): GuideSession =
        withNeeded(withTheme(withType(adventureSession(), "romance"), "loveTheme"), "romantic")

    fun mysteryAdventure(): GuideSession =
        withType(paperSession(), "adventure")

    fun conflictAdventure(): GuideSession =
        withType(conflictSession(), "adventure")

    fun conflictRomance(): GuideSession =
        withNeeded(withTheme(withType(conflictSession(), "romance"), "loveTheme"), "romantic")

    fun conflictFriendship(): GuideSession =
        withNeeded(withTheme(conflictSession(), "friendship"), "bestFriend")

    fun mysteryAdventureRomance(): GuideSession {
        var session = adventureRomance()
        session = withType(session, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        return session
    }

    fun conflictAdventureRomance(): GuideSession =
        withNeeded(withTheme(withType(conflictAdventure(), "romance"), "loveTheme"), "romantic")

    fun accept(session: GuideSession, plotPointId: String): GuideSession {
        val offer = Laboratory.offeredPlotPoints(session).firstOrNull { it.point.id == plotPointId }
            ?: error("PlotPoint $plotPointId no está ofertado")
        return Laboratory.accept(session, plotPointId, offer.bind.assignment)
    }

    fun offeredIds(session: GuideSession): Set<String> =
        Laboratory.offeredPlotPoints(session).map { it.point.id }.toSet()
}
