package com.app.grader.infrastructure.playStore

import android.app.Activity
import com.app.grader.domain.repository.DistributionPlatformRepository
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

class PlayStoreDistributionRepositoryImp @Inject constructor() : DistributionPlatformRepository {

    override suspend fun requestReview(activity: Activity): Result<Unit> = suspendCancellableCoroutine { continuation ->
        if (activity.isFinishing || activity.isDestroyed) {
            if (continuation.isActive) {
                continuation.resume(Result.failure(IllegalStateException("Activity is no longer active")))
            }
            return@suspendCancellableCoroutine
        }

        val manager = ReviewManagerFactory.create(activity)
        val request = manager.requestReviewFlow()

        request.addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (activity.isFinishing || activity.isDestroyed) {
                continuation.resume(Result.failure(IllegalStateException("Activity is no longer active")))
                return@addOnCompleteListener
            }

            if (task.isSuccessful) {
                val reviewInfo = task.result
                val flow = manager.launchReviewFlow(activity, reviewInfo)
                flow.addOnCompleteListener {
                    if (continuation.isActive) {
                        continuation.resume(Result.success(Unit))
                    }
                }
            } else {
                continuation.resume(
                    Result.failure(task.exception ?: Exception("Unknown error in Play Store review flow"))
                )
            }
        }
    }
}
