package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.repository.SharedContentRepository

/**
 * Takes the [text] of a file the app was asked to open from outside and leaves it waiting for the
 * user to add it, or marks it unreadable if it isn't one of the app's shared files.
 */
class ReceiveSharedFileUseCase(
    private val repository: SharedContentRepository
) {
    operator fun invoke(text: String?) {
        val content = text?.let(repository::decode)
        repository.setReceived(if (content != null) ReceivedShare.Content(content) else ReceivedShare.Unreadable)
    }
}
