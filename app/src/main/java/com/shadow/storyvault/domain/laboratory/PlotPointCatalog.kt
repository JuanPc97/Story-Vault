package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.domain.narrative.NarrativeSignal

/**
 * Catálogo estático de PlotPoints.
 * Bloque 19: misterio / identidad. Bloque 21: aventura / crecimiento / libertad.
 * Bloque 24: romance / relaciones. Bloque 27: ramificación y familia conflicto/poder.
 * Bloque 28: cobertura (consecuencia, escalada, giro, resolución con FailGoal).
 * Validez = precondiciones. Encaje = oportunidades + ranking existente.
 */
object PlotPointCatalog {

    const val CLUE_WRONG_BELIEF = "clue_wrong_belief"
    const val RIVAL_KNOWS_MORE = "rival_knows_more"
    const val FRIEND_UNEASY = "friend_uneasy"
    const val MENTOR_ALREADY_KNEW = "mentor_already_knew"
    const val ORG_USES_THE_BOND = "org_uses_the_bond"
    const val DILEMMA_TRUTH_VS_FRIEND = "dilemma_truth_vs_friend"
    const val AFTERMATH_OWN_CHOICE = "aftermath_own_choice"

    const val FIRST_BARRIER = "first_barrier"
    const val RIVAL_CHALLENGES_READINESS = "rival_challenges_readiness"
    const val MENTOR_WARNS_OF_COST = "mentor_warns_of_cost"
    const val AUTHORITY_CLOSES_PATH = "authority_closes_path"
    const val PROTAGONIST_MUST_CHOOSE = "protagonist_must_choose"
    const val MENTOR_RELATIONSHIP_CHANGES = "mentor_relationship_changes"
    const val FIRST_STEP_INTO_FREEDOM = "first_step_into_freedom"

    const val ROMANCE_CLOSENESS_IS_TESTED = "romance_closeness_is_tested"
    const val RIVAL_CREATES_TENSION = "rival_creates_tension"
    const val LOVE_INTEREST_DRAWN_INTO_RIVALRY = "love_interest_drawn_into_rivalry"
    const val ROMANCE_PROTAGONIST_MUST_CHOOSE = "romance_protagonist_must_choose"
    const val ROMANCE_RELATIONSHIP_CHANGES = "romance_relationship_changes"
    const val ROMANCE_PROTAGONIST_COMMITS = "romance_protagonist_commits"
    const val AFTER_RELATIONSHIP_CHOICE = "after_relationship_choice"

    const val FACE_THE_TRUTH = "face_the_truth"
    const val CONCEAL_THE_SUSPICION = "conceal_the_suspicion"
    const val COME_CLEAN = "come_clean"
    const val CONFRONT_RIVAL_OVER_SECRET = "confront_rival_over_secret"
    const val CONFIDE_IN_FRIEND = "confide_in_friend"
    const val PRESS_THE_FACTION = "press_the_faction"
    const val ASK_A_FRIEND = "ask_a_friend"
    const val ASK_MENTOR_FOR_HELP = "ask_mentor_for_help"
    const val SEEK_ANOTHER_PATH = "seek_another_path"
    const val WALK_THE_SIDE_ROUTE = "walk_the_side_route"
    const val CONFIDE_IN_LOVE = "confide_in_love"
    const val REPAIR_THE_BOND = "repair_the_bond"
    const val OFFER_RESPECT = "offer_respect"
    const val QUIET_COMMITMENT = "quiet_commitment"
    const val RAISE_THE_STAKES = "raise_the_stakes"
    const val DEMAND_RECOGNITION = "demand_recognition"
    const val CLAIM_VICTORY = "claim_victory"
    const val COST_OF_WINNING = "cost_of_winning"
    const val OWN_THE_CONSEQUENCE = "own_the_consequence"

