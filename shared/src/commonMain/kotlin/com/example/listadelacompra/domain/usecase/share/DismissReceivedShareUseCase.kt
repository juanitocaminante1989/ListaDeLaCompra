package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.repository.SharedContentRepository

/** Forgets what was received, once added or when the user doesn't want it. */
class DismissReceivedShareUseCase(
    private val repository: SharedContentRepository
) {
    operator fun invoke() = repository.setReceived(null)
}
