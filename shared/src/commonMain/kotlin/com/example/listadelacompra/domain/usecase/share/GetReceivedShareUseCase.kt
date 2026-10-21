package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.repository.SharedContentRepository
import kotlinx.coroutines.flow.Flow

/** What was received from outside and is waiting to be added or dismissed; null when there's nothing. */
class GetReceivedShareUseCase(
    private val repository: SharedContentRepository
) {
    operator fun invoke(): Flow<ReceivedShare?> = repository.getReceived()
}
