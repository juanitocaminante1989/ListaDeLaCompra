package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.SharedContent
import kotlinx.coroutines.flow.Flow

/** The app's own sharing format, and what was received in it from outside and not handled yet. */
interface SharedContentRepository {
    /** The contents of the file [content] is shared in. */
    fun encode(content: SharedContent): String

    /** What a shared file holds, or null if [text] isn't one. */
    fun decode(text: String): SharedContent?

    /** What was received and is waiting to be added or dismissed; null when there's nothing. */
    fun getReceived(): Flow<ReceivedShare?>
    fun setReceived(share: ReceivedShare?)
}
