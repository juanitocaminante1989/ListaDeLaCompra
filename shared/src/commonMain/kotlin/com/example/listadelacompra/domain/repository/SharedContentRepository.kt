package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.SharedContent
import kotlinx.coroutines.flow.Flow

/** The app's own sharing format, and what was received in it from outside and not handled yet. */
interface SharedContentRepository {
    /** The link that opens the app with [content], carried in the link itself. */
    fun encodeLink(content: SharedContent): String

    /** What a shared link carries, or null if [link] isn't one. */
    fun decodeLink(link: String): SharedContent?

    /** What was received and is waiting to be added or dismissed; null when there's nothing. */
    fun getReceived(): Flow<ReceivedShare?>
    fun setReceived(share: ReceivedShare?)
}
