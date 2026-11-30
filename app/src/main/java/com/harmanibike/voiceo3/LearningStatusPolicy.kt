package com.harmanibike.voiceo3

/**
 * Allowed Learning Lab status transitions.
 *
 * Only reviewed records may become active. Imported records always start as
 * perlu_ditinjau, and rejected/pending records cannot jump directly to active.
 */
internal object LearningStatusPolicy {
    private val allowedTransitions = mapOf(
        "perlu_ditinjau" to setOf("diterima", "ditolak"),
        "diterima" to setOf("perlu_ditinjau", "diterapkan", "sudah_diuji"),
        "ditolak" to setOf("perlu_ditinjau"),
        "diterapkan" to setOf("perlu_ditinjau", "sudah_diuji"),
        "sudah_diuji" to setOf("perlu_ditinjau", "diterapkan")
    )

    fun canTransition(currentStatus: String, nextStatus: String): Boolean =
        nextStatus in allowedTransitions[currentStatus].orEmpty()
}

/** Training permission is separate from review/activation and is opt-in per record. */
internal object LearningTrainingConsentPolicy {
    private val eligibleStatuses = setOf("diterima", "diterapkan", "sudah_diuji")

    fun canGrant(status: String): Boolean = status in eligibleStatuses
}


internal fun shouldAddLearningConsentColumns(oldVersion: Int): Boolean = oldVersion in 3 until 8
