package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningStatusPolicyTest {
    @Test
    fun pendingRecordsMustBeReviewedBeforeActivation() {
        assertTrue(LearningStatusPolicy.canTransition("perlu_ditinjau", "diterima"))
        assertTrue(LearningStatusPolicy.canTransition("perlu_ditinjau", "ditolak"))
        assertFalse(LearningStatusPolicy.canTransition("perlu_ditinjau", "diterapkan"))
        assertFalse(LearningStatusPolicy.canTransition("perlu_ditinjau", "sudah_diuji"))
    }

    @Test
    fun rejectedRecordsCannotBeActivatedDirectly() {
        assertTrue(LearningStatusPolicy.canTransition("ditolak", "perlu_ditinjau"))
        assertFalse(LearningStatusPolicy.canTransition("ditolak", "diterima"))
        assertFalse(LearningStatusPolicy.canTransition("ditolak", "diterapkan"))
        assertFalse(LearningStatusPolicy.canTransition("ditolak", "sudah_diuji"))
    }

    @Test
    fun approvedRecordsCanBeActivatedOrReturnedForReview() {
        assertTrue(LearningStatusPolicy.canTransition("diterima", "diterapkan"))
        assertTrue(LearningStatusPolicy.canTransition("diterima", "sudah_diuji"))
        assertTrue(LearningStatusPolicy.canTransition("diterima", "perlu_ditinjau"))
        assertFalse(LearningStatusPolicy.canTransition("diterima", "ditolak"))
    }

    @Test
    fun editedRecordsMustReturnToReviewBeforeAnyFurtherUse() {
        // The editor resets changed records to perlu_ditinjau.
        assertFalse(LearningStatusPolicy.canTransition("sudah_diuji", "diterima"))
        assertFalse(LearningStatusPolicy.canTransition("diterapkan", "diterima"))
    }

    @Test
    fun unknownStatusesCannotTransition() {
        assertFalse(LearningStatusPolicy.canTransition("unknown", "diterapkan"))
        assertFalse(LearningStatusPolicy.canTransition("perlu_ditinjau", "unknown"))
    }
}

class LearningTrainingConsentPolicyTest {
    @Test
    fun trainingConsentRequiresAnAcceptedRecord() {
        assertFalse(LearningTrainingConsentPolicy.canGrant("perlu_ditinjau"))
        assertFalse(LearningTrainingConsentPolicy.canGrant("ditolak"))
        assertTrue(LearningTrainingConsentPolicy.canGrant("diterima"))
        assertTrue(LearningTrainingConsentPolicy.canGrant("diterapkan"))
        assertTrue(LearningTrainingConsentPolicy.canGrant("sudah_diuji"))
        assertFalse(LearningTrainingConsentPolicy.canGrant("unknown"))
    }
}


class LearningConsentMigrationPolicyTest {
    @Test
    fun legacyDatabasesThatCreateLearningTableDoNotAddColumnsTwice() {
        assertFalse(shouldAddLearningConsentColumns(1))
        assertFalse(shouldAddLearningConsentColumns(2))
        assertTrue(shouldAddLearningConsentColumns(3))
        assertTrue(shouldAddLearningConsentColumns(7))
        assertFalse(shouldAddLearningConsentColumns(8))
    }
}
