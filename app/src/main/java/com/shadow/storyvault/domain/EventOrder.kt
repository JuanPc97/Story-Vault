package com.shadow.storyvault.domain

/** Dónde cae un acontecimiento en la cronología cuando se crea en un acto o se lleva a otro. */
object EventOrder {
    /**
     * Justo después del último acontecimiento del acto; si el acto está vacío, antes del primero
     * que pertenezca a un acto posterior. Sin acto conocido, al final.
     */
    fun insertionIndex(eventActIds: List<String?>, actIdsInOrder: List<String>, actId: String?): Int {
        val rank = actIdsInOrder.indexOf(actId)
        if (rank < 0) return eventActIds.size
        val lastInAct = eventActIds.indexOfLast { it == actId }
        if (lastInAct >= 0) return lastInAct + 1
        val firstLater = eventActIds.indexOfFirst { actIdsInOrder.indexOf(it) > rank }
        return if (firstLater >= 0) firstLater else eventActIds.size
    }

    /**
     * Acto que corresponde a un acontecimiento al soltarlo entre [before] y [after]. En la frontera
     * entre dos actos conserva el suyo si es uno de los dos: ahí la posición no dice nada nuevo.
     */
    fun actAt(own: String?, before: String?, after: String?): String? = when {
        own != null && (own == before || own == after) -> own
        before != null -> before
        after != null -> after
        else -> own
    }
}