    const val PROTECT_THE_BOND = "protect_the_bond"
    const val THE_TRUTH_CUTS = "the_truth_cuts"
    const val THE_LIE_STRAINS_THE_BOND = "the_lie_strains_the_bond"
    const val ACCEPT_THE_COST = "accept_the_cost"
    const val THE_SECRET_BETWEEN_YOU = "the_secret_between_you"
    const val YIELD_TO_THE_BARRIER = "yield_to_the_barrier"
    const val CLAIM_THE_FREEDOM = "claim_the_freedom"
    const val ACCEPT_THE_CAGE = "accept_the_cage"
    const val RELEASE_THE_HOLD = "release_the_hold"
    const val PULL_AWAY = "pull_away"
    const val SETTLE_THE_DISTANCE = "settle_the_distance"
    const val CONCEDE_THE_CONTEST = "concede_the_contest"
    const val LIVE_WITH_DEFEAT = "live_with_defeat"
    const val THE_RIVAL_PUSHES_BACK = "the_rival_pushes_back"
    const val HOLD_THE_LINE = "hold_the_line"

    private val investigator = PlotSlot("investigator", EntityKind.CHARACTER, setOf(NarrativeSeat.PROTAGONIST))
    private val secret = PlotSlot("secret", EntityKind.SECRET)
    private val rival = PlotSlot("rival", EntityKind.CHARACTER, setOf(NarrativeSeat.RIVAL))
    private val friend = PlotSlot("friend", EntityKind.CHARACTER, setOf(NarrativeSeat.FRIEND))
    private val mentor = PlotSlot("mentor", EntityKind.CHARACTER, setOf(NarrativeSeat.MENTOR))
    private val organization = PlotSlot("organization", EntityKind.FACTION, setOf(NarrativeSeat.ANTAGONIST))
    private val authority = PlotSlot("authority", EntityKind.CHARACTER, setOf(NarrativeSeat.AUTHORITY))
    private val loveInterest = PlotSlot("loveInterest", EntityKind.CHARACTER, setOf(NarrativeSeat.LOVE_INTEREST))

    private val investigatorRef = LedgerRef.Slot("investigator")
    private val secretRef = LedgerRef.Slot("secret")
    private val rivalRef = LedgerRef.Slot("rival")
    private val friendRef = LedgerRef.Slot("friend")
    private val mentorRef = LedgerRef.Slot("mentor")
    private val orgRef = LedgerRef.Slot("organization")
    private val authorityRef = LedgerRef.Slot("authority")
    private val loveInterestRef = LedgerRef.Slot("loveInterest")

    val all: List<PlotPoint> get() = builtIns + extras

