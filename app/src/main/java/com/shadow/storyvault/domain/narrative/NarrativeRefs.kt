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
 * Asiento narrativo mínimo. Bloque 15 podrá ampliar la lista;
 * hoy solo hace falta [RIVAL] para saturación.
 */
enum class NarrativeSeat {
    RIVAL
}
