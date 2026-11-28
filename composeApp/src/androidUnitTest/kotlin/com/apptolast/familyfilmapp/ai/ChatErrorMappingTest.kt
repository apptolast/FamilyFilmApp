package com.apptolast.familyfilmapp.ai

import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.FirebaseFunctionsException.Code
import java.io.IOException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatErrorMappingTest {

    // The SDK constructors are Kotlin-internal; they are public in bytecode, so build it reflectively.
    private fun functionsError(code: Code, cause: Throwable? = null): FirebaseFunctionsException {
        val type = FirebaseFunctionsException::class.java
        return if (cause == null) {
            type.getConstructor(
                String::class.java,
                Code::class.java,
                Any::class.java,
            ).newInstance(code.name, code, null)
        } else {
            type.getConstructor(String::class.java, Code::class.java, Any::class.java, Throwable::class.java)
                .newInstance(code.name, code, null, cause)
        }
    }

    private fun reasonOf(error: Throwable): ChatFailureReason? =
        (chatEventForError(error) as? ChatStreamEvent.Failed)?.reason

    @Test
    fun `app check rejection maps to app verification, not network`() {
        assertEquals(ChatFailureReason.APP_VERIFICATION, reasonOf(functionsError(Code.UNAUTHENTICATED)))
    }

    @Test
    fun `quota exhausted maps to quota event`() {
        assertEquals(ChatStreamEvent.QuotaExceeded, chatEventForError(functionsError(Code.RESOURCE_EXHAUSTED)))
    }

    @Test
    fun `connection failure wrapped as internal maps to network`() {
        assertEquals(
            ChatFailureReason.NETWORK,
            reasonOf(functionsError(Code.INTERNAL, UnknownHostException("offline"))),
        )
    }

    @Test
    fun `timeout and unavailable map to network`() {
        assertEquals(ChatFailureReason.NETWORK, reasonOf(functionsError(Code.DEADLINE_EXCEEDED)))
        assertEquals(ChatFailureReason.NETWORK, reasonOf(functionsError(Code.UNAVAILABLE)))
    }

    @Test
    fun `server internal error maps to generic`() {
        assertEquals(ChatFailureReason.GENERIC, reasonOf(functionsError(Code.INTERNAL)))
    }

    @Test
    fun `plain io exception maps to network, anything else to generic`() {
        assertEquals(ChatFailureReason.NETWORK, reasonOf(IOException("reset")))
        assertEquals(ChatFailureReason.GENERIC, reasonOf(IllegalStateException("boom")))
    }
}