    private val builtIns: List<PlotPoint> = listOf(
        PlotPoint(
            id = CLUE_WRONG_BELIEF,
            prompt = "El protagonista encuentra una pista que apunta hacia aquello que está intentando descubrir.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, secret),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("clue_changes_understanding")
            ),
            effects = listOf(Effect.Suspect(investigatorRef, secretRef)),
            signals = listOf(
                NarrativeSignal.DISCOVERY,
                NarrativeSignal.INVESTIGATION,
                NarrativeSignal.TRUTH
            ),
            patternId = "clue_changes_understanding",
            opportunityKinds = setOf(OpportunityKind.SECRET_UNSUSPECTED)
        ),
        PlotPoint(
            id = RIVAL_KNOWS_MORE,
            prompt = "El rival demuestra saber más de lo que debería.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("rival_knows_more")
            ),
            effects = listOf(
                Effect.Know(rivalRef, secretRef),
                Effect.Relate(investigatorRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.SECRET),
            patternId = "rival_knows_more",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = FRIEND_UNEASY,
            prompt = "Alguien cercano empieza a temer a dónde te lleva esto.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, friend, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("friend_uneasy")
            ),
            effects = listOf(Effect.Suspect(friendRef, secretRef)),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.SECRET),
            patternId = "friend_uneasy",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = MENTOR_ALREADY_KNEW,
            prompt = "Descubres que alguien de confianza ya conocía parte de la verdad.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, mentor, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("mentor_already_knew")
            ),
            effects = listOf(
                Effect.Know(mentorRef, secretRef),
                Effect.Relate(investigatorRef, mentorRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.TRUTH),
            patternId = "mentor_already_knew",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = ORG_USES_THE_BOND,
            prompt = "Quien oculta la verdad puede usar a alguien que te importa.",
            stage = PlotStage.TURN,
            slots = listOf(mentor, secret, organization, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsKind(EntityKind.FACTION),
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(mentorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("mentor"),
                Precondition.Alive("friend"),
                Precondition.Distinct("organization", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("org_uses_the_bond")
            ),
            effects = listOf(Effect.Oppose(orgRef, friendRef)),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.FRIENDSHIP, NarrativeSignal.MORAL_COST),
            patternId = "org_uses_the_bond",
            opportunityKinds = setOf(
                OpportunityKind.CHARACTER_KNOWS_MORE,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = DILEMMA_TRUTH_VS_FRIEND,
            prompt = "Saber de verdad quién eres pondría en peligro a tu mejor amigo.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, secret, organization, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.Asserted(orgRef, Predicate.OPPOSES, friendRef),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("dilemma_truth_vs_friend")
            ),
            effects = listOf(
                Effect.Know(investigatorRef, secretRef),
                Effect.FulfillGoal,
                Effect.Relate(investigatorRef, friendRef, RelatedType.STRAIN)
            ),
            signals = listOf(
                NarrativeSignal.IDENTITY,
                NarrativeSignal.FRIENDSHIP,
                NarrativeSignal.TRUTH,
                NarrativeSignal.MORAL_COST
            ),
            patternId = "dilemma_truth_vs_friend",
            opportunityKinds = setOf(
                OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN,
                OpportunityKind.RELATION_STRAINED,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = AFTERMATH_OWN_CHOICE,
            prompt = "Actúa por su criterio, no por el de quien lo protegía.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, secret, mentor),
            preconditions = listOf(
                Precondition.Asserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("aftermath_own_choice")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, mentorRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.IDENTITY),
            patternId = "aftermath_own_choice",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = FIRST_BARRIER,
            prompt = "El primer intento de avanzar choca con una barrera real.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(authorityRef, Predicate.OPPOSES, investigatorRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("first_barrier")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, authorityRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.GROWTH),
            patternId = "first_barrier",
            opportunityKinds = setOf(OpportunityKind.OPPOSITION_UNRESOLVED)
        ),
        PlotPoint(
            id = RIVAL_CHALLENGES_READINESS,
            prompt = "Alguien que compite contigo pone en duda que estés preparado para irte.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("rival_challenges_readiness")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.FREEDOM),
            patternId = "rival_challenges_readiness",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = MENTOR_WARNS_OF_COST,
            prompt = "Alguien de confianza te advierte de que la libertad tendrá un coste.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, mentor, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("mentor_warns_of_cost")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, mentorRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.FREEDOM),
            patternId = "mentor_warns_of_cost",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = AUTHORITY_CLOSES_PATH,
            prompt = "Quien controla el entorno cierra el camino que acabas de abrir.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(authorityRef, Predicate.OPPOSES, investigatorRef),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("authority_closes_path")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, authorityRef, RelatedType.FEAR)
            ),
            signals = listOf(NarrativeSignal.POWER, NarrativeSignal.FREEDOM),
            patternId = "authority_closes_path",
            opportunityKinds = setOf(
                OpportunityKind.OPPOSITION_UNRESOLVED,
                OpportunityKind.RELATION_STRAINED
            )
        ),
        PlotPoint(
            id = PROTAGONIST_MUST_CHOOSE,
            prompt = "Tienes que decidir si te quedas donde es seguro o das el paso por tu cuenta.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, mentor, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.STRAIN
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("protagonist_must_choose")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, mentorRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.FREEDOM),
            patternId = "protagonist_must_choose",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_STRAINED,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = MENTOR_RELATIONSHIP_CHANGES,
            prompt = "La relación con quien te protegía ya no es la de antes.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, mentor),
            preconditions = listOf(
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.STRAIN
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.RESPECT
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.TRUST
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("mentor_relationship_changes")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.TRUST
                )
            ),
            signals = listOf(NarrativeSignal.GROWTH),
            patternId = "mentor_relationship_changes",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = FIRST_STEP_INTO_FREEDOM,
            prompt = "Das el primer paso real hacia tu libertad.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, mentor, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.RESPECT
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.TRUST
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("first_step_into_freedom")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                )
            ),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.GROWTH),
            patternId = "first_step_into_freedom",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = ROMANCE_CLOSENESS_IS_TESTED,
            prompt = "El cuidado entre vosotros se pone a prueba por primera vez.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("romance_closeness_is_tested")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, loveInterestRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.BELONGING),
            patternId = "romance_closeness_is_tested",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.GOAL_WITHOUT_OBSTACLE
            )
        ),
        PlotPoint(
            id = RIVAL_CREATES_TENSION,
            prompt = "La presencia de quien compite contigo complica el vínculo.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.RIVALRY
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.Distinct("rival", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("rival_creates_tension")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.LOVE),
            patternId = "rival_creates_tension",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = LOVE_INTEREST_DRAWN_INTO_RIVALRY,
            prompt = "La rivalidad alcanza a quien te importa.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, loveInterest, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("loveInterest", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("love_interest_drawn_into_rivalry")
            ),
            effects = listOf(
                Effect.Relate(loveInterestRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.LOVE),
            patternId = "love_interest_drawn_into_rivalry",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = ROMANCE_PROTAGONIST_MUST_CHOOSE,
            prompt = "Tienes que decidir qué lugar ocupas junto a esa persona.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, loveInterest, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Asserted(
                    loveInterestRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("loveInterest", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("romance_protagonist_must_choose")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, loveInterestRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.GROWTH),
            patternId = "romance_protagonist_must_choose",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = ROMANCE_RELATIONSHIP_CHANGES,
            prompt = "El vínculo ya no es el mismo que al principio.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.RESPECT
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("romance_relationship_changes")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.GROWTH),
            patternId = "romance_relationship_changes",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = ROMANCE_PROTAGONIST_COMMITS,
            prompt = "Eliges estar con esa persona de forma clara.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.RESPECT
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("romance_protagonist_commits")
            ),
            effects = listOf(Effect.FulfillGoal),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.BELONGING),
            patternId = "romance_protagonist_commits",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_STRAINED,
                OpportunityKind.GOAL_WITHOUT_OBSTACLE
            )
        ),
        PlotPoint(
            id = AFTER_RELATIONSHIP_CHOICE,
            prompt = "La elección deja una consecuencia en quien competía contigo.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, rival, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.FULFILLED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.Distinct("rival", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("after_relationship_choice")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.GROWTH),
            patternId = "after_relationship_choice",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        )
    )

    fun byId(): Map<String, PlotPoint> = all.associateBy { it.id }

    fun find(id: String): PlotPoint? = byId()[id]

    private val extras: List<PlotPoint> = listOf(
        PlotPoint(
            id = FACE_THE_TRUTH,
            prompt = "Deja de rodear el asunto y mira de frente lo que ya sospecha.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, secret),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("face_the_truth")
            ),
            effects = listOf(Effect.Know(investigatorRef, secretRef)),
            signals = listOf(NarrativeSignal.TRUTH, NarrativeSignal.DISCOVERY),
            patternId = "face_the_truth",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = CONCEAL_THE_SUSPICION,
            prompt = "Decide guardar para sí lo que empieza a vislumbrar.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, secret),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.NotAsserted(investigatorRef, Predicate.HIDES, secretRef),
                Precondition.Alive("investigator"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("conceal_the_suspicion")
            ),
            effects = listOf(Effect.Hide(investigatorRef, secretRef)),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.MORAL_COST),
            patternId = "conceal_the_suspicion",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = COME_CLEAN,
            prompt = "Confiesa a alguien cercano lo que había estado ocultando.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, secret, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.HIDES, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("come_clean")
            ),
            effects = listOf(
                Effect.Retract(investigatorRef, Predicate.HIDES, secretRef),
                Effect.Relate(investigatorRef, friendRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.MORAL_COST),
            patternId = "come_clean",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = CONFRONT_RIVAL_OVER_SECRET,
            prompt = "Plante cara a quien ya sabe más de lo que admite.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.Asserted(rivalRef, Predicate.KNOWS, secretRef),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("confront_rival_over_secret")
            ),
            effects = listOf(Effect.Oppose(investigatorRef, rivalRef)),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.TRUTH),
            patternId = "confront_rival_over_secret",
            opportunityKinds = setOf(OpportunityKind.CHARACTER_KNOWS_MORE)
        ),
        PlotPoint(
            id = CONFIDE_IN_FRIEND,
            prompt = "Confía la verdad a alguien que ya está de su lado.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, friend, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.NotAsserted(friendRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("confide_in_friend")
            ),
            effects = listOf(
                Effect.Know(friendRef, secretRef),
                Effect.Relate(investigatorRef, friendRef, RelatedType.TRUST)
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.SECRET),
            patternId = "confide_in_friend",
            opportunityKinds = setOf(OpportunityKind.RELATION_UNTESTED)
        ),
        PlotPoint(
            id = PRESS_THE_FACTION,
            prompt = "Aprieta a quienes ocultan el tablero, no solo a las pistas.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, organization),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.FACTION),
                Precondition.ExistsSeat(NarrativeSeat.PROTAGONIST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(orgRef, Predicate.OPPOSES, investigatorRef),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    orgRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Distinct("investigator", "organization"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("press_the_faction")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, orgRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.POWER, NarrativeSignal.SECRET),
            patternId = "press_the_faction",
            opportunityKinds = setOf(OpportunityKind.OPPOSITION_UNRESOLVED)
        ),
        PlotPoint(
            id = ASK_A_FRIEND,
            prompt = "Pide ayuda a alguien cercano, sabiendo que eso también lo implica.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.CARE
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("ask_a_friend")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, friendRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.RESPONSIBILITY),
            patternId = "ask_a_friend",
            opportunityKinds = setOf(OpportunityKind.RELATION_UNTESTED)
        ),
        PlotPoint(
            id = ASK_MENTOR_FOR_HELP,
            prompt = "Pide consejo a quien más sabe, aunque eso deje una deuda.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, mentor),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.TRUST
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("ask_mentor_for_help")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, mentorRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.GROWTH, NarrativeSignal.RESPONSIBILITY),
            patternId = "ask_mentor_for_help",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = SEEK_ANOTHER_PATH,
            prompt = "Encuentra otra ruta y deja de chocar de frente contra quien cierra el paso.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, authority, mentor),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Alive("mentor"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("seek_another_path")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Effect.Relate(investigatorRef, mentorRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.GROWTH),
            patternId = "seek_another_path",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_STRAINED,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = WALK_THE_SIDE_ROUTE,
            prompt = "Avanza por el margen que acaba de abrirse, aunque eso roce a quien compite contigo.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, mentor, rival, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.RESPECT
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("walk_the_side_route")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.RIVALRY),
            patternId = "walk_the_side_route",
            opportunityKinds = setOf(OpportunityKind.OPPOSITION_UNRESOLVED)
        ),
        PlotPoint(
            id = CONFIDE_IN_LOVE,
            prompt = "Se abre con esa persona antes de que el vínculo se tuerza.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.TRUST
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("confide_in_love")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, loveInterestRef, RelatedType.TRUST)
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.BELONGING),
            patternId = "confide_in_love",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.GOAL_WITHOUT_OBSTACLE
            )
        ),
        PlotPoint(
            id = REPAIR_THE_BOND,
            prompt = "Intenta aliviar la tensión con quien le importa.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("repair_the_bond")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.BELONGING),
            patternId = "repair_the_bond",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = OFFER_RESPECT,
            prompt = "Reconoce de verdad a esa persona, aun con la relación tensada.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.RESPECT
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("offer_respect")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, loveInterestRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.GROWTH),
            patternId = "offer_respect",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.RELATION_STRAINED
            )
        ),
        PlotPoint(
            id = QUIET_COMMITMENT,
            prompt = "Elige estar cerca sin necesidad de otra prueba de fuego.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.RESPECT
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("quiet_commitment")
            ),
            effects = listOf(Effect.FulfillGoal),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.BELONGING),
            patternId = "quiet_commitment",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.GOAL_WITHOUT_OBSTACLE
            )
        ),
        PlotPoint(
            id = RAISE_THE_STAKES,
            prompt = "Convierte la rivalidad en una prueba que ya no se puede ignorar.",
            stage = PlotStage.EARLY,
            slots = listOf(investigator, rival, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(authorityRef, Predicate.OPPOSES, investigatorRef),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.RIVALRY
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("raise_the_stakes")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.AMBITION),
            patternId = "raise_the_stakes",
            opportunityKinds = setOf(OpportunityKind.OPPOSITION_UNRESOLVED)
        ),
        PlotPoint(
            id = DEMAND_RECOGNITION,
            prompt = "Exige que quien compite contigo reconozca lo que está en juego.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.RESPECT
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("demand_recognition")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.RIVALRY),
            patternId = "demand_recognition",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = CLAIM_VICTORY,
            prompt = "Reclama el premio ahora que la rivalidad ya no es solo roce.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.RESPECT
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("claim_victory")
            ),
            effects = listOf(Effect.FulfillGoal),
            signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.RIVALRY),
            patternId = "claim_victory",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = COST_OF_WINNING,
            prompt = "Ganar deja una tensión que aún hay que resolver.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.FULFILLED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("cost_of_winning")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.MORAL_COST),
            patternId = "cost_of_winning",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = OWN_THE_CONSEQUENCE,
            prompt = "Asume el coste que la decisión dejó en quien estaba cerca.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.GoalStatusIs(GoalStatus.FULFILLED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("own_the_consequence")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.MORAL_COST),
            patternId = "own_the_consequence",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = PROTECT_THE_BOND,
            prompt = "Renuncia a saber más para no poner en peligro a quien le importa.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, secret, organization, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.ExistsKind(EntityKind.FACTION),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(investigatorRef, Predicate.SUSPECTS, secretRef),
                Precondition.Asserted(orgRef, Predicate.OPPOSES, friendRef),
                Precondition.NotAsserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.Distinct("organization", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("protect_the_bond")
            ),
            effects = listOf(
                Effect.FailGoal,
                Effect.Relate(investigatorRef, friendRef, RelatedType.TRUST),
                Effect.Relate(investigatorRef, orgRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.SACRIFICE, NarrativeSignal.MORAL_COST),
            patternId = "protect_the_bond",
            opportunityKinds = setOf(
                OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN,
                OpportunityKind.OPPOSITION_UNRESOLVED
            )
        ),
        PlotPoint(
            id = THE_TRUTH_CUTS,
            prompt = "La verdad llega a quien estaba cerca y deja una herida.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, friend, secret),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.NotAsserted(friendRef, Predicate.KNOWS, secretRef),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("the_truth_cuts")
            ),
            effects = listOf(
                Effect.Know(friendRef, secretRef),
                Effect.Relate(investigatorRef, friendRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.FRIENDSHIP, NarrativeSignal.TRUTH, NarrativeSignal.MORAL_COST),
            patternId = "the_truth_cuts",
            opportunityKinds = setOf(OpportunityKind.RELATION_UNTESTED)
        ),
        PlotPoint(
            id = THE_LIE_STRAINS_THE_BOND,
            prompt = "Guardar lo que sabe empieza a tensar el vínculo con quien confía en él.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, secret, friend),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.FRIEND),
                Precondition.Asserted(investigatorRef, Predicate.HIDES, secretRef),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.CARE
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    friendRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("friend"),
                Precondition.Distinct("investigator", "friend"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("the_lie_strains_the_bond")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, friendRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.SECRET, NarrativeSignal.FRIENDSHIP, NarrativeSignal.MORAL_COST),
            patternId = "the_lie_strains_the_bond",
            opportunityKinds = setOf(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN)
        ),
        PlotPoint(
            id = ACCEPT_THE_COST,
            prompt = "Asume el precio de haber protegido a alguien frente a quienes ocultan el tablero.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, organization),
            preconditions = listOf(
                Precondition.ExistsKind(EntityKind.FACTION),
                Precondition.GoalStatusIs(GoalStatus.FAILED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    orgRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Distinct("investigator", "organization"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("accept_the_cost")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    orgRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.MORAL_COST, NarrativeSignal.POWER),
            patternId = "accept_the_cost",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = THE_SECRET_BETWEEN_YOU,
            prompt = "El secreto llega a esa persona y el cuidado ya no es inocente.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, secret, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.ExistsKind(EntityKind.SECRET),
                Precondition.Asserted(investigatorRef, Predicate.KNOWS, secretRef),
                Precondition.NotAsserted(loveInterestRef, Predicate.KNOWS, secretRef),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("the_secret_between_you")
            ),
            effects = listOf(
                Effect.Know(loveInterestRef, secretRef),
                Effect.Relate(investigatorRef, loveInterestRef, RelatedType.STRAIN)
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.SECRET, NarrativeSignal.TRUTH),
            patternId = "the_secret_between_you",
            opportunityKinds = setOf(
                OpportunityKind.RELATION_UNTESTED,
                OpportunityKind.RELATION_STRAINED
            )
        ),
        PlotPoint(
            id = YIELD_TO_THE_BARRIER,
            prompt = "El miedo gana: deja el objetivo antes de romper del todo con quien cierra el paso.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("yield_to_the_barrier")
            ),
            effects = listOf(Effect.FailGoal),
            signals = listOf(NarrativeSignal.FEAR, NarrativeSignal.LOSS, NarrativeSignal.FREEDOM),
            patternId = "yield_to_the_barrier",
            opportunityKinds = setOf(
                OpportunityKind.OPPOSITION_UNRESOLVED,
                OpportunityKind.RELATION_STRAINED
            )
        ),
        PlotPoint(
            id = CLAIM_THE_FREEDOM,
            prompt = "Convierte el paso dado en una libertad ya irreversible.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, mentor, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.ExistsSeat(NarrativeSeat.MENTOR),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    mentorRef,
                    RelatedType.RESPECT
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("mentor"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "mentor"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("claim_the_freedom")
            ),
            effects = listOf(Effect.FulfillGoal),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.GROWTH),
            patternId = "claim_the_freedom",
            opportunityKinds = setOf(
                OpportunityKind.OPPOSITION_UNRESOLVED,
                OpportunityKind.RELATION_STRAINED
            )
        ),
        PlotPoint(
            id = ACCEPT_THE_CAGE,
            prompt = "Acepta que el miedo ya no empuja: el objetivo se ha perdido.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.FAILED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("accept_the_cage")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.FEAR
                ),
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.FEAR, NarrativeSignal.LOSS),
            patternId = "accept_the_cage",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = RELEASE_THE_HOLD,
            prompt = "Ya libre, deja de forcejear con quien le cerraba el paso.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, authority),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.AUTHORITY),
                Precondition.GoalStatusIs(GoalStatus.FULFILLED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("authority"),
                Precondition.Distinct("investigator", "authority"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("release_the_hold")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    authorityRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.FREEDOM, NarrativeSignal.GROWTH),
            patternId = "release_the_hold",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = PULL_AWAY,
            prompt = "Se aleja de quien le importa antes de que el vínculo pida más de lo que puede dar.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("pull_away")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.CARE
                ),
                Effect.FailGoal
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.LOSS),
            patternId = "pull_away",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = SETTLE_THE_DISTANCE,
            prompt = "La distancia se asienta: la tensión deja de ser el centro.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, loveInterest),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.LOVE_INTEREST),
                Precondition.GoalStatusIs(GoalStatus.FAILED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("loveInterest"),
                Precondition.Distinct("investigator", "loveInterest"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("settle_the_distance")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    loveInterestRef,
                    RelatedType.STRAIN
                )
            ),
            signals = listOf(NarrativeSignal.LOVE, NarrativeSignal.LOSS),
            patternId = "settle_the_distance",
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = CONCEDE_THE_CONTEST,
            prompt = "Cede la prueba: ganar ya no vale el roce con quien compite.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("concede_the_contest")
            ),
            effects = listOf(Effect.FailGoal),
            signals = listOf(NarrativeSignal.AMBITION, NarrativeSignal.LOSS, NarrativeSignal.RIVALRY),
            patternId = "concede_the_contest",
            opportunityKinds = setOf(OpportunityKind.RELATION_STRAINED)
        ),
        PlotPoint(
            id = LIVE_WITH_DEFEAT,
            prompt = "Aprende a convivir con haber perdido la prueba.",
            stage = PlotStage.LANDING,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.FAILED),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("live_with_defeat")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.STRAIN
                ),
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.FEAR
                )
            ),
            opportunityKinds = setOf(OpportunityKind.CONSEQUENCE_OPEN)
        ),
        PlotPoint(
            id = THE_RIVAL_PUSHES_BACK,
            prompt = "Quien ya está en contra deja de ser solo un obstáculo: la rivalidad se vuelve miedo.",
            stage = PlotStage.RISE,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.Asserted(investigatorRef, Predicate.OPPOSES, rivalRef),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.RIVALRY
                ),
                Precondition.NotAsserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("the_rival_pushes_back")
            ),
            effects = listOf(
                Effect.Relate(investigatorRef, rivalRef, RelatedType.FEAR)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.FEAR),
            patternId = "the_rival_pushes_back",
            opportunityKinds = setOf(OpportunityKind.OPPOSITION_UNRESOLVED)
        ),
        PlotPoint(
            id = HOLD_THE_LINE,
            prompt = "Sostiene la mirada: el miedo no le hace ceder la prueba.",
            stage = PlotStage.TURN,
            slots = listOf(investigator, rival),
            preconditions = listOf(
                Precondition.ExistsSeat(NarrativeSeat.RIVAL),
                Precondition.GoalStatusIs(GoalStatus.ACTIVE),
                Precondition.Asserted(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.FEAR
                ),
                Precondition.Alive("investigator"),
                Precondition.Alive("rival"),
                Precondition.Distinct("investigator", "rival"),
                Precondition.UnusedId,
                Precondition.UnusedPattern("hold_the_line")
            ),
            effects = listOf(
                Effect.Retract(
                    investigatorRef,
                    Predicate.RELATED,
                    rivalRef,
                    RelatedType.FEAR
                ),
                Effect.Relate(investigatorRef, rivalRef, RelatedType.RESPECT)
            ),
            signals = listOf(NarrativeSignal.RIVALRY, NarrativeSignal.GROWTH),
            patternId = "hold_the_line",
            opportunityKinds = setOf(
                OpportunityKind.OPPOSITION_UNRESOLVED,
                OpportunityKind.RELATION_STRAINED
            )
        )
    )
}
