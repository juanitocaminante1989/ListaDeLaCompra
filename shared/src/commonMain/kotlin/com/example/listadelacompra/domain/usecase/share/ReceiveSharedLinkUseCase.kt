package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.repository.SharedContentRepository

/**
 * Takes a [link] the app was opened with from outside and leaves what it carries waiting for the
 * user to add it, or marks it unreadable if it isn't one of the app's shared links.
 */
class ReceiveSharedLinkUseCase(
    private val repository: SharedContentRepository
) {
    operator fun invoke(link: String) {
        val content = repository.decodeLink(link)
        repository.setReceived(if (content != null) ReceivedShare.Content(content) else ReceivedShare.Unreadable)
    }
}
