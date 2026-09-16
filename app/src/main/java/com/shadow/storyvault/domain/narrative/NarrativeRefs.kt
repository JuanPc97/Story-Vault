package com.shadow.storyvault.domain.narrative

/**
 * Referencia inequívoca a una opción. El [choiceId] solo no basta:
 * `identity` existe en más de un banco.
 */
data class ChoiceRef(
    val bankId: String,
    val choiceId: String
)

enum class FitKind {
    NATURAL,
    INTERESTING,
    CONTRAST
}

data class ChoiceLink(
    val target: ChoiceRef,
    val fit: FitKind = FitKind.NATURAL
)

/**
 * Asiento narrativo. Roles reutilizables para bind/saturación,
 * no tipos de ficha de personaje.
 */
enum class NarrativeSeat {
    PROTAGONIST,
    MENTOR,
    RIVAL,
    FRIEND,
    ANTAGONIST,
    LOVE_INTEREST,
    FAMILY,
    AUTHORITY
}
