/*
 * Copyright 2024-2025 Kazimierz Pogoda / Xemantic
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xemantic.kotlin.test

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class AssertionsTest {

    // test classes to test assertions against

    data class Message(
        val id: Int,
        val content: List<Content>
    )

    interface Content {
        val type: String
    }

    data class Text(
        val text: String,
    ) : Content {

        override val type = "text"

    }

    data class Image(
        val path: String,
        val width: Int,
        val height: Int,
        val mediaType: MediaType
    ) : Content {

        override val type = "image"

        data class MediaType(
            val type: String
        )

    }

    /**
     * Message is our main test class - the root in hierarchical structure.
     */
    val message: Message = Message(
        id = 42,
        content = listOf(
            Text(text = "Hello there"),
            Image(
                path = "image.png",
                width = 1024,
                height = 768,
                mediaType = Image.MediaType("image/png")
            )
        )
    )


    @Test
    fun `should pass all assertions on default message instance`() {
        message should {
            have(id == 42)
            have(content.size == 2)
            content[0] should {
                be<Text>()
                have(type == "text")
                have("Hello" in text)
            }
            content[1] should {
                be<Image>()
                have(type == "image")
                have(width >= 800)
                have(height >= 600)
                mediaType should {
                    have(type == "image/png")
                }
            }
        }
    }

    @Test
    fun `should fail when asserting on null object`() {
        val nullMessage: Message? = null
        val exception = assertFailsWith<AssertionError> {
            nullMessage should {}
        }
        assertContains(exception.message!!, "null")
    }

    @Test
    fun `should fail when asserting wrong instance type`() {
        val exception = assertFailsWith<AssertionError> {
            message should {
                be<String>()
            }
        }
        assertNotNull(exception.message)
        assertContains(exception.message!!,
            """
                |Message(id=42, content=[Text(text=Hello there), Image(path=image.png, width=1024, height=768, mediaType=MediaType(type=image/png))])
                ||- should be of type
            """.trimMargin()
        )
    }

    @Test
    fun `should fail when asserting wrong message id`() {
        val exception = assertFailsWith<AssertionError> {
            message should {
                have(id == 0)
            }
        }
        assertEquals(
            expected = """
                |
                |have(id == 0)
                |     |  |
                |     42 false
                |
            """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should fail when asserting empty message content`() {
        val exception = assertFailsWith<AssertionError> {
            message should {
                have(content.isEmpty())
            }
        }
        assertEquals(
            expected = """
                |
                |have(content.isEmpty())
                |     |       |
                |     |       false
                |     [Text(text=Hello there), Image(path=image.png, width=1024, height=768, mediaType=MediaType(type=image/png))]
                |
            """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should fail when asserting wrong content type in nested should`() {
        val exception = assertFailsWith<AssertionError> {
            message should {
                content[0] should {
                    be<Image>()
                }
            }
        }
        assertNotNull(exception.message)
        assertContains(exception.message!!,
            """
                |Text(text=Hello there)
                ||- should be of type
            """.trimMargin()
        )
    }

    @Test
    fun `should fail when asserting wrong message-image-mediaType`() {
        val exception = assertFailsWith<AssertionError> {
            message should {
                content[1] should {
                    be<Image>()
                    mediaType should {
                        have(type == "image/jpeg")
                    }
                }
            }
        }
        assertEquals(
            expected = """
                |
                |have(type == "image/jpeg")
                |     |    |
                |     |    false
                |     "image/png"
                |
      """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should fail when assertion resolves to false`() {
        val exception = assertFailsWith<AssertionError> {
            @Suppress("SimplifyBooleanWithConstants")
            assert(2 + 2 == 2 + 3)
        }
        assertEquals(
            expected = """
                |
                |assert(2 + 2 == 2 + 3)
                |         |   |    |
                |         4   |    5
                |             false
                |
      """.trimMargin(),
            actual = exception.message
        )
    }

    // failure message laziness tests

    /**
     * Counts how many times it was rendered, to detect building of a failure message.
     */
    class Rendered {

        var count = 0

        override fun toString(): String {
            count++
            return "Rendered"
        }

    }

    @Test
    fun `should not build failure message when assert passes`() {
        // given
        val rendered = Rendered()

        // when
        assert(rendered.count >= 0)
        assert(rendered.count >= 0, "Expected message")
        assert(rendered.count >= 0) { "$rendered" }

        // then
        assertEquals(0, rendered.count)
    }

    @Test
    fun `should not build failure message when have passes`() {
        // given
        val rendered = Rendered()

        // when
        rendered should {
            have(this.count >= 0)
            have(this.count >= 0, "Expected message")
            have(this.count >= 0) { "$rendered" }
        }

        // then
        assertEquals(0, rendered.count)
    }

    @Test
    fun `should build failure message once when assertion fails`() {
        // given
        val rendered = Rendered()

        // when
        val exception = assertFailsWith<AssertionError> {
            assert(rendered.count < 0)
        }

        // then
        assertEquals(1, rendered.count)
        assertEquals(
            expected = """
                |
                |assert(rendered.count < 0)
                |       |        |     |
                |       Rendered 0     false
                |
            """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should prepend specified message to the failure message`() {
        // given
        val x = 42

        // when
        val assertException = assertFailsWith<AssertionError> {
            assert(x == 0, "Expected message")
        }
        val haveException = assertFailsWith<AssertionError> {
            have(x == 0, "Expected message")
        }

        // then
        assertEquals(
            expected = """
                |Expected message
                |assert(x == 0, "Expected message")
                |       | |
                |       | false
                |       42
                |
            """.trimMargin(),
            actual = assertException.message
        )
        assertEquals(
            expected = """
                |Expected message
                |have(x == 0, "Expected message")
                |     | |
                |     | false
                |     42
                |
            """.trimMargin(),
            actual = haveException.message
        )
    }

    @Test
    fun `should not break down the specified message in the failure message`() {
        // given
        val x = 42

        // when
        val exception = assertFailsWith<AssertionError> {
            assert(x == 0, "Expected zero, but was $x")
        }

        // then
        assertEquals(
            expected = """
                |Expected zero, but was 42
                |assert(x == 0, "Expected zero, but was ${'$'}x")
                |       | |
                |       | false
                |       42
                |
            """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should prepend lazily built message to the failure message`() {
        // given
        val x = 42

        // when
        val exception = assertFailsWith<AssertionError> {
            assert(x == 0) { "Expected zero, but was $x" }
        }

        // then
        assertEquals(
            expected = """
                |Expected zero, but was 42
                |assert(x == 0) { "Expected zero, but was ${'$'}x" }
                |       | |
                |       | false
                |       42
                |
            """.trimMargin(),
            actual = exception.message
        )
    }

    @Test
    fun `should fail with diagram message when called through a callable reference`() {
        // given
        // since Kotlin 2.5 power-assert also transforms calls made through a callable reference
        val referencedAssert: (Boolean, String?) -> Unit = ::assert
        val referencedHave: (Boolean, String?) -> Unit = ::have

        // when
        val messages = listOf(referencedAssert, referencedHave).flatMap { assertion ->
            listOf(null, "Expected message").map { message ->
                assertFailsWith<AssertionError> { assertion(false, message) }.message
            }
        }

        // then
        assertEquals(
            expected = listOf(
                """
                    |
                    |::assert
                    ||
                    |false
                    |
                """.trimMargin(),
                """
                    |Expected message
                    |::assert
                    ||
                    |false
                    |
                """.trimMargin(),
                """
                    |
                    |::have
                    ||
                    |false
                    |
                """.trimMargin(),
                """
                    |Expected message
                    |::have
                    ||
                    |false
                    |
                """.trimMargin()
            ),
            actual = messages
        )
    }

    @Test
    fun `should smart cast after assert`() {
        // given
        val text: Any = "foo"
        val nullable: String? = "foo".takeIf { it.isNotEmpty() }

        // when
        assert(text is String)
        assert(nullable != null, "Expected message")

        // then
        assertEquals(text.length, nullable.length)
    }

    @Test
    fun `should return the asserted object`() {
        // when
        val result = message should {
            have(id == 42)
        }

        // then
        assert(message === result)
    }

    @Test
    fun `should return non-null object when asserting on nullable reference`() {
        // given
        @Suppress("RedundantNullableReturnType")
        val nullableMessage: Message? = message

        // when
        val result: Message = nullableMessage should {
            have(id == 42)
        }

        // then
        assert(message === result)
    }

    @Test
    fun `should allow chaining assertions on the returned object`() {
        // when
        val result = message should {
            have(id == 42)
        } should {
            have(content.size == 2)
        }

        // then
        assert(message === result)
    }

    // beOrderedBy tests

    data class Item(val id: Int, val name: String)

    @Test
    fun `should pass when iterable is ordered by selector`() {
        val items = listOf(
            Item(1, "first"),
            Item(2, "second"),
            Item(3, "third")
        )
        items should {
            beOrderedBy { it.id }
        }
    }

    @Test
    fun `should pass when iterable is ordered by string selector`() {
        val items = listOf(
            Item(3, "apple"),
            Item(1, "banana"),
            Item(2, "cherry")
        )
        items should {
            beOrderedBy { it.name }
        }
    }

    @Test
    fun `should pass when iterable is empty`() {
        val items = emptyList<Item>()
        items should {
            beOrderedBy { it.id }
        }
    }

    @Test
    fun `should pass when iterable has single element`() {
        val items = listOf(Item(42, "only"))
        items should {
            beOrderedBy { it.id }
        }
    }

    @Test
    fun `should fail when iterable is not ordered by selector`() {
        // given
        val items = listOf(
            Item(3, "third"),
            Item(1, "first"),
            Item(2, "second")
        )

        // when
        val exception = assertFailsWith<AssertionError> {
            items should {
                beOrderedBy { it.id }
            }
        }

        // then
        exception should {
            have(message == "Iterable is not ordered by the given selector. Expected: [1, 2, 3], Actual: [3, 1, 2]")
        }
    }

    @Test
    fun `should fail when iterable is in reverse order`() {
        // given
        val items = listOf(
            Item(3, "third"),
            Item(2, "second"),
            Item(1, "first")
        )

        // when
        val exception = assertFailsWith<AssertionError> {
            items should {
                beOrderedBy { it.id }
            }
        }

        // then
        exception should {
            have(message == "Iterable is not ordered by the given selector. Expected: [1, 2, 3], Actual: [3, 2, 1]")
        }
    }

    @Test
    fun `should smart cast nullable value to non-null after should block`() {
        @Suppress("RedundantNullableReturnType") // we need it for test
        val nullableMessage: Message? = message

        nullableMessage should {
            have(id == 42)
        }

        // This should compile without null check due to the contract
        // If the contract doesn't work, this line would require nullableMessage?.id or !!
        val messageId = nullableMessage.id
        assertEquals(42, messageId)

        // Also test that we can access properties directly
        assertEquals(2, nullableMessage.content.size)
    }

}
